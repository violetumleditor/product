/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.product.diagram.abstracts;

import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;

public interface IGridSticker
{
    /**
     * Snaps a point to the nearest grid point
     * 
     * @param p the point to snap. After the call, the coordinates of p are changed so that p falls on the grid.
     * @return the point after modification
     */
    public abstract Point2D snap(Point2D p);

    /**
     * Snaps a rectangle to the nearest grid points
     * 
     * @param r the rectangle to snap. After the call, the coordinates of r are changed so that all of its corners falls on the
     *            grid.
     * @return r (for convenience)
     */
    public abstract Rectangle2D snap(Rectangle2D r);

    /**
     * Rounds the size of a rectangle as {@link #snap(Rectangle2D)} does, but keeps its location: a node placed by a magnet of a
     * drag (DragSelectedBehavior) may lie off the grid, and its bounds must stay where it is.
     *
     * @param r the rectangle, changed by the call
     * @return r (for convenience)
     */
    default Rectangle2D snapSize(Rectangle2D r)
    {
        Rectangle2D size = snap(new Rectangle2D.Double(0, 0, r.getWidth(), r.getHeight()));
        r.setFrame(r.getX(), r.getY(), size.getWidth(), size.getHeight());
        return r;
    }

}
