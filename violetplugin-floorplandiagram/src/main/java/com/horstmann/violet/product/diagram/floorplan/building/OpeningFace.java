package com.horstmann.violet.product.diagram.floorplan.building;

import java.awt.geom.Area;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.List;

/**
 * An opening seen from the front: x from its first side along its wall, y upwards from its bottom, in cm. Every shape is convex.
 */
final class OpeningFace
{
    OpeningFace(OpeningNode opening)
    {
        this.opening = opening;
        this.width = opening.getWidth();
        RoofOverWall roof = opening.getRoofOver();
        double bottom = opening.getBottomAltitude();
        this.outline = roof.cut(createShape(roof, bottom), bottom);
    }

    /**
     * @return the opening as if no roof cut it
     */
    private List<Point2D> createShape(RoofOverWall roof, double bottom)
    {
        List<Point2D> points = new ArrayList<Point2D>();
        double height = this.opening.getHeight();
        double half = this.width / 2;
        if (this.opening.getKind() == OpeningKind.PORTHOLE)
        {
            for (int i = 0; i < 2 * ARC_POINTS; i++)
            {
                double angle = Math.PI * i / ARC_POINTS;
                points.add(new Point2D.Double(half + half * Math.cos(angle), half + half * Math.sin(angle)));
            }
            return points;
        }
        points.add(new Point2D.Double(0, 0));
        points.add(new Point2D.Double(this.width, 0));
        if (this.opening.getArch() == ArchKind.TRIANGLE)
        {
            points.add(new Point2D.Double(this.width * this.opening.getTriangleTip(roof), this.opening.getTriangleHeight()));
            return points;
        }
        double rise = this.opening.getArchRise();
        if (rise <= 0)
        {
            double top = this.opening.getArch() == ArchKind.SLOPED && !roof.isEmpty() ? Math.max(1, roof.getHighest() - bottom) : height;
            points.add(new Point2D.Double(this.width, top));
            points.add(new Point2D.Double(0, top));
            return points;
        }
        double radius = (half * half + rise * rise) / (2 * rise);
        double center = height - radius;
        double reach = Math.asin(Math.min(1, half / radius));
        for (int i = 0; i <= ARC_POINTS; i++)
        {
            double angle = reach - 2 * reach * i / ARC_POINTS;
            points.add(new Point2D.Double(half + radius * Math.sin(angle), center + radius * Math.cos(angle)));
        }
        return points;
    }

    /**
     * @param inset how far inside its border
     * @return empty if the roof leaves no room for it
     */
    List<Point2D> getOutline(double inset)
    {
        return PlanGeometry.inset(this.outline, inset);
    }

    /**
     * @return the height of its highest point, 0 if the roof leaves no room for it
     */
    double getTop()
    {
        return this.outline.stream().mapToDouble(Point2D::getY).max().orElse(0);
    }

    /**
     * @return the height of the lowest end of its head
     */
    double getLowTop()
    {
        return Math.min(getTopAt(1), getTopAt(this.width - 1));
    }

    /**
     * @return the height of its head at a distance from its first side
     */
    double getTopAt(double x)
    {
        double top = 0;
        for (int i = 0; i < this.outline.size(); i++)
        {
            Point2D p = this.outline.get(i);
            Point2D q = this.outline.get((i + 1) % this.outline.size());
            if (Math.min(p.getX(), q.getX()) <= x && x <= Math.max(p.getX(), q.getX()) && Math.abs(q.getX() - p.getX()) > 1e-6)
            {
                top = Math.max(top, p.getY() + (q.getY() - p.getY()) * (x - p.getX()) / (q.getX() - p.getX()));
            }
        }
        return top;
    }

    /**
     * @return the glass of each leaf, inside its frame
     */
    List<List<Point2D>> getPanes(double frame)
    {
        List<List<Point2D>> panes = new ArrayList<List<Point2D>>();
        int leaves = this.opening.getKind() == OpeningKind.PORTHOLE ? 1 : this.opening.getLeaves();
        double leaf = this.width / leaves;
        for (int i = 0; i < leaves; i++)
        {
            addSlice(panes, getOutline(frame), leaf * i + frame, leaf * (i + 1) - frame);
        }
        return panes;
    }

    /**
     * @return what is seen of the shutters: the panel beside each jamb, the others being folded behind it; or the end of the roller
     *         below its box
     */
    List<List<Point2D>> getShutters()
    {
        List<List<Point2D>> shutters = new ArrayList<List<Point2D>>();
        if (this.opening.getShownShutters() == ShutterKind.ROLLING && !this.outline.isEmpty())
        {
            double bottom = getLowTop() - ROLLED_HEIGHT;
            Area rolled = new Area(PlanGeometry.toPath(getOutline(0)));
            rolled.intersect(new Area(new Rectangle2D.Double(0, bottom, this.width, getTop())));
            shutters.addAll(PlanGeometry.getLoops(rolled));
        }
        else if (this.opening.getShownShutters() == ShutterKind.SWINGING)
        {
            int[] panels = this.opening.getShutterPanels();
            double panel = this.opening.getShutterPanelWidth();
            for (int i = 0; i < 2; i++)
            {
                if (panels[i] > 0)
                {
                    double jamb = i == 0 ? 0 : this.width;
                    List<List<Point2D>> closed = new ArrayList<List<Point2D>>();
                    addSlice(closed, getOutline(0), i == 0 ? 0 : this.width - panel, i == 0 ? panel : this.width);
                    for (List<Point2D> aPanel : closed)
                    {
                        List<Point2D> open = new ArrayList<Point2D>();
                        aPanel.forEach(p -> open.add(new Point2D.Double(2 * jamb - p.getX(), p.getY())));
                        shutters.add(open);
                    }
                }
            }
        }
        return shutters;
    }

    private void addSlice(List<List<Point2D>> slices, List<Point2D> outline, double from, double to)
    {
        if (to > from && !outline.isEmpty())
        {
            Area slice = new Area(PlanGeometry.toPath(outline));
            slice.intersect(new Area(new Rectangle2D.Double(from, 0, to - from, getTop())));
            slices.addAll(PlanGeometry.getLoops(slice));
        }
    }

    private final OpeningNode opening;

    private final double width;

    private final List<Point2D> outline;

    private static final int ARC_POINTS = 14;

    private static final double ROLLED_HEIGHT = 9;
}
