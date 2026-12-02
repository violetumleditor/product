package com.horstmann.violet.product.diagram.common;

import java.beans.IntrospectionException;
import java.beans.PropertyDescriptor;
import java.beans.SimpleBeanInfo;

/**
 * Properties of a shape in its dialog: its text zones only (those its shape has, titled with their names: see
 * {@link ShapeNode#isPropertyShown(String)}). A shape is turned by its handle only (user's choice: an angle in the dialog was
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
                    getDescriptor("text4", 3)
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
}
