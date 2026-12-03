package com.horstmann.violet.product.diagram.infrastructure.datacenter;

import com.horstmann.violet.framework.propertyeditor.customeditor.CountEditor;

/**
 * Edits a height in units (U) of a rack or of a piece of equipment
 */
public class UnitsEditor extends CountEditor
{
    public UnitsEditor()
    {
        super(1, 60, " U");
    }
}
