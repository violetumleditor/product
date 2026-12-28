/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.product.diagram.classes.edges;


import java.beans.IntrospectionException;
import java.beans.PropertyDescriptor;
import java.beans.SimpleBeanInfo;

/**
 * The bean info for the ClassRelationshipEdge type.
 */
public class ClassRelationshipEdgeBeanInfo extends SimpleBeanInfo
{
    
    @Override
    public PropertyDescriptor[] getPropertyDescriptors()
    {
        try
        {
            PropertyDescriptor[] descriptors = new PropertyDescriptor[]
            {
                    new PropertyDescriptor("startArrowHead", ClassRelationshipEdge.class),
                    new PropertyDescriptor("startLabel", ClassRelationshipEdge.class),
                    new PropertyDescriptor("middleLabel", ClassRelationshipEdge.class),
                    new PropertyDescriptor("endLabel", ClassRelationshipEdge.class),
                    new PropertyDescriptor("endArrowHead", ClassRelationshipEdge.class),
                    new PropertyDescriptor("bentStyle", ClassRelationshipEdge.class),
                    new PropertyDescriptor("lineStyle", ClassRelationshipEdge.class),
                    new PropertyDescriptor("angleStyle", ClassRelationshipEdge.class),
            };
            for (int i = 0; i < descriptors.length; i++)
            {
                descriptors[i].setValue("priority", i);
            }
            return descriptors;
        }
        catch (IntrospectionException exception)
        {
            exception.printStackTrace();
            return null;
        }
    }

}
