/*
 Violet UML Editor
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
import java.awt.geom.Path2D;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;

import com.horstmann.violet.product.diagram.abstracts.edge.IEdge;
import com.horstmann.violet.product.diagram.abstracts.node.RectangularNode;
import com.horstmann.violet.product.diagram.abstracts.property.MultiLineString;
import com.horstmann.violet.workspace.sidebar.colortools.ColorChoice;

/**
 * A comment on a diagram: a sheet of paper with a folded corner, always above the other elements
 */
public class NoteNode extends RectangularNode
{
    /**
     * An empty note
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
        snappedBounds.setFrame(snappedBounds.getX(), snappedBounds.getY(), snappedBounds.getWidth(), h);
        return snappedBounds;
    }

    public MultiLineString getText()
    {
        return this.text;
    }

    public void setText(MultiLineString content)
    {
        this.text = content;
    }

    @Override
    public void draw(Graphics2D g2)
    {
        Rectangle2D bounds = getBounds();
        double right = bounds.getMaxX();
        double top = bounds.getY();
        Shape foldedCorner = createPolygon(right - FOLD, top, right - FOLD, top + FOLD, right, top + FOLD);
        Graphics2D canvas = (Graphics2D) g2.create();
        paint(canvas, getShape(), getBackgroundColor());
        paint(canvas, foldedCorner, Color.WHITE);
        canvas.dispose();

        Color formerColor = g2.getColor();
        g2.setColor(getTextColor());
        this.text.draw(g2, getTextBounds());
        g2.setColor(formerColor);
    }

    private void paint(Graphics2D canvas, Shape part, Color background)
    {
        canvas.setColor(background);
        canvas.fill(part);
        canvas.setColor(getBorderColor());
        canvas.draw(part);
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

    /**
     * The sheet without its folded corner
     */
    @Override
    public Shape getShape()
    {
        Rectangle2D sheet = getBounds();
        return createPolygon(sheet.getX(), sheet.getY(), sheet.getMaxX() - FOLD, sheet.getY(), sheet.getMaxX(), sheet.getY() + FOLD,
                sheet.getMaxX(), sheet.getMaxY(), sheet.getX(), sheet.getMaxY());
    }

    /**
     * @param coordinates x then y of each corner
     */
    private static Shape createPolygon(double... coordinates)
    {
        Path2D polygon = new Path2D.Double();
        polygon.moveTo(coordinates[0], coordinates[1]);
        for (int i = 2; i < coordinates.length; i += 2)
        {
            polygon.lineTo(coordinates[i], coordinates[i + 1]);
        }
        polygon.closePath();
        return polygon;
    }

    @Override
    public NoteNode clone()
    {
        NoteNode copy = (NoteNode) super.clone();
        copy.setText(this.text.clone());
        return copy;
    }

    private MultiLineString text;

    private static final int DEFAULT_WIDTH = 60;
    private static final int DEFAULT_HEIGHT = 40;
    private static final Color DEFAULT_BACKGROUND_COLOR = ColorChoice.PASTEL_YELLOW_ORANGE.getBackgroundColor();
    private static final Color DEFAULT_BORDER_COLOR = ColorChoice.PASTEL_YELLOW_ORANGE.getBorderColor();
    /** Side of the folded corner */
    private static final int FOLD = 8;
    private static final int INFINITE_Z_LEVEL = 10000;
    private static final int PADDING_LEFT = 8;
    private static final int PADDING_RIGHT = 8;
    private static final int PADDING_TOP = 6;
    private static final int PADDING_BOTTOM = 6;
}
