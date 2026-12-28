package com.horstmann.violet.product.diagram.floorplan.building;

import java.awt.geom.AffineTransform;
import java.awt.geom.Area;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.TreeSet;

import com.horstmann.violet.product.diagram.abstracts.node.INode;

/**
 * Finds the outline of the roof laid at a point of a building: the walls around the point if they make a simple shape, whatever its
 * angles, else the largest rectangle they hold there (the main part of an L, then its wing, which goes on to the ridge of the roof
 * it meets). Once the walls have their roof, the next one is a gable on the nearest side of it: the facade rises in a triangle,
 * under two slopes going into this roof.
 */
final class RoofFitter
{
    RoofFitter(IBuilding building, RoofNode fitted)
    {
        this.building = building;
        this.fitted = fitted;
    }

    /**
     * @return the corners of the roof, clockwise on the screen; null if there is no wall around the point
     */
    List<Point2D> fit(Point2D point)
    {
        List<PlanLevel> levels = new ArrayList<PlanLevel>(this.building.getLevels());
        levels.remove(this.building.getAttic());
        for (int i = levels.size() - 1; i >= 0; i--)
        {
            // Beside the levels above, not under them: the garage next to the house
            Area free = levels.get(i).getFootprint();
            Area whole = new Area(free);
            for (int j = i + 1; j < levels.size(); j++)
            {
                free.subtract(levels.get(j).getFootprint());
            }
            if (PlanDrawing.getSurface(free) > PlanDrawing.getSurface(whole) * (1 - SMALL_STOREY))
            {
                free = whole; // a tower, a room upstairs: the main roof goes around it
            }
            for (List<Point2D> aLoop : PlanGeometry.getLoops(free))
            {
                if (PlanGeometry.toPath(aLoop).contains(point))
                {
                    List<Point2D> corners = simplify(aLoop);
                    List<Point2D> outline = !PlanGeometry.isConvex(corners) ? fitRectangle(corners, point)
                            : this.fitted.isMakingGables() && isUnderAnotherRoof(PlanDrawing.getSurface(PlanGeometry.toArea(corners))) ? null : corners;
                    outline = outline == null ? fitGable(point, levels.get(i)) : outline;
                    return outline == null ? null : round(outline);
                }
            }
        }
        // Just before a facade
        List<Point2D> gable = fitGable(point, null);
        return gable == null ? null : round(gable);
    }

    /**
     * @return the outline of a gable on the side of a roof nearest to a point, a third of its length wide: from the wall to the
     *         middle of this roof; null if there is no roof there
     */
    private List<Point2D> fitGable(Point2D point, PlanLevel level)
    {
        if (!this.fitted.isMakingGables())
        {
            return null;
        }
        RoofNode host = null;
        int side = -1;
        double nearest = level == null ? GABLE_REACH : Double.MAX_VALUE;
        for (RoofNode aRoof : this.building.getRoofs().getRoofNodes())
        {
            List<Point2D> corners = aRoof.getOutlineOnGraph();
            boolean isSmaller = host != null && level != null
                    && PlanDrawing.getSurface(PlanGeometry.toArea(corners)) < PlanDrawing.getSurface(PlanGeometry.toArea(host.getOutlineOnGraph()));
            if (aRoof == this.fitted || isSmaller || level != null && (aRoof.findLevel() != level || !PlanGeometry.toPath(corners).contains(point)))
            {
                continue;
            }
            nearest = level == null ? nearest : Double.MAX_VALUE;
            for (int i = 0; i < corners.size(); i++)
            {
                Point2D p = corners.get(i);
                Point2D q = corners.get((i + 1) % corners.size());
                double distance = Line2D.ptSegDist(p.getX(), p.getY(), q.getX(), q.getY(), point.getX(), point.getY());
                if (distance < nearest && canCarryGable(aRoof, i) && !isInAnotherRoof(aRoof, p, q))
                {
                    nearest = distance;
                    host = aRoof;
                    side = i;
                }
            }
        }
        return host == null ? null : createGable(host, side, point);
    }

