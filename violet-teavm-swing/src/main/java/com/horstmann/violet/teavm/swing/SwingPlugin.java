package com.horstmann.violet.teavm.swing;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.teavm.model.AccessLevel;
import org.teavm.model.AnnotationReader;
import org.teavm.model.ClassHolder;
import org.teavm.model.ClassHolderTransformer;
import org.teavm.model.ClassHolderTransformerContext;
import org.teavm.model.ClassReader;
import org.teavm.model.ElementModifier;
import org.teavm.model.MethodDescriptor;
import org.teavm.model.MethodHolder;
import org.teavm.model.MethodReader;
import org.teavm.model.ValueType;
import org.teavm.model.emit.ProgramEmitter;
import org.teavm.model.emit.ValueEmitter;
import org.teavm.vm.spi.TeaVMHost;
import org.teavm.vm.spi.TeaVMPlugin;

/**
 * Completes the Java library of TeaVM with what AWT, Swing and the applications need: see {@link Supplement}
 */
public class SwingPlugin implements TeaVMPlugin
{
    @Override
    public void install(TeaVMHost host)
    {
        host.add(new SupplementTransformer(readSupplementNames(host.getClassLoader())));
        host.add(new NamedClassListener());
    }

    private static List<String> readSupplementNames(ClassLoader classLoader)
    {
        List<String> result = new ArrayList<String>();
        try (InputStream input = classLoader.getResourceAsStream(LIST))
        {
            if (input == null)
            {
                return result;
            }
            BufferedReader reader = new BufferedReader(new InputStreamReader(input, StandardCharsets.UTF_8));
            for (String line = reader.readLine(); line != null; line = reader.readLine())
            {
                if (!line.isBlank() && !line.startsWith("#"))
                {
                    result.add(line.trim());
                }
            }
            return result;
        }
        catch (IOException e)
        {
            throw new UncheckedIOException(e);
        }
    }

    private static final class SupplementTransformer implements ClassHolderTransformer
    {
        SupplementTransformer(List<String> names)
        {
            this.names = names;
        }

        @Override
        public void transformClass(ClassHolder cls, ClassHolderTransformerContext context)
        {
            if (this.supplements == null)
            {
                readSupplements(context);
            }
            for (ClassReader supplement : this.supplements.getOrDefault(cls.getName(), List.of()))
            {
                for (MethodReader method : supplement.getMethods())
                {
                    if (method.hasModifier(ElementModifier.STATIC) && method.getLevel() != AccessLevel.PRIVATE
                            && !method.getName().startsWith("<"))
                    {
                        add(cls, method, context);
                    }
                }
            }
        }

        private void readSupplements(ClassHolderTransformerContext context)
        {
            this.supplements = new HashMap<String, List<ClassReader>>();
            for (String name : this.names)
            {
                ClassReader supplement = context.getHierarchy().getClassSource().get(name);
                AnnotationReader annotation = supplement == null ? null : supplement.getAnnotations().get(Supplement.class.getName());
                if (annotation == null)
                {
                    throw new IllegalStateException("No supplement named " + name);
                }
                this.supplements.computeIfAbsent(annotation.getValue("value").getString(), key -> new ArrayList<ClassReader>())
                        .add(supplement);
            }
        }

        private void add(ClassHolder cls, MethodReader method, ClassHolderTransformerContext context)
        {
            boolean isStatic = method.getAnnotations().get(Supplement.Static.class.getName()) != null || method.parameterCount() == 0
                    || !method.parameterType(0).equals(ValueType.object(cls.getName()));
            int shift = isStatic ? 0 : 1;
            ValueType[] types = new ValueType[method.parameterCount() - shift + 1];
            for (int i = 0; i < types.length - 1; i++)
            {
                types[i] = method.parameterType(i + shift);
            }
            types[types.length - 1] = method.getResultType();
            MethodDescriptor descriptor = new MethodDescriptor(method.getName(), types);
            MethodHolder former = cls.getMethod(descriptor);
            if (former != null)
            {
                if (method.getAnnotations().get(Supplement.Replacing.class.getName()) == null)
                {
                    // TeaVM has it now
                    return;
                }
                cls.removeMethod(former);
            }
            MethodHolder added = new MethodHolder(descriptor);
            added.setLevel(AccessLevel.PUBLIC);
            if (isStatic)
            {
                added.getModifiers().add(ElementModifier.STATIC);
            }
            ProgramEmitter emitter = ProgramEmitter.create(added, context.getHierarchy());
            ValueEmitter[] arguments = new ValueEmitter[method.parameterCount()];
            for (int i = 0; i < arguments.length; i++)
            {
                // The variable 0 is the instance
                arguments[i] = i == 0 && !isStatic ? emitter.var(0, cls) : emitter.var(i + 1 - shift, method.parameterType(i));
            }
            if (method.getResultType() == ValueType.VOID)
            {
                emitter.invoke(method.getOwnerName(), method.getName(), arguments);
                emitter.exit();
            }
            else
            {
                emitter.invoke(method.getOwnerName(), method.getName(), method.getResultType(), arguments).returnValue();
            }
            cls.addMethod(added);
        }

        private final List<String> names;
        private Map<String, List<ClassReader>> supplements;
    }

    private static final String LIST = "META-INF/teavm-swing/supplements";
}
