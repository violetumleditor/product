package com.horstmann.violet.product.diagram.floorplan.building;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.geom.AffineTransform;
import java.awt.geom.Area;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;

/**
 * Draws a piece of furniture seen from above, in its own coordinates: x along its back, y away from the wall. Few lines and soft
 * colors, so that the walls and the dimensions stay what one reads first.
 */
final class FurnitureDrawing
{
    FurnitureDrawing(Graphics2D g2, FurnitureNode node)
    {
        this.g2 = g2;
        this.node = node;
        this.w = node.getWidth() / 2.0;
        this.d = node.getDepth();
    }

    /**
     * Draws it as the icon of its tool, within a square
     */
    void drawIcon(Rectangle2D square)
    {
        if (this.node.getKind() == FurnitureKind.KITCHEN && this.node.getStyle() == FurnitureStyle.STRAIGHT)
        {
            // Too narrow for a tool, a corner one tells more
            FurnitureNode corner = new FurnitureNode(FurnitureKind.KITCHEN);
            corner.setStyle(FurnitureStyle.CORNER_LEFT);
            if (square.getWidth() > 30)
            {
                new FurnitureDrawing(this.g2, corner).drawIcon(square);
                return;
            }
        }
        Rectangle2D box = this.node.getOwnShape().getBounds2D();
        double scale = Math.min(square.getWidth() / box.getWidth(), square.getHeight() / box.getHeight()) * 0.94;
        this.g2.translate(square.getCenterX(), square.getCenterY());
        this.g2.scale(scale, scale);
        this.g2.translate(-box.getCenterX(), -box.getCenterY());
        this.lineScale = 1.1 / scale;
        draw();
    }

    void draw()
    {
        switch (this.node.getKind())
        {
        case TABLE:
            drawTable();
            break;
        case SOFA:
            drawSofa();
            break;
        case BED:
            drawBed();
            break;
        case STORAGE:
            drawStorage();
            break;
        case DESK:
            drawDesk();
            break;
        case TELEVISION:
            drawTelevision();
            break;
        case FIREPLACE:
            drawFireplace();
            break;
        case KITCHEN:
            drawKitchen();
            break;
        case ISLAND:
            drawSeats();
            fill(round(-this.w, 0, 2 * this.w, this.d, 3), STONE);
            line(-this.w, this.d - 25, this.w, this.d - 25);
            break;
        case WASHING_MACHINE:
            drawWashingMachine();
            break;
        case BATHTUB:
            drawBathtub();
            break;
        case SHOWER:
            drawShower();
            break;
        case TOILET:
            drawToilet();
            break;
        case WASHBASIN:
            drawWashbasin();
            break;
        case CAR:
            drawCar();
            break;
        case TREE:
            drawTree();
            break;
        default:
            drawPool();
            break;
        }
    }

    private void drawTable()
    {
        drawSeats();
        if (this.node.getStyle() == FurnitureStyle.ROUND)
        {
            fill(new Ellipse2D.Double(-this.w, 0, 2 * this.w, this.d), WOOD);
            thin(new Ellipse2D.Double(-this.w + 6, 6, 2 * this.w - 12, this.d - 12));
            return;
        }
        fill(round(-this.w, 0, 2 * this.w, this.d, 6), WOOD);
        thin(round(-this.w + 6, 6, 2 * this.w - 12, this.d - 12, 4));
    }

    private void drawSeats()
    {
        for (FurnitureNode.Seat aSeat : this.node.getSeatPlaces())
        {
            drawChair(aSeat);
        }
    }

    private void drawChair(FurnitureNode.Seat seat)
    {
        AffineTransform saved = this.g2.getTransform();
        this.g2.transform(getSeatTransform(seat));
        fill(round(CHAIR_START, -21, CHAIR_DEPTH, 42, 9), SEAT);
        // Its back
        fill(round(CHAIR_START + CHAIR_DEPTH - 6, -20, 6, 40, 5), SEAT_BACK);
        this.g2.setTransform(saved);
    }

