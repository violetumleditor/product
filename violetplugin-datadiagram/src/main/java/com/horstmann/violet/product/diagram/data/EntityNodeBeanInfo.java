/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.product.diagram.data;

import java.beans.IntrospectionException;
import java.beans.PropertyDescriptor;
import java.beans.SimpleBeanInfo;

/**
 * The properties of a table shown in the properties dialog: its name, then its columns, edited in a table
 */
public class EntityNodeBeanInfo extends SimpleBeanInfo
{

    @Override
    public PropertyDescriptor[] getPropertyDescriptors()
    {
        try
        {
            PropertyDescriptor nameDescriptor = new PropertyDescriptor("name", EntityNode.class);
            nameDescriptor.setValue("priority", 1);
            PropertyDescriptor columnsDescriptor = new PropertyDescriptor("columns", EntityNode.class);
            columnsDescriptor.setPropertyEditorClass(EntityColumnsEditor.class);
            columnsDescriptor.setValue("priority", 2);
            return new PropertyDescriptor[] { nameDescriptor, columnsDescriptor };
        }
        catch (IntrospectionException exception)
        {
            return null;
        }
    }

}
