package com.horstmann.violet.teavm.swing;

import java.io.IOException;
import java.net.URI;
import java.nio.file.FileSystem;
import java.nio.file.FileSystems;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.objectweb.asm.AnnotationVisitor;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.FieldVisitor;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.ModuleVisitor;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.commons.ClassRemapper;
import org.objectweb.asm.commons.SimpleRemapper;

/**
 * Makes the classes of AWT and Swing TeaVM compiles, from those of the JDK running the build. Nothing of the JDK is kept in the
 * sources of this project: only what replaces the parts written for an operating system.
 * <ul>
 * <li><code>open &lt;output&gt;</code>: every class of the modules with its members public and not final, only used to compile the
 * patches, which reach private members;</li>
 * <li><code>assemble &lt;patches&gt; &lt;output&gt;</code>: the classes TeaVM reads. A class of the patches replaces the one of
 * the JDK bearing its name; a class annotated with <code>sun.awt.canvas.Patch</code> replaces methods of another class: each of
 * its static methods is called instead of the body of the method of the same name (its first parameter is the object, unless the
 * method is static; <code>staticInit</code> replaces the static initializer). Without the locks of the JDK: threads of TeaVM
 * only give way to each other when they wait.</li>
 * </ul>
 */
public class JdkAssembler
{
    private static final String[] MODULES = { "java.desktop", "java.datatransfer", "java.prefs", "java.xml" };

    /** Parts of the JDK which mean nothing in a browser: left out so that nothing reaches them by mistake */
    private static final String[] LEFT_OUT = { "sun/awt/X11/", "sun/awt/screencast/", "sun/java2d/opengl/", "sun/java2d/xr/",
            "sun/java2d/x11/", "com/sun/java/swing/plaf/gtk/", "com/sun/media/sound/", "javax/sound/", "sun/print/", "sun/font/X",
            "sun/font/lookup/", "com/sun/java/swing/plaf/windows/", "sun/awt/X11", "sun/applet/" };

    /** What TeaVM misses, and can be taken as it is */
    private static final String[] FROM_BASE = { "java/security/BasicPermission", "java/lang/RuntimePermission", "sun/security/action/",
            "java/util/EventListenerProxy", "java/util/TooManyListenersException", "java/io/SequenceInputStream",
            "java/util/concurrent/Future", "java/util/concurrent/RunnableFuture",
            "java/util/concurrent/ExecutorService", "java/util/concurrent/AbstractExecutorService",
            "java/util/concurrent/CompletionService", "java/util/concurrent/ExecutorCompletionService",
            "java/util/concurrent/ThreadFactory", "java/util/concurrent/RejectedExecutionException",
            "java/util/concurrent/TimeoutException", "java/util/concurrent/CompletionException" };

    /** Of which TeaVM has a version of its own, too simple: they take its place */
    private static final List<String> COMPLETE = List.of("java/awt/Color", "java/awt/Dimension", "java/awt/Point");

    private static final String PATCH_ANNOTATION = "Lsun/awt/canvas/Patch;";

    public static void main(String[] args) throws IOException
    {
        long start = System.currentTimeMillis();
        if ("open".equals(args[0]))
        {
            open(Path.of(args[1]));
        }
        else
        {
            new JdkAssembler(Path.of(args[1]), Path.of(args[2])).assemble();
        }
        System.out.println("JDK classes, " + args[0] + ": " + (System.currentTimeMillis() - start) + " ms");
    }

    private static void open(Path output) throws IOException
    {
        for (String module : MODULES)
        {
            // Each module apart, as javac patches them one by one
            for (Path file : listClasses(module))
            {
                byte[] opened = open(Files.readAllBytes(file));
                write(output.resolve(module).resolve(getName(file)), opened);
            }
        }
    }

    private static byte[] open(byte[] content)
    {
        ClassReader reader = new ClassReader(content);
        ClassWriter writer = new ClassWriter(0);
        reader.accept(new ClassVisitor(Opcodes.ASM9, writer)
        {
            @Override
            public void visit(int version, int access, String name, String signature, String superName, String[] interfaces)
            {
                super.visit(version, publish(access) & ~Opcodes.ACC_FINAL, name, signature, superName, interfaces);
            }

            @Override
            public void visitInnerClass(String name, String outerName, String innerName, int access)
            {
                super.visitInnerClass(name, outerName, innerName, publish(access) & ~Opcodes.ACC_FINAL);
            }

            @Override
            public FieldVisitor visitField(int access, String name, String descriptor, String signature, Object value)
            {
                boolean isConstant = value != null;
                int open = publish(access & ~Opcodes.ACC_PROTECTED);
                return super.visitField(isConstant ? open : open & ~Opcodes.ACC_FINAL, name, descriptor, signature, value);
            }

            @Override
            public MethodVisitor visitMethod(int access, String name, String descriptor, String signature, String[] exceptions)
            {
                return super.visitMethod(publish(access) & ~Opcodes.ACC_FINAL, name, descriptor, signature, exceptions);
            }

            @Override
            public void visitPermittedSubclass(String permittedSubclass)
            {
                // Any class may extend it
            }
        }, ClassReader.SKIP_CODE);
        return writer.toByteArray();
    }

