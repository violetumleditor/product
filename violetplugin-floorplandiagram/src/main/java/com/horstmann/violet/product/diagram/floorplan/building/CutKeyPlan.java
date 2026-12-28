package com.horstmann.violet.product.diagram.floorplan.building;

import java.awt.BasicStroke;
import java.awt.Graphics2D;
import java.awt.geom.AffineTransform;
import java.awt.geom.Area;
import java.awt.geom.Line2D;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.util.List;

/**
 * The small plan telling, on the page of a section, where it cuts the building and which way it is seen: the outline of the building, the
 * line between its two letters, and an arrow at each end
 */
class CutKeyPlan
{
    /**
     * @param letter A for the section A-A'
     * @param size of its sides
     */
    CutKeyPlan(PlanSection section, String letter, double size)
    {
        this.section = section;
        this.letter = letter;
        this.size = size;
    }

    void draw(Graphics2D g2)
    {
        Area outline = new Area();
        for (PlanLevel aLevel : this.section.getBuilding().getLevels())
        {
            outline.add(aLevel.getFootprint());
        }
        List<SectionCuts.Cut> cuts = this.section.getCuts();
        if (outline.isEmpty() || cuts.isEmpty())
        {
            return;
        }
        Rectangle2D bounds = outline.getBounds2D();
        double scale = (this.size - 2 * MARGIN) / Math.max(bounds.getWidth(), bounds.getHeight());
        AffineTransform place = AffineTransform.getTranslateInstance(this.size / 2, this.size / 2);
        place.scale(scale, scale);
        place.translate(-bounds.getCenterX(), -bounds.getCenterY());
        g2.setColor(PlanDrawing.CONCRETE);
        g2.fill(outline.createTransformedArea(place));
        g2.setColor(PlanDrawing.INK);
        g2.setStroke(new BasicStroke(0.8f));
        g2.draw(outline.createTransformedArea(place));

        SectionLine main = cuts.get(0).line();
        Point2D along = main.getDirection();
        Point2D view = main.getViewDirection();
        double left = Double.MAX_VALUE;
        double right = -Double.MAX_VALUE;
        for (List<Point2D> aLoop : PlanGeometry.getLoops(outline))
        {
            for (Point2D aPoint : aLoop)
            {
                double t = (aPoint.getX() - main.start().getX()) * along.getX() + (aPoint.getY() - main.start().getY()) * along.getY();
                left = Math.min(left, t);
                right = Math.max(right, t);
            }
        }
        double reach = REACH / scale;
        Point2D first = null;
        Point2D last = null;
        double firstPlace = Double.MAX_VALUE;
        double lastPlace = -Double.MAX_VALUE;
        g2.setColor(PlanDrawing.RED);
        for (SectionCuts.Cut aCut : cuts)
        {
            for (double[] aRange : aCut.ranges())
            {
                double from = aRange[0] <= left + 1 ? left - reach : aRange[0];
                double to = aRange[1] >= right - 1 ? right + reach : aRange[1];
                Point2D p = place.transform(getPoint(aCut.line(), from), null);
                Point2D q = place.transform(getPoint(aCut.line(), to), null);
                g2.setStroke(new BasicStroke(1, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10, new float[] { 7, 2, 1.5f, 2 }, 0));
                g2.draw(new Line2D.Double(p, q));
                first = from < firstPlace ? p : first;
                last = to > lastPlace ? q : last;
                firstPlace = Math.min(firstPlace, from);
                lastPlace = Math.max(lastPlace, to);
            }
        }
        drawEnd(g2, first, view, this.letter);
        drawEnd(g2, last, view, this.letter + "'");
    }

    private Point2D getPoint(SectionLine line, double t)
    {
        return new Point2D.Double(line.start().getX() + line.getDirection().getX() * t, line.start().getY() + line.getDirection().getY() * t);
    }

    private void drawEnd(Graphics2D g2, Point2D end, Point2D view, String text)
    {
        Point2D tip = new Point2D.Double(end.getX() + view.getX() * ARROW, end.getY() + view.getY() * ARROW);
        g2.setStroke(new BasicStroke(1));
        g2.draw(new Line2D.Double(end, tip));
        Point2D neck = new Point2D.Double(tip.getX() - view.getX() * 4, tip.getY() - view.getY() * 4);
        g2.fill(PlanGeometry.toPath(List.of(tip, new Point2D.Double(neck.getX() - view.getY() * 2.5, neck.getY() + view.getX() * 2.5),
                new Point2D.Double(neck.getX() + view.getY() * 2.5, neck.getY() - view.getX() * 2.5))));
        PlanDrawing.drawText(g2, text, 9, true, new Point2D.Double(end.getX() - view.getX() * 7, end.getY() - view.getY() * 7), 0, PlanDrawing.RED);
    }

    private final PlanSection section;

    private final String letter;

    private final double size;

    /** Around the building, for the ends of the line */
    private static final double MARGIN = 18;

    /** How far the line goes beyond the building */
    private static final double REACH = 7;

    private static final double ARROW = 9;
}
