/*
 Violet UML Editor
 Copyright (C) 2002-2008 Cay S. Horstmann
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.product.diagram.object;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.util.List;

import com.horstmann.violet.product.diagram.abstracts.Direction;
import com.horstmann.violet.product.diagram.abstracts.edge.IEdge;
import com.horstmann.violet.product.diagram.abstracts.node.INode;
import com.horstmann.violet.product.diagram.abstracts.node.RectangularNode;
import com.horstmann.violet.product.diagram.abstracts.property.MultiLineString;

/**
 * An object node in an object diagram.
 */
public class ObjectNode extends RectangularNode
{
    /**
     * Construct an object node with a default size
     */
    public ObjectNode()
    {
        name = new MultiLineString();
        name.setUnderlined(true);
        name.setSize(MultiLineString.FontSize.LARGE);
    }

    public void draw(Graphics2D g2)
    {
        super.draw(g2);

        // Backup current color;
        Color oldColor = g2.getColor();

        // Perform drawing
        Rectangle2D globalBounds = getBounds();
        Rectangle2D topBounds = getTopRectangle();
        if (topBounds.getWidth() < globalBounds.getWidth())
        {
        	// We need to re-center the topBounds - only do so if really required to avoid race conditions
        	topBounds.setRect(topBounds.getX(), topBounds.getY(), globalBounds.getWidth(), topBounds.getHeight());
        }

        g2.setColor(getBackgroundColor());
        g2.fill(globalBounds);
        g2.setColor(getBorderColor());
        g2.draw(globalBounds);
        g2.setColor(getTextColor());
        name.draw(g2, topBounds);
        g2.setColor(getBorderColor());
        g2.drawLine((int) globalBounds.getX(), (int) topBounds.getMaxY(), (int) globalBounds.getMaxX(), (int) topBounds.getMaxY());

        // Restore first color
        g2.setColor(oldColor);

        // Draw children
        for (INode n : getChildren())
        {
            n.draw(g2); // make sure they get drawn on top
        }
    }

    /**
     * Returns the rectangle at the top of the object node.
     * 
     * @return the top rectangle
     */
    public Rectangle2D getTopRectangle()
    {
        Rectangle2D b = name.getBoundsWithMargins();
        double defaultHeight = DEFAULT_HEIGHT;
        boolean hasChildren = (getChildren().size() > 0);
        if (hasChildren)
        {
            defaultHeight = defaultHeight - YGAP;
        }
        Point2D currentLocation = getLocation();
        double x = currentLocation.getX();
        double y = currentLocation.getY();
        double w = Math.max(b.getWidth(), DEFAULT_WIDTH);
        double h = Math.max(b.getHeight(), DEFAULT_HEIGHT);
        Rectangle2D topBounds = new Rectangle2D.Double(x, y, w, h);
        topBounds = getGraph().getGridSticker().snapSize(topBounds);
        return topBounds;
    }

    private Rectangle2D getBottomRectangle()
    {
        Rectangle2D topBounds = getTopRectangle();
        double globalHeight = 0;
        double globalWidth = 0;
        for (INode node : getChildren())
        {
            Rectangle2D nodeBounds = node.getBounds();
            globalHeight = globalHeight + nodeBounds.getHeight();
            globalWidth = Math.max(globalWidth, nodeBounds.getWidth());
        }
        Rectangle2D bottomBounds = new Rectangle2D.Double(topBounds.getX(), topBounds.getMaxY(), globalWidth, globalHeight);
        bottomBounds = getGraph().getGridSticker().snapSize(bottomBounds);
        return bottomBounds;
    }

    @Override
    public Rectangle2D getBounds()
    {
        Rectangle2D topBounds = getTopRectangle();
        Rectangle2D bottomBounds = getBottomRectangle();
        topBounds.add(bottomBounds);
        topBounds = getGraph().getGridSticker().snapSize(topBounds);
        return topBounds;
    }

    public boolean addConnection(IEdge e)
    {
        if (!e.getClass().isAssignableFrom(ObjectRelationshipEdge.class))
        {
            return false;
        }
        INode startingNode = e.getStartNode();
        INode endingNode = e.getEndNode();
        if (startingNode.getClass().isAssignableFrom(FieldNode.class))
        {
            startingNode = startingNode.getParent();
        }
        if (endingNode.getClass().isAssignableFrom(FieldNode.class))
        {
            endingNode = endingNode.getParent();
        }
        e.setStartNode(startingNode);
        e.setEndNode(endingNode);
        return true;
    }

    public Point2D getConnectionPoint(Direction d)
    {
        Rectangle2D topBounds = getTopRectangle();
        double topHeight = topBounds.getHeight();
        if (d.getX() > 0)
        {
            return new Point2D.Double(getBounds().getMaxX(), getBounds().getMinY() + topHeight / 2);
        }
        return new Point2D.Double(getBounds().getX(), getBounds().getMinY() + topHeight / 2);
    }

    /**
     * Sets the name property value.
     * 
     * @param newValue the new object name
     */
    public void setName(MultiLineString n)
    {
        name = n;
    }

    /**
     * Gets the name property value.
     * 
     * @param the object name
     */
    public MultiLineString getName()
    {
        return name;
    }

    @Override
    public boolean addChild(INode n, Point2D p)
    {
        List<INode> fields = getChildren();
        if (!canAddChild(n)) return false;
        if (fields.contains(n)) return true;
        int i = 0;
        while (i < fields.size() && fields.get(i).getLocation().getY() < p.getY())
            i++;
        addChild(n, i);
        n.setGraph(getGraph());
        n.setParent(this);
        return true;
    }

    /**
     * Only fields
     */
    @Override
    public boolean canAddChild(INode n)
    {
        return n instanceof FieldNode;
    }

    public ObjectNode clone()
    {
        ObjectNode cloned = (ObjectNode) super.clone();
        cloned.name = name.clone();
        return cloned;
    }

    private MultiLineString name;

    private static int DEFAULT_WIDTH = 80;
    private static int DEFAULT_HEIGHT = 30;
    private static int YGAP = 5;
}
