/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.product.diagram.common;

import java.beans.IntrospectionException;
import java.beans.PropertyDescriptor;
import java.beans.SimpleBeanInfo;

/**
 * The properties of a basic shape shown in its dialog, in the order given (named so that it is the bean info of no class)
 */
public abstract class BasicShapeBeanInfo extends SimpleBeanInfo
{
    /**
     * @param beanClass the class of the shape
     * @param properties pairs of a property name and its editor class (null: the default editor)
     */
    protected BasicShapeBeanInfo(Class<?> beanClass, Object... properties)
    {
        this.beanClass = beanClass;
        this.properties = properties;
    }

    @Override
    public PropertyDescriptor[] getPropertyDescriptors()
    {
        try
        {
            PropertyDescriptor[] descriptors = new PropertyDescriptor[this.properties.length / 2];
            for (int i = 0; i < descriptors.length; i++)
            {
                descriptors[i] = new PropertyDescriptor((String) this.properties[2 * i], this.beanClass);
                descriptors[i].setValue("priority", i);
                if (this.properties[2 * i + 1] != null)
                {
                    descriptors[i].setPropertyEditorClass((Class<?>) this.properties[2 * i + 1]);
                }
            }
            return descriptors;
        }
        catch (IntrospectionException exception)
        {
            return null;
        }
    }

    private final Class<?> beanClass;
    private final Object[] properties;
}
