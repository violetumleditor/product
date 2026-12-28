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
import java.awt.Rectangle;
import java.awt.geom.Line2D;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;

import com.horstmann.violet.framework.theme.ITheme;
import com.horstmann.violet.framework.theme.ThemeManager;
import com.horstmann.violet.product.diagram.abstracts.IGridSticker;

/**
 * The square grid behind a diagram: its lines, and how points and frames are brought onto it
 */
public class PlainGrid implements IGrid
{
    public static final int DEFAULT_GRID_SIZE = 10;

    /** A frame is an even number of steps wide and high, so that its middle lies on the grid too */
    private static final int FRAME_STEPS = 2;

    private final IEditorPart editorPart;

    private final IGridSticker sticker = new IGridSticker()
    {
        @Override
        public Point2D snap(Point2D point)
        {
            point.setLocation(toLine(point.getX()), toLine(point.getY()));
            return point;
        }

        @Override
        public Rectangle2D snap(Rectangle2D frame)
        {
            frame.setFrame(toLine(frame.getX()), toLine(frame.getY()), toFrameSize(frame.getWidth()), toFrameSize(frame.getHeight()));
            return frame;
        }
    };

    /**
     * @param editorPart the view the grid is drawn in
     */
    public PlainGrid(IEditorPart editorPart)
    {
        this.editorPart = editorPart;
    }

    private static double toLine(double coordinate)
    {
        return Math.round(coordinate / DEFAULT_GRID_SIZE) * (double) DEFAULT_GRID_SIZE;
    }

    private static double toFrameSize(double length)
    {
        double unit = FRAME_STEPS * DEFAULT_GRID_SIZE;
        return Math.ceil(length / unit) * unit;
    }

    @Override
    public void paint(Graphics2D g2)
    {
        Rectangle2D area = getPaintedArea(g2.getClipBounds());
        ITheme theme = ThemeManager.getInstance().getTheme();
        Graphics2D canvas = (Graphics2D) g2.create();
        canvas.setColor(theme.getDiagramBackgroundColor());
        canvas.fill(area);
        canvas.setColor(theme.getGridColor());
        // Line by line: one path of all of them would be stroked as a whole, which is slower
        for (double x = getFirstLine(area.getMinX()); x < area.getMaxX(); x += DEFAULT_GRID_SIZE)
        {
            canvas.draw(new Line2D.Double(x, area.getMinY(), x, area.getMaxY()));
        }
        for (double y = getFirstLine(area.getMinY()); y < area.getMaxY(); y += DEFAULT_GRID_SIZE)
        {
            canvas.draw(new Line2D.Double(area.getMinX(), y, area.getMaxX(), y));
        }
        canvas.dispose();
    }

    /**
     * Only the painted part: on a large diagram, the lines of the whole drawing area are many more. All of it, even beyond the
     * drawing area: the editor keeps tiles of its drawing larger than the view, which must stay right when the area grows (what is
     * shown is always inside it)
     */
    private Rectangle2D getPaintedArea(Rectangle clip)
    {
        if (clip == null)
        {
            return this.editorPart.getDrawingArea();
        }
        Rectangle area = new Rectangle(clip);
        area.grow(1, 1);
        return area;
    }

    private static double getFirstLine(double start)
    {
        return Math.floor(start / DEFAULT_GRID_SIZE) * DEFAULT_GRID_SIZE;
    }


    @Override
    public IGridSticker getGridSticker()
    {
        return this.sticker;
    }

    @Override
    public double getSnappingWidth()
    {
        return DEFAULT_GRID_SIZE;
    }

    @Override
    public double getSnappingHeight()
    {
        return DEFAULT_GRID_SIZE;
    }
}
