/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.product.diagram.common;

import com.horstmann.violet.framework.propertyeditor.customeditor.LineStyleEditor;
import com.horstmann.violet.framework.propertyeditor.customeditor.ShapeRoleEditor;
import java.beans.IntrospectionException;
import java.beans.PropertyDescriptor;
import java.beans.SimpleBeanInfo;
import java.util.ArrayList;
import java.util.List;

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
            List<PropertyDescriptor> shown = new ArrayList<PropertyDescriptor>();
            for (String text : TEXTS)
            {
                shown.add(getDescriptor(text, shown.size()));
            }
            shown.add(getDescriptor("container", shown.size(), ShapeRoleEditor.class));
            shown.add(getDescriptor("lineStyle", shown.size(), LineStyleEditor.class));
            return shown.toArray(new PropertyDescriptor[0]);
        }
        catch (IntrospectionException e)
        {
            throw new IllegalStateException(e);
        }
    }

    private static final String[] TEXTS = { "text", "text2", "text3", "text4" };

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
