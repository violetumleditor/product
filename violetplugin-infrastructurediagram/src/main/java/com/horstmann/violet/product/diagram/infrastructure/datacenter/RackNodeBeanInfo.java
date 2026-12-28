/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.product.diagram.infrastructure.datacenter;

import java.beans.IntrospectionException;
import java.beans.PropertyDescriptor;
import java.beans.SimpleBeanInfo;

/**
 * Properties of a rack in its dialog: its name, its height in units
 */
public class RackNodeBeanInfo extends SimpleBeanInfo
{
    @Override
    public PropertyDescriptor[] getPropertyDescriptors()
    {
        try
        {
            Object[] properties = { "text", null, "units", UnitsEditor.class };
            PropertyDescriptor[] descriptors = new PropertyDescriptor[properties.length / 2];
            for (int i = 0; i < descriptors.length; i++)
            {
                descriptors[i] = new PropertyDescriptor((String) properties[2 * i], RackNode.class);
                if (properties[2 * i + 1] != null)
                {
                    descriptors[i].setPropertyEditorClass((Class<?>) properties[2 * i + 1]);
                }
                descriptors[i].setValue("priority", i);
            }
            return descriptors;
        }
        catch (IntrospectionException exception)
        {
            return null;
        }
    }
}
