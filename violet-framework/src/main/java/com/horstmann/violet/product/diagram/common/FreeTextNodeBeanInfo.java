package com.horstmann.violet.product.diagram.common;

import java.beans.IntrospectionException;
import java.beans.PropertyDescriptor;
import java.beans.SimpleBeanInfo;

/**
 * The bean info for the FreeTextNode type. Only its text can be edited in the dialog: it is turned by its handle only (user's
 * choice: an angle in the dialog was of no use)
 */
public class FreeTextNodeBeanInfo extends SimpleBeanInfo
{
    public PropertyDescriptor[] getPropertyDescriptors()
    {
        try
        {
            PropertyDescriptor text = new PropertyDescriptor("text", FreeTextNode.class);
            text.setValue("priority", 0);
            return new PropertyDescriptor[] { text };
        }
        catch (IntrospectionException exception)
        {
            return null;
        }
    }
}
