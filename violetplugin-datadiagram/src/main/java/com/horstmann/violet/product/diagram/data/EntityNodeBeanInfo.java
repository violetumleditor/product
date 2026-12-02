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
