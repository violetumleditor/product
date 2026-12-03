package com.horstmann.violet.framework.propertyeditor.customeditor;

import com.horstmann.violet.product.diagram.common.BasicArrowNode;

/**
 * Edits the number of ends of a big arrow
 */
public class ArrowEndsEditor extends CountEditor
{
    public ArrowEndsEditor()
    {
        super(BasicArrowNode.MIN_ENDS, BasicArrowNode.MAX_ENDS, "");
    }
}