    /**
     * @return what a chair covers: it is pushed a little under the table
     */
    static Shape getSeatShape(FurnitureNode.Seat seat)
    {
        return getSeatTransform(seat).createTransformedShape(new Rectangle2D.Double(CHAIR_START, -21, CHAIR_DEPTH, 42));
    }

    private static AffineTransform getSeatTransform(FurnitureNode.Seat seat)
    {
        AffineTransform transform = AffineTransform.getTranslateInstance(seat.x(), seat.y());
        transform.rotate(seat.angle());
        return transform;
    }

    private void drawSofa()
    {
        FurnitureStyle style = this.node.getStyle();
        double arm = Math.min(18, this.w / 3);
        double back = 20;
        double seat = Math.min(this.node.getArmDepth(), this.d);
        Area shape = new Area(this.node.getOwnShape());
        this.g2.setStroke(stroke(1));
        boolean isLeft = style == FurnitureStyle.CORNER_LEFT;
        boolean isRight = style == FurnitureStyle.CORNER_RIGHT;
        if (!isLeft && !isRight || this.d <= seat)
        {
            fill(round(-this.w, 0, 2 * this.w, this.d, 14), FABRIC_DARK);
            drawCushions(-this.w + arm, back, 2 * this.w - 2 * arm, this.d - back - 3, false);
            return;
        }
        fill(shape, FABRIC_DARK);
        // The long side then the one coming forward
        double side = isLeft ? -this.w : this.w - seat;
        double start = isLeft ? side + seat : -this.w + arm;
        double end = isLeft ? this.w - arm : side;
        drawCushions(start, back, end - start, seat - back - 3, false);
        drawCushions(isLeft ? side + back : side + 3, back, seat - back - 3, this.d - back - 6, true);
    }

    /**
     * As many cushions as persons: about 65 cm each
     */
    private void drawCushions(double x, double y, double width, double depth, boolean isDown)
    {
        double length = isDown ? depth : width;
        int count = (int) Math.max(1, Math.round(length / 72));
        for (int i = 0; i < count; i++)
        {
            double from = length * i / count;
            double size = length / count;
            fill(isDown ? round(x, y + from + 0.5, width, size - 1, 9) : round(x + from + 0.5, y, size - 1, depth, 9), FABRIC);
        }
    }

    private void drawBed()
    {
        fill(round(-this.w, 0, 2 * this.w, this.d, 5), WOOD);
        fill(round(-this.w + 3, 7, 2 * this.w - 6, this.d - 10, 8), LINEN);
        boolean isDouble = 2 * this.w >= 120;
        double pillow = isDouble ? this.w - 14 : 2 * this.w - 24;
        for (int i = 0; i < (isDouble ? 2 : 1); i++)
        {
            fill(round(isDouble ? i == 0 ? -this.w + 9 : 5 : -this.w + 12, 13, pillow, 36, 12), Color.WHITE);
        }
        // The cover, folded back
        double top = Math.min(72, this.d / 2);
        fill(round(-this.w + 1.5, top, 2 * this.w - 3, this.d - top - 1, 8), COVER);
        fill(new Rectangle2D.Double(-this.w + 1.5, top, 2 * this.w - 3, 16), LINEN);
    }

