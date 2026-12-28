/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.product.diagram.state;

import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;

import com.horstmann.violet.product.diagram.abstracts.edge.IEdge;
import com.horstmann.violet.product.diagram.abstracts.node.RectangularNode;
import com.horstmann.violet.product.diagram.abstracts.property.MultiLineString;

/**
 * What something is in at a given time: its name in a frame with round corners
 */
public class StateNode extends RectangularNode
{
    private MultiLineString name = new MultiLineString();

    private static final int MIN_WIDTH = 80;
    private static final int MIN_HEIGHT = 60;
    /** Diameter of the round corners */
    private static final int CORNER = 20;

    public MultiLineString getName()
    {
        return this.name;
    }

    public void setName(MultiLineString text)
    {
        this.name = text;
    }

    /**
     * No transition from a state to itself
     */
    @Override
    public boolean addConnection(IEdge e)
    {
        return e.getEndNode() != null && !equals(e.getEndNode()) && super.addConnection(e);
    }

    @Override
    public Rectangle2D getBounds()
    {
        Rectangle2D text = this.name.getBoundsWithMargins();
        return createBounds(Math.max(MIN_WIDTH, text.getWidth()), Math.max(MIN_HEIGHT, text.getHeight()));
    }

    @Override
    public Shape getShape()
    {
        RoundRectangle2D frame = new RoundRectangle2D.Double(0, 0, 0, 0, CORNER, CORNER);
        frame.setFrame(getBounds());
        return frame;
    }

    @Override
    public void draw(Graphics2D g2)
    {
        paint(g2, getShape(), this.name, getBounds());
    }

    @Override
    public StateNode clone()
    {
        StateNode copy = (StateNode) super.clone();
        copy.setName(this.name.clone());
        return copy;
    }
}
