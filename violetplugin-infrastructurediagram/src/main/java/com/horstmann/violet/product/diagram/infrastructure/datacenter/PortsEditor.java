package com.horstmann.violet.product.diagram.infrastructure.datacenter;

import com.horstmann.violet.framework.propertyeditor.customeditor.CountEditor;

/**
 * Edits a number of ports, uplinks or outlets of a piece of equipment
 */
public class PortsEditor extends CountEditor
{
    public PortsEditor()
    {
        super(0, 192, "");
    }
}
