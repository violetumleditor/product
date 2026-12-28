package jdk.internal.access;

import java.lang.reflect.Constructor;
import java.lang.reflect.Method;

/**
 * What the introspector of the beans gives
 */
public interface JavaBeansAccess
{
    Method getReadMethod(Class<?> type, String property) throws Exception;

    String[] getConstructorPropertiesValue(Constructor<?> constructor);
}