    private void drawStorage()
    {
        fill(new Rectangle2D.Double(-this.w, 0, 2 * this.w, this.d), WOOD);
        if (this.node.getStyle() == FurnitureStyle.BOOKCASE)
        {
            // Books, seen by their top
            double x = -this.w + 4;
            int i = 0;
            while (x < this.w - 8)
            {
                double thickness = Math.min(new double[] { 5, 4, 6, 4, 7 }[i % 5], this.w - 4 - x);
                Color cover = new Color[] { FABRIC_DARK, COVER, SEAT, STONE_DARK }[i % 4];
                fill(new Rectangle2D.Double(x, 4, thickness, this.d - new double[] { 12, 8, 14, 10, 7 }[i % 5]), cover, 0.6);
                x += thickness;
                i++;
            }
            return;
        }
        int doors = (int) Math.max(1, Math.round(2 * this.w / 50));
        double front = this.d - 4;
        this.g2.setStroke(stroke(0.8));
        line(-this.w, front, this.w, front);
        for (int i = 1; i < doors; i++)
        {
            double x = -this.w + 2 * this.w * i / doors;
            line(x, this.node.getStyle() == FurnitureStyle.CHEST ? front : 0, x, this.d);
        }
        if (this.node.getStyle() == FurnitureStyle.WARDROBE)
        {
            // The rail and its hangers
            this.g2.setColor(SOFT_LINE);
            line(-this.w + 5, front / 2, this.w - 5, front / 2);
            for (double x = -this.w + 12; x < this.w - 8; x += 9)
            {
                line(x - 2, front / 2 - 16, x + 2, front / 2 + 16);
            }
            this.g2.setColor(PlanDrawing.INK);
        }
    }

    private void drawDesk()
    {
        this.node.getSeatPlaces().forEach(this::drawChair);
        fill(round(-this.w, 0, 2 * this.w, this.d, 3), WOOD);
        // Screen, keyboard and sheet
        fill(round(-28, 12, 56, 5, 3), STONE_DARK);
        fill(round(-20, 32, 40, 13, 3), Color.WHITE, 0.8);
        if (this.w > 55)
        {
            thin(new Rectangle2D.Double(this.w - 30, 20, 20, 28));
        }
    }

    private void drawTelevision()
    {
        fill(round(-this.w, 0, 2 * this.w, this.d, 3), WOOD);
        double half = Math.min(this.w - 8, 62);
        fill(round(-half, this.d * 0.42, 2 * half, 6, 3), STONE_DARK);
        thin(new Rectangle2D.Double(-14, this.d * 0.42 - 6, 28, 6));
    }

    private void drawFireplace()
    {
        if (this.node.getStyle() == FurnitureStyle.HEARTH)
        {
            fill(new Rectangle2D.Double(-this.w, 0, 2 * this.w, this.d), STONE);
            double inset = Math.min(18, this.w / 3);
            Path2D hearth = polygon(-this.w + inset, this.d, -this.w + inset + 8, 12, this.w - inset - 8, 12, this.w - inset, this.d);
            fill(hearth, STONE_DARK);
            drawFlame(0, this.d * 0.55);
            return;
        }
        // The plate below the stove, its pipe behind
        fill(round(-this.w, 0, 2 * this.w, this.d, 4), GLASS_PLATE);
        double half = this.w * 0.58;
        fill(round(-half, this.d * 0.24, 2 * half, this.d * 0.56, 8), STONE_DARK);
        fill(new Ellipse2D.Double(-8, this.d * 0.28, 16, 16), STONE);
        drawFlame(0, this.d * 0.66);
    }

    private void drawFlame(double x, double y)
    {
        Path2D flame = new Path2D.Double();
        flame.moveTo(x, y - 13);
        flame.curveTo(x + 5, y - 6, x + 9, y - 3, x + 6, y + 4);
        flame.curveTo(x + 4, y + 9, x - 4, y + 9, x - 6, y + 4);
        flame.curveTo(x - 9, y - 2, x - 2, y - 5, x, y - 13);
        fill(flame, FLAME, 0.7);
    }

