package com.horstmann.violet.product.diagram.floorplan.building;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Stroke;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Point2D;
import java.util.ArrayList;
import java.util.List;

/**
 * The alignments shown while an element of a plan is drawn or moved: a dashed line from what is placed to what it lines up with,
 * which gets a ring, in the color of the magnets of any diagram
 */
public class PlanGuides
{
    /**
     * Ties a point to the one it lines up with; a line going on along another one makes a single line with it
     */
    public void add(Point2D point, Point2D target)
    {
        Line2D line = new Line2D.Double(point, target);
        for (int i = 0; i < this.lines.size(); i++)
        {
            Line2D other = this.lines.get(i);
            if (line.ptLineDist(other.getP1()) < SAME_LINE && line.ptLineDist(other.getP2()) < SAME_LINE)
            {
                line = getLongest(line.getP1(), line.getP2(), other.getP1(), other.getP2());
                this.lines.remove(i--);
            }
        }
        this.lines.add(line);
        this.targets.add(target);
    }

    private Line2D getLongest(Point2D... points)
    {
        Line2D longest = new Line2D.Double(points[0], points[1]);
        for (Point2D p : points)
        {
            for (Point2D q : points)
            {
                if (p.distance(q) > longest.getP1().distance(longest.getP2()))
                {
                    longest = new Line2D.Double(p, q);
                }
            }
        }
        return longest;
    }

    /**
     * @return the lines, without what is drawn beyond their ends
     */
    public List<Line2D> getLines()
    {
        return this.lines;
    }

    public void draw(Graphics2D g2, double zoom)
    {
        Color oldColor = g2.getColor();
        Stroke oldStroke = g2.getStroke();
        g2.setColor(COLOR);
        g2.setStroke(new BasicStroke((float) (1.3 / zoom), BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10,
                new float[] { (float) (5 / zoom), (float) (3 / zoom) }, 0));
        for (Line2D aLine : this.lines)
        {
            double length = Math.max(1e-9, aLine.getP1().distance(aLine.getP2()));
            double x = (aLine.getX2() - aLine.getX1()) / length * EXTENSION_PIXELS / zoom;
            double y = (aLine.getY2() - aLine.getY1()) / length * EXTENSION_PIXELS / zoom;
            g2.draw(new Line2D.Double(aLine.getX1() - x, aLine.getY1() - y, aLine.getX2() + x, aLine.getY2() + y));
        }
        g2.setStroke(new BasicStroke((float) (1.6 / zoom)));
        double r = 4 / zoom;
        for (Point2D aTarget : this.targets)
        {
            Ellipse2D ring = new Ellipse2D.Double(aTarget.getX() - r, aTarget.getY() - r, 2 * r, 2 * r);
            g2.setColor(Color.WHITE);
            g2.fill(ring);
            g2.setColor(COLOR);
            g2.draw(ring);
        }
        g2.setColor(oldColor);
        g2.setStroke(oldStroke);
    }

    private final List<Line2D> lines = new ArrayList<Line2D>();

    private final List<Point2D> targets = new ArrayList<Point2D>();

    private static final double SAME_LINE = 0.05;

    /** How far a line goes beyond what it ties */
    private static final double EXTENSION_PIXELS = 14;

    /** As the magnets of the framework */
    private static final Color COLOR = new Color(194, 65, 124);
}
