package com.horstmann.violet.product.diagram.floorplan.building;

import java.awt.Color;

/**
 * What a driveway is made of
 */
public enum DrivewaySurface
{
    GRAVEL(new Color(0xEDE5D3)), PAVERS(new Color(0xDDD3C6)), ASPHALT(new Color(0xCBCCCF)), GRASS_PAVERS(new Color(0xD3DFC0));

    DrivewaySurface(Color color)
    {
        this.color = color;
    }

    Color getColor()
    {
        return this.color;
    }

    private final Color color;
}
