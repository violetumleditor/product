/*
 Violet UML Editor
 Copyright (C) 2002-2008 Cay S. Horstmann
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.product.diagram.usecase;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.GeneralPath;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;

import com.horstmann.violet.product.diagram.abstracts.node.RectangularNode;
import com.horstmann.violet.product.diagram.abstracts.property.MultiLineString;

/**
 * An actor node in a use case diagram.
 */
public class ActorNode extends RectangularNode
{

    /**
     * Construct an actor node with a default size and name
     */
    public ActorNode()
    {
        name = new MultiLineString();
        name.setText("Actor");
    }

    @Override
    public Rectangle2D getBounds()
    {
        Rectangle2D top = new Rectangle2D.Double(0, 0, DEFAULT_WIDTH, DEFAULT_HEIGHT);
        Rectangle2D bot = name.getBounds();
        Point2D currentLocation = getLocation();
        double x = currentLocation.getX();
        double y = currentLocation.getY();
        double w = Math.max(top.getWidth(), bot.getWidth());
        double h = top.getHeight() + bot.getHeight();
        Rectangle2D currentBounds = new Rectangle2D.Double(x, y, w, h);
        Rectangle2D snappedBounds = getGraph().getGridSticker().snapSize(currentBounds);
        return snappedBounds;
    }

    /**
     * Draws the stick man
     */
    @Override
    public void draw(Graphics2D g2)
    {
        // Backup current color;
        Color oldColor = g2.getColor();

        Rectangle2D bounds = getBounds();

        // Draw stick person
        GeneralPath path = new GeneralPath();
        float neckX = (float) (bounds.getX() + bounds.getWidth() / 2);
        float neckY = (float) (bounds.getY() + HEAD_SIZE + GAP_ABOVE);
        // head
        path.moveTo(neckX, neckY);
        path.quadTo(neckX + HEAD_SIZE / 2, neckY, neckX + HEAD_SIZE / 2, neckY - HEAD_SIZE / 2);
        path.quadTo(neckX + HEAD_SIZE / 2, neckY - HEAD_SIZE, neckX, neckY - HEAD_SIZE);
        path.quadTo(neckX - HEAD_SIZE / 2, neckY - HEAD_SIZE, neckX - HEAD_SIZE / 2, neckY - HEAD_SIZE / 2);
        path.quadTo(neckX - HEAD_SIZE / 2, neckY, neckX, neckY);
        // body
        float hipX = neckX;
        float hipY = neckY + BODY_SIZE;
        path.lineTo(hipX, hipY);
        // arms
        path.moveTo(neckX - ARMS_SIZE / 2, neckY + BODY_SIZE / 3);
        path.lineTo(neckX + ARMS_SIZE / 2, neckY + BODY_SIZE / 3);
        // legs
        float dx = (float) (LEG_SIZE / Math.sqrt(2));
        float feetX1 = hipX - dx;
        float feetX2 = hipX + dx + 1;
        float feetY = hipY + dx + 1;
        path.moveTo(feetX1, feetY);
        path.lineTo(hipX, hipY);
        path.lineTo(feetX2, feetY);

        g2.setColor(getBorderColor());
        g2.draw(path);

        // Draw name
        Rectangle2D bot = name.getBounds();
        Rectangle2D namebox = new Rectangle2D.Double(bounds.getX() + (bounds.getWidth() - bot.getWidth()) / 2, bounds.getY()
                + DEFAULT_HEIGHT, bot.getWidth(), bot.getHeight());
        g2.setColor(getTextColor());
        name.draw(g2, namebox);

        // Restore first color
        g2.setColor(oldColor);
    }

    /**
     * Sets the name property value.
     * 
     * @param newValue the new actor name
     */
    public void setName(MultiLineString newValue)
    {
        name = newValue;
    }

    /**
     * Gets the name property value.
     * 
     * @param the actor name
     */
    public MultiLineString getName()
    {
        return name;
    }

    public ActorNode clone()
    {
        ActorNode cloned = (ActorNode) super.clone();
        cloned.name = (MultiLineString) name.clone();
        return cloned;
    }

    /** Actor name */
    private MultiLineString name;
    /** Bounding rectangle width */
    private static int DEFAULT_WIDTH = 48;
    /** Bounding rectangle height */
    private static int DEFAULT_HEIGHT = 64;

    /** Stick man : neck size */
    private static int GAP_ABOVE = 4;
    /** Stick man : head size */
    private static int HEAD_SIZE = DEFAULT_WIDTH * 4 / 12;
    /** Stick man : body size */
    private static int BODY_SIZE = DEFAULT_WIDTH * 5 / 12;
    /** Stick man : leg size - Note : Height = HEAD_SIZE + BODY_SIZE + LEG_SIZE/sqrt(2) */
    private static int LEG_SIZE = DEFAULT_WIDTH * 5 / 12;
    /** Stick man : arm size */
    private static int ARMS_SIZE = DEFAULT_WIDTH * 6 / 12;
}