    /**
     * @return true for the end of a wing, in the roof it goes into: no facade there
     */
    private boolean isInAnotherRoof(RoofNode roof, Point2D p, Point2D q)
    {
        for (RoofNode aRoof : this.building.getRoofs().getRoofNodes())
        {
            if (aRoof != roof && aRoof != this.fitted && getDepth(aRoof.getOutlineOnGraph(), (p.getX() + q.getX()) / 2, (p.getY() + q.getY()) / 2) > 1)
            {
                return true;
            }
        }
        return false;
    }

    /**
     * @return true if a gable can be made on a side of a roof: long enough, its slope starting there
     */
    static boolean canCarryGable(RoofNode roof, int side)
    {
        List<Point2D> corners = roof.getOutlineOnGraph();
        return roof.getSides().get(side).isSloping() && roof.getTurn() == 0
                && corners.get(side).distance(corners.get((side + 1) % corners.size())) >= NARROWEST_GABLE;
    }

    /**
     * Makes the fitted roof a gable on a side of another one, near a point
     */
    void layGable(RoofNode roof, int side, Point2D point)
    {
        List<Point2D> outline = round(createGable(roof, side, point));
        this.fitted.setOutlineOnGraph(outline);
        this.fitted.goInto(roof, fitSides(outline));
    }

    private List<Point2D> createGable(RoofNode roof, int side, Point2D point)
    {
        List<Point2D> corners = roof.getOutlineOnGraph();
        Point2D p = corners.get(side);
        Point2D q = corners.get((side + 1) % corners.size());
        double length = p.distance(q);
        double dx = (q.getX() - p.getX()) / length;
        double dy = (q.getY() - p.getY()) / length;
        double width = Math.min(length, Math.max(NARROWEST_GABLE, Math.min(WIDEST_GABLE, Math.round(length / 30) * 10)));
        double middle = (point.getX() - p.getX()) * dx + (point.getY() - p.getY()) * dy;
        middle = attractMiddle(p, dx, dy, length, middle);
        middle = Math.max(width / 2, Math.min(length - width / 2, middle));
        double depth = 0;
        for (Point2D aCorner : corners)
        {
            depth = Math.max(depth, -(aCorner.getX() - p.getX()) * dy + (aCorner.getY() - p.getY()) * dx);
        }
        // To the ridge of the roof, or to its top for a single slope
        boolean isSingleSlope = roof.getSides().stream().filter(RoofSide::isSloping).count() == 1;
        depth = isSingleSlope ? depth - 1 : depth / 2;
        List<Point2D> outline = new ArrayList<Point2D>();
        for (double[] aPlace : new double[][] { { middle - width / 2, 0 }, { middle + width / 2, 0 }, { middle + width / 2, depth },
                { middle - width / 2, depth } })
        {
            outline.add(new Point2D.Double(p.getX() + dx * aPlace[0] - dy * aPlace[1], p.getY() + dy * aPlace[0] + dx * aPlace[1]));
        }
        this.host = roof;
        return outline;
    }

    /**
     * @return the middle of the facade, or the one of a door or window of it, when near it
     */
    private double attractMiddle(Point2D p, double dx, double dy, double length, double middle)
    {
        double best = Math.abs(middle - length / 2) < GABLE_MAGNET ? length / 2 : Math.round(middle);
        double nearest = Math.abs(middle - length / 2) < GABLE_MAGNET ? Math.abs(middle - length / 2) : GABLE_MAGNET;
        for (PlanLevel aLevel : this.building.getLevels())
        {
            for (INode aNode : aLevel.getAllNodes())
            {
                Point2D center = aNode instanceof OpeningNode ? ((OpeningNode) aNode).getCutPoint(0.5) : null;
                double x = center == null ? 0 : center.getX() - p.getX();
                double y = center == null ? 0 : center.getY() - p.getY();
                double distance = Math.abs(x * dx + y * dy - middle);
                if (center != null && Math.abs(-x * dy + y * dx) < FACADE_THICKNESS && distance < nearest)
                {
                    nearest = distance;
                    best = x * dx + y * dy;
                }
            }
        }
        return best;
    }

