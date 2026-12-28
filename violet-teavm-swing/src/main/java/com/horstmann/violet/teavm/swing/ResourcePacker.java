package com.horstmann.violet.teavm.swing;

import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.URI;
import java.nio.file.FileSystems;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.ResourceBundle;
import java.util.TreeMap;
import java.util.function.Predicate;
import java.util.stream.Stream;
import java.util.zip.GZIPOutputStream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/**
 * Puts the files that go with the classes into one archive, read in the page by {@link PageResources}. Compressed, as the browser
 * uncompresses it: where the contents start, how many files, the path and the size of each, then their contents.
 */
public final class ResourcePacker
{
    /** @param isKept tells the paths that are of use in a page */
    public static void pack(List<Path> classPath, Predicate<String> isKept, Path output) throws IOException
    {
        Map<String, byte[]> files = new TreeMap<String, byte[]>();
        for (Path path : classPath)
        {
            if (Files.isDirectory(path))
            {
                readFolder(path, isKept, files);
            }
            else if (Files.exists(path))
            {
                readArchive(path, isKept, files);
            }
        }
        // The icons of Swing, its style sheet and its definition of HTML
        Path desktop = FileSystems.getFileSystem(URI.create("jrt:/")).getPath("modules", "java.desktop");
        readFolder(desktop, path -> path.startsWith("javax/swing/") && !path.matches(".*/(sounds|beaninfo|rtf)/.*"), files);
        for (String bundle : JDK_BUNDLES)
        {
            readBundles(bundle, files);
        }
        write(files, output);
    }

    /**
     * The texts of Swing, which the JDK keeps as classes: written back as properties, for each language it has
     *
     * @param path of the bundle, without language
     */
    private static void readBundles(String path, Map<String, byte[]> files) throws IOException
    {
        Path root = FileSystems.getFileSystem(URI.create("jrt:/")).getPath("modules", "java.desktop");
        Path folder = root.resolve(path).getParent();
        String name = path.substring(path.lastIndexOf('/') + 1);
        try (Stream<Path> paths = Files.list(folder))
        {
            for (Path file : (Iterable<Path>) paths::iterator)
            {
                String filename = file.getFileName().toString();
                if (filename.matches(name + "(_\\w+)?\\.class"))
                {
                    String target = path.substring(0, path.length() - name.length()) + filename.replace(".class", ".properties");
                    files.putIfAbsent(target, toProperties(Files.readAllBytes(file)));
                }
            }
        }
    }

    private static byte[] toProperties(byte[] bundleClass) throws IOException
    {
        ClassLoader loader = new ClassLoader(null)
        {
            @Override
            protected Class<?> findClass(String name)
            {
                return defineClass(null, bundleClass, 0, bundleClass.length);
            }
        };
        try
        {
            ResourceBundle bundle = (ResourceBundle) loader.loadClass("bundle").getDeclaredConstructor().newInstance();
            Properties properties = new Properties();
            for (String key : bundle.keySet())
            {
                properties.setProperty(key, String.valueOf(bundle.getObject(key)));
            }
            ByteArrayOutputStream result = new ByteArrayOutputStream();
            properties.store(result, null);
            return result.toByteArray();
        }
        catch (ReflectiveOperationException e)
        {
            throw new IOException(e);
        }
    }

    /** From the command line: archive, class path, then regular expressions of the paths to leave out */
    public static void main(String[] args) throws IOException
    {
        List<Path> classPath = Stream.of(args[1].split(File.pathSeparator)).map(Path::of).toList();
        List<String> leftOut = List.of(args).subList(2, args.length);
        pack(classPath, path -> leftOut.stream().noneMatch(path::matches), Path.of(args[0]));
    }


    private static void readFolder(Path folder, Predicate<String> isKept, Map<String, byte[]> files) throws IOException
    {
        try (Stream<Path> paths = Files.walk(folder))
        {
            for (Path file : (Iterable<Path>) paths.filter(Files::isRegularFile)::iterator)
            {
                String name = folder.relativize(file).toString().replace('\\', '/');
                if (isFile(name) && isKept.test(name))
                {
                    files.putIfAbsent(name, Files.readAllBytes(file));
                }
            }
        }
    }

    private static void readArchive(Path archive, Predicate<String> isKept, Map<String, byte[]> files) throws IOException
    {
        try (InputStream input = Files.newInputStream(archive); ZipInputStream zip = new ZipInputStream(input))
        {
            for (ZipEntry entry = zip.getNextEntry(); entry != null; entry = zip.getNextEntry())
            {
                if (!entry.isDirectory() && isFile(entry.getName()) && isKept.test(entry.getName()))
                {
                    files.putIfAbsent(entry.getName(), zip.readAllBytes());
                }
            }
        }
    }

    private static boolean isFile(String name)
    {
        return !name.endsWith(".class") && !name.startsWith("META-INF/");
    }

    private static void write(Map<String, byte[]> files, Path output) throws IOException
    {
        ByteArrayOutputStream head = new ByteArrayOutputStream();
        DataOutputStream list = new DataOutputStream(head);
        list.writeInt(files.size());
        for (Map.Entry<String, byte[]> file : files.entrySet())
        {
            list.writeUTF(file.getKey());
            list.writeInt(file.getValue().length);
        }
        try (OutputStream target = Files.newOutputStream(output); DataOutputStream data = new DataOutputStream(new GZIPOutputStream(target)))
        {
            data.writeInt(4 + head.size());
            head.writeTo(data);
            for (byte[] content : files.values())
            {
                data.write(content);
            }
        }
    }

    private static final List<String> JDK_BUNDLES = List.of("com/sun/swing/internal/plaf/basic/resources/basic",
            "com/sun/swing/internal/plaf/metal/resources/metal", "sun/awt/resources/awt");

    private ResourcePacker()
    {
    }
}
