/*
 Violet UML Editor
 Copyright (C) 2002-2008 Cay S. Horstmann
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
 * The bean info for the ContainerNode type.
 */
public class ContainerNodeBeanInfo extends SimpleBeanInfo
{
    /*
     * (non-Javadoc)
     *
     * @see java.beans.BeanInfo#getPropertyDescriptors()
     */
    public PropertyDescriptor[] getPropertyDescriptors()
    {
        try
        {
            PropertyDescriptor titleDescriptor = new PropertyDescriptor("title", ContainerNode.class);
            titleDescriptor.setValue("priority", 0);
            PropertyDescriptor lineStyleDescriptor = new PropertyDescriptor("lineStyle", ContainerNode.class);
            lineStyleDescriptor.setValue("priority", 1);
            PropertyDescriptor angleStyleDescriptor = new PropertyDescriptor("angleStyle", ContainerNode.class);
            angleStyleDescriptor.setValue("priority", 2);
            return new PropertyDescriptor[]
            {
                    titleDescriptor,
                    lineStyleDescriptor,
                    angleStyleDescriptor
            };
        }
        catch (IntrospectionException exception)
        {
            return null;
        }
    }
}