    /**
     * @param outline of a roof
     * @param side one of its sides
     * @param host outline of another roof
     * @return true if this side is its end in the other one: it lies inside, the opposite one outside or on the edge
     */
    static boolean isGoingInto(List<Point2D> outline, int side, List<Point2D> host)
    {
        int count = outline.size();
        if (count != 4)
        {
            return false;
        }
        Point2D p = outline.get(side);
        Point2D q = outline.get((side + 1) % count);
        Point2D r = outline.get((side + 2) % count);
        Point2D s = outline.get((side + 3) % count);
        return getDepth(host, p.getX(), p.getY()) > -1 && getDepth(host, q.getX(), q.getY()) > -1
                && getDepth(host, (p.getX() + q.getX()) / 2, (p.getY() + q.getY()) / 2) > 1
                && getDepth(host, (r.getX() + s.getX()) / 2, (r.getY() + s.getY()) / 2) < 1;
    }

    /**
     * @return how far a point lies inside an outline, negative outside
     */
    static double getDepth(List<Point2D> outline, double x, double y)
    {
        double depth = Double.MAX_VALUE;
        for (double[] aHalf : PlanGeometry.getHalfPlanes(outline))
        {
            depth = Math.min(depth, (aHalf[0] * x + aHalf[1] * y + aHalf[2]) / Math.hypot(aHalf[0], aHalf[1]));
        }
        return depth;
    }

    /**
     * @return the sides of a roof of two slopes going into another one: its gable in front, whatever its width, the slopes and
     *         overhangs of this other roof, whose ridge it doesn't pass; null if it goes into none
     */
    List<RoofSide> fitSides(List<Point2D> outline)
    {
        for (RoofNode aRoof : this.host != null ? List.of(this.host) : this.building.getRoofs().getRoofNodes())
        {
            for (int i = 0; i < outline.size() && aRoof != this.fitted; i++)
            {
                if (isGoingInto(outline, i, aRoof.getOutlineOnGraph()) && (this.host != null || aRoof.findLevel() == this.fitted.findLevel()))
                {
                    this.host = aRoof;
                    return createSides(outline, i, aRoof);
                }
            }
        }
        return null;
    }

    /**
     * @param roof the one it goes into
     */
    List<RoofSide> fitSides(List<Point2D> outline, RoofNode roof)
    {
        this.host = roof;
        return fitSides(outline);
    }

    private List<RoofSide> createSides(List<Point2D> outline, int back, RoofNode roof)
    {
        RoofSide slope = null;
        RoofSide gable = null;
        for (RoofSide aSide : roof.getSides())
        {
            slope = slope == null && aSide.isSloping() ? aSide : slope;
            gable = gable == null && !aSide.isSloping() ? aSide : gable;
        }
        double width = outline.get(back).distance(outline.get((back + 1) % 4));
        double rise = getRise(roof);
        int pitch = slope == null || rise < 1 ? RoofSide.DEFAULT_PITCH
                : (int) Math.max(1, Math.min(slope.pitch(), Math.floor(rise / (width / 2) * 100)));
        int overhang = slope == null ? 0 : slope.overhang();
        // Before the eaves of the other roof, which stop there
        Point2D front = new Point2D.Double((outline.get((back + 2) % 4).getX() + outline.get((back + 3) % 4).getX()) / 2,
                (outline.get((back + 2) % 4).getY() + outline.get((back + 3) % 4).getY()) / 2);
        double projection = Math.max(0, -getDepth(roof.getOutlineOnGraph(), front.getX(), front.getY()));
        int frontOverhang = (int) Math.max(gable == null ? 0 : gable.overhang(), Math.ceil(overhang - projection));
        List<RoofSide> sides = new ArrayList<RoofSide>();
        for (int i = 0; i < 4; i++)
        {
            boolean isBack = i == back;
            boolean isFront = i == (back + 2) % 4;
            sides.add(new RoofSide(!isBack && !isFront, pitch, isBack ? 0 : isFront ? frontOverhang : overhang, null));
        }
        return sides;
    }

