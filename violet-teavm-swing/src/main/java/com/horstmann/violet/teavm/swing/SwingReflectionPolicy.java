package com.horstmann.violet.teavm.swing;

import org.teavm.extension.introspect.IntrospectMethod;
import org.teavm.extension.spi.reflection.SimpleReflectionPolicy;

/**
 * What Swing looks for by its name
 */
public class SwingReflectionPolicy extends SimpleReflectionPolicy
{
    @Override
    protected void setup()
    {
        // The delegates of the components, named by the look and feel
        selectClasses(cls -> cls.name().startsWith("javax.swing.plaf.basic.Basic") && cls.name().endsWith("UI") || isMetal(cls.name()))
                .foundByName().reflectableMethods(named("createUI"));
        selectClass("java.awt.event.KeyEvent").reflectablePublicFields();
        // The actions of the keys (LazyActionMap)
        selectClasses(cls -> cls.name().startsWith("javax.swing.plaf.basic.Basic")).reflectableMethods(named("loadActionMap"));
        // The values typed in the fields and the tables: made from their text
        for (String type : new String[] { "String", "Integer", "Long", "Float", "Double" })
        {
            selectClass("java.lang." + type).reflectableMethods(IntrospectMethod::isConstructor);
        }
    }

    private static boolean isMetal(String name)
    {
        return name.startsWith("javax.swing.plaf.metal.Metal") && name.endsWith("UI");
    }
}
