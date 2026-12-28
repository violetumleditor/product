/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.product.diagram.classes.nodes;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Line2D;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;

import com.horstmann.violet.product.diagram.abstracts.node.INode;
import com.horstmann.violet.product.diagram.abstracts.node.RectangularNode;
import com.horstmann.violet.product.diagram.abstracts.property.MultiLineString;
import com.horstmann.violet.product.diagram.common.PointNode;

/**
 * A frame with a name, and below it compartments one under the other, each with its text
 */
abstract class CompartmentNode extends RectangularNode
{
    private static final int MIN_WIDTH = 100;

    /** Height of a node with its name alone */
    private static final int MIN_HEIGHT = 60;

    private static final int MIN_COMPARTMENT_HEIGHT = 20;

    /**
     * @return the name, then the text of each compartment
     */
    protected abstract MultiLineString[] getCompartmentTexts();

    /**
     * The compartments are shown as long as something can be seen in one of them: once emptied, their text is still an HTML
     * skeleton. A text being edited in place keeps them until the edit ends.
     */
    private boolean isDivided(MultiLineString[] texts)
    {
        for (int i = 1; i < texts.length; i++)
        {
            if (!texts[i].isBlank() || texts[i].isHidden())
            {
                return true;
            }
        }
        return false;
    }

    /**
     * @return the height each text needs: all for the name when the compartments aren't shown
     */
    private double[] getHeights(MultiLineString[] texts)
    {
        boolean isDivided = isDivided(texts);
        double[] heights = new double[texts.length];
        for (int i = 0; i < (isDivided ? texts.length : 1); i++)
        {
            heights[i] = Math.max(isDivided ? MIN_COMPARTMENT_HEIGHT : MIN_HEIGHT, texts[i].getBounds().getHeight());
        }
        return heights;
    }

    private static double sum(double[] values)
    {
        double total = 0;
        for (double value : values)
        {
            total += value;
        }
        return total;
    }

    @Override
    public Rectangle2D getBounds()
    {
        MultiLineString[] texts = getCompartmentTexts();
        double width = MIN_WIDTH;
        for (MultiLineString text : texts)
        {
            width = Math.max(width, text.getBoundsWithMargins().getWidth());
        }
        return createBounds(width, sum(getHeights(texts)));
    }

    @Override
    public void draw(Graphics2D g2)
    {
        // A class of a package is drawn from the corner of this package
        Point2D onGraph = getLocationOnGraph();
        Point2D inParent = getLocation();
        double parentX = onGraph.getX() - inParent.getX();
        double parentY = onGraph.getY() - inParent.getY();
        g2.translate(parentX, parentY);
        Color formerColor = g2.getColor();
        paintCompartments(g2);
        g2.setColor(formerColor);
        g2.translate(-parentX, -parentY);
    }

    private void paintCompartments(Graphics2D g2)
    {
        MultiLineString[] texts = getCompartmentTexts();
        double[] heights = getHeights(texts);
        boolean isDivided = isDivided(texts);
        Rectangle2D frame = getBounds();
        // The grid makes the node higher than its texts: the room left is shared, so that each text stays centered
        double roomLeft = Math.max(0, frame.getHeight() - sum(heights));
        double share = isDivided ? Math.floor(roomLeft / texts.length) : 0;

        g2.setColor(getBackgroundColor());
        g2.fill(frame);
        g2.setColor(getBorderColor());
        g2.draw(frame);
        double top = frame.getY();
        for (int i = 0; i < texts.length; i++)
        {
            // What can't be shared evenly goes to the name
            double height = heights[i] + (i == 0 ? roomLeft - share * (texts.length - 1) : share);
            Rectangle2D area = new Rectangle2D.Double(frame.getX(), top, frame.getWidth(), height);
            if (isDivided && i > 0)
            {
                g2.setColor(getBorderColor());
                g2.draw(new Line2D.Double((int) frame.getX(), (int) top, (int) frame.getMaxX(), (int) top));
            }
            g2.setColor(getTextColor());
            texts[i].draw(g2, area);
            top += height;
        }
    }

    @Override
    public boolean addChild(INode n, Point2D p)
    {
        return canAddChild(n);
    }

    @Override
    public boolean canAddChild(INode n)
    {
        return n instanceof PointNode;
    }
}
