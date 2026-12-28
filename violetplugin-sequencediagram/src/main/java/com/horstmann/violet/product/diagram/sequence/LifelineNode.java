/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.product.diagram.sequence;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Stroke;
import java.awt.geom.Line2D;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;

import com.horstmann.violet.product.diagram.abstracts.Direction;
import com.horstmann.violet.product.diagram.abstracts.edge.IEdge;
import com.horstmann.violet.product.diagram.abstracts.node.INode;
import com.horstmann.violet.product.diagram.abstracts.node.RectangularNode;
import com.horstmann.violet.product.diagram.abstracts.property.MultiLineString;

/**
 * Someone or something that takes part in the scenario: its name, and the line of its life below
 */
public class LifelineNode extends RectangularNode
{
    public LifelineNode()
    {
        this.name = new MultiLineString();
        this.name.setUnderlined(true);
    }

    public MultiLineString getName()
    {
        return this.name;
    }

    public void setName(MultiLineString text)
    {
        this.name = text;
    }

    /**
     * The calls go from an activation bar to another one
     */
    @Override
    public boolean addConnection(IEdge e)
    {
        return false;
    }

    @Override
    public boolean addChild(INode n, Point2D p)
    {
        if (!canAddChild(n))
        {
            return false;
        }
        n.setParent(this);
        n.setGraph(getGraph());
        n.setLocation(p);
        addChild(n, getChildren().size());
        return true;
    }

    /**
     * Only activation bars
     */
    @Override
    public boolean canAddChild(INode n)
    {
        return n.getClass().isAssignableFrom(ActivationBarNode.class);
    }


    @Override
    public boolean isConnectionPointFixed()
    {
        return true;
    }

    @Override
    public Point2D getConnectionPoint(IEdge e)
    {
        Direction d = e.getDirection(this);
        Point2D locationOnGraph = getLocationOnGraph();
        Rectangle2D topRectBounds = getTopRectangle();
        if (d.getX() > 0)
        {
            return new Point2D.Double(locationOnGraph.getX(), locationOnGraph.getY() + topRectBounds.getHeight() / 2);
        }
        return new Point2D.Double(locationOnGraph.getX() + topRectBounds.getWidth(), locationOnGraph.getY()
                + topRectBounds.getHeight() / 2);
    }

    /**
     * At the top of the diagram, or beside the call that creates it
     */
    @Override
    public Point2D getLocation()
    {
        double x = super.getLocation().getX();
        // The edges of this node, kept during a pass over the graph: every location on graph of an activation bar asks its
        // lifeline, so scanning all the edges here was most of a paint of a large sequence diagram
        for (IEdge edge : getConnectedEdges())
        {
            if (edge instanceof CallEdge && edge.getEndNode() == this)
            {
                double creatorY = edge.getStartNode().getLocationOnGraph().getY();
                return new Point2D.Double(x, creatorY - getTopRectangleHeight() / 2 + ActivationBarNode.CALL_YGAP / 2);
            }
        }
        return new Point2D.Double(x, 0);
    }

    /**
     * @return the size of the head of the lifeline, which holds its name
     */
    public Rectangle2D getTopRectangle()
    {
        double topWidth = getTopRectangleWidth();
        double topHeight = getTopRectangleHeight();
        Rectangle2D topRectangle = new Rectangle2D.Double(0, 0, topWidth, topHeight);
        Rectangle2D snappedRectangle = getGraph().getGridSticker().snap(topRectangle);
        return snappedRectangle;
    }

    protected double getTopRectangleHeight()
    {
        return Math.max(name.getBounds().getHeight(), DEFAULT_TOP_HEIGHT);
    }

    protected double getTopRectangleWidth()
    {
        return Math.max(name.getBoundsWithMargins().getWidth(), DEFAULT_WIDTH);
    }

