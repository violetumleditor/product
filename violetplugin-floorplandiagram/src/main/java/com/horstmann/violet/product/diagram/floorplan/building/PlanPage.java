package com.horstmann.violet.product.diagram.floorplan.building;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.geom.AffineTransform;
import java.awt.geom.Line2D;
import java.awt.geom.Rectangle2D;
import java.text.MessageFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import com.horstmann.violet.framework.file.export.IPagedGraph;

/**
 * An A4 page of the document of a building permit: one or two drawings, and below them their title, their scale with a ruler, and the
 * number of the page
 */
class PlanPage implements IPagedGraph.Page
{
    /**
     * @param code number of this piece in a permit, empty if none
     * @param scale 100 for 1/100, 0 for a drawing without scale
     */
    PlanPage(String title, String code, boolean isLandscape, int scale)
    {
        this.title = title;
        this.code = code;
        this.isLandscape = isLandscape;
        this.scale = scale;
    }

    /**
     * @return the room for the drawings on a page, in points
     */
    static Rectangle2D getRoom(boolean isLandscape)
    {
        double width = isLandscape ? LONG_SIDE : SHORT_SIDE;
        double height = isLandscape ? SHORT_SIDE : LONG_SIDE;
        return new Rectangle2D.Double(MARGIN + PADDING, MARGIN + PADDING, width - 2 * (MARGIN + PADDING),
                height - 2 * (MARGIN + PADDING) - TITLE_HEIGHT);
    }

    /**
     * @return how many points a centimeter of the building takes at a scale
     */
    static double getPointsPerCentimeter(int scale)
    {
        return POINTS_PER_CENTIMETER / scale;
    }

    /**
     * Adds a drawing
     *
     * @param pointsPerUnit its size on the page
     * @param x where the origin of its coordinates lies on the page
     */
    void add(Consumer<Graphics2D> drawing, double pointsPerUnit, double x, double y)
    {
        AffineTransform place = AffineTransform.getTranslateInstance(x, y);
        place.scale(pointsPerUnit, pointsPerUnit);
        this.drawings.add(drawing);
        this.places.add(place);
    }

    void setNumber(int newNumber, int newCount)
    {
        this.number = newNumber;
        this.count = newCount;
    }

    String getTitle()
    {
        return this.title;
    }

    int getScale()
    {
        return this.scale;
    }

    @Override
    public double getWidth()
    {
        return this.isLandscape ? LONG_SIDE : SHORT_SIDE;
    }

    @Override
    public double getHeight()
    {
        return this.isLandscape ? SHORT_SIDE : LONG_SIDE;
    }

    @Override
    public void draw(Graphics2D g2)
    {
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        Shape clip = g2.getClip();
        for (int i = 0; i < this.drawings.size(); i++)
        {
            AffineTransform saved = g2.getTransform();
            g2.transform(this.places.get(i));
            g2.setColor(PlanDrawing.INK);
            g2.setStroke(new BasicStroke(1));
            this.drawings.get(i).accept(g2);
            g2.setTransform(saved);
            g2.setClip(clip);
        }
        drawTitleBlock(g2);
    }

    private void drawTitleBlock(Graphics2D g2)
    {
        double right = getWidth() - MARGIN;
        double bottom = getHeight() - MARGIN;
        double top = bottom - TITLE_HEIGHT;
        double middle = (top + bottom) / 2;
        g2.setColor(Color.WHITE);
        g2.fill(new Rectangle2D.Double(MARGIN, top, right - MARGIN, TITLE_HEIGHT));
        g2.setColor(PlanDrawing.INK);
        g2.setStroke(new BasicStroke(0.8f));
        g2.draw(new Rectangle2D.Double(MARGIN, MARGIN, right - MARGIN, bottom - MARGIN));
        g2.draw(new Line2D.Double(MARGIN, top, right, top));

        PlanDrawing.drawTextAt(g2, this.title, 13, true, MARGIN + 10, this.code.isEmpty() ? middle + 4.5 : middle - 1, PlanDrawing.INK);
        PlanDrawing.drawTextAt(g2, this.code, 8, false, MARGIN + 10, middle + 11, PlanDrawing.THIN);
        String page = this.number + " / " + this.count;
        PlanDrawing.drawTextAt(g2, page, 11, true, right - 10 - PlanDrawing.getTextWidth(page, 11, true), middle + 4, PlanDrawing.INK);
        if (this.scale > 0)
        {
            drawScale(g2, right - PAGE_NUMBER_WIDTH, middle);
        }
    }

    /**
     * Writes the scale, how to print the page so that it is right, and a ruler
     */
    private void drawScale(Graphics2D g2, double right, double middle)
    {
        int meters = 1;
        for (int aLength : new int[] { 2, 5, 10, 20, 50 })
        {
            meters = aLength * 100 * getPointsPerCentimeter(this.scale) <= RULER_WIDTH ? aLength : meters;
        }
        double length = meters * 100 * getPointsPerCentimeter(this.scale);
        double x = right - length - 24;
        int steps = meters == 1 || meters == 10 ? 2 : meters == 5 ? 5 : 4;
        g2.setStroke(new BasicStroke(0.6f));
        for (int i = 0; i < steps; i++)
        {
            Rectangle2D step = new Rectangle2D.Double(x + i * length / steps, middle + 3, length / steps, 4);
            g2.setColor(i % 2 == 0 ? PlanDrawing.INK : Color.WHITE);
            g2.fill(step);
            g2.setColor(PlanDrawing.INK);
            g2.draw(step);
        }
        PlanDrawing.drawTextAt(g2, "0", 7, false, x - 2, middle - 1, PlanDrawing.INK);
        PlanDrawing.drawTextAt(g2, meters + " m", 7, false, x + length - 4, middle - 1, PlanDrawing.INK);
        String text = MessageFormat.format(PlanDrawing.getString("plan.page.scale"), Integer.toString(this.scale));
        String hint = PlanDrawing.getString("plan.page.print");
        double width = Math.max(PlanDrawing.getTextWidth(text, 11, true), PlanDrawing.getTextWidth(hint, 7, false));
        PlanDrawing.drawTextAt(g2, text, 11, true, x - 18 - width, middle, PlanDrawing.INK);
        PlanDrawing.drawTextAt(g2, hint, 7, false, x - 18 - width, middle + 10, PlanDrawing.THIN);
    }

    private final String title;

    private final String code;

    private final boolean isLandscape;

    private final int scale;

    private final List<Consumer<Graphics2D>> drawings = new ArrayList<Consumer<Graphics2D>>();

    private final List<AffineTransform> places = new ArrayList<AffineTransform>();

    private int number = 1;

    private int count = 1;

    private static final double POINTS_PER_CENTIMETER = 72 / 2.54;

    private static final double SHORT_SIDE = 21 * POINTS_PER_CENTIMETER;

    private static final double LONG_SIDE = 29.7 * POINTS_PER_CENTIMETER;

    /** Of 8 mm: most printers can't print nearer to the edge than 5 mm */
    private static final double MARGIN = 0.8 * POINTS_PER_CENTIMETER;

    private static final double PADDING = 5;

    private static final double TITLE_HEIGHT = 34;

    private static final double PAGE_NUMBER_WIDTH = 48;

    private static final double RULER_WIDTH = 120;
}
