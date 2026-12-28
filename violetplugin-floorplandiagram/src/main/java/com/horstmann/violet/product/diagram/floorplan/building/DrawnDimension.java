package com.horstmann.violet.product.diagram.floorplan.building;

import java.awt.geom.Line2D;

/**
 * A dimension as it is drawn on a sheet, to be found under the mouse
 *
 * @param row what tells the line it is written on with others, null if it is alone
 * @param key what tells it from the others of its sheet, whatever moves; null when its element keeps its style itself
 * @param line where it is written
 * @param style how it is drawn
 * @param usual how it is drawn when nothing was chosen for it alone
 * @param room the dimension of a room it is a part of, null for the others
 * @param node the dimension laid by the user, null for the automatic ones
 */
record DrawnDimension(String row, String key, Line2D line, DimensionStyle style, DimensionStyle usual, RoomDimension room,
        DimensionNode node)
{
    /**
     * @return true if both are the same dimension, wherever it is written now
     */
    boolean isSame(DrawnDimension other)
    {
        return other != null && this.node == other.node && java.util.Objects.equals(this.key, other.key)
                && java.util.Objects.equals(this.row, other.row);
    }
}
