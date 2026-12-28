/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.product.diagram.state;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.Stroke;
import java.awt.geom.Line2D;
import java.awt.geom.Point2D;
import java.awt.geom.QuadCurve2D;
import java.awt.geom.Rectangle2D;
import java.util.List;
import java.util.regex.Pattern;

import com.horstmann.violet.product.diagram.abstracts.Direction;
import com.horstmann.violet.product.diagram.abstracts.IColorable;
import com.horstmann.violet.product.diagram.abstracts.IMovableLabelElement;
import com.horstmann.violet.product.diagram.abstracts.edge.ShapeEdge;
import com.horstmann.violet.product.diagram.abstracts.node.INode;
import com.horstmann.violet.product.diagram.abstracts.property.ArrowHead;
import com.horstmann.violet.product.diagram.abstracts.property.MultiLineString;
import com.horstmann.violet.workspace.sidebar.colortools.ColorChoice;
import com.horstmann.violet.framework.util.LineThickness;

/**
 * What makes a state follow another one: a slightly curved arrow, with a text
 */
public class StateTransitionEdge extends ShapeEdge implements IColorable, IMovableLabelElement
{
    public void setLabel(MultiLineString text)
    {
        this.label = text;
    }

    /**
     * Gets the label property value: a rich text, like the texts of the nodes, left aligned by default.
     *
     * @return the current value
     */
    public MultiLineString getLabel()
    {
        if (labelText != null)
        {
            label = readOlderLabel(labelText);
            labelText = null;
        }
        if (label == null)
        {
            label = new MultiLineString();
            label.setJustification(MultiLineString.Justification.LEFT);
        }
        return label;
    }

    /**
     * Each copy has its own text, changed in place by the editors
     */
    @Override
    public StateTransitionEdge clone()
    {
        StateTransitionEdge cloned = (StateTransitionEdge) super.clone();
        cloned.label = getLabel().clone();
        return cloned;
    }

    /**
     * An older file saved the label as a plain String (labelText), always read as HTML: the one which holds known tags or
     * entities still is; any other one is shown as typed.
     *
     * @param text the label of an older file
     * @return the same label, as a rich text
     */
    private MultiLineString readOlderLabel(String text)
    {
        MultiLineString olderLabel = new MultiLineString();
        olderLabel.setJustification(MultiLineString.Justification.LEFT);
        boolean isHtml = HTML.matcher(text).find();
        olderLabel.setText(isHtml ? "<html>" + text.replaceAll("\\R", "<br>") + "</html>" : text);
        return olderLabel;
    }

    @Override
    public void draw(Graphics2D g2)
    {
        float width = LineThickness.getDrawnWidth(getBorderWidth());
        Point2D control = getControlPoint();
        Point2D tip = getConnectionPoints().getP2();
        Color formerColor = g2.getColor();
        Stroke formerStroke = g2.getStroke();
        g2.setColor(getBorderColor());
        if (width > 1)
        {
            g2.setStroke(new BasicStroke(width));
        }
        // The line stops in the head, not at its tip
        double distance = control.distance(tip);
        double ratio = distance == 0 ? 0 : ArrowHead.V.getLineCut(control, tip, width) / distance;
        g2.draw(createCurve(new Point2D.Double(tip.getX() + (control.getX() - tip.getX()) * ratio,
                tip.getY() + (control.getY() - tip.getY()) * ratio)));
        g2.setStroke(formerStroke);
        ArrowHead.V.draw(g2, control, tip, width);
        // In the text color of the edge where its characters have no color of their own
        g2.setColor(getTextColor());
        getLabel().draw(g2, getTextBounds());
        g2.setColor(formerColor);
    }

    /**
     * @return the bounds of the label text, moved by the user if it was
     */
    private Rectangle2D getTextBounds()
    {
        Rectangle2D bounds = getDefaultTextBounds();
        if (labelOffset == null)
        {
            return bounds;
        }
        return new Rectangle2D.Double(bounds.getX() + labelOffset.getX(), bounds.getY() + labelOffset.getY(), bounds.getWidth(),
                bounds.getHeight());
    }

    /**
     * @return the bounds of the label text at its automatic place, beside the middle of the curve
     */
    private Rectangle2D getDefaultTextBounds()
    {
        Rectangle2D size = getLabel().getBounds();
        double width = size.getWidth();
        double height = size.getHeight();
        Line2D ends = getConnectionPoints();
        double right = ends.getX2() - ends.getX1();
        double down = ends.getY2() - ends.getY1();
        // On the side the curve bends to: the right of an arrow going down, above an arrow going to the right...
        double x = down == 0 ? -width / 2 : getSideOffset(down > 0, width);
        double y = right == 0 ? height / 2 : getSideOffset(right < 0, height);
        // ... and centered along it
        if (Math.abs(right) >= Math.abs(down))
        {
            x -= width / 2;
        }
        if (Math.abs(down) >= Math.abs(right))
        {
            y -= height / 2;
        }
        Point2D middle = getLabelAnchor(LABEL);
        return new Rectangle2D.Double(middle.getX() + x, middle.getY() + y, width, height);
    }

