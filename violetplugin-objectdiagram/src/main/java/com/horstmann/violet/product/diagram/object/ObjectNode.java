/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.product.diagram.object;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Line2D;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.util.List;

import com.horstmann.violet.product.diagram.abstracts.edge.IEdge;
import com.horstmann.violet.product.diagram.abstracts.node.INode;
import com.horstmann.violet.product.diagram.abstracts.node.RectangularNode;
import com.horstmann.violet.product.diagram.abstracts.property.MultiLineString;

/**
 * An object: its underlined name, and its fields under it
 */
public class ObjectNode extends RectangularNode
{
    private MultiLineString name;

    private static final int MIN_WIDTH = 80;
    private static final int MIN_NAME_HEIGHT = 30;

    public ObjectNode()
    {
        this.name = new MultiLineString();
        this.name.setSize(MultiLineString.FontSize.LARGE);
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
     * @return the area of the name, which may be less wide than the fields
     */
    public Rectangle2D getTopRectangle()
    {
        Rectangle2D text = this.name.getBoundsWithMargins();
        return createBounds(Math.max(MIN_WIDTH, text.getWidth()), Math.max(MIN_NAME_HEIGHT, text.getHeight()));
    }

    /**
     * The fields are one under the other, below the name
     */
    @Override
    public Rectangle2D getBounds()
    {
        double fieldsWidth = 0;
        double fieldsHeight = 0;
        for (INode field : getChildren())
        {
            Rectangle2D size = field.getBounds();
            fieldsWidth = Math.max(fieldsWidth, size.getWidth());
            fieldsHeight += size.getHeight();
        }
        Rectangle2D fields = createBounds(fieldsWidth, fieldsHeight);
        Rectangle2D top = getTopRectangle();
        return createBounds(Math.max(top.getWidth(), fields.getWidth()), top.getHeight() + fields.getHeight());
    }

    @Override
    public void draw(Graphics2D g2)
    {
        Rectangle2D frame = getBounds();
        double nameHeight = getTopRectangle().getHeight();
        paint(g2, frame, this.name, new Rectangle2D.Double(frame.getX(), frame.getY(), frame.getWidth(), nameHeight));
        int separatorY = (int) (frame.getY() + nameHeight);
        Color formerColor = g2.getColor();
        g2.setColor(getBorderColor());
        g2.draw(new Line2D.Double((int) frame.getX(), separatorY, (int) frame.getMaxX(), separatorY));
        g2.setColor(formerColor);
        for (INode field : getChildren())
        {
            field.draw(g2);
        }
    }

    /**
     * Takes the links between objects only, even drawn from or to one of their fields; the references start from a field
     */
    @Override
    public boolean addConnection(IEdge e)
    {
        if (!(e instanceof ObjectRelationshipEdge))
        {
            return false;
        }
        e.setStartNode(getObjectOf(e.getStartNode()));
        e.setEndNode(getObjectOf(e.getEndNode()));
        return true;
    }

    /**
     * @return the object of a field, or the node itself if it isn't a field
     */
    static INode getObjectOf(INode node)
    {
        return node instanceof FieldNode ? node.getParent() : node;
    }

    /**
     * Puts a field among the others according to where it was dropped
     */
    @Override
    public boolean addChild(INode n, Point2D p)
    {
        if (!canAddChild(n))
        {
            return false;
        }
        List<INode> fields = getChildren();
        if (!fields.contains(n))
        {
            int rank = 0;
            for (INode field : fields)
            {
                if (field.getLocation().getY() >= p.getY())
                {
                    break;
                }
                rank++;
            }
            addChild(n, rank);
        }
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

    @Override
    public ObjectNode clone()
    {
        ObjectNode copy = (ObjectNode) super.clone();
        copy.setName(this.name.clone());
        return copy;
    }
}
