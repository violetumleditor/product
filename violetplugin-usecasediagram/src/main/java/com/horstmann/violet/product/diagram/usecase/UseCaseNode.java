/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.product.diagram.usecase;

import java.awt.Graphics2D;
import java.awt.geom.Rectangle2D;

import com.horstmann.violet.product.diagram.abstracts.node.EllipticalNode;
import com.horstmann.violet.product.diagram.abstracts.property.MultiLineString;

/**
 * What the system does for an actor: its name in an ellipse
 */
public class UseCaseNode extends EllipticalNode
{
    private MultiLineString name = new MultiLineString();

    private static final int MIN_WIDTH = 110;
    private static final int MIN_HEIGHT = 40;

    /** The ellipse of a long name is twice as wide as high */
    private static final double WIDTH_BY_HEIGHT = 2;

    public MultiLineString getName()
    {
        return this.name;
    }

    public void setName(MultiLineString text)
    {
        this.name = text;
    }

    /**
     * The smallest ellipse of these proportions around the name: it goes through its corners
     */
    @Override
    public Rectangle2D getBounds()
    {
        Rectangle2D text = this.name.getBoundsWithMargins();
        double width = Math.hypot(text.getWidth(), WIDTH_BY_HEIGHT * text.getHeight());
        return createBounds(Math.max(MIN_WIDTH, width), Math.max(MIN_HEIGHT, width / WIDTH_BY_HEIGHT));
    }

    @Override
    public void draw(Graphics2D g2)
    {
        paint(g2, getShape(), this.name, getBounds());
    }

    @Override
    public UseCaseNode clone()
    {
        UseCaseNode copy = (UseCaseNode) super.clone();
        copy.setName(this.name.clone());
        return copy;
    }
}
