package com.horstmann.violet.product.diagram.common;

import com.horstmann.violet.framework.propertyeditor.customeditor.PolygonSidesEditor;

/**
 * The properties of the polygon shown in its dialog, in this order
 */
public class BasicPolygonNodeBeanInfo extends BasicShapeBeanInfo
{
    public BasicPolygonNodeBeanInfo()
    {
        super(BasicPolygonNode.class, "text", null, "sides", PolygonSidesEditor.class, "lineStyle", null, "angleStyle", null);
    }
}