    /**
     * The refrigerator at one end, the sink and the cooktop with some worktop beside each
     */
    private void drawKitchen()
    {
        FurnitureStyle style = this.node.getStyle();
        fill(this.node.getOwnShape(), STONE);
        double depth = Math.min(this.node.getArmDepth(), this.d);
        boolean isLeft = style == FurnitureStyle.CORNER_LEFT || style == FurnitureStyle.U_SHAPED;
        boolean isRight = style == FurnitureStyle.CORNER_RIGHT || style == FurnitureStyle.U_SHAPED;
        boolean hasReturn = this.d - depth >= 60;
        double from = -this.w + (isLeft ? depth : 0);
        double to = this.w - (isRight ? depth : 0);
        if (!hasReturn || !isLeft && !isRight)
        {
            if (to - from >= 230)
            {
                drawRefrigerator(-this.w, 0, depth);
                from = -this.w + 60;
            }
            double length = to - from;
            if (length < 130)
            {
                drawSink(from + length / 2, depth, length);
                return;
            }
            drawSink(from + length * 0.3, depth, length / 2);
            drawCooktop(to - Math.max(length * 0.25, 35), depth / 2);
            return;
        }
        // The sink on the long side, the cooktop on a side coming forward, the refrigerator at its end
        drawSink((from + to) / 2, depth, to - from);
        double cooktopX = isLeft ? -this.w + depth / 2 : this.w - depth / 2;
        double free = this.d - depth;
        double end = this.d;
        boolean isTwice = isLeft && isRight;
        if (isTwice || free >= 140)
        {
            drawRefrigerator(isTwice ? this.w - depth : isLeft ? -this.w : this.w - depth, this.d - 60, depth);
            end = isTwice ? this.d : this.d - 60;
        }
        drawCooktop(cooktopX, (depth + end) / 2);
    }

    private void drawRefrigerator(double x, double y, double depth)
    {
        fill(round(x, y, 60, Math.min(60, depth), 4), Color.WHITE);
        thin(new Line2D.Double(x + 30, y + 14, x + 30, y + 46));
        thin(new Line2D.Double(x + 16, y + 22, x + 44, y + 38));
        thin(new Line2D.Double(x + 16, y + 38, x + 44, y + 22));
    }

    private void drawSink(double x, double depth, double room)
    {
        boolean isLarge = room >= 110;
        double half = isLarge ? 48 : 26;
        fill(round(x - half, depth * 0.17, 2 * half, depth * 0.68, 6), Color.WHITE);
        fill(round(x - half + 5, depth * 0.27, 40, depth * 0.48, 9), WATER);
        dot(x - half + 25, depth * 0.51, 2.4);
        for (int i = 0; isLarge && i < 5; i++)
        {
            thin(new Line2D.Double(x + 4 + i * 9, depth * 0.28, x + 4 + i * 9, depth * 0.74));
        }
        // The tap
        line(x - half + 25, depth * 0.2, x - half + 25, depth * 0.38);
    }

    private void drawCooktop(double x, double y)
    {
        fill(round(x - 29, y - 26, 58, 52, 5), STONE_DARK);
        for (int i = 0; i < 4; i++)
        {
            double r = i == 0 || i == 3 ? 10 : 7.5;
            double cx = x + (i % 2 == 0 ? -13.5 : 13.5);
            double cy = y + (i < 2 ? -12 : 12);
            this.g2.setColor(Color.WHITE);
            this.g2.setStroke(stroke(1.2));
            this.g2.draw(new Ellipse2D.Double(cx - r, cy - r, 2 * r, 2 * r));
        }
        this.g2.setColor(PlanDrawing.INK);
    }

    private void drawWashingMachine()
    {
        fill(round(-this.w, 0, 2 * this.w, this.d, 4), Color.WHITE);
        line(-this.w, 13, this.w, 13);
        dot(-this.w + 10, 6.5, 2.5);
        double r = Math.min(this.w - 8, (this.d - 17) / 2);
        double y = 13 + (this.d - 13) / 2;
        fill(new Ellipse2D.Double(-r, y - r, 2 * r, 2 * r), CERAMIC);
        fill(new Ellipse2D.Double(-r * 0.68, y - r * 0.68, r * 1.36, r * 1.36), WATER);
    }

    private void drawBathtub()
    {
        fill(round(-this.w, 0, 2 * this.w, this.d, 6), Color.WHITE);
        double inset = 7;
        fill(round(-this.w + inset, inset, 2 * this.w - 2 * inset, this.d - 2 * inset, this.d * 0.62), WATER);
        dot(-this.w + 28, this.d / 2, 3);
        line(-this.w + 2, this.d / 2, -this.w + 15, this.d / 2);
    }