    private static int publish(int access)
    {
        // Protected methods stay so: an application overriding one as protected would not compile
        if ((access & Opcodes.ACC_PROTECTED) != 0)
        {
            return access;
        }
        return access & ~Opcodes.ACC_PRIVATE | Opcodes.ACC_PUBLIC;
    }

    private JdkAssembler(Path patches, Path output)
    {
        this.patches = patches;
        this.output = output;
    }

    private void assemble() throws IOException
    {
        readPatches();
        for (String module : MODULES)
        {
            for (Path file : listClasses(module))
            {
                String name = getName(file);
                if (this.replaced.contains(name) || isPartOfReplacedClass(name)
                        || Stream.of(LEFT_OUT).anyMatch(name::startsWith))
                {
                    continue;
                }
                byte[] content = transform(Files.readAllBytes(file));
                String simpleName = name.substring(0, name.length() - ".class".length());
                if (COMPLETE.contains(simpleName))
                {
                    String newName = "org/teavm/classlib/" + simpleName.replace("java/awt/", "java/awt/T");
                    write(this.output.resolve(newName + ".class"), rename(content, simpleName, newName));
                }
                write(this.output.resolve(name), content);
            }
            copyResources(module);
        }
        for (Path file : listClasses("java.base"))
        {
            String name = getName(file);
            if (Stream.of(FROM_BASE).anyMatch(start -> start.endsWith("/") ? name.startsWith(start)
                    : name.equals(start + ".class") || name.startsWith(start + "$")))
            {
                write(this.output.resolve(name), transform(Files.readAllBytes(file)));
            }
        }
        List<String> missing = this.replacements.keySet().stream().filter(key -> !this.applied.contains(key)).sorted()
                .collect(Collectors.toList());
        if (!missing.isEmpty())
        {
            throw new IllegalStateException("Methods to replace not found in the JDK " + Runtime.version() + ": " + missing);
        }
    }

    private static byte[] rename(byte[] content, String name, String newName)
    {
        ClassWriter writer = new ClassWriter(0);
        new ClassReader(content).accept(new ClassRemapper(writer, new SimpleRemapper(name, newName)), 0);
        return writer.toByteArray();
    }

    /** The classes nested in a class given by the patches go with it: those of the JDK must not stay beside them */
    private boolean isPartOfReplacedClass(String name)
    {
        int nested = name.indexOf('$');
        return nested > 0 && this.replaced.contains(name.substring(0, nested) + ".class");
    }

    private void readPatches() throws IOException
    {
        List<Path> files;
        try (Stream<Path> walk = Files.walk(this.patches))
        {
            files = walk.filter(Files::isRegularFile).collect(Collectors.toList());
        }
        for (Path file : files)
        {
            String name = this.patches.relativize(file).toString().replace('\\', '/');
            byte[] content = Files.readAllBytes(file);
            if (name.endsWith(".class"))
            {
                this.replaced.add(name);
                readPatch(content);
                content = withoutLocks(content);
            }
            write(this.output.resolve(name), content);
        }
    }

    private void readPatch(byte[] content)
    {
        ClassReader reader = new ClassReader(content);
        String[] target = new String[1];
        reader.accept(new ClassVisitor(Opcodes.ASM9)
        {
            @Override
            public AnnotationVisitor visitAnnotation(String descriptor, boolean visible)
            {
                if (!PATCH_ANNOTATION.equals(descriptor))
                {
                    return null;
                }
                return new AnnotationVisitor(Opcodes.ASM9)
                {
                    @Override
                    public void visit(String name, Object value)
                    {
                        target[0] = value.toString().replace('.', '/');
                    }
                };
            }

            @Override
            public MethodVisitor visitMethod(int access, String name, String descriptor, String signature, String[] exceptions)
            {
                if (target[0] != null && (access & Opcodes.ACC_STATIC) != 0 && (access & Opcodes.ACC_PRIVATE) == 0
                        && !name.startsWith("<") && !name.contains("$"))
                {
                    JdkAssembler.this.replacements.put(target[0] + "." + name + descriptor, reader.getClassName());
                    JdkAssembler.this.patchedClasses.add(target[0]);
                }
                return null;
            }
        }, ClassReader.SKIP_CODE);
    }

