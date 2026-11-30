package com.horstmann.violet.framework.util;

import java.awt.geom.RoundRectangle2D;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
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
     * Draws a single "grabber", colored in purple
     * 
     * @param g2 the graphics context
     * @param x the x coordinate of the center of the grabber
     * @param y the y coordinate of the center of the grabber
     */
    public static void drawPurpleGrabber(Graphics2D g2, double x, double y)
    {
        Color oldColor = g2.getColor();
        g2.setColor(GrabberUtils.PURPLE);
        g2.fill(new Rectangle2D.Double(x - GrabberUtils.GRABBER_WIDTH / 2.0, y - GrabberUtils.GRABBER_WIDTH / 2.0, GrabberUtils.GRABBER_WIDTH, GrabberUtils.GRABBER_WIDTH));
        g2.setColor(oldColor);
    }

    /**
     * Draws a single "grabber", colored in purple
     * 
     * @param g2 the graphics context
     * @param p the grabber point location
     */
    public static void drawPurpleGrabber(Graphics2D g2, Point2D p) {
    	drawPurpleGrabber(g2, p.getX(), p.getY());
    }
    
    
    /**
     * Draws a single "grabber", colored in gray
     * 
     * @param g2 the graphics context
     * @param x the x coordinate of the center of the grabber
     * @param y the y coordinate of the center of the grabber
     */
    public static void drawGrayGrabber(Graphics2D g2, double x, double y)
    {
        Color oldColor = g2.getColor();
        g2.setColor(GrabberUtils.GRAY);
        g2.fill(new Rectangle2D.Double(x - GrabberUtils.GRABBER_WIDTH / 2.0, y - GrabberUtils.GRABBER_WIDTH / 2.0, GrabberUtils.GRABBER_WIDTH, GrabberUtils.GRABBER_WIDTH));
        g2.setColor(oldColor);
    }
    
    /**
     * Draws a single "grabber", colored in gray
     * 
     * @param g2 the graphics context
     * @param p the grabber point location
     */
    public static void drawGrayGrabber(Graphics2D g2, Point2D p) {
    	drawGrayGrabber(g2, p.getX(), p.getY());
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
        Color oldColor = g2.getColor();
        Stroke oldStroke = g2.getStroke();
        if (hovered)
        {
            drawHalo(g2, p, HANDLE_HALO_DIAMETER / zoom, PURPLE_HALO);
        }
        double size = (hovered ? HOVERED_HANDLE_SIZE : HANDLE_SIZE) / zoom;
        Rectangle2D square = new Rectangle2D.Double(p.getX() - size / 2, p.getY() - size / 2, size, size);
        g2.setColor(hovered ? PURPLE : Color.WHITE);
        g2.fill(square);
        g2.setColor(hovered ? Color.WHITE : PURPLE);
        g2.setStroke(new BasicStroke((float) (HANDLE_BORDER / zoom)));
        g2.draw(square);
        g2.setStroke(oldStroke);
        g2.setColor(oldColor);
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
        Color oldColor = g2.getColor();
        drawHalo(g2, p, HANDLE_HALO_DIAMETER / zoom, TEAL_HALO);
        g2.setColor(oldColor);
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
        Color oldColor = g2.getColor();
        Stroke oldStroke = g2.getStroke();
        if (hovered)
        {
            drawHalo(g2, p, HANDLE_HALO_DIAMETER / zoom, PURPLE_HALO);
        }
        double diameter = (hovered ? HOVERED_HANDLE_SIZE : HANDLE_SIZE) / zoom;
        Ellipse2D circle = new Ellipse2D.Double(p.getX() - diameter / 2, p.getY() - diameter / 2, diameter, diameter);
        boolean isFilled = selected || hovered;
        g2.setColor(isFilled ? PURPLE : Color.WHITE);
        g2.fill(circle);
        g2.setColor(isFilled ? Color.WHITE : PURPLE);
        g2.setStroke(new BasicStroke((float) (HANDLE_BORDER / zoom)));
        g2.draw(circle);
        g2.setStroke(oldStroke);
        g2.setColor(oldColor);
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
        Color oldColor = g2.getColor();
        Stroke oldStroke = g2.getStroke();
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
        g2.setColor(hovered ? PURPLE : Color.WHITE);
        g2.fill(bar);
        g2.setColor(hovered ? Color.WHITE : PURPLE);
        g2.setStroke(new BasicStroke((float) (HANDLE_BORDER / zoom)));
        g2.draw(bar);
        g2.setStroke(oldStroke);
        g2.setColor(oldColor);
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
        Color oldColor = g2.getColor();
        Stroke oldStroke = g2.getStroke();
        double discRadius = ROTATION_DISC_RADIUS / zoom;
        // The line stops at the disc
        double distance = anchor.distance(p);
        if (distance > discRadius)
        {
            double ratio = (distance - discRadius) / distance;
            Point2D end = new Point2D.Double(anchor.getX() + (p.getX() - anchor.getX()) * ratio,
                    anchor.getY() + (p.getY() - anchor.getY()) * ratio);
            g2.setColor(PURPLE);
            g2.setStroke(new BasicStroke((float) (1 / zoom), BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10,
                    new float[] { (float) (4 / zoom), (float) (3 / zoom) }, 0));
            g2.draw(new Line2D.Double(anchor, end));
        }
        if (hovered)
        {
            drawHalo(g2, p, HANDLE_HALO_DIAMETER / zoom, PURPLE_HALO);
        }
        g2.setColor(hovered ? PURPLE : Color.WHITE);
        g2.fill(new Ellipse2D.Double(p.getX() - discRadius, p.getY() - discRadius, 2 * discRadius, 2 * discRadius));
        // A circular arrow turning clockwise, open at the top right, its head at the top pointing right
        Color arrowColor = hovered ? Color.WHITE : PURPLE;
        double r = ROTATION_ARROW_RADIUS / zoom;
        double start = 30;
        double extent = -300;
        g2.setColor(arrowColor);
        g2.setStroke(new BasicStroke((float) (1.5 / zoom), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.draw(new Arc2D.Double(p.getX() - r, p.getY() - r, 2 * r, 2 * r, start, extent, Arc2D.OPEN));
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
        g2.fill(arrow);
        g2.setStroke(oldStroke);
        g2.setColor(oldColor);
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
        Color oldColor = g2.getColor();
        Stroke oldStroke = g2.getStroke();
        if (hovered)
        {
            drawHalo(g2, p, EDGE_END_HALO_DIAMETER / zoom,
                    new Color(handleColor.getRed(), handleColor.getGreen(), handleColor.getBlue(), 70));
        }
        Path2D diamond = createDiamond(p, (hovered ? HOVERED_EDGE_END_RADIUS : EDGE_END_RADIUS) / zoom);
        g2.setColor(hovered ? handleColor : Color.WHITE);
        g2.fill(diamond);
        g2.setColor(hovered ? Color.WHITE : handleColor);
        g2.setStroke(new BasicStroke((float) (EDGE_END_BORDER / zoom), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.draw(diamond);
        g2.setStroke(oldStroke);
        g2.setColor(oldColor);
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
        Color oldColor = g2.getColor();
        Stroke oldStroke = g2.getStroke();
        Path2D ring = createDiamond(p, EDGE_END_RADIUS / zoom);
        g2.setColor(new Color(255, 255, 255, 180));
        g2.fill(ring);
        g2.setColor(GRAY);
        g2.setStroke(new BasicStroke((float) (EDGE_END_BORDER / zoom), BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10,
                new float[] { (float) (3 / zoom), (float) (2 / zoom) }, 0));
        g2.draw(ring);
        g2.setStroke(oldStroke);
        g2.setColor(oldColor);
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
        Color oldColor = g2.getColor();
        Stroke oldStroke = g2.getStroke();
        if (hovered)
        {
            drawHalo(g2, p, HANDLE_HALO_DIAMETER / zoom, PURPLE_HALO);
        }
        double diameter = (hovered ? ADD_POINT_HANDLE_SIZE + 3 : ADD_POINT_HANDLE_SIZE) / zoom;
        Ellipse2D circle = new Ellipse2D.Double(p.getX() - diameter / 2, p.getY() - diameter / 2, diameter, diameter);
        g2.setColor(Color.WHITE);
        g2.fill(circle);
        g2.setColor(PURPLE);
        float border = (float) (HANDLE_BORDER / zoom);
        g2.setStroke(hovered ? new BasicStroke(border)
                : new BasicStroke(border, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10, new float[] { 2 / (float) zoom }, 0));
        g2.draw(circle);
        double arm = diameter / 4;
        g2.setStroke(new BasicStroke((float) (1.6 / zoom), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.draw(new Line2D.Double(p.getX() - arm, p.getY(), p.getX() + arm, p.getY()));
        g2.draw(new Line2D.Double(p.getX(), p.getY() - arm, p.getX(), p.getY() + arm));
        g2.setStroke(oldStroke);
        g2.setColor(oldColor);
    }

    /**
     * Draws the small button that removes the selected point of a line: a violet disc, as the pencil button, with a white trash
     * can; a little lighter and larger under the mouse. Its size is the same on screen whatever the zoom.
     *
     * @param g2 the diagram graphics (graph coordinates, scaled by the zoom)
     * @param p the center of the button
     * @param zoom the zoom factor of the editor
     * @param hovered true if the mouse is on it
     */
    public static void drawTrashButton(Graphics2D g2, Point2D p, double zoom, boolean hovered)
    {
        Color oldColor = g2.getColor();
        Stroke oldStroke = g2.getStroke();
        double u = 1 / zoom;
        double r = (hovered ? TRASH_BUTTON_RADIUS + 1.5 : TRASH_BUTTON_RADIUS) * u;
        double x = p.getX();
        double y = p.getY();
        g2.setColor(BUTTON_SHADOW);
        g2.fill(new Ellipse2D.Double(x - r, y - r + u, 2 * r, 2 * r));
        g2.setColor(hovered ? HOVERED_BUTTON_COLOR : BUTTON_COLOR);
        g2.fill(new Ellipse2D.Double(x - r, y - r, 2 * r, 2 * r));
        g2.setColor(Color.WHITE);
        g2.setStroke(new BasicStroke((float) (1.4 * u), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        // Lid and its handle
        g2.draw(new Line2D.Double(x - 4.5 * u, y - 3.5 * u, x + 4.5 * u, y - 3.5 * u));
        Path2D handle = new Path2D.Double();
        handle.moveTo(x - 1.6 * u, y - 3.5 * u);
        handle.lineTo(x - 1.6 * u, y - 5 * u);
        handle.lineTo(x + 1.6 * u, y - 5 * u);
        handle.lineTo(x + 1.6 * u, y - 3.5 * u);
        g2.draw(handle);
        // Can, narrower at its bottom, with two grooves
        Path2D can = new Path2D.Double();
        can.moveTo(x - 3.5 * u, y - 2 * u);
        can.lineTo(x - 2.8 * u, y + 5 * u);
        can.lineTo(x + 2.8 * u, y + 5 * u);
        can.lineTo(x + 3.5 * u, y - 2 * u);
        can.closePath();
        g2.draw(can);
        g2.draw(new Line2D.Double(x - 1.1 * u, y - 0.5 * u, x - 1 * u, y + 3.5 * u));
        g2.draw(new Line2D.Double(x + 1.1 * u, y - 0.5 * u, x + 1 * u, y + 3.5 * u));
        g2.setStroke(oldStroke);
        g2.setColor(oldColor);
    }

    private static void drawHalo(Graphics2D g2, Point2D p, double diameter, Color color)
    {
        g2.setColor(color);
        g2.fill(new Ellipse2D.Double(p.getX() - diameter / 2, p.getY() - diameter / 2, diameter, diameter));
    }

    /** Size on screen of a resize or transition point handle */
    private static final double HANDLE_SIZE = 8;

    /** Size on screen of a handle under the mouse */
    private static final double HOVERED_HANDLE_SIZE = 11;

    /** Diameter on screen of the halo of a handle under the mouse */
    private static final double HANDLE_HALO_DIAMETER = 26;

    private static final double ADD_POINT_HANDLE_SIZE = 12;

    /** Radius on screen of the trash button of a selected point */
    public static final double TRASH_BUTTON_RADIUS = 11;

    /** The color of the pencil button (EditButtonBehavior) */
    private static final Color BUTTON_COLOR = new Color(123, 79, 214);

    private static final Color HOVERED_BUTTON_COLOR = new Color(143, 103, 228);

    private static final Color BUTTON_SHADOW = new Color(0, 0, 0, 70);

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

    private static final Color TEAL   = new Color(0.0f, 0.6f, 0.5f);
    private static final Color PURPLE = new Color(0.7f, 0.4f, 0.7f);
    private static final Color GRAY = Color.GRAY.brighter();
    public static final int GRABBER_WIDTH = 5;

}
