package com.horstmann.violet.product.diagram.floorplan.building;

import java.awt.Graphics2D;
import java.awt.geom.AffineTransform;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.List;

/**
 * All the sheets of a building side by side, to look at them, print or export them at once: the levels from the lowest to the
 * highest, the section and the facades below. Nothing can be changed on it.
 */
public class PlanOverview extends PlanPictureSheet
{
    @Override
    public String getTitle()
    {
        return PlanDrawing.getString("plan.sheet.overview");
    }

    @Override
    protected Rectangle2D getPictureBounds()
    {
        Rectangle2D bounds = new Rectangle2D.Double(0, 0, 1, 1);
        for (Place aPlace : getPlaces())
        {
            bounds.add(aPlace.bounds);
        }
        return new Rectangle2D.Double(0, 0, Math.ceil(bounds.getMaxX()), Math.ceil(bounds.getMaxY()));
    }

    @Override
    protected void drawPicture(Graphics2D g2)
    {
        for (Place aPlace : getPlaces())
        {
            Rectangle2D sheetBounds = aPlace.sheet.getOwnBounds();
            AffineTransform saved = g2.getTransform();
            g2.translate(aPlace.bounds.getX() - sheetBounds.getX(), aPlace.bounds.getY() - sheetBounds.getY());
            aPlace.sheet.draw(g2);
            g2.setTransform(saved);
            if (!(aPlace.sheet instanceof PlanSection))
            {
                PlanDrawing.drawText(g2, aPlace.sheet.getTitle(), TITLE_SIZE, true,
                        new Point2D.Double(aPlace.bounds.getCenterX(), aPlace.bounds.getMaxY() - TITLE_ROOM / 2), 0, PlanDrawing.INK);
            }
        }
    }

    /**
     * A sheet and where it lies
     */
    static final class Place
    {
        Place(PlanSheet sheet, Rectangle2D bounds)
        {
            this.sheet = sheet;
            this.bounds = bounds;
        }

        private final PlanSheet sheet;

        private final Rectangle2D bounds;
    }

    List<Place> getPlaces()
    {
        List<Place> places = new ArrayList<Place>();
        List<PlanSheet> plans = new ArrayList<PlanSheet>(getBuilding().getLevels());
        if (!getBuilding().getRoofs().getRoofNodes().isEmpty())
        {
            plans.add(getBuilding().getRoofs());
        }
        if (getBuilding().getSite() != null)
        {
            plans.add(0, getBuilding().getSite());
        }
        double y = addRow(plans, 0, places);
        y = addRow(List.of(getBuilding().getSection()), y, places);
        addFacades(y, places);
        return places;
    }

    /**
     * Adds the facades two by two: the front and the back, then both sides
     */
    void addFacades(double y, List<Place> places)
    {
        List<PlanFacade> facades = getBuilding().getFacades();
        double nextY = addRow(List.of(facades.get(0), facades.get(2)), y, places);
        addRow(List.of(facades.get(3), facades.get(1)), nextY, places);
    }

    /**
     * @return where the next row begins
     */
    private double addRow(List<? extends PlanSheet> sheets, double y, List<Place> places)
    {
        double x = 0;
        double nextY = y;
        for (PlanSheet aSheet : sheets)
        {
            Rectangle2D bounds = aSheet.getOwnBounds();
            if (bounds == null)
            {
                continue; // nothing drawn on it yet
            }
            double height = bounds.getHeight() + (aSheet instanceof PlanSection ? 0 : TITLE_ROOM);
            places.add(new Place(aSheet, new Rectangle2D.Double(x, y, bounds.getWidth(), height)));
            x += bounds.getWidth() + GAP;
            nextY = Math.max(nextY, y + height + GAP);
        }
        return nextY;
    }

    private static final double GAP = 200;

    private static final double TITLE_SIZE = 20;

    private static final double TITLE_ROOM = 80;
}
