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
 * Properties of a piece of rack-mount equipment in its dialog, in this order; only those its kind has are shown (see
 * {@link RackEquipmentNode#isPropertyShown(String)})
 */
public class RackEquipmentNodeBeanInfo extends SimpleBeanInfo
{
    @Override
    public PropertyDescriptor[] getPropertyDescriptors()
    {
        try
        {
            Object[] properties = { "text", null, "units", UnitsEditor.class, "ports", PortsEditor.class, "uplinks", PortsEditor.class,
                    "portType", DatacenterChoiceEditor.PortTypeEditor.class, "orientation", DatacenterChoiceEditor.OrientationEditor.class };
            PropertyDescriptor[] descriptors = new PropertyDescriptor[properties.length / 2];
            for (int i = 0; i < descriptors.length; i++)
            {
                descriptors[i] = new PropertyDescriptor((String) properties[2 * i], RackEquipmentNode.class);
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
