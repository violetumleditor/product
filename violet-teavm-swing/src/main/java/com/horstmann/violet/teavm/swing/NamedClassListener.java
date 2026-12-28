package com.horstmann.violet.teavm.swing;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import org.teavm.dependency.AbstractDependencyListener;
import org.teavm.dependency.DependencyAgent;
import org.teavm.dependency.DependencyNode;
import org.teavm.dependency.MethodDependency;
import org.teavm.extension.spi.reflection.ReflectionPolicy;
import org.teavm.model.MethodReference;
import org.teavm.model.ValueType;

/**
 * Makes TeaVM keep the classes found by their names: the delegates of the components that are used, which the look and feel only
 * names, and those of the reflection policies reached once Class.forName is, which TeaVM 0.17.1 forgets
 */
class NamedClassListener extends AbstractDependencyListener
{
    @Override
    public void started(DependencyAgent agent)
    {
        this.namedClasses = agent.createNode();
        for (ReflectionPolicy policy : agent.extensionPolicies().createPolicies(ReflectionPolicy.class))
        {
            policy.initialize(agent.extensionEnvironment());
            this.policies.add(policy);
        }
        for (String className : readClassNames())
        {
            agent.linkClass(className);
        }
    }

    /** The classes that an application or a library only names, told by its resources */
    private static List<String> readClassNames()
    {
        List<String> names = new ArrayList<String>();
        try
        {
            for (URL list : Collections.list(NamedClassListener.class.getClassLoader().getResources(LIST)))
            {
                try (InputStream input = list.openStream())
                {
                    new String(input.readAllBytes(), StandardCharsets.UTF_8).lines().map(String::strip)
                            .filter(line -> !line.isEmpty()).forEach(names::add);
                }
            }
        }
        catch (IOException e)
        {
            throw new UncheckedIOException(e);
        }
        return names;
    }

    @Override
    public void methodReached(DependencyAgent agent, MethodDependency method)
    {
        MethodReference reference = method.getReference();
        if (!reference.getClassName().equals("java.lang.Class"))
        {
            return;
        }
        if (reference.getName().equals("forName"))
        {
            this.namedClasses.connect(method.getResult().getClassValueNode());
        }
        else if (reference.getName().equals("getName"))
        {
            this.namedClasses.connect(method.getVariable(0).getClassValueNode());
        }
    }

    @Override
    public void classReached(DependencyAgent agent, String className)
    {
        for (ReflectionPolicy policy : this.policies)
        {
            if (policy.isClassFoundByName(agent.extensionEnvironment().findClass(className)))
            {
                this.namedClasses.propagate(agent.getType(ValueType.object(className)));
                break;
            }
        }
        // Found by the introspector of the beans
        if (agent.getClassSource().get(className + BEAN_INFO) != null)
        {
            agent.linkClass(className + BEAN_INFO);
        }
        String component = getComponent(className);
        if (component == null)
        {
            return;
        }
        for (String start : STARTS)
        {
            String delegate = start + component + "UI";
            if (agent.getClassSource().get(delegate) != null)
            {
                agent.linkClass(delegate);
            }
        }
    }

    /** The name of a component without its J: Button for JButton, PopupMenuSeparator for JPopupMenu.Separator */
    private static String getComponent(String className)
    {
        if (className.equals("javax.swing.table.JTableHeader"))
        {
            return "TableHeader";
        }
        if (className.equals("javax.swing.JInternalFrame$JDesktopIcon"))
        {
            return "DesktopIcon";
        }
        return className.startsWith(SWING) ? className.substring(SWING.length()).replace("$", "") : null;
    }

    private static final String LIST = "META-INF/teavm-swing/classes";
    private static final String BEAN_INFO = "BeanInfo";
    private static final String SWING = "javax.swing.J";
    private static final List<String> STARTS = List.of("javax.swing.plaf.basic.Basic", "javax.swing.plaf.metal.Metal");

    private final List<ReflectionPolicy> policies = new ArrayList<ReflectionPolicy>();
    private DependencyNode namedClasses;
}
