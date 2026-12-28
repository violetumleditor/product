package com.horstmann.violet.product.diagram.floorplan.building;

import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;

import com.horstmann.violet.product.diagram.abstracts.node.INode;

/**
 * The plan of a level as it is printed and shown by the page of the file: upon the pale walls of the level it stands on (the one above
 * for a basement), so that one sees how they line up. The coordinates are those of the plans, the same for every level.
 */
public class LevelPicture extends PlanPictureSheet
{
    /**
     * @param isWithTable false to leave out the table of surfaces laid on it, which has its place on another page
     */
    public LevelPicture(PlanLevel level, boolean isWithTable)
    {
        this.level = level;
        this.isWithTable = isWithTable;
        setBuilding(level.getBuilding());
    }

    @Override
    public String getTitle()
    {
        return this.level.getTitle();
    }

    private PlanLevel getNeighbor()
    {
        int number = getBuilding().getLevelNumber(this.level);
        return number > 0 ? this.level.getLevelBelow() : number < 0 ? this.level.getLevelAbove() : null;
    }

    private boolean isDrawn(Object element)
    {
        return this.isWithTable || !(element instanceof SurfaceTableNode);
    }

    @Override
    protected Rectangle2D getPictureBounds()
    {
        if (this.bounds == null)
        {
            Rectangle2D room = getRoom();
            this.bounds = room == null ? new Rectangle2D.Double(0, 0, 1, 1) : trim(room);
        }
        return this.bounds;
    }

    /**
     * Draws the plan small to see where it really is: its elements tell more room than they take, up to where their dimensions may go
     */
    private Rectangle2D trim(Rectangle2D room)
    {
        double scale = Math.min(1, TRIAL_SIZE / Math.max(room.getWidth(), room.getHeight()));
        BufferedImage trial = new BufferedImage((int) Math.ceil(room.getWidth() * scale) + 1, (int) Math.ceil(room.getHeight() * scale) + 1,
                BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = trial.createGraphics();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.scale(scale, scale);
        g2.translate(-room.getX(), -room.getY());
        drawPicture(g2);
        g2.dispose();
        Rectangle drawn = null;
        for (int y = 0; y < trial.getHeight(); y++)
        {
            for (int x = 0; x < trial.getWidth(); x++)
            {
                if (trial.getRGB(x, y) >>> 24 != 0)
                {
                    Rectangle pixel = new Rectangle(x, y, 1, 1);
                    drawn = drawn == null ? pixel : drawn.union(pixel);
                }
            }
        }
        if (drawn == null)
        {
            return room;
        }
        return new Rectangle2D.Double(Math.floor(room.getX() + drawn.x / scale) - MARGIN, Math.floor(room.getY() + drawn.y / scale) - MARGIN,
                Math.ceil(drawn.width / scale) + 2 * MARGIN, Math.ceil(drawn.height / scale) + 2 * MARGIN);
    }

    /**
     * @return the room its elements say they need, null if there is none
     */
    private Rectangle2D getRoom()
    {
        Rectangle2D bounds = null;
        for (INode aNode : this.level.getAllNodes())
        {
            if (!isDrawn(aNode))
            {
                continue;
            }
            Rectangle2D own = aNode.getBounds();
            Rectangle2D onGraph = new Rectangle2D.Double(aNode.getLocationOnGraph().getX(), aNode.getLocationOnGraph().getY(), own.getWidth(),
                    own.getHeight());
            bounds = bounds == null ? onGraph : bounds.createUnion(onGraph);
            Rectangle2D outside = aNode.getOutsideLabelBounds();
            bounds = outside == null ? bounds : bounds.createUnion(outside);
        }
        PlanLevel neighbor = getNeighbor();
        Rectangle2D walls = neighbor == null ? new Rectangle2D.Double() : neighbor.getFootprint().getBounds2D();
        return walls.isEmpty() ? bounds : bounds == null ? walls : bounds.createUnion(walls);
    }

    @Override
    protected void drawPicture(Graphics2D g2)
    {
        PlanLevel neighbor = getNeighbor();
        if (neighbor != null)
        {
            neighbor.drawSilhouette(g2, neighbor != this.level.getLevelBelow());
        }
        this.level.draw(g2, this::isDrawn);
    }

    private final PlanLevel level;

    private final boolean isWithTable;

    /** Computed once: such a picture is made for one export or one save */
    private Rectangle2D bounds;

    private static final double MARGIN = 6;

    private static final double TRIAL_SIZE = 500;
}
