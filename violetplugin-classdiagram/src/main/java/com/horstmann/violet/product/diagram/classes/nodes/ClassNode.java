/*
 Violet UML Editor
 Copyright (C) 2002-2008 Cay S. Horstmann
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.product.diagram.classes.nodes;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;

import com.horstmann.violet.product.diagram.abstracts.node.INode;
import com.horstmann.violet.product.diagram.abstracts.node.RectangularNode;
import com.horstmann.violet.product.diagram.abstracts.property.MultiLineString;
import com.horstmann.violet.product.diagram.common.PointNode;

/**
 * A class node in a class diagram.
 */
public class ClassNode extends RectangularNode
{
    /**
     * Construct a class node with a default size
     */
    public ClassNode()
    {
        name = new MultiLineString();
        name.setSize(MultiLineString.FontSize.LARGE);
        attributes = new MultiLineString();
        attributes.setJustification(MultiLineString.Justification.LEFT);
        methods = new MultiLineString();
        methods.setJustification(MultiLineString.Justification.LEFT);
    }
    
    @Override
    public Rectangle2D getBounds()
    {
        boolean hasCompartments = hasCompartments();
        double maxW = Math.max(DEFAULT_WIDTH,
                     Math.max(name.getBoundsWithMargins().getWidth(),
                     Math.max(attributes.getBoundsWithMargins().getWidth(), methods.getBoundsWithMargins().getWidth())));
        double nameH = Math.max(name.getBounds().getHeight(),
                       hasCompartments ? DEFAULT_COMPARTMENT_HEIGHT : DEFAULT_HEIGHT);
        double attrH = hasCompartments ? Math.max(attributes.getBounds().getHeight(), DEFAULT_COMPARTMENT_HEIGHT) : 0;
        double methH = hasCompartments ? Math.max(methods.getBounds().getHeight(), DEFAULT_COMPARTMENT_HEIGHT) : 0;
        Point2D loc = getLocation();
        Rectangle2D result = new Rectangle2D.Double(loc.getX(), loc.getY(), maxW, nameH + attrH + methH);
        return getGraph().getGridSticker().snapSize(result);
    }

    /**
     * The compartments are shown as long as an attribute or a method can be seen: once emptied, their text is still an HTML
     * skeleton. A text being edited in place keeps its compartment until the edit ends.
     */
    private boolean hasCompartments()
    {
        return !attributes.isBlank() || !methods.isBlank() || attributes.isHidden() || methods.isHidden();
    }

    @Override
    public void draw(Graphics2D g2)
    {
        // Backup current color
        Color oldColor = g2.getColor();
        // Translate g2 if node has parent
        Point2D nodeLocationOnGraph = getLocationOnGraph();
        Point2D nodeLocation = getLocation();
        Point2D g2Location = new Point2D.Double(nodeLocationOnGraph.getX() - nodeLocation.getX(), nodeLocationOnGraph.getY() - nodeLocation.getY());
        g2.translate(g2Location.getX(), g2Location.getY());
        // Perform drawing
        super.draw(g2);
        boolean hasCompartments = hasCompartments();
        Rectangle2D currentBounds = getBounds();
        double x = currentBounds.getX();
        double y = currentBounds.getY();
        double w = currentBounds.getWidth();
        double nameH = Math.max(name.getBounds().getHeight(),
                       hasCompartments ? DEFAULT_COMPARTMENT_HEIGHT : DEFAULT_HEIGHT);
        double attrH = hasCompartments ? Math.max(attributes.getBounds().getHeight(), DEFAULT_COMPARTMENT_HEIGHT) : 0;
        double methH = hasCompartments ? Math.max(methods.getBounds().getHeight(), DEFAULT_COMPARTMENT_HEIGHT) : 0;
        // The grid makes the node higher than its texts: the room left is shared, so that each text stays centered
        double roomLeft = Math.max(0, currentBounds.getHeight() - nameH - attrH - methH);
        double share = hasCompartments ? Math.floor(roomLeft / 3) : 0;
        nameH += roomLeft - 2 * share;
        attrH += share;
        methH += share;
        Rectangle2D topBounds    = new Rectangle2D.Double(x, y,                 w, nameH);
        Rectangle2D midBounds    = new Rectangle2D.Double(x, y + nameH,         w, attrH);
        Rectangle2D bottomBounds = new Rectangle2D.Double(x, y + nameH + attrH, w, methH);
        g2.setColor(getBackgroundColor());
        g2.fill(currentBounds);
        g2.setColor(getBorderColor());
        g2.draw(currentBounds);
        if (hasCompartments)
        {
            g2.drawLine((int) x, (int) topBounds.getMaxY(), (int) currentBounds.getMaxX(), (int) topBounds.getMaxY());
            g2.drawLine((int) x, (int) midBounds.getMaxY(), (int) currentBounds.getMaxX(), (int) midBounds.getMaxY());
        }
        g2.setColor(getTextColor());
        name.draw(g2, topBounds);
        attributes.draw(g2, midBounds);
        methods.draw(g2, bottomBounds);
        // Restore g2 original location
        g2.translate(-g2Location.getX(), -g2Location.getY());
        // Restore first color
        g2.setColor(oldColor);
    }

    /*
     * (non-Javadoc)
     * 
     * @see com.horstmann.violet.framework.Node#addNode(com.horstmann.violet.framework.Node, java.awt.geom.Point2D)
     */
    public boolean addChild(INode n, Point2D p)
    {
        // TODO : where is it added?
        return canAddChild(n);
    }

    @Override
    public boolean canAddChild(INode n)
    {
        return n instanceof PointNode;
    }

    /**
     * Sets the name property value.
     * 
     * @param newValue the class name
     */
    public void setName(MultiLineString newValue)
    {
        name = newValue;
    }

    /**
     * Gets the name property value.
     * 
     * @return the class name
     */
    public MultiLineString getName()
    {
        return name;
    }

    /**
     * Sets the attributes property value.
     * 
     * @param newValue the attributes of this class
     */
    public void setAttributes(MultiLineString newValue)
    {
        attributes = newValue;
    }

    /**
     * Gets the attributes property value.
     * 
     * @return the attributes of this class
     */
    public MultiLineString getAttributes()
    {
        return attributes;
    }

    /**
     * Sets the methods property value.
     * 
     * @param newValue the methods of this class
     */
    public void setMethods(MultiLineString newValue)
    {
        methods = newValue;
    }

    /**
     * Gets the methods property value.
     * 
     * @return the methods of this class
     */
    public MultiLineString getMethods()
    {
        return methods;
    }

    /*
     * (non-Javadoc)
     * 
     * @see com.horstmann.violet.product.diagram.abstracts.RectangularNode#clone()
     */
    public ClassNode clone()
    {
        ClassNode cloned = (ClassNode) super.clone();
        cloned.name = (MultiLineString) name.clone();
        cloned.methods = (MultiLineString) methods.clone();
        cloned.attributes = (MultiLineString) attributes.clone();
        return cloned;
    }


    private MultiLineString name;
    private MultiLineString attributes;
    private MultiLineString methods;

    private static int DEFAULT_COMPARTMENT_HEIGHT = 20;
    private static int DEFAULT_WIDTH = 100;
    private static int DEFAULT_HEIGHT = 60;

}
