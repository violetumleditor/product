/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.framework.util;

import java.beans.IntrospectionException;
import java.beans.Introspector;
import java.beans.PropertyDescriptor;
import java.lang.reflect.Method;

/**
 * Changes a property of an object known by its name only, as undoing does
 */
public final class PropertyUtils
{
    private PropertyUtils()
    {
        // Only functions
    }

    /**
     * Gives a property a value. Nothing happens if the object has no such property, or if it can't be changed.
     */
    public static void setProperty(Object bean, String propertyName, Object propertyValue)
    {
        try
        {
            Method setter = findSetter(bean.getClass(), propertyName, propertyValue);
            if (setter != null)
            {
                setter.invoke(bean, propertyValue);
            }
        }
        catch (ReflectiveOperationException | IntrospectionException | IllegalArgumentException e)
        {
            e.printStackTrace();
        }
    }

    private static Method findSetter(Class<?> beanClass, String propertyName, Object propertyValue) throws IntrospectionException
    {
        for (PropertyDescriptor property : Introspector.getBeanInfo(beanClass).getPropertyDescriptors())
        {
            if (property.getName().equals(propertyName))
            {
                return property.getWriteMethod();
            }
        }
        // A BeanInfo lists the properties shown in the dialog only (GenericEdgeBeanInfo): a hidden one, like the offset of a text
        // dragged on an edge, is still undoable through its public setter
        return findHiddenSetter(beanClass, propertyName, propertyValue);
    }

    /**
     * @return the public method set + PropertyName taking one parameter that accepts the value (any object type for null), or null
     */
    private static Method findHiddenSetter(Class<?> beanClass, String propertyName, Object propertyValue)
    {
        if (propertyName == null || propertyName.isEmpty())
        {
            return null;
        }
        String name = "set" + Character.toUpperCase(propertyName.charAt(0)) + propertyName.substring(1);
        for (Method method : beanClass.getMethods())
        {
            if (method.getName().equals(name) && method.getParameterCount() == 1)
            {
                Class<?> type = method.getParameterTypes()[0];
                if (propertyValue == null ? !type.isPrimitive() : type.isInstance(propertyValue))
                {
                    return method;
                }
            }
        }
        return null;
    }
}
