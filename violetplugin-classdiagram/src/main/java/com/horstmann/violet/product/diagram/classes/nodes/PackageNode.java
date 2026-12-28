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
import java.awt.Shape;
import java.awt.geom.Path2D;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;

import com.horstmann.violet.product.diagram.abstracts.node.INode;
import com.horstmann.violet.product.diagram.abstracts.node.RectangularNode;
import com.horstmann.violet.product.diagram.abstracts.property.MultiLineString;

/**
 * A folder of classes and interfaces: its name on a tab, above a frame with a text and what it holds
 */
public class PackageNode extends RectangularNode
{
    private MultiLineString name;
    private MultiLineString content;

    private static final int MIN_TAB_WIDTH = 60;
    private static final int MIN_TAB_HEIGHT = 20;
    private static final int MIN_WIDTH = 100;
    private static final int MIN_HEIGHT = 80;
    /** How much wider than its tab the frame is, twice */
    private static final int NAME_GAP = 3;
    /** Kept between what the package holds and its sides */
    private static final int CHILD_GAP = 20;

    public PackageNode()
    {
        this.name = new MultiLineString();
        this.name.setSize(MultiLineString.FontSize.LARGE);
        this.content = new MultiLineString();
    }

    public MultiLineString getName()
    {
        return this.name;
    }

    public void setName(MultiLineString text)
    {
        this.name = text;
    }

    public MultiLineString getContent()
    {
        return this.content;
    }

    public void setContent(MultiLineString text)
    {
        this.content = text;
    }

    private Rectangle2D getTab()
    {
        Rectangle2D text = this.name.getBoundsWithMargins();
        return createBounds(Math.max(MIN_TAB_WIDTH, text.getWidth()), Math.max(MIN_TAB_HEIGHT, text.getHeight()));
    }

    /**
     * @return the frame under the tab: around the text, and around the children with a gap
     */
    private Rectangle2D getFrame(Rectangle2D tab)
    {
        Rectangle2D held = new Rectangle2D.Double();
        for (INode child : getChildren())
        {
            held.add(child.getBounds());
        }
        Rectangle2D text = this.content.getBoundsWithMargins();
        Rectangle2D frame = new Rectangle2D.Double(0, 0, Math.max(MIN_WIDTH, text.getWidth()), Math.max(MIN_HEIGHT, text.getHeight()));
        frame.add(held.getX(), held.getY());
        frame.add(held.getMaxX() + CHILD_GAP, held.getMaxY() + CHILD_GAP);
        frame.setRect(tab.getX(), tab.getMaxY(), Math.max(frame.getWidth(), tab.getWidth() + 2 * NAME_GAP), frame.getHeight());
        return getGraph().getGridSticker().snapSize(frame);
    }

    @Override
    public Rectangle2D getBounds()
    {
        Rectangle2D tab = getTab();
        return getGraph().getGridSticker().snapSize(tab.createUnion(getFrame(tab)));
    }

    @Override
    public Shape getShape()
    {
        Rectangle2D tab = getTab();
        Path2D folder = new Path2D.Double(tab);
        folder.append(getFrame(tab), false);
        return folder;
    }

    @Override
    public void draw(Graphics2D g2)
    {
        Point2D onGraph = getLocationOnGraph();
        Point2D inParent = getLocation();
        double parentX = onGraph.getX() - inParent.getX();
        double parentY = onGraph.getY() - inParent.getY();
        g2.translate(parentX, parentY);
        Color formerColor = g2.getColor();
        Rectangle2D tab = getTab();
        Rectangle2D frame = getFrame(tab);
        g2.setColor(getContainerBackgroundColor());
        g2.fill(tab);
        g2.fill(frame);
        g2.setColor(getBorderColor());
        g2.draw(tab);
        g2.draw(frame);
        g2.setColor(getTextColor());
        this.name.draw(g2, tab);
        this.content.draw(g2, frame);
        g2.setColor(formerColor);
        g2.translate(-parentX, -parentY);
        for (INode child : getChildren())
        {
            keepInside(child, tab);
            child.draw(g2);
        }
    }

    /**
     * Pushes a child away from the left side and from the tab when it is too close to them
     */
    private static void keepInside(INode child, Rectangle2D tab)
    {
        double missingX = CHILD_GAP - child.getLocation().getX();
        double missingY = tab.getHeight() + CHILD_GAP - child.getLocation().getY();
        if (missingX > 0 || missingY > 0)
        {
            child.translate(Math.max(0, missingX), Math.max(0, missingY));
        }
    }

    @Override
    public boolean addChild(INode n, Point2D p)
    {
        if (canAddChild(n))
        {
            n.setParent(this);
            n.setGraph(this.getGraph());
            n.setLocation(p);
            addChild(n, getChildren().size());
            return true;
        }
        return false;
    }

    /**
     * Classes and interfaces, no packages (older files with nested packages still load: they don't go through this method)
     */
    @Override
    public boolean canAddChild(INode n)
    {
        return n instanceof ClassNode || n instanceof InterfaceNode;
    }

    @Override
    public PackageNode clone()
    {
        PackageNode copy = (PackageNode) super.clone();
        copy.setName(this.name.clone());
        copy.setContent(this.content.clone());
        return copy;
    }
}
