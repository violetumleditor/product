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
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.util.List;

import com.horstmann.violet.product.diagram.abstracts.edge.IEdge;
import com.horstmann.violet.product.diagram.abstracts.node.INode;
import com.horstmann.violet.product.diagram.abstracts.node.RectangularNode;
import com.horstmann.violet.product.diagram.abstracts.property.MultiLineString;

/**
 * A field of an object: its name, an equals sign and its value, on one line; the value may also be shown by a reference to another
 * object
 */
public class FieldNode extends RectangularNode
{
    private MultiLineString name;
    private MultiLineString value;
    private MultiLineString equalSeparator;

    private static final int MIN_WIDTH = 60;
    private static final int MIN_HEIGHT = 20;

    /** Its place in its object, computed when drawn: under the previous field, centered under the widest one */
    private transient double verticalLocation = 0;
    private transient double horizontalLocation = 0;

    public FieldNode()
    {
        this.name = new MultiLineString();
        this.name.setJustification(MultiLineString.Justification.RIGHT);
        this.equalSeparator = new MultiLineString();
        this.equalSeparator.setText(" = ");
        this.value = new MultiLineString();
        setZ(1);
    }

    public MultiLineString getName()
    {
        return this.name;
    }

    public void setName(MultiLineString text)
    {
        this.name = text;
    }

    public MultiLineString getValue()
    {
        return this.value;
    }

    public void setValue(MultiLineString text)
    {
        this.value = text;
    }

    @Override
    public Point2D getLocation()
    {
        return getGraph().getGridSticker().snap(new Point2D.Double(this.horizontalLocation, this.verticalLocation));
    }

    private double computeVerticalLocation()
    {
        INode object = getParent();
        int rank = object == null ? -1 : object.getChildren().indexOf(this);
        if (rank < 0)
        {
            return 0;
        }
        if (rank == 0)
        {
            return ((ObjectNode) object).getTopRectangle().getHeight();
        }
        INode previous = object.getChildren().get(rank - 1);
        return previous.getLocation().getY() + previous.getBounds().getHeight();
    }

    private double computeHorizontalLocation()
    {
        if (getParent() == null)
        {
            return 0;
        }
        double width = getBounds().getWidth();
        double widest = width;
        for (INode field : getParent().getChildren())
        {
            widest = field == this ? widest : Math.max(widest, field.getBounds().getWidth());
        }
        return (widest - width) / 2;
    }

    @Override
    public void draw(Graphics2D g2)
    {
        // Its bounds are measured from the left of the object
        this.horizontalLocation = 0;
        this.horizontalLocation = computeHorizontalLocation();
        this.verticalLocation = computeVerticalLocation();
        Point2D onGraph = getLocationOnGraph();
        Point2D inObject = getLocation();
        double objectX = onGraph.getX() - inObject.getX();
        double objectY = onGraph.getY() - inObject.getY();
        g2.translate(objectX, objectY);
        Color formerColor = g2.getColor();
        g2.setColor(getTextColor());
        this.name.draw(g2, getNameArea());
        this.equalSeparator.draw(g2, getSeparatorArea());
        this.value.draw(g2, getValueArea());
        g2.setColor(formerColor);
        g2.translate(-objectX, -objectY);
    }

    private Rectangle2D getNameArea()
    {
        Point2D corner = getLocation();
        return createArea(corner.getX(), corner.getY(), this.name.getBoundsWithMargins());
    }

    private Rectangle2D getSeparatorArea()
    {
        Rectangle2D nameArea = getNameArea();
        return createArea(nameArea.getMaxX(), nameArea.getY(), this.equalSeparator.getBounds());
    }

    private Rectangle2D getValueArea()
    {
        Rectangle2D separatorArea = getSeparatorArea();
        return createArea(separatorArea.getMaxX(), separatorArea.getY(), this.value.getBoundsWithMargins());
    }

    /**
     * @return a place on the grid for a text of this size
     */
    private Rectangle2D createArea(double x, double y, Rectangle2D size)
    {
        return getGraph().getGridSticker().snap(new Rectangle2D.Double(x, y, size.getWidth(), size.getHeight()));
    }

    @Override
    public Rectangle2D getBounds()
    {
        Rectangle2D texts = getNameArea().createUnion(getSeparatorArea()).createUnion(getValueArea());
        texts.setRect(texts.getX(), texts.getY(), Math.max(MIN_WIDTH, texts.getWidth()), Math.max(MIN_HEIGHT, texts.getHeight()));
        return getGraph().getGridSticker().snap(texts);
    }

    /**
     * @return how far from the left of the field the middle of its equals sign is
     */
    public double getAxisX()
    {
        return getNameArea().getWidth() + getSeparatorArea().getWidth() / 2;
    }

    /**
     * A reference leaves from the middle of the value
     */
    @Override
    public Point2D getConnectionPoint(IEdge edge)
    {
        Rectangle2D bounds = getBounds();
        return new Point2D.Double((bounds.getMaxX() + bounds.getX() + getAxisX()) / 2, bounds.getCenterY());
    }

    /**
     * A reference to an object takes the place of the value; a link between objects, drawn over this field, goes to its object
     */
    @Override
    public boolean addConnection(IEdge e)
    {
        if (e instanceof ObjectReferenceEdge && e.getEndNode() instanceof ObjectNode)
        {
            this.value.setText("");
            return true;
        }
        if (e instanceof ObjectRelationshipEdge)
        {
            e.setStartNode(ObjectNode.getObjectOf(e.getStartNode()));
            e.setEndNode(ObjectNode.getObjectOf(e.getEndNode()));
            return getParent().addConnection(e);
        }
        return false;
    }

    /**
     * Hack to be able to add fields on object when we do a single click on another field READ THIS : due to this hack, when you
     * dble click to edit this field, the first click triggers this methods (which is a correct framework behavior). The workaround
     * for end users is to use right click instead of dble click to edit fields. It is so simple to find it so we accept to deal
     * with this bug.
     */
    @Override
    public boolean addChild(INode n, Point2D p)
    {
        if (!canAddChild(n))
        {
            return false;
        }
        INode parent = getParent();
        List<INode> parentChildren = parent.getChildren();
        int currentPosition = parentChildren.indexOf(this);
        parent.addChild(n, currentPosition + 1);
        return true;
    }

    /**
     * Another field, placed right after this one in its object
     */
    @Override
    public boolean canAddChild(INode n)
    {
        return n.getClass().isAssignableFrom(FieldNode.class) && getParent() != null;
    }

    @Override
    public FieldNode clone()
    {
        FieldNode copy = (FieldNode) super.clone();
        copy.setName(this.name.clone());
        copy.setValue(this.value.clone());
        return copy;
    }
}
