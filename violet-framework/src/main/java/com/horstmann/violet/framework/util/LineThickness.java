/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.framework.util;

import com.horstmann.violet.product.diagram.abstracts.edge.AbstractEdge;
import com.horstmann.violet.product.diagram.abstracts.edge.IEdge;
import com.horstmann.violet.product.diagram.abstracts.edge.SegmentedLineEdge;
import com.horstmann.violet.product.diagram.abstracts.node.AbstractNode;
import com.horstmann.violet.product.diagram.abstracts.property.ArrowHead;

/**
 * Turns the thickness of a link or a border, as chosen in the style tools and saved (1 to 10), into the width it is drawn with:
 * 1 and 10 stay, the small thicknesses grow by small steps, so that 2 isn't already heavy. Only the drawing uses it: the elements
 * keep their thickness as it is.
 */
public final class LineThickness
{

    private LineThickness()
    {
        // Only a computation
    }

    /**
     * @param thickness the thickness chosen, 1 to 10 (more is drawn as is)
     * @return the width to draw with, in graph units
     */
    public static float getDrawnWidth(int thickness)
    {
        if (thickness < 1)
        {
            return 1;
        }
        return thickness <= DRAWN_WIDTHS.length ? DRAWN_WIDTHS[thickness - 1] : thickness;
    }

    /**
     * Tells how far outside the middle of its border a link has to stop so that nothing of a thick line or border overlaps: half the
     * drawn border, plus half the drawn line where it ends without arrow head (its square end goes on by half its width; the tip of a
     * head is the end point itself).
     *
     * @param node the node the link reaches
     * @param e the link
     * @return the distance, 0 when under half a pixel
     */
    public static double getLinkEndOffset(AbstractNode node, IEdge e)
    {
        double lineWidth = e instanceof AbstractEdge ? getDrawnWidth(((AbstractEdge) e).getBorderWidth()) : 1;
        boolean hasArrowAtThisEnd = false;
        if (e instanceof SegmentedLineEdge)
        {
            SegmentedLineEdge edge = (SegmentedLineEdge) e;
            ArrowHead arrowHead = node.equals(e.getStartNode()) ? edge.getStartArrowHead() : edge.getEndArrowHead();
            hasArrowAtThisEnd = arrowHead != null && arrowHead != ArrowHead.NONE;
        }
        double offset = getDrawnWidth(node.getBorderWidth()) / 2.0 + (hasArrowAtThisEnd ? 0 : lineWidth / 2.0);
        return offset > 0.5 ? offset : 0;
    }

    /** Width drawn for each thickness from 1 to 10: steps of half a pixel first, then growing up to 10 */
    private static final float[] DRAWN_WIDTHS = { 1f, 1.5f, 2f, 2.5f, 3.25f, 4f, 5f, 6.25f, 8f, 10f };
}