    private void drawShower()
    {
        fill(round(-this.w, 0, 2 * this.w, this.d, 3), CERAMIC);
        thin(new Line2D.Double(-this.w, 0, this.w, this.d));
        thin(new Line2D.Double(this.w, 0, -this.w, this.d));
        fill(new Ellipse2D.Double(-6, this.d / 2 - 6, 12, 12), Color.WHITE);
        // The head, against the wall, and the screen of glass
        fill(new Ellipse2D.Double(-this.w + 9, 7, 20, 20), WATER);
        fill(new Rectangle2D.Double(-this.w, this.d - 3, 2 * this.w * 0.6, 3), RoofElementNode.GLASS);
    }

    private void drawToilet()
    {
        double tank = Math.min(20, this.d * 0.3);
        double half = Math.min(this.w, 19);
        fill(round(-half, tank - 4, 2 * half, this.d - tank + 4, 2 * half), Color.WHITE);
        fill(round(-half + 5, tank + 5, 2 * half - 10, this.d - tank - 11, 2 * half - 10), WATER);
        fill(round(-this.w, 0, 2 * this.w, tank, 5), CERAMIC);
        fill(new Ellipse2D.Double(-3.5, tank / 2 - 3.5, 7, 7), Color.WHITE, 0.8);
    }

    private void drawWashbasin()
    {
        fill(round(-this.w, 0, 2 * this.w, this.d, 4), WOOD);
        int basins = 2 * this.w >= 110 ? 2 : 1;
        double width = Math.min(2 * this.w / basins - 12, 54);
        for (int i = 0; i < basins; i++)
        {
            double x = basins == 1 ? 0 : (i == 0 ? -0.5 : 0.5) * this.w;
            fill(round(x - width / 2, this.d * 0.24, width, this.d * 0.66, this.d * 0.5), Color.WHITE);
            fill(round(x - width / 2 + 4, this.d * 0.24 + 4, width - 8, this.d * 0.66 - 8, this.d * 0.4), WATER);
            dot(x, this.d * 0.57, 1.8);
            line(x, this.d * 0.1, x, this.d * 0.36);
        }
    }

    private void drawCar()
    {
        double l = this.d;
        // Mirrors, then the body, narrower at both ends
        fill(round(-this.w, l * 0.3, 2 * this.w, 9, 6), FABRIC_DARK);
        double side = this.w * 0.93;
        Path2D body = new Path2D.Double();
        body.moveTo(-side * 0.62, 0);
        body.lineTo(side * 0.62, 0);
        body.curveTo(side * 0.95, 4, side, l * 0.08, side, l * 0.18);
        body.lineTo(side, l * 0.88);
        body.curveTo(side, l * 0.97, side * 0.9, l, side * 0.7, l);
        body.lineTo(-side * 0.7, l);
        body.curveTo(-side * 0.9, l, -side, l * 0.97, -side, l * 0.88);
        body.lineTo(-side, l * 0.18);
        body.curveTo(-side, l * 0.08, -side * 0.95, 4, -side * 0.62, 0);
        body.closePath();
        fill(body, FABRIC);
        fill(polygon(-side * 0.8, l * 0.29, side * 0.8, l * 0.29, side * 0.7, l * 0.4, -side * 0.7, l * 0.4), RoofElementNode.GLASS);
        fill(polygon(-side * 0.7, l * 0.8, side * 0.7, l * 0.8, side * 0.78, l * 0.89, -side * 0.78, l * 0.89), RoofElementNode.GLASS);
        for (int i = -1; i <= 1; i += 2)
        {
            fill(polygon(i * side * 0.92, l * 0.33, i * side * 0.8, l * 0.42, i * side * 0.8, l * 0.78, i * side * 0.92, l * 0.84),
                    RoofElementNode.GLASS);
            fill(new Ellipse2D.Double(i * side * 0.72 - 10, l * 0.02, 20, 11), Color.WHITE, 0.8);
        }
        thin(new Line2D.Double(-side * 0.5, l * 0.05, -side * 0.62, l * 0.26));
        thin(new Line2D.Double(side * 0.5, l * 0.05, side * 0.62, l * 0.26));
    }

