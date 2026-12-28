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
