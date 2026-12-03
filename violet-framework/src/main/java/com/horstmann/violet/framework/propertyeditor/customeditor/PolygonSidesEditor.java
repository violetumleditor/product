package com.horstmann.violet.framework.propertyeditor.customeditor;

import com.horstmann.violet.product.diagram.common.BasicPolygonNode;

/**
 * Edits the number of sides of a polygon
 */
public class PolygonSidesEditor extends CountEditor
{
    public PolygonSidesEditor()
    {
        super(BasicPolygonNode.MIN_SIDES, BasicPolygonNode.MAX_SIDES, "");
    }
}