    /**
     * @return how much a roof rises above its walls, in cm
     */
    double getRise(RoofNode roof)
    {
        double lowest = Double.MAX_VALUE;
        double highest = -Double.MAX_VALUE;
        RoofBody body = roof.createBody();
        for (Point2D p : roof.getOutlineOnGraph())
        {
            lowest = Math.min(lowest, body.getTop(p.getX(), p.getY()));
        }
        for (RoofPiece aPiece : body.createPieces())
        {
            for (Point2D p : aPiece.getPoints())
            {
                highest = Math.max(highest, aPiece.getPlane().getTop(p.getX(), p.getY()));
            }
        }
        return highest - lowest;
    }

    /**
     * @return the roof the outline found goes into, null if none
     */
    RoofNode getHost()
    {
        return this.host;
    }

    private List<Point2D> round(List<Point2D> outline)
    {
        List<Point2D> rounded = new ArrayList<Point2D>();
        for (Point2D p : outline)
        {
            rounded.add(new Point2D.Double(Math.round(p.getX() * 100) / 100.0, Math.round(p.getY() * 100) / 100.0));
        }
        // From the corner at the top left, so that the same house always gives the same roof
        int first = 0;
        for (int i = 1; i < rounded.size(); i++)
        {
            Point2D p = rounded.get(i);
            Point2D q = rounded.get(first);
            first = p.getX() + p.getY() < q.getX() + q.getY() ? i : first;
        }
        Collections.rotate(rounded, -first);
        return rounded;
    }

    /**
     * @return the corners without those lying on a straight side, clockwise on the screen
     */
    private List<Point2D> simplify(List<Point2D> loop)
    {
        List<Point2D> corners = new ArrayList<Point2D>(loop);
        int i = 0;
        while (i < corners.size() && corners.size() > 3)
        {
            Point2D before = corners.get((i + corners.size() - 1) % corners.size());
            Point2D p = corners.get(i);
            Point2D after = corners.get((i + 1) % corners.size());
            if (p.distance(after) < 0.5 || Line2D.ptLineDist(before.getX(), before.getY(), after.getX(), after.getY(), p.getX(),
                    p.getY()) < 0.5)
            {
                corners.remove(i);
                i = 0;
            }
            else
            {
                i++;
            }
        }
        if (PlanGeometry.getSignedArea(corners) < 0)
        {
            Collections.reverse(corners);
        }
        return corners;
    }

    private List<Point2D> fitRectangle(List<Point2D> corners, Point2D point)
    {
        double longest = 0;
        double angle = 0;
        for (int i = 0; i < corners.size(); i++)
        {
            Point2D p = corners.get(i);
            Point2D q = corners.get((i + 1) % corners.size());
            if (p.distance(q) > longest + 1e-6)
            {
                longest = p.distance(q);
                angle = Math.atan2(q.getY() - p.getY(), q.getX() - p.getX());
            }
        }
        // Straight along the longest wall
        AffineTransform straighten = AffineTransform.getRotateInstance(-angle);
        TreeSet<Double> xs = new TreeSet<Double>();
        TreeSet<Double> ys = new TreeSet<Double>();
        Path2D path = new Path2D.Double(PlanGeometry.toPath(corners), straighten);
        for (Point2D p : corners)
        {
            Point2D q = straighten.transform(p, null);
            xs.add(Math.rint(q.getX() * 1000) / 1000);
            ys.add(Math.rint(q.getY() * 1000) / 1000);
        }
        Point2D straightPoint = straighten.transform(point, null);
        Rectangle2D best = findLargest(path, new ArrayList<Double>(xs), new ArrayList<Double>(ys), straightPoint);
        if (best == null)
        {
            return null;
        }
        goToRidges(best, straighten, straightPoint);
        AffineTransform back = AffineTransform.getRotateInstance(angle);
        List<Point2D> outline = new ArrayList<Point2D>();
        outline.add(back.transform(new Point2D.Double(best.getMinX(), best.getMinY()), null));
        outline.add(back.transform(new Point2D.Double(best.getMaxX(), best.getMinY()), null));
        outline.add(back.transform(new Point2D.Double(best.getMaxX(), best.getMaxY()), null));
        outline.add(back.transform(new Point2D.Double(best.getMinX(), best.getMaxY()), null));
        return outline;
    }