    /**
     * A crown of leaves with a wavy edge
     */
    private void drawTree()
    {
        if (this.node.getStyle() == FurnitureStyle.HEDGE)
        {
            fill(round(-this.w, 0, 2 * this.w, this.d, 30), LEAVES);
            this.g2.setColor(LEAVES_DARK);
            int tufts = (int) Math.max(1, Math.round(2 * this.w / 60));
            for (int i = 0; i < tufts; i++)
            {
                double x = -this.w + (i + 0.5) * 2 * this.w / tufts;
                line(x - 12, this.d * 0.62, x, this.d * 0.34);
                line(x, this.d * 0.34, x + 12, this.d * 0.62);
            }
            return;
        }
        if (this.node.getStyle() == FurnitureStyle.CONIFER)
        {
            drawConifer();
            return;
        }
        Path2D crown = new Path2D.Double();
        int waves = 11;
        double rx = this.w;
        double ry = this.d / 2;
        for (int i = 0; i < waves; i++)
        {
            double from = 2 * Math.PI * i / waves;
            double to = 2 * Math.PI * (i + 1) / waves;
            double middle = (from + to) / 2;
            if (i == 0)
            {
                crown.moveTo(rx * 0.88, ry);
            }
            crown.quadTo(rx * 1.09 * Math.cos(middle), ry + ry * 1.09 * Math.sin(middle), rx * 0.88 * Math.cos(to), ry + ry * 0.88 * Math.sin(to));
        }
        crown.closePath();
        fill(crown, LEAVES);
        this.g2.setColor(LEAVES_DARK);
        for (int i = 0; i < 7; i++)
        {
            double angle = 2 * Math.PI * i / 7;
            line(rx * 0.12 * Math.cos(angle), ry + ry * 0.12 * Math.sin(angle), rx * 0.6 * Math.cos(angle), ry + ry * 0.6 * Math.sin(angle));
        }
        this.g2.setColor(PlanDrawing.INK);
        fill(new Ellipse2D.Double(-rx * 0.07, ry * 0.93, rx * 0.14, ry * 0.14), WOOD);
    }

    private void drawConifer()
    {
        int points = 14;
        double ry = this.d / 2;
        Path2D star = new Path2D.Double();
        for (int i = 0; i < 2 * points; i++)
        {
            double angle = Math.PI * i / points;
            double share = i % 2 == 0 ? 1 : 0.76;
            if (i == 0)
            {
                star.moveTo(this.w, ry);
            }
            star.lineTo(this.w * share * Math.cos(angle), ry + ry * share * Math.sin(angle));
        }
        star.closePath();
        fill(star, NEEDLES);
        this.g2.setColor(NEEDLES_DARK);
        for (int i = 0; i < points; i++)
        {
            double angle = 2 * Math.PI * i / points;
            line(0, ry, this.w * 0.8 * Math.cos(angle), ry + ry * 0.8 * Math.sin(angle));
        }
        this.g2.setColor(LINE);
    }

    private void drawPool()
    {
        fill(round(-this.w, 0, 2 * this.w, this.d, 12), CERAMIC);
        double rim = 30;
        double inside = 2 * this.w - 2 * rim;
        fill(round(-this.w + rim, rim, inside, this.d - 2 * rim, 8), WATER);
        // Its steps at one end
        for (int i = 1; i <= 3; i++)
        {
            thin(new Line2D.Double(-this.w + rim + i * 28, rim, -this.w + rim + i * 28, this.d - rim));
        }
        this.g2.setColor(Color.WHITE);
        this.g2.setStroke(stroke(2));
        for (int i = 0; i < 3; i++)
        {
            double x = -this.w + rim + inside * (0.38 + 0.18 * i);
            double y = this.d * (0.35 + 0.15 * i);
            Path2D wave = new Path2D.Double();
            wave.moveTo(x, y);
            wave.curveTo(x + 14, y - 12, x + 22, y - 12, x + 36, y);
            wave.curveTo(x + 50, y + 12, x + 58, y + 12, x + 72, y);
            this.g2.draw(wave);
        }
        this.g2.setColor(PlanDrawing.INK);
    }

