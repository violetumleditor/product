/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.framework.util;

import java.awt.geom.RoundRectangle2D;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.Stroke;
import java.awt.geom.Arc2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;

import com.horstmann.violet.product.diagram.abstracts.node.ResizeDirection;

/**
 * Utility class to draw "grabber", filled squares
 * 
 * @author HP-4720s
 *
 */
public class GrabberUtils
{

    /**
     * Marks a point with a small violet square
     */
    public static void drawPurpleGrabber(Graphics2D g2, double x, double y)
    {
        paintMark(g2, x, y, PURPLE);
    }

    /**
     * Marks a point with a small violet square
     */
    public static void drawPurpleGrabber(Graphics2D g2, Point2D p)
    {
        paintMark(g2, p.getX(), p.getY(), PURPLE);
    }

    /**
     * Marks a point with a small gray square
     */
    public static void drawGrayGrabber(Graphics2D g2, double x, double y)
    {
        paintMark(g2, x, y, GRAY);
    }

    /**
     * Marks a point with a small gray square
     */
    public static void drawGrayGrabber(Graphics2D g2, Point2D p)
    {
        paintMark(g2, p.getX(), p.getY(), GRAY);
    }

    private static void paintMark(Graphics2D g2, double x, double y, Color color)
    {
        Rectangle2D mark = new Rectangle2D.Double();
        mark.setFrameFromCenter(x, y, x + GRABBER_WIDTH / 2.0, y + GRABBER_WIDTH / 2.0);
        Graphics2D canvas = (Graphics2D) g2.create();
        canvas.setColor(color);
        canvas.fill(mark);
        canvas.dispose();
    }

    /**
     * Paints a handle: white with a border in its color, or the other way round
     */
    private static void paintHandle(Graphics2D g2, Shape handle, Color color, boolean isFilled, Stroke border)
    {
        Graphics2D canvas = (Graphics2D) g2.create();
        canvas.setColor(isFilled ? color : Color.WHITE);
        canvas.fill(handle);
        canvas.setColor(isFilled ? Color.WHITE : color);
        canvas.setStroke(border);
        canvas.draw(handle);
        canvas.dispose();
    }

    private static Ellipse2D createDisc(Point2D center, double diameter)
    {
        Ellipse2D disc = new Ellipse2D.Double();
        disc.setFrameFromCenter(center.getX(), center.getY(), center.getX() + diameter / 2, center.getY() + diameter / 2);
        return disc;
    }

    /**
     * Draws a directional crop handle at the given point.
     * Uses a teal (cyan-green) colour to distinguish crop handles from resize
     * handles.  Edge directions (N/S = horizontal bar, W/E = vertical bar)
     * are rendered as a short, thick dash with arrow-like notches pointing
     * inward to indicate the crop boundary.
     *
     * @param g2        the graphics context
     * @param p         the centre of the handle
     * @param direction the crop edge this handle represents (N, S, W, or E)
     */
    public static void drawTealCropGrabber(Graphics2D g2, Point2D p, ResizeDirection direction)
    {
        Color oldColor  = g2.getColor();
        Stroke oldStroke = g2.getStroke();
        g2.setColor(TEAL);
        g2.setStroke(new BasicStroke(2f, BasicStroke.CAP_SQUARE, BasicStroke.JOIN_MITER));
        int arm = GRABBER_WIDTH * 2;
        int cx  = (int) p.getX();
        int cy  = (int) p.getY();
        switch (direction)
        {
            case N: // horizontal bar + inward tick pointing down
                g2.drawLine(cx - arm, cy, cx + arm, cy);
                g2.drawLine(cx, cy, cx, cy + arm / 2);
                break;
            case S: // horizontal bar + inward tick pointing up
                g2.drawLine(cx - arm, cy, cx + arm, cy);
                g2.drawLine(cx, cy - arm / 2, cx, cy);
                break;
            case W: // vertical bar + inward tick pointing right
                g2.drawLine(cx, cy - arm, cx, cy + arm);
                g2.drawLine(cx, cy, cx + arm / 2, cy);
                break;
            case E: // vertical bar + inward tick pointing left
                g2.drawLine(cx, cy - arm, cx, cy + arm);
                g2.drawLine(cx - arm / 2, cy, cx, cy);
                break;
            default: break;
        }
        g2.setColor(oldColor);
        g2.setStroke(oldStroke);
    }

