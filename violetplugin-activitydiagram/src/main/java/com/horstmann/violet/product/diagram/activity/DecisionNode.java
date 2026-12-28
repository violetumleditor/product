/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.product.diagram.activity;

import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;

import com.horstmann.violet.product.diagram.abstracts.IGraph;
import com.horstmann.violet.product.diagram.abstracts.node.DiamondNode;
import com.horstmann.violet.product.diagram.abstracts.property.MultiLineString;

/**
 * A decision node in an activity diagram.
 */
public class DecisionNode extends DiamondNode
{

    @Override
    public void setGraph(IGraph g)
    {
        super.setGraph(g);
        convertFormerCondition();
    }

    /**
     * In older files, the text was the "condition", drawn inside the diamond which grew with it: it becomes the name, and the
     * diamond of standard size takes the center of the former one
     */
    private void convertFormerCondition()
    {
        if (this.condition == null)
        {
            return;
        }
        Rectangle2D formerBounds = getFormerBounds(this.condition);
        setName(this.condition);
        this.condition = null;
        Rectangle2D bounds = getBounds();
        Point2D newLocation = new Point2D.Double(formerBounds.getCenterX() - bounds.getWidth() / 2, formerBounds.getCenterY()
                - bounds.getHeight() / 2);
        setLocation(getGraph().getGridSticker().snap(newLocation));
    }

    /**
     * @param text the text inside the diamond
     * @return the bounds the diamond had around it
     */
    private Rectangle2D getFormerBounds(MultiLineString text)
    {
        Rectangle2D b = text.getBoundsWithMargins();
        double halfTextWidth = Math.max(FORMER_TEXT_WIDTH, b.getWidth()) / 2;
        double halfTextHeight = Math.max(FORMER_TEXT_HEIGHT, b.getHeight()) / 2;
        double halfWidth = halfTextWidth + Math.tan(Math.toRadians(60)) * halfTextHeight;
        double halfHeight = halfTextHeight + Math.tan(Math.toRadians(30)) * halfTextWidth;
        Point2D location = getLocation();
        Rectangle2D bounds = new Rectangle2D.Double(location.getX(), location.getY(), halfWidth * 2, halfHeight * 2);
        return getGraph().getGridSticker().snapSize(bounds);
    }

    @Override
    public DecisionNode clone()
    {
        DecisionNode cloned = (DecisionNode) super.clone();
        if (this.condition != null)
        {
            cloned.condition = this.condition.clone();
        }
        return cloned;
    }

    /** Only set by the reader of an older file, until the node gets its graph; never saved */
    private MultiLineString condition;

    private static final double FORMER_TEXT_WIDTH = 30;

    private static final double FORMER_TEXT_HEIGHT = 20;

}
