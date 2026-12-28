package com.horstmann.violet.product.diagram.floorplan.building;

import java.awt.geom.Area;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * The steps of a staircase, computed from its form and its sizes, in coordinates of its own: it arrives at the origin, going towards
 * the negative y, its last steps being as wide on both sides of the y axis. Heights are measured from its foot.
 */
final class StairsLayout
{
    /**
     * What it is made from: lengths in cm
     *
     * @param risers how many times one goes up
     * @param tread depth of a step
     * @param isRight true if one turns to the right going up
     * @param isLanding true for a flat landing where it turns, instead of wedge shaped steps
     * @param lowerSteps how many steps come before the (first) turn, null for as many as after the last one
     * @param middleSteps how many steps come between two quarter turns, null for a third of the straight ones
     * @param topLanding depth of the landing before the door it arrives at, 0 for none (a spiral has its own)
     * @param isLastStepLevel true if the last step lies at the height of the floor it arrives at, false if this floor is the last step
     * @param isSolid true for steps built up from the ground
     */
    record Sizes(StairsKind kind, double width, double rise, int risers, double tread, boolean isRight, boolean isLanding, Integer lowerSteps,
            Integer middleSteps, double topLanding, boolean isLastStepLevel, boolean isSolid)
    {
    }

    /**
     * A step, or a landing: its left and right edges seen going up, from its front to its back
     *
     * @param top height of what one walks on
     */
    record Step(List<Point2D> left, List<Point2D> right, double top, boolean isFlat)
    {
        List<Point2D> getCorners()
        {
            List<Point2D> corners = new ArrayList<Point2D>(this.left);
            for (int i = this.right.size() - 1; i >= 0; i--)
            {
                corners.add(this.right.get(i));
            }
            return corners;
        }

        Point2D getFrontMiddle()
        {
            return middle(this.left.get(0), this.right.get(0));
        }

        Point2D getBackMiddle()
        {
            return middle(this.left.get(this.left.size() - 1), this.right.get(this.right.size() - 1));
        }
    }

    /**
     * A straight run of steps, where something may be written along it
     */
    record Flight(Point2D from, Point2D to)
    {
    }

    StairsLayout(Sizes sizes)
    {
        this.sizes = sizes;
        this.riser = sizes.rise() / sizes.risers();
        int treads = sizes.risers() - (sizes.isLastStepLevel() ? 0 : 1);
        this.stepCount = treads;
        boolean isTwice = sizes.kind() == StairsKind.TWO_QUARTER_TURNS;
        int turning = sizes.isLanding() ? 1 : sizes.kind() == StairsKind.HALF_TURN ? 6 : 3;
        int allTurning = isTwice ? 2 * turning : turning;
        boolean isTurning = sizes.kind() != StairsKind.STRAIGHT && sizes.kind() != StairsKind.SPIRAL && treads >= allTurning;
        int straight = isTurning ? treads - allTurning : 0;
        this.middleSteps = !isTwice ? 0 : limit(sizes.middleSteps() == null ? straight / 3 : sizes.middleSteps(), straight);
        this.outerSteps = straight - this.middleSteps;
        this.lowerSteps = limit(sizes.lowerSteps() == null ? this.outerSteps / 2 : sizes.lowerSteps(), this.outerSteps);
        double w = sizes.width() / 2;
        double g = sizes.tread();
        double start = sizes.kind() == StairsKind.SPIRAL ? sizes.width() + POLE : sizes.topLanding();
        if (sizes.kind() == StairsKind.SPIRAL)
        {
            addSpiral(treads, start);
        }
        else if (!isTurning)
        {
            this.turnDistance = start + treads * g;
            addFlight(-w, start + treads * g, w, start + treads * g, 0, -1, treads);
        }
        else
        {
            int upperSteps = this.outerSteps - this.lowerSteps;
            double v = start + upperSteps * g;
            this.turnDistance = v;
            if (sizes.kind() == StairsKind.QUARTER_TURN)
            {
                double u = w + this.lowerSteps * g;
                addFlight(u, v + 2 * w, u, v, -1, 0, this.lowerSteps);
                addTurn(new Point2D.Double(w, v), new Rectangle2D.Double(-w, v, 2 * w, 2 * w), 90, 90, turning);
            }
            else if (isTwice)
            {
                double u = w + this.middleSteps * g;
                double from = v - this.lowerSteps * g;
                addFlight(u + 2 * w, from, u, from, 0, 1, this.lowerSteps);
                addTurn(new Point2D.Double(u, v), new Rectangle2D.Double(u, v, 2 * w, 2 * w), 0, 90, turning);
                addFlight(u, v + 2 * w, u, v, -1, 0, this.middleSteps);
                addTurn(new Point2D.Double(w, v), new Rectangle2D.Double(-w, v, 2 * w, 2 * w), 90, 90, turning);
            }
            else
            {
                double from = v - this.lowerSteps * g;
                addFlight(3 * w + GAP, from, w + GAP, from, 0, 1, this.lowerSteps);
                addTurn(new Point2D.Double(w + GAP / 2, v), new Rectangle2D.Double(-w, v, 4 * w + GAP, 2 * w), 0, 180, turning);
            }
            addFlight(-w, v, w, v, 0, -1, upperSteps);
        }
        if (start > 0)
        {
            this.steps.add(new Step(List.of(point(-w, start), point(-w, 0)), List.of(point(w, start), point(w, 0)), sizes.rise(), true));
        }
        if (!sizes.isRight() && sizes.kind() != StairsKind.STRAIGHT)
        {
            this.steps.replaceAll(aStep -> new Step(mirror(aStep.right()), mirror(aStep.left()), aStep.top(), aStep.isFlat()));
            this.flights.replaceAll(aFlight -> new Flight(mirror(List.of(aFlight.from())).get(0), mirror(List.of(aFlight.to())).get(0)));
            this.pole = this.pole == null ? null : mirror(List.of(this.pole)).get(0);
        }
        Area all = new Area();
        this.steps.forEach(aStep -> all.add(PlanGeometry.toArea(aStep.getCorners())));
        this.outline = all;
    }

