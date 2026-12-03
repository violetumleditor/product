package com.horstmann.violet.product.diagram.common;

import com.horstmann.violet.framework.propertyeditor.customeditor.ArrowEndsEditor;

/**
 * The properties of the big arrow shown in its dialog, in this order
 */
public class BasicArrowNodeBeanInfo extends BasicShapeBeanInfo
{
    public BasicArrowNodeBeanInfo()
    {
        super(BasicArrowNode.class, "text", null, "ends", ArrowEndsEditor.class, "lineStyle", null);
    }
}
