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
 * The bean info for the GenericEdge type: every property of a segmented line is editable.
 */
public class GenericEdgeBeanInfo extends SimpleBeanInfo
{
    @Override
    public PropertyDescriptor[] getPropertyDescriptors()
    {
        try
        {
            PropertyDescriptor[] descriptors = new PropertyDescriptor[]
            {
                    new PropertyDescriptor("startArrowHead", GenericEdge.class),
                    new PropertyDescriptor("startLabel", GenericEdge.class),
                    new PropertyDescriptor("middleLabel", GenericEdge.class),
                    new PropertyDescriptor("endLabel", GenericEdge.class),
                    new PropertyDescriptor("endArrowHead", GenericEdge.class),
                    new PropertyDescriptor("lineStyle", GenericEdge.class),
                    new PropertyDescriptor("bentStyle", GenericEdge.class),
                    new PropertyDescriptor("angleStyle", GenericEdge.class),
            };
            for (int i = 0; i < descriptors.length; i++)
            {
                descriptors[i].setValue("priority", i);
            }
            return descriptors;
        }
        catch (IntrospectionException exception)
        {
            exception.printStackTrace();
            return null;
        }
    }
}