    private static int limit(int count, int highest)
    {
        return Math.max(0, Math.min(highest, count));
    }

    private static Point2D point(double x, double y)
    {
        return new Point2D.Double(x, y);
    }

    private static Point2D middle(Point2D p, Point2D q)
    {
        return point((p.getX() + q.getX()) / 2, (p.getY() + q.getY()) / 2);
    }

    private List<Point2D> mirror(List<Point2D> points)
    {
        return points.stream().map(p -> point(-p.getX(), p.getY())).toList();
    }

    private void addStep(List<Point2D> left, List<Point2D> right, boolean isFlat)
    {
        this.steps.add(new Step(left, right, (this.steps.size() + 1) * this.riser, isFlat));
    }

    /**
     * Adds straight steps going a way (dx, dy) from the front edge given by its left and right ends
     */
    private void addFlight(double leftX, double leftY, double rightX, double rightY, double dx, double dy, int count)
    {
        double g = this.sizes.tread();
        for (int i = 0; i < count; i++)
        {
            addStep(List.of(point(leftX + dx * g * i, leftY + dy * g * i), point(leftX + dx * g * (i + 1), leftY + dy * g * (i + 1))),
                    List.of(point(rightX + dx * g * i, rightY + dy * g * i), point(rightX + dx * g * (i + 1), rightY + dy * g * (i + 1))), false);
        }
        if (count > 0)
        {
            Point2D front = middle(point(leftX, leftY), point(rightX, rightY));
            this.flights.add(new Flight(front, point(front.getX() + dx * g * count, front.getY() + dy * g * count)));
        }
    }

    /**
     * Adds the steps turning to the right around a point, inside a rectangle
     *
     * @param from direction of the front edge of the first one, in degrees clockwise from the x axis
     */
    private void addTurn(Point2D pivot, Rectangle2D room, double from, double degrees, int count)
    {
        for (int i = 0; i < count; i++)
        {
            double a = from + degrees * i / count;
            double b = from + degrees * (i + 1) / count;
            List<Point2D> outer = new ArrayList<Point2D>();
            outer.add(reach(pivot, room, a));
            for (double aCorner = 0; aCorner < 4; aCorner++)
            {
                // In the order of the turn: bottom right, bottom left, top left, top right
                Point2D corner = point(aCorner == 0 || aCorner == 3 ? room.getMaxX() : room.getMinX(), aCorner < 2 ? room.getMaxY() : room.getMinY());
                double direction = (Math.toDegrees(Math.atan2(corner.getY() - pivot.getY(), corner.getX() - pivot.getX())) + 360) % 360;
                if (direction > a + 1e-6 && direction < b - 1e-6)
                {
                    outer.add(corner);
                }
            }
            outer.add(reach(pivot, room, b));
            addStep(outer, List.of(pivot), count == 1);
        }
    }

    /**
     * @return where a line from a point of the rectangle leaves it
     */
    private Point2D reach(Point2D pivot, Rectangle2D room, double degrees)
    {
        double dx = Math.cos(Math.toRadians(degrees));
        double dy = Math.sin(Math.toRadians(degrees));
        double distance = Double.MAX_VALUE;
        if (Math.abs(dx) > 1e-9)
        {
            distance = Math.min(distance, ((dx > 0 ? room.getMaxX() : room.getMinX()) - pivot.getX()) / dx);
        }
        if (Math.abs(dy) > 1e-9)
        {
            distance = Math.min(distance, ((dy > 0 ? room.getMaxY() : room.getMinY()) - pivot.getY()) / dy);
        }
        return point(pivot.getX() + dx * distance, pivot.getY() + dy * distance);
    }

