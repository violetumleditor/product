package com.horstmann.violet.product.diagram.floorplan.building;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.Stroke;
import java.awt.geom.AffineTransform;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;

/**
 * The icons of the building tools: things as anyone sees them (a door, a window face on) rather than their sign on a plan, drawn in
 * a square of 40 units with few and thick lines, as they are shown small
 */
final class PlanToolIcons
{
    PlanToolIcons(Graphics2D g2)
    {
        this.g2 = g2;
    }

    void drawOpening(OpeningKind kind, Point2D location)
    {
        begin(location);
        switch (kind)
        {
        case WINDOW:
            box(6, 6, 28, 25, Color.WHITE);
            box(9.5, 9.5, 9, 18, RoofElementNode.GLASS);
            box(21.5, 9.5, 9, 18, RoofElementNode.GLASS);
            line(3, 34, 37, 34);
            break;
        case FRENCH_WINDOW:
            box(8, 3, 24, 34, Color.WHITE);
            box(11, 6, 7.5, 21, RoofElementNode.GLASS);
            box(21.5, 6, 7.5, 21, RoofElementNode.GLASS);
            line(20, 3, 20, 37);
            line(3, 37, 37, 37);
            break;
        case SLIDING_BAY:
            box(2, 6, 36, 29, RoofElementNode.GLASS);
            line(20, 6, 20, 35);
            line(7, 20.5, 15, 20.5);
            line(7, 20.5, 10, 17.5);
            line(7, 20.5, 10, 23.5);
            line(33, 20.5, 25, 20.5);
            line(33, 20.5, 30, 17.5);
            line(33, 20.5, 30, 23.5);
            break;
        case ENTRY_DOOR:
            box(9, 3, 22, 32, WOOD);
            box(13, 7, 14, 9, RoofElementNode.GLASS);
            dot(26.5, 21.5);
            box(5, 35, 30, 3, PlanDrawing.CONCRETE);
            break;
        case DOORWAY:
            // A hole in a wall
            box(3, 3, 34, 34, PlanDrawing.CONCRETE);
            box(12, 11, 16, 26, Color.WHITE);
            break;
        case PORTHOLE:
            shape(new Ellipse2D.Double(4, 4, 32, 32), Color.WHITE);
            shape(new Ellipse2D.Double(9, 9, 22, 22), RoofElementNode.GLASS);
            line(20, 9, 20, 31);
            line(9, 20, 31, 20);
            break;
        case GARAGE_DOOR:
            Path2D.Double garage = new Path2D.Double();
            garage.moveTo(3, 37);
            garage.lineTo(3, 14);
            garage.lineTo(20, 4);
            garage.lineTo(37, 14);
            garage.lineTo(37, 37);
            garage.closePath();
            shape(garage, Color.WHITE);
            box(8, 18, 24, 19, PlanDrawing.CONCRETE);
            line(8, 24.3, 32, 24.3);
            line(8, 30.6, 32, 30.6);
            break;
        default:
            // Ajar, unlike the entry door
            box(8, 3, 24, 34, Color.WHITE);
            Path2D.Double leaf = new Path2D.Double();
            leaf.moveTo(8, 3);
            leaf.lineTo(25, 7);
            leaf.lineTo(25, 39);
            leaf.lineTo(8, 37);
            leaf.closePath();
            shape(leaf, WOOD);
            dot(21, 22.5);
        }
        end();
    }

    /**
     * A corner of walls seen from above, the thinner the lighter the wall
     */
    void drawWall(WallKind kind, Point2D location)
    {
        begin(location);
        double thickness = kind == WallKind.EXTERIOR ? 15 : kind == WallKind.INTERIOR ? 11 : 4.5;
        Shape wall = createCorner(4, 4, thickness);
        if (kind == WallKind.PARTITION)
        {
            this.g2.setColor(PlanDrawing.PARTITION);
            this.g2.fill(wall);
            end();
            return;
        }
        shape(wall, Color.WHITE);
        Shape blocks = createCorner(4, 4, kind == WallKind.EXTERIOR ? 9 : thickness);
        if (kind == WallKind.EXTERIOR)
        {
            shape(wall, INSULATION);
            shape(blocks, Color.WHITE);
        }
        PlanDrawing.hatch(this.g2, blocks, 6, PlanDrawing.INK, 1.1f);
        this.g2.draw(wall);
        end();
    }

    private Shape createCorner(double x, double y, double thickness)
    {
        Path2D.Double corner = new Path2D.Double();
        corner.moveTo(x, 37);
        corner.lineTo(x, y);
        corner.lineTo(37, y);
        corner.lineTo(37, y + thickness);
        corner.lineTo(x + thickness, y + thickness);
        corner.lineTo(x + thickness, 37);
        corner.closePath();
        return corner;
    }