    /**
     * @param isAfter true for a text on the right of a point or below it, false for one on its left or above it
     * @return from the point to the start of the text
     */
    private static double getSideOffset(boolean isAfter, double length)
    {
        return isAfter ? LABEL_GAP : -LABEL_GAP - length;
    }

    /** Between the text and the curve */
    private static final int LABEL_GAP = 3;

    /**
     * @return the point the curve is drawn to: off the middle of the ends, on the left of the arrow, further for a wider angle
     */
    private Point2D getControlPoint()
    {
        Line2D ends = getConnectionPoints();
        double shift = Math.tan(Math.toRadians(this.angle)) / 2;
        return new Point2D.Double((ends.getX1() + ends.getX2()) / 2 + shift * (ends.getY2() - ends.getY1()),
                (ends.getY1() + ends.getY2()) / 2 - shift * (ends.getX2() - ends.getX1()));
    }

    @Override
    public Shape getShape()
    {
        return createCurve(getConnectionPoints().getP2());
    }

    private Shape createCurve(Point2D last)
    {
        Point2D first = getConnectionPoints().getP1();
        Point2D control = getControlPoint();
        return new QuadCurve2D.Double(first.getX(), first.getY(), control.getX(), control.getY(), last.getX(), last.getY());
    }

    @Override
    public Rectangle2D getBounds()
    {
        Rectangle2D r = super.getBounds();
        r.add(getTextBounds());
        return r;
    }

    @Override
    public Rectangle2D getMiddleLabelBounds()
    {
        return getLabelBounds(LABEL);
    }

    @Override
    public Rectangle2D getLabelBounds(String labelName)
    {
        return hasText() ? getTextBounds() : null;
    }

    @Override
    public Rectangle2D getDefaultLabelBounds(String labelName)
    {
        return hasText() ? getDefaultTextBounds() : null;
    }

    private boolean hasText()
    {
        return !getLabel().isBlank();
    }

    /**
     * @return the middle of the curve
     */
    @Override
    public Point2D getLabelAnchor(String labelName)
    {
        Line2D ends = getConnectionPoints();
        Point2D control = getControlPoint();
        return new Point2D.Double((ends.getX1() + 2 * control.getX() + ends.getX2()) / 4,
                (ends.getY1() + 2 * control.getY() + ends.getY2()) / 4);
    }

    @Override
    public List<String> getLabelNames()
    {
        return List.of(LABEL);
    }

    @Override
    public String findLabel(Point2D aPoint)
    {
        Rectangle2D bounds = getLabelBounds(LABEL);
        return bounds != null && bounds.contains(aPoint) && !isInsideLinkedNode(aPoint) ? LABEL : null;
    }

    @Override
    public Point2D.Double getLabelOffset(String labelName)
    {
        return getLabelOffset();
    }

    @Override
    public void setLabelOffset(String labelName, Point2D.Double offset)
    {
        setLabelOffset(offset);
    }

    public Point2D.Double getLabelOffset()
    {
        return labelOffset;
    }

    public void setLabelOffset(Point2D.Double offset)
    {
        this.labelOffset = offset;
    }

    /**
     * Its text belongs to it: a click on it selects the transition, a double click edits it in place, and it is never an empty
     * spot of the diagram. Not inside the states it links.
     */
    @Override
    public boolean contains(Point2D aPoint)
    {
        return super.contains(aPoint) || findLabel(aPoint) != null;
    }

    @Override
    public Direction getDirection(INode node)
    {
        if (getStartNode() == getEndNode())
        {
            angle = 60;
            if (node.equals(getStartNode())) return Direction.EAST.turn(-30);
            if (node.equals(getEndNode())) return Direction.EAST.turn(30);
        }
        angle = 10;
        return super.getDirection(node);
    }

    @Override
    public void setBackgroundColor(Color bgColor)
    {
        this.backgroundColor = bgColor;
    }

    @Override
    public Color getBackgroundColor()
    {
        if (backgroundColor == null)
        {
            return ColorChoice.DEFAULT.getBackgroundColor();
        }
        return backgroundColor;
    }

    @Override
    public void setBorderColor(Color borderColor)
    {
        this.borderColor = borderColor;
    }

    @Override
    public Color getBorderColor()
    {
        if (borderColor == null)
        {
            return ColorChoice.DEFAULT_EDGE_COLOR;
        }
        return borderColor;
    }

    @Override
    public void setTextColor(Color textColor)
    {
        this.textColor = textColor;
    }

    @Override
    public Color getTextColor()
    {
        if (textColor == null)
        {
            return getBorderColor();
        }
        return textColor;
    }

    private double angle;
    private MultiLineString label;
    /** The label of an older file, turned into the rich text above by {@link #getLabel()}: never saved again */
    private String labelText;
    /** Offset of the label dragged by the user from its automatic place; null (not saved) when left there */
    private Point2D.Double labelOffset;
    /** Name of the only text of this edge, as its MultiLineString property */
    private static final String LABEL = "label";
    private Color backgroundColor;
    private Color borderColor;
    private Color textColor;

    /** A tag or an entity that the label of an older file may hold */
    private static final Pattern HTML = Pattern
            .compile("(?i)</?(html|body|b|i|u|strong|em|font|span|p|div|br)(\\s[^<>]*)?/?>|&(#\\d+|#x[0-9a-f]+|lt|gt|amp|quot|nbsp);");
}
