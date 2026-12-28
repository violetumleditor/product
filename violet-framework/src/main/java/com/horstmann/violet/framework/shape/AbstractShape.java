/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.framework.shape;

import java.awt.geom.Path2D;
import java.awt.geom.PathIterator;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.List;

/**
 * What every shape has: its name, source, size at creation, role, text zones and labels; its size and place, and the general
 * contour of what it draws. Its subclasses say how it is drawn.
 */
public abstract class AbstractShape implements IShape
{
    /** Largest gap between the curves of the drawn area and the polygons links look for */
    private static final double DRAWN_OUTLINE_FLATNESS = 0.1;

    /**
     * @param identity name, localized name and source of the shape
     * @param role what the shape is for: size at creation, background, upright texts, color of the links
     * @param textZones its text zones
     * @param labels its fixed labels
     */
    protected AbstractShape(Identity identity, Role role, List<ShapeTextZone> textZones, List<ShapeLabel> labels)
    {
        this.identity = identity;
        this.role = role;
        this.textZones = List.copyOf(textZones);
        this.labels = List.copyOf(labels);
        this.width = role.defaultWidth();
        this.height = role.defaultHeight();
    }

    /**
     * Who a shape is
     *
     * @param name the English name
     * @param localizedName the name in the language of the user interface
     * @param source the shape as self-contained text
     */
    public record Identity(String name, String localizedName, String source)
    {
    }

    /**
     * What a shape is for
     *
     * @param defaultWidth width at creation
     * @param defaultHeight height at creation
     * @param background true if it lies in background and carries what it surrounds
     * @param uprightText true if its texts stay upright when it turns
     * @param linkColored true if its lines take the color of the links while the node keeps the default colors
     */
    public record Role(double defaultWidth, double defaultHeight, boolean background, boolean uprightText, boolean linkColored)
    {
    }

    @Override
    public String getName()
    {
        return this.identity.name();
    }

    @Override
    public String getLocalizedName()
    {
        return this.identity.localizedName();
    }

    @Override
    public String getSource()
    {
        return this.identity.source();
    }

    @Override
    public double getDefaultWidth()
    {
        return this.role.defaultWidth();
    }

    @Override
    public double getDefaultHeight()
    {
        return this.role.defaultHeight();
    }

    @Override
    public boolean isBackground()
    {
        return this.role.background();
    }

    @Override
    public boolean isUprightText()
    {
        return this.role.uprightText();
    }

    @Override
    public boolean isLinkColored()
    {
        return this.role.linkColored();
    }

    /**
     * The shapes of the diagrams are drawn as designed
     */
    @Override
    public boolean isRestylable()
    {
        return false;
    }

    /**
     * Links attach anywhere on the drawing of a shape without connection pins
     */
    @Override
    public boolean isContourLinked()
    {
        return getConnectionPins().isEmpty();
    }

    @Override
    public List<ShapeTextZone> getTextZones()
    {
        return this.textZones;
    }

    @Override
    public List<ShapeLabel> getLabels()
    {
        return this.labels;
    }

    @Override
    public List<ShapeHandle> getHandles()
    {
        return List.of();
    }

    @Override
    public void setHandle(ShapeHandle handle)
    {
        // No handle
    }

    @Override
    public List<IShape> getParts()
    {
        return List.of();
    }

    @Override
    public void setSize(double newWidth, double newHeight)
    {
        if (newWidth == this.width && newHeight == this.height)
        {
            return;
        }
        this.width = newWidth;
        this.height = newHeight;
        forgetPlacement();
    }

    @Override
    public Rectangle2D getBounds()
    {
        return new Rectangle2D.Double(this.x, this.y, this.width, this.height);
    }

    /**
     * Puts a part where it lies within the shape it comes from (see {@link #getParts()})
     */
    protected void setLocationInParent(double newX, double newY)
    {
        this.x = newX;
        this.y = newY;
    }

    /**
     * @return the width it is placed at
     */
    protected double getWidth()
    {
        return this.width;
    }

    /**
     * @return the height it is placed at
     */
    protected double getHeight()
    {
        return this.height;
    }

    /**
     * Forgets what was computed for the former size or handles; subclasses forget theirs too
     */
    protected void forgetPlacement()
    {
        this.drawnOutline = null;
        this.drawnHull = null;
    }

    @Override
    public List<Rectangle2D> getLabelAreas()
    {
        return List.of();
    }

    @Override
    public List<ShapeConnectionPin> getConnectionPins()
    {
        return List.of();
    }

    @Override
    public List<Point2D> getHandlePoints()
    {
        return List.of();
    }

    @Override
    public Path2D getDrawnOutline()
    {
        if (this.drawnOutline == null)
        {
            Path2D.Double outline = new Path2D.Double();
            outline.append(getDrawnArea().getPathIterator(null, DRAWN_OUTLINE_FLATNESS), false);
            this.drawnOutline = outline;
        }
        return this.drawnOutline;
    }

    @Override
    public Path2D getDrawnHull()
    {
        if (this.drawnHull == null)
        {
            List<Point2D> points = new ArrayList<Point2D>();
            double[] coords = new double[6];
            for (PathIterator it = getDrawnOutline().getPathIterator(null); !it.isDone(); it.next())
            {
                if (it.currentSegment(coords) != PathIterator.SEG_CLOSE)
                {
                    points.add(new Point2D.Double(coords[0], coords[1]));
                }
            }
            this.drawnHull = convexHull(points);
        }
        return this.drawnHull;
    }

    /**
     * @return the convex hull of the points (Andrew's monotone chain), an empty path for less than three
     */
    private Path2D convexHull(List<Point2D> points)
    {
        Path2D.Double hull = new Path2D.Double();
        if (points.size() < 3)
        {
            return hull;
        }
        points.sort((a, b) -> a.getX() != b.getX() ? Double.compare(a.getX(), b.getX()) : Double.compare(a.getY(), b.getY()));
        Point2D[] chain = new Point2D[2 * points.size()];
        int k = 0;
        for (int i = 0; i < points.size(); i++)
        {
            while (k >= 2 && cross(chain[k - 2], chain[k - 1], points.get(i)) <= 0)
            {
                k--;
            }
            chain[k++] = points.get(i);
        }
        for (int i = points.size() - 2, lower = k + 1; i >= 0; i--)
        {
            while (k >= lower && cross(chain[k - 2], chain[k - 1], points.get(i)) <= 0)
            {
                k--;
            }
            chain[k++] = points.get(i);
        }
        if (k < 4)
        {
            return hull;
        }
        hull.moveTo(chain[0].getX(), chain[0].getY());
        for (int i = 1; i < k - 1; i++)
        {
            hull.lineTo(chain[i].getX(), chain[i].getY());
        }
        hull.closePath();
        return hull;
    }

    private double cross(Point2D o, Point2D a, Point2D b)
    {
        return (a.getX() - o.getX()) * (b.getY() - o.getY()) - (a.getY() - o.getY()) * (b.getX() - o.getX());
    }

    private final Identity identity;
    private final Role role;
    private final List<ShapeTextZone> textZones;
    private final List<ShapeLabel> labels;
    private double x;
    private double y;
    private double width;
    private double height;
    private Path2D drawnOutline;
    private Path2D drawnHull;
}
