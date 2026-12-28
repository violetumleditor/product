/*
 Violet UML Editor
 Copyright (C) 2002-2008 Cay S. Horstmann
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.product.diagram.common;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.geom.GeneralPath;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;

import com.horstmann.violet.product.diagram.abstracts.edge.IEdge;
import com.horstmann.violet.product.diagram.abstracts.node.RectangularNode;
import com.horstmann.violet.product.diagram.abstracts.property.MultiLineString;
import com.horstmann.violet.workspace.sidebar.colortools.ColorChoice;

/**
 * A note node in a UML diagram.
 * 
 * FIXME : manage Z order
 * 
 * for (IEdge e : getGraph().getEdges()) { if (e.getStart() == this) { INode end = e.getEnd(); Point2D endPoint = end.getLocation();
 * INode n = getGraph().findNode(endPoint); if (n != end) end.setZ(n.getZ() + 1); } }
 * 
 */
public class NoteNode extends RectangularNode
{
    /**
     * Construct a note node with a default size and color
     */
    public NoteNode()
    {
        text = new MultiLineString();
        text.setJustification(MultiLineString.Justification.LEFT);
        setBackgroundColor(DEFAULT_BACKGROUND_COLOR);
        setBorderColor(DEFAULT_BORDER_COLOR);
    }

    @Override
    public int getZ()
    {
        // Ensures that this kind of nodes is always on top
        return INFINITE_Z_LEVEL;
    }

    @Override
    public boolean addConnection(IEdge e)
    {
        if (e.getStartNode() == e.getEndNode())
        {
            return false;
        }
        return super.addConnection(e);
    }

    @Override
    public Rectangle2D getBounds()
    {
        Rectangle2D b = text.getBounds();
        Point2D currentLocation = getLocation();
        double x = currentLocation.getX();
        double y = currentLocation.getY();
        double w = Math.max(b.getWidth() + PADDING_LEFT + PADDING_RIGHT, DEFAULT_WIDTH);
        double h = Math.max(b.getHeight() + PADDING_TOP + PADDING_BOTTOM, DEFAULT_HEIGHT);
        Rectangle2D currentBounds = new Rectangle2D.Double(x, y, w, h);
        Rectangle2D snappedBounds = getGraph().getGridSticker().snapSize(currentBounds);
        // The grid rounds sizes up to twice its step (20 px), so 2 and 3 lines of text would give the same height: keep the
        // snapped location and width, but the height the text needs.
        return new Rectangle2D.Double(snappedBounds.getX(), snappedBounds.getY(), snappedBounds.getWidth(), h);
    }

    /**
     * Gets the value of the text property.
     * 
     * @return the text inside the note
     */
    public MultiLineString getText()
    {
        return text;
    }

    /**
     * Sets the value of the text property.
     * 
     * @param newValue the text inside the note
     */
    public void setText(MultiLineString newValue)
    {
        text = newValue;
    }


    @Override
    public void draw(Graphics2D g2)
    {
        // Backup current color;
        Color oldColor = g2.getColor();

        // Perform drawing
        g2.setColor(getBackgroundColor());
        Shape path = getShape();
        g2.fill(path);
        g2.setColor(getBorderColor());
        g2.draw(path);

        Rectangle2D bounds = getBounds();
        GeneralPath fold = new GeneralPath();
        fold.moveTo((float) (bounds.getMaxX() - FOLD_X), (float) bounds.getY());
        fold.lineTo((float) bounds.getMaxX() - FOLD_X, (float) bounds.getY() + FOLD_X);
        fold.lineTo((float) bounds.getMaxX(), (float) (bounds.getY() + FOLD_Y));
        fold.closePath();
        g2.setColor(Color.WHITE);
        g2.fill(fold);
        g2.setColor(getBorderColor());
        g2.draw(fold);

        g2.setColor(getTextColor());
        text.draw(g2, getTextBounds());

        // Restore first color
        g2.setColor(oldColor);
    }

    /**
     * The text sits inside the margins (the right one keeps the first line out of the fold), centered vertically: a note
     * made taller than its text (default size) shares the extra space between the top and the bottom.
     *
     * @return the rectangle given to the text
     */
    private Rectangle2D getTextBounds()
    {
        Rectangle2D bounds = getBounds();
        double width = bounds.getWidth() - PADDING_LEFT - PADDING_RIGHT;
        double height = text.getBounds().getHeight();
        double availableHeight = bounds.getHeight() - PADDING_TOP - PADDING_BOTTOM;
        double y = bounds.getY() + PADDING_TOP + Math.max(0, (availableHeight - height) / 2);
        return new Rectangle2D.Double(bounds.getX() + PADDING_LEFT, y, width, height);
    }

    @Override
    public Shape getShape()
    {
        Rectangle2D bounds = getBounds();
        GeneralPath path = new GeneralPath();
        path.moveTo((float) bounds.getX(), (float) bounds.getY());
        path.lineTo((float) (bounds.getMaxX() - FOLD_X), (float) bounds.getY());
        path.lineTo((float) bounds.getMaxX(), (float) (bounds.getY() + FOLD_Y));
        path.lineTo((float) bounds.getMaxX(), (float) bounds.getMaxY());
        path.lineTo((float) bounds.getX(), (float) bounds.getMaxY());
        path.closePath();
        return path;
    }

    @Override
    public NoteNode clone()
    {
        NoteNode cloned = (NoteNode) super.clone();
        cloned.text = text.clone();
        return cloned;
    }

    private MultiLineString text;

    private static int DEFAULT_WIDTH = 60;
    private static int DEFAULT_HEIGHT = 40;
    private static Color DEFAULT_BACKGROUND_COLOR = ColorChoice.PASTEL_YELLOW_ORANGE.getBackgroundColor();
    private static Color DEFAULT_BORDER_COLOR = ColorChoice.PASTEL_YELLOW_ORANGE.getBorderColor();
    private static int FOLD_X = 8;
    private static int FOLD_Y = 8;
    private static int INFINITE_Z_LEVEL = 10000;
    private static int PADDING_LEFT = 8;
    private static int PADDING_RIGHT = 8;
    private static int PADDING_TOP = 6;
    private static int PADDING_BOTTOM = 6;
}