    /**
     * A spiral arrives on a landing filling the corner between its last step and the floor
     */
    private void addSpiral(int treads, double start)
    {
        double radius = this.sizes.width() + POLE;
        Point2D center = point(this.sizes.width() / 2 + POLE, start);
        this.pole = center;
        for (int i = 0; i < treads; i++)
        {
            double from = 180 + (i - treads) * SPIRAL_DEGREES;
            List<Point2D> outer = new ArrayList<Point2D>();
            for (double a = 0; a <= SPIRAL_DEGREES; a += SPIRAL_DEGREES / 3)
            {
                outer.add(around(center, radius, from + a));
            }
            addStep(outer, List.of(around(center, POLE, from), around(center, POLE, from + SPIRAL_DEGREES)), false);
        }
    }

    private Point2D around(Point2D center, double radius, double degrees)
    {
        return point(center.getX() + radius * Math.cos(Math.toRadians(degrees)), center.getY() + radius * Math.sin(Math.toRadians(degrees)));
    }

    Sizes getSizes()
    {
        return this.sizes;
    }

    /**
     * @return the steps from the foot up, with the landings
     */
    List<Step> getSteps()
    {
        return this.steps;
    }

    List<Flight> getFlights()
    {
        return this.flights;
    }

    double getRiser()
    {
        return this.riser;
    }

    /**
     * @return how many steps it has, without the landing it arrives at
     */
    int getStepCount()
    {
        return this.stepCount;
    }

    int getLowerSteps()
    {
        return this.lowerSteps;
    }

    /**
     * @return how many steps come between two quarter turns
     */
    int getMiddleSteps()
    {
        return this.middleSteps;
    }

    /**
     * @return how many straight steps come before the first turn and after the last one, together
     */
    int getOuterSteps()
    {
        return this.outerSteps;
    }

    /**
     * @return how far from the arrival the last flight begins
     */
    double getTurnDistance()
    {
        return this.turnDistance;
    }

    /**
     * @return the middle of the pole of a spiral, null for the others
     */
    Point2D getPole()
    {
        return this.pole;
    }

    Area getOutline()
    {
        return (Area) this.outline.clone();
    }

    /**
     * @param isFront true at the front of the step, false at its back
     * @return the height of the underside of a step
     */
    double getUnderside(Step step, boolean isFront)
    {
        if (this.sizes.isSolid())
        {
            return 0;
        }
        if (this.pole != null)
        {
            return Math.max(0, step.top() - SPIRAL_THICKNESS);
        }
        return Math.max(0, step.top() - WAIST - (isFront && !step.isFlat() ? this.riser : 0));
    }

    /**
     * @param isLeft true for the left side going up
     * @return the line of the noses of the steps along a side: {x, y, height}
     */
    List<double[]> getSideLine(boolean isLeft)
    {
        List<double[]> line = new ArrayList<double[]>();
        for (Step aStep : this.steps)
        {
            List<Point2D> side = isLeft ? aStep.left() : aStep.right();
            for (int i = 0; i < side.size(); i++)
            {
                double share = side.size() == 1 ? 1 : i / (side.size() - 1.0);
                line.add(new double[] { side.get(i).getX(), side.get(i).getY(), Math.min(this.sizes.rise(), aStep.top() + (aStep.isFlat() ? 0 : this.riser * share)) });
            }
        }
        return simplify(line);
    }

    /**
     * @return the same line without the points in the middle of a straight part
     */
    private List<double[]> simplify(List<double[]> line)
    {
        List<double[]> kept = new ArrayList<double[]>();
        for (double[] p : line)
        {
            int size = kept.size();
            if (size > 0 && distance(kept.get(size - 1), p) < 0.5)
            {
                continue;
            }
            if (size > 1)
            {
                double[] a = kept.get(size - 2);
                double[] b = kept.get(size - 1);
                if (distance(a, b) + distance(b, p) - distance(a, p) < 0.01)
                {
                    kept.remove(size - 1);
                }
            }
            kept.add(p);
        }
        return kept.size() < 2 ? Collections.<double[]> emptyList() : kept;
    }

    private double distance(double[] p, double[] q)
    {
        return Math.sqrt((p[0] - q[0]) * (p[0] - q[0]) + (p[1] - q[1]) * (p[1] - q[1]) + (p[2] - q[2]) * (p[2] - q[2]));
    }

    private final Sizes sizes;

    private final double riser;

    private final int stepCount;

    private final int lowerSteps;

    private final int middleSteps;

    private final int outerSteps;

    private double turnDistance;

    private Point2D pole;

    private final Area outline;

    private final List<Step> steps = new ArrayList<Step>();

    private final List<Flight> flights = new ArrayList<Flight>();

    /** Between two flights side by side */
    static final double GAP = 10;

    /** Radius of the pole of a spiral */
    static final double POLE = 6;

    private static final double SPIRAL_DEGREES = 30;

    /** Thickness of the slab below the steps */
    private static final double WAIST = 18;

    private static final double SPIRAL_THICKNESS = 5;
}