    /**
     * A room told by its surface
     */
    void drawRoom(Point2D location)
    {
        begin(location);
        shape(new Rectangle2D.Double(3, 5, 34, 30), ROOM);
        PlanDrawing.drawText(this.g2, "m²", 17, true, new Point2D.Double(20, 20), 0, PlanDrawing.INK);
        end();
    }

    /**
     * Steps seen from the side
     */
    void drawStairs(Point2D location)
    {
        begin(location);
        Path2D.Double steps = new Path2D.Double();
        steps.moveTo(3, 36);
        for (int i = 0; i < 4; i++)
        {
            steps.lineTo(3 + 8.5 * i, 28.5 - 7.5 * i);
            steps.lineTo(3 + 8.5 * (i + 1), 28.5 - 7.5 * i);
        }
        steps.lineTo(37, 36);
        steps.closePath();
        shape(steps, WOOD);
        end();
    }

    /**
     * A slab and its guard rail, before a facade
     */
    void drawPlatform(Point2D location)
    {
        begin(location);
        box(2, 3, 8, 34, Color.WHITE);
        box(10, 27, 28, 5, PlanDrawing.CONCRETE);
        line(10, 13, 37, 13);
        for (double x = 15; x < 38; x += 5.5)
        {
            line(x, 13, x, 27);
        }
        end();
    }

