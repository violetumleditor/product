/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.product.diagram.usecase;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;

import com.horstmann.violet.product.diagram.abstracts.node.RectangularNode;
import com.horstmann.violet.product.diagram.abstracts.property.MultiLineString;

/**
 * Someone or something that uses the system: a stick figure above its name
 */
public class ActorNode extends RectangularNode
{
    private MultiLineString name;

    private static final int FIGURE_WIDTH = 48;
    private static final int FIGURE_HEIGHT = 64;
    private static final Shape FIGURE = createFigure();

    public ActorNode()
    {
        this.name = new MultiLineString();
        this.name.setText("Actor");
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
     * @return the figure, drawn around the vertical axis x = 0, from y = 0 downwards
     */
    private static Shape createFigure()
    {
        Path2D figure = new Path2D.Double(new Ellipse2D.Double(-8, 4, 16, 16));
        addLine(figure, 0, 20, 0, 40);
        addLine(figure, -12, 26, 12, 26);
        addLine(figure, 0, 40, -14.5, 54.5);
        addLine(figure, 0, 40, 14.5, 54.5);
        return figure;
    }

    private static void addLine(Path2D figure, double fromX, double fromY, double toX, double toY)
    {
        figure.moveTo(fromX, fromY);
        figure.lineTo(toX, toY);
    }

    @Override
    public Rectangle2D getBounds()
    {
        Rectangle2D nameSize = this.name.getBounds();
        return createBounds(Math.max(FIGURE_WIDTH, nameSize.getWidth()), FIGURE_HEIGHT + nameSize.getHeight());
    }

    @Override
    public void draw(Graphics2D g2)
    {
        Rectangle2D bounds = getBounds();
        Graphics2D canvas = (Graphics2D) g2.create();
        canvas.translate(bounds.getCenterX(), bounds.getY());
        canvas.setColor(getBorderColor());
        canvas.draw(FIGURE);
        canvas.dispose();

        Rectangle2D nameArea = this.name.getBounds();
        nameArea.setRect(bounds.getCenterX() - nameArea.getWidth() / 2, bounds.getY() + FIGURE_HEIGHT, nameArea.getWidth(),
                nameArea.getHeight());
        Color formerColor = g2.getColor();
        g2.setColor(getTextColor());
        this.name.draw(g2, nameArea);
        g2.setColor(formerColor);
    }

    @Override
    public ActorNode clone()
    {
        ActorNode copy = (ActorNode) super.clone();
        copy.setName(this.name.clone());
        return copy;
    }
}
