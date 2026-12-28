package com.horstmann.violet.product.diagram.floorplan.building;

import java.awt.Graphics2D;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;

import com.horstmann.violet.product.diagram.abstracts.edge.IEdge;
import com.horstmann.violet.product.diagram.abstracts.node.AbstractNode;

/**
 * What a section shows of a level itself: its floor, its ceiling, its technical and crawl spaces, its foundations and its rooms without
 * label. Chosen there, it gives the settings of the level. It lies on no sheet and is never saved.
 */
class LevelPart extends AbstractNode
{
    LevelPart(PlanLevel level)
    {
        this.level = level;
    }

    PlanLevel getLevel()
    {
        return this.level;
    }

    @Override
    public Rectangle2D getBounds()
    {
        return new Rectangle2D.Double();
    }

    /** Never linked */
    @Override
    public Point2D getConnectionPoint(IEdge e)
    {
        return getLocation();
    }

    /** Found by the section, never by its place */
    @Override
    public boolean contains(Point2D p)
    {
        return false;
    }

    @Override
    public void draw(Graphics2D g2)
    {
        // The section draws it
    }

    /** One per level: chosen once, it stays the same when the section is drawn again */
    @Override
    public boolean equals(Object other)
    {
        return other instanceof LevelPart && ((LevelPart) other).level == this.level;
    }

    @Override
    public int hashCode()
    {
        return System.identityHashCode(this.level);
    }

    private final PlanLevel level;
}
