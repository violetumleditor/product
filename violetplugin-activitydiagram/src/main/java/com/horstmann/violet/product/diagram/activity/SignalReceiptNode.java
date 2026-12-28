/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.product.diagram.activity;

import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;

import com.horstmann.violet.product.diagram.abstracts.edge.IEdge;
import com.horstmann.violet.product.diagram.abstracts.node.RectangularNode;
import com.horstmann.violet.product.diagram.abstracts.property.MultiLineString;

/**
 * A signal waited for: its text in a frame with a notch in its left side
 */
public class SignalReceiptNode extends RectangularNode
{
    private MultiLineString signal = new MultiLineString();

    private static final int MIN_WIDTH = 80;
    private static final int MIN_HEIGHT = 40;
    /** Width of the notch */
    private static final int POINT_WIDTH = 20;

    public MultiLineString getSignal()
    {
        return this.signal;
    }

    public void setSignal(MultiLineString text)
    {
        this.signal = text;
    }

    @Override
    public boolean addConnection(IEdge e)
    {
        return e.getEndNode() != null && e.getEndNode() != this;
    }

    @Override
    public Rectangle2D getBounds()
    {
        Rectangle2D text = this.signal.getBoundsWithMargins();
        return createBounds(Math.max(MIN_WIDTH, POINT_WIDTH + text.getWidth()), Math.max(MIN_HEIGHT, text.getHeight()));
    }

    @Override
    public Shape getShape()
    {
        Rectangle2D frame = getBounds();
        Path2D outline = new Path2D.Double();
        outline.moveTo(frame.getX(), frame.getY());
        outline.lineTo(frame.getMaxX(), frame.getY());
        outline.lineTo(frame.getMaxX(), frame.getMaxY());
        outline.lineTo(frame.getX(), frame.getMaxY());
        outline.lineTo(frame.getX() + POINT_WIDTH, frame.getCenterY());
        outline.closePath();
        return outline;
    }

    @Override
    public void draw(Graphics2D g2)
    {
        Rectangle2D textArea = getBounds();
        textArea.setRect(textArea.getX() + POINT_WIDTH, textArea.getY(), textArea.getWidth() - POINT_WIDTH, textArea.getHeight());
        paint(g2, getShape(), this.signal, textArea);
    }

    @Override
    public SignalReceiptNode clone()
    {
        SignalReceiptNode copy = (SignalReceiptNode) super.clone();
        copy.setSignal(this.signal.clone());
        return copy;
    }
}