    private byte[] transform(byte[] content)
    {
        ClassReader reader = new ClassReader(content);
        String owner = reader.getClassName();
        boolean isPatched = this.patchedClasses.contains(owner);
        ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        reader.accept(new ClassVisitor(Opcodes.ASM9, new ClassSimplifier(writer))
        {
            @Override
            public FieldVisitor visitField(int access, String name, String descriptor, String signature, Object value)
            {
                boolean isFixed = value == null && isPatched;
                return super.visitField(isFixed ? access & ~Opcodes.ACC_FINAL : access, name, descriptor, signature, value);
            }

            @Override
            public MethodVisitor visitMethod(int access, String name, String descriptor, String signature, String[] exceptions)
            {
                boolean isStatic = (access & Opcodes.ACC_STATIC) != 0;
                String key = "<clinit>".equals(name)
                        ? owner + ".staticInit()V"
                        : owner + "." + name + (isStatic ? descriptor : "(L" + owner + ";" + descriptor.substring(1));
                String patch = JdkAssembler.this.replacements.get(key);
                if (patch != null)
                {
                    JdkAssembler.this.applied.add(key);
                    String patchName = key.substring(owner.length() + 1, key.indexOf('('));
                    String patchDescriptor = key.substring(key.indexOf('('));
                    writeCall(super.visitMethod(access & ~(Opcodes.ACC_NATIVE | Opcodes.ACC_ABSTRACT), name, descriptor, signature,
                            exceptions), access, descriptor, patch, patchName, patchDescriptor);
                    return null;
                }
                if ((access & Opcodes.ACC_NATIVE) != 0 && descriptor.endsWith(")V")
                        && (name.toLowerCase().startsWith("initid") || name.equals("initNative") || name.equals("initStatic")))
                {
                    // Only prepares the native library
                    MethodVisitor empty = super.visitMethod(access & ~Opcodes.ACC_NATIVE, name, descriptor, signature, exceptions);
                    empty.visitCode();
                    empty.visitInsn(Opcodes.RETURN);
                    empty.visitMaxs(0, 0);
                    empty.visitEnd();
                    return null;
                }
                return super.visitMethod(access, name, descriptor, signature, exceptions);
            }

            @Override
            public ModuleVisitor visitModule(String name, int access, String version)
            {
                return null;
            }
        }, 0);
        return writer.toByteArray();
    }

    private static void writeCall(MethodVisitor method, int access, String descriptor, String patch, String name,
            String patchDescriptor)
    {
        method.visitCode();
        int local = 0;
        if ((access & Opcodes.ACC_STATIC) == 0)
        {
            method.visitVarInsn(Opcodes.ALOAD, local++);
        }
        for (Type type : Type.getArgumentTypes(descriptor))
        {
            method.visitVarInsn(type.getOpcode(Opcodes.ILOAD), local);
            local += type.getSize();
        }
        method.visitMethodInsn(Opcodes.INVOKESTATIC, patch, name, patchDescriptor, false);
        method.visitInsn(Type.getReturnType(descriptor).getOpcode(Opcodes.IRETURN));
        method.visitMaxs(0, 0);
        method.visitEnd();
    }

    private static byte[] withoutLocks(byte[] content)
    {
        ClassReader reader = new ClassReader(content);
        ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        reader.accept(new ClassSimplifier(writer), 0);
        return writer.toByteArray();
    }

    private static void copyResources(String module, Path output) throws IOException
    {
        Path root = getModule(module);
        List<Path> files;
        try (Stream<Path> walk = Files.walk(root))
        {
            files = walk.filter(Files::isRegularFile).filter(file -> !file.toString().endsWith(".class"))
                    .collect(Collectors.toList());
        }
        for (Path file : files)
        {
            String name = getName(file);
            if (Stream.of(LEFT_OUT).noneMatch(name::startsWith) && !name.startsWith("META-INF"))
            {
                write(output.resolve(name), Files.readAllBytes(file));
            }
        }
    }

    private void copyResources(String module) throws IOException
    {
        copyResources(module, this.output);
    }

    private static List<Path> listClasses(String module) throws IOException
    {
        try (Stream<Path> walk = Files.walk(getModule(module)))
        {
            return walk.filter(file -> file.toString().endsWith(".class"))
                    .filter(file -> !file.toString().endsWith("module-info.class")).collect(Collectors.toList());
        }
    }

    private static Path getModule(String module)
    {
        FileSystem runtime = FileSystems.getFileSystem(URI.create("jrt:/"));
        return runtime.getPath("modules", module);
    }

    /** Path of a class in its module */
    private static String getName(Path file)
    {
        return file.subpath(2, file.getNameCount()).toString();
    }

    private static void write(Path file, byte[] content) throws IOException
    {
        if (Files.isRegularFile(file) && Files.size(file) == content.length
                && java.util.Arrays.equals(Files.readAllBytes(file), content))
        {
            return;
        }
        Files.createDirectories(file.getParent());
        Files.write(file, content);
    }

    private final Path patches;
    private final Path output;
    /** Path of the classes given by the patches */
    private final Set<String> replaced = new HashSet<>();
    /** Class.method(descriptor) replaced, and the class of the patch */
    private final Map<String, String> replacements = new HashMap<>();
    private final Set<String> patchedClasses = new HashSet<>();
    private final Set<String> applied = new HashSet<>();
}
