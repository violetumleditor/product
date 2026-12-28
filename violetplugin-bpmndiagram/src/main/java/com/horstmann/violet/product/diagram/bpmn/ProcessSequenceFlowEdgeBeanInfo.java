/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.product.diagram.bpmn;

import java.beans.IntrospectionException;
import java.beans.PropertyDescriptor;
import java.beans.SimpleBeanInfo;
import java.util.ArrayList;
import java.util.List;

import com.horstmann.violet.product.diagram.bpmn.editor.FlowTypeEditor;

/**
 * The properties of a sequence flow shown in the properties dialog, in this order
 */
public class ProcessSequenceFlowEdgeBeanInfo extends SimpleBeanInfo
{

    @Override
    public PropertyDescriptor[] getPropertyDescriptors()
    {
        try
        {
            List<PropertyDescriptor> descriptors = new ArrayList<PropertyDescriptor>();
            descriptors.add(createDescriptor("middleLabel", null));
            descriptors.add(createDescriptor("flowType", FlowTypeEditor.class));
            descriptors.add(createDescriptor("bentStyle", null));
            descriptors.add(createDescriptor("angleStyle", null));
            return descriptors.toArray(new PropertyDescriptor[descriptors.size()]);
        }
        catch (IntrospectionException exception)
        {
            exception.printStackTrace();
            return null;
        }
    }

    private PropertyDescriptor createDescriptor(String name, Class<?> editorClass) throws IntrospectionException
    {
        PropertyDescriptor descriptor = new PropertyDescriptor(name, ProcessSequenceFlowEdge.class);
        if (editorClass != null)
        {
            descriptor.setPropertyEditorClass(editorClass);
        }
        descriptor.setValue("priority", this.priority++);
        return descriptor;
    }

    private int priority;

}