    private Rectangle2D findLargest(Path2D path, List<Double> xs, List<Double> ys, Point2D point)
    {
        // How many cells of the grid through the corners lie outside, from the top left one
        int[][] outside = new int[xs.size()][ys.size()];
        for (int i = 1; i < xs.size(); i++)
        {
            for (int j = 1; j < ys.size(); j++)
            {
                boolean isInside = path.contains((xs.get(i - 1) + xs.get(i)) / 2, (ys.get(j - 1) + ys.get(j)) / 2);
                outside[i][j] = outside[i - 1][j] + outside[i][j - 1] - outside[i - 1][j - 1] + (isInside ? 0 : 1);
            }
        }
        Rectangle2D best = null;
        for (int i = 0; i < xs.size(); i++)
        {
            for (int k = i + 1; k < xs.size(); k++)
            {
                for (int j = 0; j < ys.size(); j++)
                {
                    for (int l = j + 1; l < ys.size(); l++)
                    {
                        Rectangle2D r = new Rectangle2D.Double(xs.get(i), ys.get(j), xs.get(k) - xs.get(i), ys.get(l) - ys.get(j));
                        if (outside[k][l] - outside[i][l] - outside[k][j] + outside[i][j] == 0 && r.contains(point)
                                && !isUnderAnotherRoof(r.getWidth() * r.getHeight()) && (best == null || r.getWidth() * r.getHeight() > best.getWidth() * best.getHeight()))
                        {
                            best = r;
                        }
                    }
                }
            }
        }
        return best;
    }

    /**
     * @param surface of an outline of the walls
     * @return true if the roof of the same outline is there already: the wing, or a gable, is wanted
     */
    private boolean isUnderAnotherRoof(double surface)
    {
        for (RoofNode aRoof : this.building.getRoofs().getRoofNodes())
        {
            if (aRoof != this.fitted && Math.abs(PlanDrawing.getSurface(PlanGeometry.toArea(aRoof.getOutlineOnGraph()))
                    - surface) < 1)
            {
                return true;
            }
        }
        return false;
    }

    /**
     * A wing crossing the whole depth of another roof stops in its middle, where its ridge is: its own gable doesn't come out on
     * the other side
     */
    private void goToRidges(Rectangle2D r, AffineTransform straighten, Point2D point)
    {
        for (RoofNode aRoof : this.building.getRoofs().getRoofNodes())
        {
            if (aRoof == this.fitted)
            {
                continue;
            }
            Rectangle2D o = new Path2D.Double(PlanGeometry.toPath(aRoof.getOutlineOnGraph()), straighten).getBounds2D();
            double x1 = r.getMinX();
            double y1 = r.getMinY();
            double x2 = r.getMaxX();
            double y2 = r.getMaxY();
            double cx = o.getCenterX();
            double cy = o.getCenterY();
            boolean isWithinX = x1 > o.getMinX() - 1 && x2 < o.getMaxX() + 1;
            boolean isWithinY = y1 > o.getMinY() - 1 && y2 < o.getMaxY() + 1;
            if (isWithinX && !isWithinY && cy > y1 && cy < y2)
            {
                y1 = point.getY() > cy ? cy : y1;
                y2 = point.getY() > cy ? y2 : cy;
            }
            else if (isWithinY && !isWithinX && cx > x1 && cx < x2)
            {
                x1 = point.getX() > cx ? cx : x1;
                x2 = point.getX() > cx ? x2 : cx;
            }
            r.setFrameFromDiagonal(x1, y1, x2, y2);
        }
    }

    private final IBuilding building;

    private final RoofNode fitted;

    private RoofNode host;

    private static final double NARROWEST_GABLE = 250;

    private static final double WIDEST_GABLE = 500;

    /** How far before a facade its gable is still meant */
    private static final double GABLE_REACH = 100;

    private static final double GABLE_MAGNET = 40;

    private static final double FACADE_THICKNESS = 60;

    /** Storeys above taking a smaller part of a level stand in the middle of its roof */
    private static final double SMALL_STOREY = 0.4;
}
