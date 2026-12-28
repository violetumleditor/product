package com.horstmann.violet.web;

import org.teavm.extension.introspect.IntrospectClass;
import org.teavm.extension.introspect.IntrospectMethod;
import org.teavm.extension.spi.reflection.SimpleReflectionPolicy;

/**
 * What Violet reaches by reflection: its beans, the elements of the diagrams (files, properties) and its look and feel. TeaVM only
 * keeps in the page what is told here.
 */
public class VioletReflectionPolicy extends SimpleReflectionPolicy
{
    @Override
    protected void setup()
    {
        // Injected beans and texts
        selectPackage(ROOT, true).reflectableFields(withAnnotation(MANIOC + "InjectedBean")::test)
                .reflectableFields(withAnnotation(ROOT + ".framework.injection.resources.annotation.ResourceBundleBean")::test)
                .reflectableMethods(withAnnotation(MANIOC + "PostConstruct")::test);
        // What is saved in the files
        selectClasses(VioletReflectionPolicy::isElement).reflectableFields(field -> !STATIC.test(field) && !TRANSIENT.test(field));
        // The styles of the links (SerializableEnumeration), saved by the name of their constant
        selectClasses(VioletReflectionPolicy::isStyle).reflectableFields(STATIC::test);
        selectClasses(cls -> cls.name().startsWith(ROOT) && (isElement(cls) || isBean(cls) || cls.name().endsWith("Editor")
                || cls.name().endsWith("BeanInfo"))).reflectableMethods(IntrospectMethod::isConstructor);
        // The accessors of the elements, and what the framework of the beans calls
        selectClasses(VioletReflectionPolicy::isElement)
                .reflectableMethods(method -> method.name().matches("(get|set|is)[A-Z].*|clone") || method.name().equals("draw"));
        selectClasses(cls -> cls.name().startsWith(ROOT) && cls.name().endsWith("BeanInfo")).foundByName();
        selectClasses(cls -> cls.name().startsWith(ROOT + ".framework.theme.laf.") && cls.name().endsWith("LookAndFeel")).foundByName()
                .reflectableMethods(IntrospectMethod::isConstructor);
        selectClasses(cls -> cls.name().startsWith(ROOT + ".framework.theme.laf.") && cls.name().contains("UI")).foundByName()
                .reflectableMethods(named("createUI"));
    }

    private static boolean isElement(IntrospectClass<?> cls)
    {
        return cls.name().startsWith(ROOT + ".product.diagram.");
    }

    private static boolean isStyle(IntrospectClass<?> cls)
    {
        return cls.superclass() != null && cls.superclass().name().equals(ROOT + ".framework.util.SerializableEnumeration");
    }

    private static boolean isBean(IntrospectClass<?> cls)
    {
        return cls.name().startsWith(ROOT + ".application.") || cls.name().startsWith(ROOT + ".framework.")
                || cls.name().startsWith(ROOT + ".workspace.");
    }

    private static final String ROOT = "com.horstmann.violet";
    private static final String MANIOC = ROOT + ".framework.injection.bean.ManiocFramework$";
}
