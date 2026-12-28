/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.workspace.editorpart;

import java.awt.Graphics2D;

import com.horstmann.violet.product.diagram.abstracts.IGridSticker;


public interface IGrid
{

    /**
     * Draws this grid inside a rectangle.
     * 
     * @param g2 the graphics context
     * @param bounds the bounding rectangle
     */
    public abstract void paint(Graphics2D g2);

    /**
     * 
     * @return the corrector able to stick points on this grid
     */
    public abstract IGridSticker getGridSticker();

    /**
     * @return width of a grid portion (depending on the grid global size)
     */
    public abstract double getSnappingWidth();

    /**
     * @return height of a grid portion (depending on the grid global size)
     */
    public abstract double getSnappingHeight();

}