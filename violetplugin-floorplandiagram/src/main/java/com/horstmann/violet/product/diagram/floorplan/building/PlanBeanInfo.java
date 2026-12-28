package com.horstmann.violet.product.diagram.floorplan.building;

import java.beans.IntrospectionException;
import java.beans.PropertyDescriptor;
import java.beans.SimpleBeanInfo;

/**
 * The properties of an element of a building plan in its dialog, in the order given; each with its editor, or the default one
 */
public abstract class PlanBeanInfo extends SimpleBeanInfo
{
    /**
     * @param beanClass the class of the element
     * @param properties pairs of a property name and its editor class (null for the default one)
     */
    protected PlanBeanInfo(Class<?> beanClass, Object... properties)
    {
        this.beanClass = beanClass;
        this.properties = properties;
    }

    @Override
    public PropertyDescriptor[] getPropertyDescriptors()
    {
        try
        {
            PropertyDescriptor[] descriptors = new PropertyDescriptor[this.properties.length / 2];
            for (int i = 0; i < descriptors.length; i++)
            {
                descriptors[i] = new PropertyDescriptor((String) this.properties[2 * i], this.beanClass);
                if (this.properties[2 * i + 1] != null)
                {
                    descriptors[i].setPropertyEditorClass((Class<?>) this.properties[2 * i + 1]);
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

    private final Class<?> beanClass;

    private final Object[] properties;
}
