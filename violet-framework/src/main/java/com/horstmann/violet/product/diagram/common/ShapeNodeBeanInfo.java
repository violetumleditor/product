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
 * Properties of a shape in its dialog: its text zones (those its shape has, titled with their names: see
 * {@link ShapeNode#isPropertyShown(String)}), and for an imported shape its role (shape or container) and line style. A shape is turned by its handle only (user's choice: an angle in the dialog was
 * of no use)
 */
public class ShapeNodeBeanInfo extends SimpleBeanInfo
{
    @Override
    public PropertyDescriptor[] getPropertyDescriptors()
    {
        try
        {
            return new PropertyDescriptor[]
            {
                    getDescriptor("text", 0),
                    getDescriptor("text2", 1),
                    getDescriptor("text3", 2),
                    getDescriptor("text4", 3),
                    getDescriptor("container", 4, com.horstmann.violet.framework.propertyeditor.customeditor.ShapeRoleEditor.class),
                    getDescriptor("lineStyle", 5, com.horstmann.violet.framework.propertyeditor.customeditor.LineStyleEditor.class)
            };
        }
        catch (IntrospectionException exception)
        {
            return null;
        }
    }

    private PropertyDescriptor getDescriptor(String name, int priority) throws IntrospectionException
    {
        PropertyDescriptor descriptor = new PropertyDescriptor(name, ShapeNode.class);
        descriptor.setValue("priority", priority);
        return descriptor;
    }

    private PropertyDescriptor getDescriptor(String name, int priority, Class<?> editorClass) throws IntrospectionException
    {
        PropertyDescriptor descriptor = getDescriptor(name, priority);
        descriptor.setPropertyEditorClass(editorClass);
        return descriptor;
    }
}