    /**
     * Draws a resize handle: a white square bordered in violet, as in most drawing tools; under the mouse (or dragged), a larger
     * violet square in a soft halo. Its size is the same on screen whatever the zoom.
     *
     * @param g2 the diagram graphics (graph coordinates, scaled by the zoom)
     * @param p the center of the handle (the corner of the node)
     * @param zoom the zoom factor of the editor
     * @param hovered true if the mouse is on it, or if it is dragged
     */
    public static void drawResizeHandle(Graphics2D g2, Point2D p, double zoom, boolean hovered)
    {
        if (hovered)
        {
            drawHalo(g2, p, HANDLE_HALO_DIAMETER / zoom, PURPLE_HALO);
        }
        double size = (hovered ? HOVERED_HANDLE_SIZE : HANDLE_SIZE) / zoom;
        Rectangle2D square = new Rectangle2D.Double(p.getX() - size / 2, p.getY() - size / 2, size, size);
        paintHandle(g2, square, PURPLE, hovered, new BasicStroke((float) (HANDLE_BORDER / zoom)));
    }

    /**
     * Draws the soft halo of a crop handle under the mouse (or dragged), around the handle drawn by
     * {@link #drawTealCropGrabber(Graphics2D, Point2D, ResizeDirection)}
     *
     * @param g2 the diagram graphics (graph coordinates, scaled by the zoom)
     * @param p the center of the handle
     * @param zoom the zoom factor of the editor
     */
    public static void drawHoveredCropHandle(Graphics2D g2, Point2D p, double zoom)
    {
        Graphics2D canvas = (Graphics2D) g2.create();
        drawHalo(canvas, p, HANDLE_HALO_DIAMETER / zoom, TEAL_HALO);
        canvas.dispose();
    }

    /**
     * Draws a transition point of an edge as a round handle: white bordered in violet, filled in violet when it is selected, larger
     * in a soft halo under the mouse. Its size is the same on screen whatever the zoom.
     *
     * @param g2 the diagram graphics (graph coordinates, scaled by the zoom)
     * @param p the transition point
     * @param zoom the zoom factor of the editor
     * @param selected true if this point is selected
     * @param hovered true if the mouse is on it
     */
    public static void drawTransitionPointHandle(Graphics2D g2, Point2D p, double zoom, boolean selected, boolean hovered)
    {
        if (hovered)
        {
            drawHalo(g2, p, HANDLE_HALO_DIAMETER / zoom, PURPLE_HALO);
        }
        double diameter = (hovered ? HOVERED_HANDLE_SIZE : HANDLE_SIZE) / zoom;
        paintHandle(g2, createDisc(p, diameter), PURPLE, selected || hovered, new BasicStroke((float) (HANDLE_BORDER / zoom)));
    }

    /**
     * Draws the handle of a draggable segment of an edge: a bar along the segment, white bordered in violet; filled in violet and
     * larger under the mouse (or dragged). Its size is the same on screen whatever the zoom.
     *
     * @param g2 the diagram graphics (graph coordinates, scaled by the zoom)
     * @param p the middle of the segment
     * @param zoom the zoom factor of the editor
     * @param isHorizontal true for a horizontal segment
     * @param hovered true if the mouse is on the segment, or if it is dragged
     */
    public static void drawSegmentHandle(Graphics2D g2, Point2D p, double zoom, boolean isHorizontal, boolean hovered)
    {
        if (hovered)
        {
            drawHalo(g2, p, HANDLE_HALO_DIAMETER / zoom, PURPLE_HALO);
        }
        double length = (hovered ? HOVERED_SEGMENT_HANDLE_LENGTH : SEGMENT_HANDLE_LENGTH) / zoom;
        double thickness = (hovered ? HANDLE_SIZE : SEGMENT_HANDLE_THICKNESS) / zoom;
        double width = isHorizontal ? length : thickness;
        double height = isHorizontal ? thickness : length;
        RoundRectangle2D bar = new RoundRectangle2D.Double(p.getX() - width / 2, p.getY() - height / 2, width, height, thickness,
                thickness);
        paintHandle(g2, bar, PURPLE, hovered, new BasicStroke((float) (HANDLE_BORDER / zoom)));
    }

