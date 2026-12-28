/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.product.diagram.abstracts;

import java.beans.IntrospectionException;
import java.beans.PropertyDescriptor;
import java.beans.SimpleBeanInfo;

/**
 * Tells the properties of an element shown in the properties dialog, by their names, in this order
 */
public abstract class PropertyListBeanInfo extends SimpleBeanInfo
{
    private final Class<?> elementClass;

    private final String[] names;

    protected PropertyListBeanInfo(Class<?> elementClass, String... names)
    {
        this.elementClass = elementClass;
        this.names = names;
    }

    @Override
    public PropertyDescriptor[] getPropertyDescriptors()
    {
        PropertyDescriptor[] properties = new PropertyDescriptor[this.names.length];
        try
        {
            for (int rank = 0; rank < properties.length; rank++)
            {
                properties[rank] = new PropertyDescriptor(this.names[rank], this.elementClass);
                properties[rank].setValue("priority", rank);
            }
        }
        catch (IntrospectionException e)
        {
            throw new IllegalStateException(e);
        }
        return properties;
    }
}
