package com.horstmann.violet.teavm.swing;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Methods that the Java library of TeaVM misses: each static method of the annotated class is added to the class named here, as a
 * method of its instances when its first parameter is one of them (except with {@link Static}).
 */
@Retention(RetentionPolicy.CLASS)
@Target(ElementType.TYPE)
public @interface Supplement
{
    String value();

    /** Added as a static method */
    @Retention(RetentionPolicy.CLASS)
    @Target(ElementType.METHOD)
    @interface Static
    {
    }

    /** Takes the place of the method of TeaVM, if there is one */
    @Retention(RetentionPolicy.CLASS)
    @Target(ElementType.METHOD)
    @interface Replacing
    {
    }
}
