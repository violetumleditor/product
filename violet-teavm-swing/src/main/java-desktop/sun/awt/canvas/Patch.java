package sun.awt.canvas;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * On a class whose static methods replace those of a class of the JDK (see JdkAssembler)
 */
@Retention(RetentionPolicy.CLASS)
@Target(ElementType.TYPE)
public @interface Patch
{
    /** Binary name of the class of the JDK */
    String value();
}