    /**
     * Draws the handle that turns a node: a thin dashed violet line from the node (as the one tying a moved text of an edge to its
     * place) to a small clockwise circular arrow on a white disc; under the mouse (or dragged), the disc is violet, the arrow white,
     * in a soft halo. Its size is the same on screen whatever the zoom.
     *
     * @param g2 the diagram graphics (graph coordinates, scaled by the zoom)
     * @param anchor where the line leaves the node
     * @param p the center of the handle
     * @param zoom the zoom factor of the editor
     * @param hovered true if the mouse is on it, or if it is dragged
     */
    public static void drawRotationHandle(Graphics2D g2, Point2D anchor, Point2D p, double zoom, boolean hovered)
    {
        Graphics2D canvas = (Graphics2D) g2.create();
        double discRadius = ROTATION_DISC_RADIUS / zoom;
        // The line stops at the disc
        double distance = anchor.distance(p);
        if (distance > discRadius)
        {
            double ratio = (distance - discRadius) / distance;
            Point2D end = new Point2D.Double(anchor.getX() + (p.getX() - anchor.getX()) * ratio,
                    anchor.getY() + (p.getY() - anchor.getY()) * ratio);
            canvas.setColor(PURPLE);
            canvas.setStroke(new BasicStroke((float) (1 / zoom), BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10,
                    new float[] { (float) (4 / zoom), (float) (3 / zoom) }, 0));
            canvas.draw(new Line2D.Double(anchor, end));
        }
        if (hovered)
        {
            drawHalo(canvas, p, HANDLE_HALO_DIAMETER / zoom, PURPLE_HALO);
        }
        canvas.setColor(hovered ? PURPLE : Color.WHITE);
        canvas.fill(new Ellipse2D.Double(p.getX() - discRadius, p.getY() - discRadius, 2 * discRadius, 2 * discRadius));
        // A circular arrow turning clockwise, open at the top right, its head at the top pointing right
        Color arrowColor = hovered ? Color.WHITE : PURPLE;
        double r = ROTATION_ARROW_RADIUS / zoom;
        double start = 30;
        double extent = -300;
        canvas.setColor(arrowColor);
        canvas.setStroke(new BasicStroke((float) (1.5 / zoom), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        canvas.draw(new Arc2D.Double(p.getX() - r, p.getY() - r, 2 * r, 2 * r, start, extent, Arc2D.OPEN));
        double end = Math.toRadians(start + extent);
        double ex = p.getX() + r * Math.cos(end);
        double ey = p.getY() - r * Math.sin(end);
        // Direction of a clockwise move on screen at the end of the arc, and across it
        double tx = Math.sin(end);
        double ty = Math.cos(end);
        double nx = -ty;
        double ny = tx;
        double head = ROTATION_ARROW_HEAD / zoom;
        Path2D arrow = new Path2D.Double();
        arrow.moveTo(ex + tx * head * 0.7, ey + ty * head * 0.7);
        arrow.lineTo(ex - tx * head * 0.3 + nx * head * 0.55, ey - ty * head * 0.3 + ny * head * 0.55);
        arrow.lineTo(ex - tx * head * 0.3 - nx * head * 0.55, ey - ty * head * 0.3 - ny * head * 0.55);
        arrow.closePath();
        canvas.fill(arrow);
        canvas.dispose();
    }

    /**
     * Draws an end of the selected edge, which can be dragged to another node: a small white diamond bordered in violet, so that
     * each shape has one meaning (square: resize a node, circle: transition point, diamond: end of an edge; user's choice among
     * mockups); under the mouse (or dragged), larger, filled with the color, in a halo of it. Its size is the same on screen
     * whatever the zoom.
     *
     * @param g2 the diagram graphics (graph coordinates, scaled by the zoom)
     * @param p the end of the edge
     * @param zoom the zoom factor of the editor
     * @param hovered true if the mouse is on it, or if it is dragged
     * @param color the color of the handle: violet, red while dragged over a node that refuses the edge; null for violet
     */
    public static void drawEdgeEndHandle(Graphics2D g2, Point2D p, double zoom, boolean hovered, Color color)
    {
        Color handleColor = color == null ? PURPLE : color;
        if (hovered)
        {
            drawHalo(g2, p, EDGE_END_HALO_DIAMETER / zoom,
                    new Color(handleColor.getRed(), handleColor.getGreen(), handleColor.getBlue(), 70));
        }
        Path2D diamond = createDiamond(p, (hovered ? HOVERED_EDGE_END_RADIUS : EDGE_END_RADIUS) / zoom);
        paintHandle(g2, diamond, handleColor, hovered, new BasicStroke((float) (EDGE_END_BORDER / zoom), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
    }

    /**
     * @param radius half of a diagonal
     * @return a square standing on a corner, centered on the point
     */
    private static Path2D createDiamond(Point2D p, double radius)
    {
        Path2D diamond = new Path2D.Double();
        diamond.moveTo(p.getX(), p.getY() - radius);
        diamond.lineTo(p.getX() + radius, p.getY());
        diamond.lineTo(p.getX(), p.getY() + radius);
        diamond.lineTo(p.getX() - radius, p.getY());
        diamond.closePath();
        return diamond;
    }

    /**
     * Draws where a dragged end of an edge was: a dashed gray diamond, the place it goes back to if released where it can't go
     *
     * @param g2 the diagram graphics (graph coordinates, scaled by the zoom)
     * @param p the former end of the edge
     * @param zoom the zoom factor of the editor
     */
    public static void drawFormerEdgeEnd(Graphics2D g2, Point2D p, double zoom)
    {
        Graphics2D canvas = (Graphics2D) g2.create();
        Path2D ring = createDiamond(p, EDGE_END_RADIUS / zoom);
        canvas.setColor(new Color(255, 255, 255, 180));
        canvas.fill(ring);
        canvas.setColor(GRAY);
        canvas.setStroke(new BasicStroke((float) (EDGE_END_BORDER / zoom), BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10,
                new float[] { (float) (3 / zoom), (float) (2 / zoom) }, 0));
        canvas.draw(ring);
        canvas.dispose();
    }

    /**
     * Draws the handle that adds a point in the middle of a segment of a line: a "+" in a small white circle with a dashed violet
     * border; solid, larger and in a halo under the mouse. Its size is the same on screen whatever the zoom.
     *
     * @param g2 the diagram graphics (graph coordinates, scaled by the zoom)
     * @param p the middle of the segment
     * @param zoom the zoom factor of the editor
     * @param hovered true if the mouse is on it
     */
    public static void drawAddPointHandle(Graphics2D g2, Point2D p, double zoom, boolean hovered)
    {
        Graphics2D canvas = (Graphics2D) g2.create();
        if (hovered)
        {
            drawHalo(canvas, p, HANDLE_HALO_DIAMETER / zoom, PURPLE_HALO);
        }
        double diameter = (hovered ? ADD_POINT_HANDLE_SIZE + 3 : ADD_POINT_HANDLE_SIZE) / zoom;
        Ellipse2D circle = createDisc(p, diameter);
        canvas.setColor(Color.WHITE);
        canvas.fill(circle);
        canvas.setColor(PURPLE);
        float border = (float) (HANDLE_BORDER / zoom);
        canvas.setStroke(hovered ? new BasicStroke(border)
                : new BasicStroke(border, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10, new float[] { 2 / (float) zoom }, 0));
        canvas.draw(circle);
        double arm = diameter / 4;
        canvas.setStroke(new BasicStroke((float) (1.6 / zoom), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        canvas.draw(new Line2D.Double(p.getX() - arm, p.getY(), p.getX() + arm, p.getY()));
        canvas.draw(new Line2D.Double(p.getX(), p.getY() - arm, p.getX(), p.getY() + arm));
        canvas.dispose();
    }

    private static void drawHalo(Graphics2D g2, Point2D p, double diameter, Color color)
    {
        Graphics2D canvas = (Graphics2D) g2.create();
        canvas.setColor(color);
        canvas.fill(createDisc(p, diameter));
        canvas.dispose();
    }

    /** Size on screen of a resize or transition point handle */
    private static final double HANDLE_SIZE = 8;

    /** Size on screen of a handle under the mouse */
    private static final double HOVERED_HANDLE_SIZE = 11;

    /** Diameter on screen of the halo of a handle under the mouse */
    private static final double HANDLE_HALO_DIAMETER = 26;

    private static final double ADD_POINT_HANDLE_SIZE = 12;

    private static final double HANDLE_BORDER = 1.5;

    /** Radius on screen of the disc under the arrow of the handle that turns a node */
    private static final double ROTATION_DISC_RADIUS = 9;

    /** Radius on screen of the circular arrow of the handle that turns a node */
    private static final double ROTATION_ARROW_RADIUS = 5;

    /** Length on screen of the head of that arrow */
    private static final double ROTATION_ARROW_HEAD = 5;

    /** Half of a diagonal, on screen, of the diamond at an end of the selected edge */
    private static final double EDGE_END_RADIUS = 6;

    /** Half of a diagonal, on screen, of that diamond under the mouse, or dragged */
    private static final double HOVERED_EDGE_END_RADIUS = 8;

    private static final double EDGE_END_HALO_DIAMETER = 30;

    private static final double EDGE_END_BORDER = 2;

    private static final double SEGMENT_HANDLE_LENGTH = 16;

    private static final double HOVERED_SEGMENT_HANDLE_LENGTH = 22;

    private static final double SEGMENT_HANDLE_THICKNESS = 6;

    private static final Color PURPLE_HALO = new Color(179, 102, 179, 70);

    private static final Color TEAL_HALO = new Color(0, 153, 128, 70);

    private static final Color TEAL   = new Color(0, 153, 128);
    private static final Color PURPLE = new Color(179, 102, 179);
    private static final Color GRAY = Color.GRAY.brighter();
    public static final int GRABBER_WIDTH = 5;

}