    /**
     * A flat roof on its post, before a facade
     */
    /**
     * A house on its plot
     */
    void drawPlot(Point2D location)
    {
        begin(location);
        this.g2.setColor(GRASS);
        Rectangle2D plot = new Rectangle2D.Double(3, 3, 34, 34);
        this.g2.fill(plot);
        this.g2.setColor(PlotNode.BOUNDARY);
        this.g2.setStroke(new BasicStroke(2f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10, new float[] { 7, 3 }, 0));
        this.g2.draw(plot);
        this.g2.setStroke(new BasicStroke(1.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        Path2D.Double house = new Path2D.Double();
        house.moveTo(11, 30);
        house.lineTo(11, 18);
        house.lineTo(20, 10);
        house.lineTo(29, 18);
        house.lineTo(29, 30);
        house.closePath();
        shape(house, Color.WHITE);
        end();
    }

    /**
     * Panels upon a low wall
     */
    void drawFence(Point2D location)
    {
        begin(location);
        for (double x = 9; x < 34; x += 4.4)
        {
            line(x, 9, x, 26);
        }
        line(5, 13, 35, 13);
        box(3, 6, 3.5, 20, PlanDrawing.CONCRETE);
        box(33.5, 6, 3.5, 20, PlanDrawing.CONCRETE);
        box(3, 26, 34, 8, Color.WHITE);
        end();
    }

    /**
     * A slope with a level told on it
     */
    void drawGroundLevel(Point2D location)
    {
        begin(location);
        Path2D.Double slope = new Path2D.Double();
        slope.moveTo(3, 36);
        slope.lineTo(3, 32);
        slope.lineTo(22, 25);
        slope.lineTo(37, 15);
        slope.lineTo(37, 36);
        slope.closePath();
        shape(slope, new Color(0xE6D9C0));
        Path2D.Double mark = new Path2D.Double();
        mark.moveTo(22, 24);
        mark.lineTo(16, 13);
        mark.lineTo(28, 13);
        mark.closePath();
        shape(mark, GroundLevelNode.COLOR);
        line(16, 8, 28, 8);
        line(22, 3, 22, 13);
        end();
    }

    /**
     * A drop of rain above a pit
     */
    void drawSoakaway(Point2D location)
    {
        begin(location);
        Path2D.Double drop = new Path2D.Double();
        drop.moveTo(20, 3);
        drop.curveTo(24, 9, 26, 11, 26, 14);
        drop.curveTo(26, 21, 14, 21, 14, 14);
        drop.curveTo(14, 11, 16, 9, 20, 3);
        drop.closePath();
        shape(drop, SoakawayNode.WATER);
        line(3, 22, 9, 22);
        line(31, 22, 37, 22);
        box(9, 22, 22, 15, SoakawayNode.WATER);
        line(15, 27, 15, 32);
        line(20, 27, 20, 32);
        line(25, 27, 25, 32);
        end();
    }

    void drawParking(Point2D location)
    {
        begin(location);
        shape(new RoundRectangle2D.Double(4, 4, 32, 32, 8, 8), new Color(0x4F78B8));
        PlanDrawing.drawText(this.g2, "P", 25, true, new Point2D.Double(20.5, 20), 0, Color.WHITE);
        end();
    }

    /**
     * A way going up to a garage door
     */
    void drawDriveway(Point2D location)
    {
        begin(location);
        box(7, 3, 26, 13, Color.WHITE);
        box(12, 7, 16, 9, PlanDrawing.CONCRETE);
        line(12, 11.5, 28, 11.5);
        Path2D.Double way = new Path2D.Double();
        way.moveTo(12, 16);
        way.lineTo(28, 16);
        way.lineTo(36, 37);
        way.lineTo(4, 37);
        way.closePath();
        shape(way, DrivewaySurface.GRAVEL.getColor());
        line(20, 33, 20, 22);
        line(16.5, 25.5, 20, 22);
        line(23.5, 25.5, 20, 22);
        end();
    }

    void drawCanopy(Point2D location)
    {
        begin(location);
        box(2, 3, 8, 34, Color.WHITE);
        box(10, 9, 28, 5, PlanDrawing.CONCRETE);
        box(32, 14, 3.5, 23, PlanDrawing.CONCRETE);
        end();
    }

    /**
     * A floor with a hole, its guard rail and what lies below
     */
    void drawVoid(Point2D location)
    {
        begin(location);
        box(2, 3, 5, 34, Color.WHITE);
        box(33, 3, 5, 34, Color.WHITE);
        box(7, 18, 8, 4, PlanDrawing.CONCRETE);
        line(15, 8, 15, 18);
        line(10, 8, 15, 8);
        line(10, 8, 10, 18);
        this.g2.setStroke(new BasicStroke(1.4f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND, 10, new float[] { 3, 2.5f }, 0));
        line(24, 9, 24, 32);
        this.g2.setStroke(new BasicStroke(1.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        line(21, 9, 24, 5.5);
        line(27, 9, 24, 5.5);
        line(21, 31.5, 24, 35);
        line(27, 31.5, 24, 35);
        end();
    }

    void drawCloset(Point2D location)
    {
        begin(location);
        box(5, 4, 30, 32, Color.WHITE);
        line(20, 4, 20, 36);
        line(16.5, 17, 16.5, 23);
        line(23.5, 17, 23.5, 23);
        end();
    }

    /**
     * A post carrying a beam
     */
    void drawPost(Point2D location)
    {
        begin(location);
        box(3, 4, 34, 6, PlanDrawing.CONCRETE);
        box(15, 10, 10, 24, Color.WHITE);
        box(11, 34, 18, 3, PlanDrawing.CONCRETE);
        end();
    }

    /**
     * A beam lying on two walls
     */
    void drawBeam(Point2D location)
    {
        begin(location);
        box(3, 18, 7, 19, PlanDrawing.CONCRETE);
        box(30, 18, 7, 19, PlanDrawing.CONCRETE);
        box(3, 8, 34, 10, WOOD);
        end();
    }

    void drawDimension(Point2D location)
    {
        begin(location);
        PlanDrawing.drawText(this.g2, "2,50", 15, true, new Point2D.Double(20, 12), 0, PlanDrawing.INK);
        line(2, 27, 38, 27);
        this.g2.setStroke(new BasicStroke(2.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        line(3, 31, 9, 23);
        line(31, 31, 37, 23);
        end();
    }

    void drawTable(Point2D location)
    {
        begin(location);
        box(4, 5, 32, 30, Color.WHITE);
        this.g2.setColor(ROOM);
        this.g2.fill(new Rectangle2D.Double(4.8, 5.8, 30.4, 7));
        this.g2.setColor(PlanDrawing.INK);
        for (double y : new double[] { 13, 20.3, 27.6 })
        {
            line(4, y, 36, y);
        }
        line(23, 13, 23, 35);
        end();
    }

    private void begin(Point2D location)
    {
        this.oldTransform = this.g2.getTransform();
        this.oldColor = this.g2.getColor();
        this.oldStroke = this.g2.getStroke();
        this.g2.translate(location.getX(), location.getY());
        this.g2.setStroke(new BasicStroke(1.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        this.g2.setColor(PlanDrawing.INK);
    }

    private void end()
    {
        this.g2.setTransform(this.oldTransform);
        this.g2.setColor(this.oldColor);
        this.g2.setStroke(this.oldStroke);
    }

    private void box(double x, double y, double width, double height, Color fill)
    {
        shape(new RoundRectangle2D.Double(x, y, width, height, 1.5, 1.5), fill);
    }

    private void shape(Shape shape, Color fill)
    {
        this.g2.setColor(fill);
        this.g2.fill(shape);
        this.g2.setColor(PlanDrawing.INK);
        this.g2.draw(shape);
    }

    private void line(double x1, double y1, double x2, double y2)
    {
        this.g2.draw(new Line2D.Double(x1, y1, x2, y2));
    }

    private void dot(double x, double y)
    {
        this.g2.fill(new Ellipse2D.Double(x - 1.7, y - 1.7, 3.4, 3.4));
    }

    private final Graphics2D g2;

    private AffineTransform oldTransform;

    private Color oldColor;

    private Stroke oldStroke;

    private static final Color WOOD = new Color(0xE2BE94);

    private static final Color INSULATION = new Color(0xF0D96A);

    private static final Color GRASS = new Color(0xDCEBCB);

    private static final Color ROOM = new Color(0xDDD3F5);
}