    // Pencil

    private void fill(Shape shape, Color color)
    {
        fill(shape, color, 1);
    }

    private void fill(Shape shape, Color color, double line)
    {
        Color chosen = this.node.getChosenColor();
        boolean isMain = color == WOOD || color == FABRIC || color == COVER || color == STONE;
        this.g2.setColor(chosen != null && isMain ? chosen : color);
        this.g2.fill(shape);
        this.g2.setColor(LINE);
        this.g2.setStroke(stroke(line));
        this.g2.draw(shape);
        this.g2.setStroke(stroke(1));
    }

    private void thin(Shape shape)
    {
        this.g2.setColor(SOFT_LINE);
        this.g2.setStroke(stroke(0.7));
        this.g2.draw(shape);
        this.g2.setColor(LINE);
        this.g2.setStroke(stroke(1));
    }

    private void line(double x1, double y1, double x2, double y2)
    {
        this.g2.draw(new Line2D.Double(x1, y1, x2, y2));
    }

    private void dot(double x, double y, double radius)
    {
        this.g2.setColor(LINE);
        this.g2.fill(new Ellipse2D.Double(x - radius, y - radius, 2 * radius, 2 * radius));
    }

    private BasicStroke stroke(double width)
    {
        return new BasicStroke((float) (width * this.lineScale), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND);
    }

    private Shape round(double x, double y, double width, double height, double arc)
    {
        double diameter = Math.min(arc, Math.min(width, height));
        return new RoundRectangle2D.Double(x, y, Math.max(0, width), Math.max(0, height), diameter, diameter);
    }

    private Path2D polygon(double... points)
    {
        Path2D path = new Path2D.Double();
        path.moveTo(points[0], points[1]);
        for (int i = 2; i < points.length; i += 2)
        {
            path.lineTo(points[i], points[i + 1]);
        }
        path.closePath();
        return path;
    }

    private final Graphics2D g2;

    private final FurnitureNode node;

    /** Half its width */
    private final double w;

    private final double d;

    private double lineScale = 1;

    /** A chair starts below the table */
    private static final double CHAIR_START = -14;

    private static final double CHAIR_DEPTH = 46;

    private static final Color LINE = new Color(0x55534E);
    private static final Color SOFT_LINE = new Color(0xA9A59B);
    private static final Color WOOD = new Color(0xEBD9BF);
    private static final Color SEAT = new Color(0xE3E7EE);
    private static final Color SEAT_BACK = new Color(0xB9C1CF);
    private static final Color FABRIC = new Color(0xDDE2EC);
    private static final Color FABRIC_DARK = new Color(0xBCC5D6);
    private static final Color LINEN = new Color(0xF8F6F1);
    private static final Color COVER = new Color(0xD5DDEB);
    private static final Color STONE = new Color(0xEDEBE6);
    private static final Color STONE_DARK = new Color(0x6E6C68);
    private static final Color CERAMIC = new Color(0xF0F3F5);
    private static final Color WATER = new Color(0xD3E8F3);
    private static final Color GLASS_PLATE = new Color(0xE9EDF0);
    private static final Color FLAME = new Color(0xF2A65A);
    private static final Color LEAVES = new Color(0xD3E6C8);
    private static final Color NEEDLES = new Color(0xBDD6BE);

    private static final Color NEEDLES_DARK = new Color(0x7FA387);

    private static final Color LEAVES_DARK = new Color(0x8DB27C);
}
