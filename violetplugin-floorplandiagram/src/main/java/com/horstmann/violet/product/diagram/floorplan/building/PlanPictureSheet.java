package com.horstmann.violet.product.diagram.floorplan.building;

import java.awt.Graphics2D;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.function.Predicate;

import com.horstmann.violet.product.diagram.abstracts.edge.IEdge;
import com.horstmann.violet.product.diagram.abstracts.node.INode;
import com.horstmann.violet.product.diagram.abstracts.node.RectangularNode;

/**
 * A sheet drawn by itself from the plans of the building, only to be looked at, printed or exported: it holds a single picture, and
 * nothing can be changed on it
 */
public abstract class PlanPictureSheet extends PlanSheet
{
    /**
     * @return the room the picture takes
     */
    protected abstract Rectangle2D getPictureBounds();

    protected abstract void drawPicture(Graphics2D g2);

    /**
     * A single element drawing it all, so that the editor knows how much room it takes
     */
    private final class PictureNode extends RectangularNode
    {
        @Override
        public Rectangle2D getBounds()
        {
            return getPictureBounds();
        }

        @Override
        public Point2D getLocation()
        {
            Rectangle2D bounds = getPictureBounds();
            return new Point2D.Double(bounds.getX(), bounds.getY());
        }

        @Override
        public void setLocation(Point2D aPoint)
        {
            // It never moves
        }

        @Override
        public List<Point2D> getSelectionPoints()
        {
            return Collections.emptyList();
        }

        @Override
        public boolean addConnection(IEdge e)
        {
            return false;
        }

        @Override
        public void draw(Graphics2D g2)
        {
            drawPicture(g2);
        }
    }

    private INode getPictureNode()
    {
        if (this.pictureNode == null)
        {
            this.pictureNode = new PictureNode();
            this.pictureNode.setGraph(this);
        }
        return this.pictureNode;
    }

    @Override
    public Collection<INode> getAllNodes()
    {
        return Collections.singletonList(getPictureNode());
    }

    @Override
    public Rectangle2D getClipBounds()
    {
        return getPictureBounds();
    }

    @Override
    public void draw(Graphics2D g2, Predicate<Object> isDrawn)
    {
        if (isDrawn == null || isDrawn.test(getPictureNode()))
        {
            drawPicture(g2);
        }
    }

    @Override
    public INode findNode(Point2D p)
    {
        return null;
    }

    @Override
    public INode findNodeUnderMarkers(Point2D p)
    {
        return null;
    }

    @Override
    protected boolean isAccepting(INode node)
    {
        return false;
    }

    @Override
    public void removeNode(INode... nodesToRemove)
    {
        // Nothing can be changed here
    }

    @Override
    public void changeParent(INode node, INode newParent, int rank)
    {
        // Nothing can be changed here
    }

    @Override
    protected boolean isGenericEdgeAllowed(INode start, INode end)
    {
        return false;
    }

    private transient PictureNode pictureNode;
}