    @Override
    public Rectangle2D getBounds()
    {
        double topRectWidth = getTopRectangle().getWidth();
        double height = getLocalHeight();
        Point2D nodeLocation = getLocation();
        Rectangle2D bounds = new Rectangle2D.Double(nodeLocation.getX(), nodeLocation.getY(), topRectWidth, height);
        Rectangle2D scaledBounds = getScaledBounds(bounds);
        Rectangle2D snappedBounds = getGraph().getGridSticker().snap(scaledBounds);
        return snappedBounds;
    }

    public double getLocalHeight()
    {
        double height = getTopRectangle().getHeight();
        for (INode child : getChildren())
        {
            if (child instanceof ActivationBarNode)
            {
                height = Math.max(height, child.getBounds().getMaxY());
            }
        }
        return height + ActivationBarNode.CALL_YGAP * 2;
    }

    /**
     * All lifelines go down to the same place
     */
    private Rectangle2D getScaledBounds(Rectangle2D bounds)
    {
        double bottom = Math.max(bounds.getMaxY(), this.maxYOverAllLifeLineNodes);
        bounds.setRect(bounds.getX(), bounds.getY(), bounds.getWidth(), bottom - bounds.getY());
        return bounds;
    }

    @Override
    public Rectangle2D getShape()
    {
        Rectangle2D head = getTopRectangle();
        Point2D corner = getLocation();
        head.setRect(corner.getX(), corner.getY(), head.getWidth(), head.getHeight());
        return head;
    }

    @Override
    public void draw(Graphics2D g2)
    {
        Color formerColor = g2.getColor();
        Rectangle2D head = getShape();
        drawTop(g2, head);
        double bottom = getMaxYOverAllLifeLineNodes();
        Stroke formerStroke = g2.getStroke();
        g2.setStroke(LIFE_STROKE);
        g2.setColor(getBorderColor());
        g2.draw(new Line2D.Double(head.getCenterX(), head.getMaxY(), head.getCenterX(), bottom));
        g2.setStroke(formerStroke);
        g2.setColor(formerColor);
        for (INode bar : getChildren())
        {
            bar.draw(g2);
        }
    }

    /**
     * Draws the head of the lifeline, above its dashed line
     * 
     * @param g2 the graphics
     * @param top the head bounds, on the graph
     */
    protected void drawTop(Graphics2D g2, Rectangle2D top)
    {
        g2.setColor(getBackgroundColor());
        g2.fill(top);
        g2.setColor(getBorderColor());
        g2.draw(top);
        g2.setColor(getTextColor());
        name.draw(g2, top);
    }

    /**
     * Computes again where all lifelines end, as drawing it does: called before the graph is drawn, as a lifeline out of the
     * painted part isn't drawn, and its bounds must still follow the others
     */
    void updateMaxYOverAllLifeLineNodes()
    {
        getMaxYOverAllLifeLineNodes();
    }

    private double getMaxYOverAllLifeLineNodes()
    {
        double maxY = getLocalHeight();
        for (INode node : getGraph().getAllNodes())
        {
            if (node instanceof LifelineNode)
            {
                maxY = Math.max(maxY, ((LifelineNode) node).getLocalHeight() + node.getLocationOnGraph().getY());
            }
        }
        this.maxYOverAllLifeLineNodes = maxY;
        return maxY;
    }

    /**
     * A click above or below it is for it too: only its sides count
     */
    @Override
    public boolean contains(Point2D p)
    {
        double fromLeft = p.getX() - getBounds().getX();
        return fromLeft >= 0 && fromLeft <= getBounds().getWidth();
    }

    @Override
    public LifelineNode clone()
    {
        LifelineNode copy = (LifelineNode) super.clone();
        copy.setName(this.name.clone());
        return copy;
    }

    private MultiLineString name;
    private transient double maxYOverAllLifeLineNodes = 0;
    private static final int DEFAULT_TOP_HEIGHT = 60;
    private static final int DEFAULT_WIDTH = 80;
    /** Dashes */
    private static final Stroke LIFE_STROKE = new BasicStroke(1, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 1, new float[] { 5, 5 }, 0);
}
