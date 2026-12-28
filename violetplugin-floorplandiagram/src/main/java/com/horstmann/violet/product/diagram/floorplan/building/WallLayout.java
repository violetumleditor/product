package com.horstmann.violet.product.diagram.floorplan.building;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.Stroke;
import java.awt.geom.AffineTransform;
import java.awt.geom.Area;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import java.util.function.Supplier;

/**
 * The walls of a plan as drawn: each wall a polygon cut at its ends so that it meets the wall joined there along the line
 * through the corners of their faces (a miter), its layers (blocks, insulation) cut the same way so that they continue into
 * each other; the openings cut out of them; the dimension chains written outside the exterior walls. Computed at once for all
 * the walls of a plan, kept while they don't change.
 */
public class WallLayout
{
    /**
     * @param walls the walls of the plan
     * @param openings the openings laid in them
     */
    public WallLayout(List<WallNode> walls, List<OpeningNode> openings)
    {
        this.walls = new ArrayList<WallNode>(walls);
        this.openings = new ArrayList<OpeningNode>(openings);
        for (WallNode aWall : this.walls)
        {
            this.geometries.put(aWall, new WallGeometry(aWall));
        }
        for (WallGeometry aGeometry : this.geometries.values())
        {
            aGeometry.startExtension = computeExtension(aGeometry, true);
            aGeometry.endExtension = computeExtension(aGeometry, false);
        }
        for (WallGeometry aGeometry : this.geometries.values())
        {
            aGeometry.startCut = computeCut(aGeometry, true);
            aGeometry.endCut = computeCut(aGeometry, false);
        }
    }

    /**
     * @return true if both walls join their ends: partitions with partitions, the other walls with each other (a partition
     *         ending on an exterior or bearing wall goes into it instead, see {@link #computeExtension})
     */
    private boolean isSameFamily(WallGeometry w, WallGeometry v)
    {
        return w.isPartition() == v.isPartition();
    }

    /**
     * @return true if an end of a wall lies at a corner, not unlinked by the user
     */
    private boolean isLinkedAt(WallGeometry v, boolean isStart, Point2D corner)
    {
        return (isStart ? v.start : v.end).distance(corner) < WallNode.JOINT_TOLERANCE && !v.wall.isUnlinked(isStart);
    }

    /**
     * A partition whose end touches another wall, or stops a little short of it, goes on into that wall: cut by the outline of
     * an exterior or bearing wall, it melts into it instead of lying upon it; merged with another partition (a T). Any other wall
     * only does so when it stops within the thickness of another one: it goes through it, so that no notch is left at their corner
     *
     * @return how far the end of the wall goes on, 0 if it touches no such wall
     */
    private double computeExtension(WallGeometry w, boolean atStart)
    {
        Point2D corner = atStart ? w.start : w.end;
        if (w.length < 1e-6 || w.wall.isUnlinked(atStart))
        {
            return 0;
        }
        for (WallGeometry v : this.geometries.values())
        {
            if (v != w && isSameFamily(w, v) && (isLinkedAt(v, true, corner) || isLinkedAt(v, false, corner)))
            {
                return 0; // joined to another wall of its family
            }
        }
        // Outgoing direction, from the partition out of its end
        double ux = atStart ? -w.dx : w.dx;
        double uy = atStart ? -w.dy : w.dy;
        double halfThickness = w.wall.getThickness() / 2;
        double best = -1;
        for (WallGeometry v : this.geometries.values())
        {
            if (v == w || v.length < 1e-6)
            {
                continue;
            }
            double sin = Math.abs(ux * v.dy - uy * v.dx);
            if (sin < ABUTMENT_SINE)
            {
                continue; // nearly along it
            }
            double rx = corner.getX() - v.start.getX();
            double ry = corner.getY() - v.start.getY();
            double along = rx * v.dx + ry * v.dy;
            double across = -rx * v.dy + ry * v.dx;
            double acrossSpeed = -ux * v.dy + uy * v.dx;
            double alongSpeed = ux * v.dx + uy * v.dy;
            double low = Math.min(v.faces[0], v.faces[1]);
            double high = Math.max(v.faces[0], v.faces[1]);
            double enter;
            if (!w.isPartition())
            {
                double beside = halfThickness + 1;
                if (across > low + WITHIN && across < high - WITHIN && along > -beside && along < v.length + beside)
                {
                    best = Math.max(best, ((acrossSpeed > 0 ? high : low) - across) / acrossSpeed);
                }
                continue;
            }
            if (across >= low && across <= high)
            {
                enter = 0;
            }
            else
            {
                double face = across < low ? low : high;
                enter = (face - across) / acrossSpeed;
                if (enter < 0 || enter > ABUTMENT_REACH)
                {
                    continue;
                }
            }
            double alongThere = along + alongSpeed * enter;
            double thickness = v.wall.getThickness();
            if (alongThere < -thickness || alongThere > v.length + thickness)
            {
                continue; // beside the wall, beyond its ends
            }
            // The corners of the partition reach the face a little after its axis when it comes slanting
            double cot = Math.sqrt(Math.max(0, 1 - sin * sin)) / sin;
            // Never beyond the other face of that wall
            double farFace = acrossSpeed > 0 ? high : low;
            double exit = Math.max(0, (farFace - across) / acrossSpeed);
            double extension = Math.min(enter + halfThickness * cot + 1, exit);
            if (best < 0 || extension < best)
            {
                best = extension;
                if (atStart)
                {
                    w.startHost = v;
                }
                else
                {
                    w.endHost = v;
                }
            }
        }
        return Math.max(0, best);
    }

    /**
     * The line a wall's end is cut along: where each face line of the wall stops
     */
    private static final class Cut
    {
        Cut(Point2D first, Point2D second, double firstOffset, double secondOffset)
        {
            this.first = first;
            this.second = second;
            this.firstOffset = firstOffset;
            this.secondOffset = secondOffset;
        }

        /** Where the line of the face at firstOffset stops */
        final Point2D first;

        /** Where the line of the face at secondOffset stops */
        final Point2D second;

        final double firstOffset;

        final double secondOffset;
    }

    /**
     * The frame of a wall: its line, direction and normal
     */
    private static final class WallGeometry
    {
        WallGeometry(WallNode wall)
        {
            this.wall = wall;
            // Without the noise of older turns, so that the walls meant to meet meet exactly
            this.start = PlanGeometry.clean(wall.getStartOnGraph());
            this.end = PlanGeometry.clean(wall.getEndOnGraph());
            double length = this.start.distance(this.end);
            this.length = length;
            this.dx = length < 1e-9 ? 1 : (this.end.getX() - this.start.getX()) / length;
            this.dy = length < 1e-9 ? 0 : (this.end.getY() - this.start.getY()) / length;
            this.faces = wall.getFaceOffsets();
        }

        /**
         * @return the point at a distance along the wall and an offset along its right normal
         */
        Point2D at(double along, double offset)
        {
            return new Point2D.Double(this.start.getX() + this.dx * along - this.dy * offset,
                    this.start.getY() + this.dy * along + this.dx * offset);
        }

        boolean isPartition()
        {
            return this.wall.getKind() == WallKind.PARTITION;
        }

        /** How far it goes on into the wall its start touches */
        double startExtension;

        /** How far it goes on into the wall its end touches */
        double endExtension;

        /** The wall the start of a partition goes into, null if none */
        WallGeometry startHost;

        WallGeometry endHost;

        /** The only wall joined at its start, square to it and made otherwise: their layers stop on each other; null if none */
        WallGeometry startCorner;

        WallGeometry endCorner;

        final WallNode wall;

        final Point2D start;

        final Point2D end;

        final double length;

        final double dx;

        final double dy;

        final double[] faces;

        Cut startCut;

        Cut endCut;
    }

    private Cut computeCut(WallGeometry w, boolean atStart)
    {
        Point2D corner = atStart ? w.start : w.end;
        double along = atStart ? -w.startExtension : w.length + w.endExtension;
        Cut square = new Cut(w.at(along, w.faces[0]), w.at(along, w.faces[1]), w.faces[0], w.faces[1]);
        if (along != (atStart ? 0 : w.length))
        {
            return square; // goes on into the wall it touches
        }
        if (w.wall.isUnlinked(atStart))
        {
            return square;
        }
        WallGeometry other = null;
        boolean isOtherStart = false;
        int count = 0;
        double farthest = along;
        for (WallGeometry v : this.geometries.values())
        {
            if (v == w || !isSameFamily(w, v))
            {
                continue;
            }
            if ((isLinkedAt(v, true, corner) || isLinkedAt(v, false, corner)) && isSquareTo(w, v))
            {
                farthest = getFarthest(w, v, v.faces, farthest, atStart);
            }
            if (isLinkedAt(v, true, corner))
            {
                other = v;
                isOtherStart = true;
                count++;
            }
            if (isLinkedAt(v, false, corner))
            {
                other = v;
                isOtherStart = false;
                count++;
            }
        }
        if (count > 1 && w.length >= 1e-6)
        {
            // Up to the other side of the walls it meets, else a notch would be left between three walls
            return new Cut(w.at(farthest, w.faces[0]), w.at(farthest, w.faces[1]), w.faces[0], w.faces[1]);
        }
        if (count != 1 || w.length < 1e-6 || other.length < 1e-6)
        {
            return square;
        }
        // Outgoing directions, from the corner into each wall
        double ux = atStart ? w.dx : -w.dx;
        double uy = atStart ? w.dy : -w.dy;
        double vx = isOtherStart ? other.dx : -other.dx;
        double vy = isOtherStart ? other.dy : -other.dy;
        if (Math.abs(ux * vy - uy * vx) < 0.05)
        {
            return square; // nearly in line: a straight cut
        }
        // The face of this wall at the left of its outgoing direction meets the face of the other at the right of its own
        double wSign = atStart ? -1 : 1; // position of a face offset along the left normal of u
        double vSign = isOtherStart ? 1 : -1; // position of a face offset along the right normal of v
        double wMax = Math.max(wSign * w.faces[0], wSign * w.faces[1]);
        double wMin = Math.min(wSign * w.faces[0], wSign * w.faces[1]);
        double vMax = Math.max(vSign * other.faces[0], vSign * other.faces[1]);
        double vMin = Math.min(vSign * other.faces[0], vSign * other.faces[1]);
        double wOffsetOuter = wMax * wSign;
        double wOffsetInner = wMin * wSign;
        Point2D outer = PlanGeometry.intersect(w.at(along, wOffsetOuter), new Point2D.Double(w.dx, w.dy),
                other.at(isOtherStart ? 0 : other.length, vMax * vSign), new Point2D.Double(other.dx, other.dy));
        Point2D inner = PlanGeometry.intersect(w.at(along, wOffsetInner), new Point2D.Double(w.dx, w.dy),
                other.at(isOtherStart ? 0 : other.length, vMin * vSign), new Point2D.Double(other.dx, other.dy));
        double reach = 3 * Math.max(w.wall.getThickness(), other.wall.getThickness()) + 1;
        if (outer == null || inner == null || outer.distance(corner) > reach || inner.distance(corner) > reach)
        {
            return square;
        }
        if (!w.isPartition() && isSquareTo(w, other) && !isMadeAlike(w, wMax, wMax - wMin, wSign, other, vMax, vMax - vMin, vSign))
        {
            if (atStart)
            {
                w.startCorner = other;
            }
            else
            {
                w.endCorner = other;
            }
        }
        return new Cut(outer, inner, wOffsetOuter, wOffsetInner);
    }

    private boolean isSquareTo(WallGeometry w, WallGeometry v)
    {
        return Math.abs(w.dx * v.dy - w.dy * v.dx) > SQUARE_SINE;
    }

    /**
     * @param offsets lines along another wall, square to this one
     * @return the farthest one along this wall beyond one of its ends, or the given place if none lies beyond it
     */
    private double getFarthest(WallGeometry w, WallGeometry v, double[] offsets, double along, boolean atStart)
    {
        double farthest = along;
        for (double anOffset : offsets)
        {
            Point2D p = v.at(0, anOffset);
            double place = (p.getX() - w.start.getX()) * w.dx + (p.getY() - w.start.getY()) * w.dy;
            farthest = atStart ? Math.min(farthest, place) : Math.max(farthest, place);
        }
        return farthest;
    }

    /**
     * @return true if both walls have the same layers in the same proportions from the outside of their corner: each layer then goes on
     *         into the one of the other wall
     */
    private boolean isMadeAlike(WallGeometry w, double wMax, double wThickness, double wSign, WallGeometry v, double vMax,
            double vThickness, double vSign)
    {
        List<double[]> its = getShares(w, wMax, wThickness, wSign);
        List<double[]> others = getShares(v, vMax, vThickness, vSign);
        boolean isAlike = its.size() == others.size();
        for (int i = 0; isAlike && i < its.size(); i++)
        {
            for (int j = 0; j < 3; j++)
            {
                isAlike &= Math.abs(its.get(i)[j] - others.get(i)[j]) < 1e-6;
            }
        }
        return isAlike;
    }

    private List<double[]> getShares(WallGeometry w, double max, double thickness, double sign)
    {
        List<double[]> shares = new ArrayList<double[]>();
        for (double[] aLayer : w.wall.getLayers())
        {
            double a = (max - sign * aLayer[0]) / thickness;
            double b = (max - sign * aLayer[1]) / thickness;
            shares.add(new double[] { Math.min(a, b), Math.max(a, b), aLayer[2] });
        }
        shares.sort(Comparator.comparingDouble(aShare -> aShare[0]));
        return shares;
    }

    /**
     * @return where the line of the wall at this offset from its line meets the cut at one end
     */
    private Point2D cutPoint(WallGeometry w, Cut cut, double offset, boolean atStart)
    {
        Point2D origin = w.at(0, offset);
        Point2D direction = new Point2D.Double(w.dx, w.dy);
        Point2D cutDirection = new Point2D.Double(cut.second.getX() - cut.first.getX(), cut.second.getY() - cut.first.getY());
        if (cut.first.distance(cut.second) < 1e-9)
        {
            return w.at(atStart ? 0 : w.length, offset);
        }
        Point2D p = PlanGeometry.intersect(origin, direction, cut.first, cutDirection);
        return p == null ? w.at(atStart ? 0 : w.length, offset) : p;
    }

    /**
     * @return the polygon of a band of the wall between two offsets from its line, cut at both ends
     */
    private Path2D.Double getBand(WallGeometry w, double from, double to)
    {
        List<Point2D> points = new ArrayList<Point2D>();
        points.add(cutPoint(w, w.startCut, from, true));
        points.add(cutPoint(w, w.endCut, from, false));
        points.add(cutPoint(w, w.endCut, to, false));
        points.add(cutPoint(w, w.startCut, to, true));
        return PlanGeometry.toPath(points);
    }

    /**
     * @return a layer of a wall. At a corner with a wall made otherwise, it goes through that wall up to the far side of its layer of
     *         the same material, else up to its far face; the blocks of that wall then stop the insulation of this one.
     */
    private Shape getLayerBand(WallGeometry w, double[] layer)
    {
        if (w.startCorner == null && w.endCorner == null)
        {
            return getBand(w, layer[0], layer[1]);
        }
        List<Point2D> points = new ArrayList<Point2D>();
        points.add(getLayerEnd(w, layer, layer[0], true));
        points.add(getLayerEnd(w, layer, layer[0], false));
        points.add(getLayerEnd(w, layer, layer[1], false));
        points.add(getLayerEnd(w, layer, layer[1], true));
        return PlanGeometry.toPath(points);
    }

    private Point2D getLayerEnd(WallGeometry w, double[] layer, double offset, boolean atStart)
    {
        WallGeometry v = atStart ? w.startCorner : w.endCorner;
        if (v == null)
        {
            return cutPoint(w, atStart ? w.startCut : w.endCut, offset, atStart);
        }
        double[] stops = v.faces;
        for (double[] anOther : v.wall.getLayers())
        {
            if (anOther[2] == layer[2])
            {
                stops = new double[] { anOther[0], anOther[1] };
            }
        }
        // From before the corner, as that layer may lie before it
        double before = atStart ? w.length : 0;
        return w.at(getFarthest(w, v, stops, before, atStart), offset);
    }

    /**
     * @return the outline of a wall, its ends merged with the walls joined to it, without its openings
     */
    public Shape getOutline(WallNode wall)
    {
        WallGeometry w = this.geometries.get(wall);
        if (w == null)
        {
            return new Rectangle2D.Double();
        }
        if (!w.isPartition())
        {
            return getBand(w, w.faces[0], w.faces[1]);
        }
        Shape found = this.partitionOutlines.get(wall);
        if (found == null)
        {
            found = getPartitionOutline(w);
            this.partitionOutlines.put(wall, found);
        }
        return found;
    }

    /**
     * @return what a wall covers, for the union of the walls: a partition by its whole band, going into the walls it meets, so
     *         that no hairline is left between them (its outline, cut by them, may miss their face by a rounding)
     */
    private Shape getSolidShape(WallNode wall)
    {
        WallGeometry w = this.geometries.get(wall);
        if (w == null || !w.isPartition())
        {
            return getOutline(wall);
        }
        return getBand(w, w.faces[0], w.faces[1]);
    }

    /**
     * @return the outline of a partition, cut by the exterior and bearing walls it goes into or crosses, and by the insulated
     *         partitions, which go on beside it
     */
    private Shape getPartitionOutline(WallGeometry w)
    {
        Path2D.Double band = getBand(w, w.faces[0], w.faces[1]);
        Rectangle2D bandBounds = band.getBounds2D();
        Area outline = null;
        for (WallGeometry v : this.geometries.values())
        {
            boolean isStopping = !v.isPartition() || v != w && v.wall.isInsulatedPartition()
                    && (!w.wall.isInsulatedPartition() || v == w.startHost || v == w.endHost);
            if (!isStopping)
            {
                continue;
            }
            Shape vOutline = v.isPartition() ? getBand(v, v.faces[0], v.faces[1]) : getOutline(v.wall);
            if (!vOutline.getBounds2D().intersects(bandBounds))
            {
                continue;
            }
            if (outline == null)
            {
                outline = new Area(band);
            }
            outline.subtract(new Area(vOutline));
        }
        return outline == null ? band : outline;
    }

    /**
     * @return the layers of a wall as drawn: {material, polygon} without its openings
     */
    public List<Object[]> getLayerShapes(WallNode wall)
    {
        List<Object[]> shapes = new ArrayList<Object[]>();
        WallGeometry w = this.geometries.get(wall);
        if (w == null)
        {
            return shapes;
        }
        if (w.isPartition())
        {
            Shape outline = getOutline(wall);
            for (double[] aLayer : wall.getLayers())
            {
                if (!wall.isInsulatedPartition())
                {
                    shapes.add(new Object[] { aLayer[2], outline });
                    break;
                }
                Area layer = new Area(getBand(w, aLayer[0], aLayer[1]));
                layer.intersect(new Area(outline));
                shapes.add(new Object[] { aLayer[2], layer });
            }
            return shapes;
        }
        for (double[] aLayer : wall.getLayers())
        {
            Shape band = getLayerBand(w, aLayer);
            for (WallGeometry v : new WallGeometry[] { w.startCorner, w.endCorner })
            {
                if (v != null && aLayer[2] == WallNode.MATERIAL_INSULATION)
                {
                    Area left = new Area(band);
                    v.wall.getLayers().stream().filter(anOther -> anOther[2] == WallNode.MATERIAL_BLOCK)
                            .forEach(anOther -> left.subtract(new Area(getLayerBand(v, anOther))));
                    band = left;
                }
            }
            shapes.add(new Object[] { aLayer[2], band });
        }
        return shapes;
    }

    /**
     * @return the surface all the walls cover, openings included (rooms are the free parts it encloses)
     */
    public Area getSolidUnion()
    {
        if (this.solidUnion == null)
        {
            Area union = new Area();
            for (WallNode aWall : this.walls)
            {
                union.add(new Area(getSolidShape(aWall)));
            }
            this.solidUnion = union;
        }
        return (Area) this.solidUnion.clone();
    }

    /**
     * @return the ground the building covers: its walls and all they enclose
     */
    public Area getFootprint()
    {
        if (this.footprint == null)
        {
            Area covered = new Area();
            for (List<Point2D> aLoop : PlanGeometry.getLoops(getSolidUnion()))
            {
                covered.add(PlanGeometry.toArea(aLoop));
            }
            this.footprint = covered;
        }
        return (Area) this.footprint.clone();
    }

    /**
     * @return the openings cut out of a wall: the rectangles across its thickness
     */
    public Area getOpeningCuts()
    {
        if (this.openingCuts == null)
        {
            Area cuts = new Area();
            for (OpeningNode anOpening : this.openings)
            {
                Shape cut = getOpeningCut(anOpening);
                if (cut != null)
                {
                    cuts.add(new Area(cut));
                }
            }
            this.openingCuts = cuts;
        }
        return (Area) this.openingCuts.clone();
    }

    /**
     * @return the rectangle an opening cuts across its wall, a little beyond both faces; null if not in a wall of this layout
     */
    public Shape getOpeningCut(OpeningNode opening)
    {
        WallNode wall = opening.getWall();
        WallGeometry w = wall == null ? null : this.geometries.get(wall);
        if (w == null)
        {
            return null;
        }
        double a = opening.getOffsetAlong();
        double b = a + opening.getWidth();
        List<Point2D> points = new ArrayList<Point2D>();
        points.add(w.at(a, w.faces[0] - 1));
        points.add(w.at(b, w.faces[0] - 1));
        points.add(w.at(b, w.faces[1] + 1));
        points.add(w.at(a, w.faces[1] + 1));
        return PlanGeometry.toPath(points);
    }

    /**
     * Draws the walls: insulation in pale yellow, partitions in grey, blocks hatched, the outline of the whole, then the
     * dimension chains of the exterior walls
     *
     * @param isDrawn the walls to draw, null for all of them
     */
    public void paint(Graphics2D g2, Predicate<Object> isDrawn)
    {
        paint(g2, isDrawn, List.of());
    }

    /**
     * Draws the walls, their dimension chains, and the dimensions inside the rooms they enclose
     *
     * @param isDrawn the walls to draw, null for all of them
     * @param roomsWithoutDimensions points of the rooms whose inside dimensions are not drawn
     */
    public void paint(Graphics2D g2, Predicate<Object> isDrawn, List<Point2D> roomsWithoutDimensions)
    {
        Color oldColor = g2.getColor();
        Stroke oldStroke = g2.getStroke();
        if (isDrawn == null && this.materials == null)
        {
            this.materials = findMaterials(null); // drawn again and again while something else moves
        }
        Materials drawn = isDrawn == null ? this.materials : findMaterials(isDrawn);
        g2.setColor(Color.WHITE);
        g2.fill(drawn.union());
        g2.setColor(PlanDrawing.INSULATION);
        g2.fill(drawn.insulation());
        g2.setColor(PlanDrawing.PARTITION);
        g2.fill(drawn.partitions());
        g2.setColor(PlanDrawing.INK);
        g2.setStroke(new BasicStroke(0.6f));
        g2.draw(drawn.hatch());
        g2.draw(drawn.insulation());
        g2.setStroke(new BasicStroke(1.6f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER));
        g2.draw(drawn.union());
        if (isDrawn == null || this.walls.stream().anyMatch(isDrawn))
        {
            paintDimensions(g2, roomsWithoutDimensions);
        }
        g2.setColor(oldColor);
        g2.setStroke(oldStroke);
    }

    /**
     * Draws the dimension chains of the facades, and the dimensions inside the rooms
     */
    void paintDimensions(Graphics2D g2, List<Point2D> roomsWithoutDimensions)
    {
        getSides().forEach(aSide -> aSide.paint(g2));
        for (RoomDimension aDimension : getRoomDimensions(roomsWithoutDimensions))
        {
            aDimension.draw(g2, this.dimensionStyles);
        }
    }

    /**
     * What the walls are drawn with, without their openings
     *
     * @param hatch the lines of the blocks
     */
    private record Materials(Shape union, Shape insulation, Shape partitions, Shape hatch)
    {
    }

    private Materials findMaterials(Predicate<Object> isDrawn)
    {
        Area cuts = getOpeningCuts();
        Area blocks = new Area();
        Area insulation = new Area();
        Area partitions = new Area();
        Area union = new Area();
        for (WallNode aWall : this.walls)
        {
            if (isDrawn != null && !isDrawn.test(aWall))
            {
                continue;
            }
            union.add(new Area(getSolidShape(aWall)));
            for (Object[] aLayer : getLayerShapes(aWall))
            {
                double material = (Double) aLayer[0];
                Area layer = new Area((Shape) aLayer[1]);
                if (material == WallNode.MATERIAL_INSULATION)
                {
                    insulation.add(layer);
                }
                else if (material == WallNode.MATERIAL_PARTITION)
                {
                    partitions.add(layer);
                }
                else
                {
                    blocks.add(layer);
                }
            }
        }
        union.subtract(cuts);
        insulation.subtract(cuts);
        partitions.subtract(cuts);
        blocks.subtract(cuts);
        // Blocks win over the insulation of another wall where they cross (an interior wall against an exterior one)
        insulation.subtract(blocks);
        return new Materials(union, insulation, partitions, PlanDrawing.getHatch(blocks, HATCH_SPACING));
    }

    /**
     * @return the openings of a wall, along it
     */
    public List<OpeningNode> getOpenings(WallNode wall)
    {
        List<OpeningNode> found = new ArrayList<OpeningNode>();
        for (OpeningNode anOpening : this.openings)
        {
            if (anOpening.getWall() == wall)
            {
                found.add(anOpening);
            }
        }
        found.sort(Comparator.comparingDouble(OpeningNode::getOffsetAlong));
        return found;
    }

    /**
     * @param newValue gives what stands outside against the walls (terraces, balconies, steps), asked when drawing: the dimension
     *            chains are written beyond it
     */
    void setOutsideShapes(Supplier<List<Area>> newValue)
    {
        this.outsideShapes = newValue;
    }

    /**
     * @param newValue how the user wants each dimension to be drawn
     */
    void setDimensionStyles(DimensionStyles newValue)
    {
        this.dimensionStyles = newValue;
    }

    private DimensionStyles dimensionStyles = new DimensionStyles();

    /**
     * @param newValue gives what the storey below covers, asked when drawing: how far this one stands back from it is written too
     */
    void setLowerStorey(Supplier<Area> newValue)
    {
        this.lowerStorey = newValue;
    }

    /**
     * @param newValue gives the stairs seen inside, asked when drawing: the dimensions of the rooms keep off them
     */
    void setStairsShapes(Supplier<List<Area>> newValue)
    {
        this.stairsShapes = newValue;
    }

    /**
     * @return the sides of the building, each with its dimension chains
     */
    private List<Side> getSides()
    {
        if (this.sides == null)
        {
            List<Facade> facades = new ArrayList<Facade>();
            for (WallNode aWall : this.walls)
            {
                WallGeometry w = this.geometries.get(aWall);
                if (aWall.getKind() == WallKind.EXTERIOR && aWall.getDimensions() && w.length >= 1
                        && facades.stream().noneMatch(aFacade -> aFacade.walls.contains(w)))
                {
                    facades.add(new Facade(getFacade(w)));
                }
            }
            // The farthest out first: what stands behind it is written apart, in front of its own wall
            facades.sort(Comparator.comparingDouble(aFacade -> -aFacade.position));
            List<Side> found = new ArrayList<Side>();
            for (Facade aFacade : facades)
            {
                Side open = null;
                Facade before = null;
                for (Side aSide : found)
                {
                    if (aSide.hidingFacade == null && aSide.isFacing(aFacade))
                    {
                        Facade hiding = aSide.facades.stream().filter(aFacade::isBehind).reduce((p, q) -> q).orElse(null);
                        open = hiding == null ? aSide : open;
                        before = hiding == null ? before : hiding;
                    }
                }
                if (open == null || before != null)
                {
                    open = new Side(before);
                    found.add(open);
                }
                open.facades.add(aFacade);
            }
            found.forEach(aSide -> aSide.facades.sort(Comparator.comparingDouble(aFacade -> aFacade.from)));
            this.sides = found;
        }
        return this.sides;
    }

    /**
     * Exterior walls in line, and where they lie: along the way that has their outside on its left, and away from the building
     */
    private final class Facade
    {
        Facade(List<WallGeometry> walls)
        {
            this.walls = walls;
            WallGeometry w = walls.get(0);
            int outside = w.wall.getInsideSign();
            this.ux = w.dx * outside;
            this.uy = w.dy * outside;
            this.position = getPosition(w.start);
            for (WallGeometry aWall : walls)
            {
                this.from = Math.min(this.from, Math.min(getAlong(aWall.start), getAlong(aWall.end)));
                this.to = Math.max(this.to, Math.max(getAlong(aWall.start), getAlong(aWall.end)));
            }
        }

        double getAlong(Point2D p)
        {
            return p.getX() * this.ux + p.getY() * this.uy;
        }

        double getPosition(Point2D p)
        {
            return p.getX() * this.uy - p.getY() * this.ux;
        }

        Point2D at(double along, double position)
        {
            return new Point2D.Double(this.ux * along + this.uy * position, this.uy * along - this.ux * position);
        }

        boolean isBehind(Facade other)
        {
            return Math.min(this.to, other.to) - Math.max(this.from, other.from) > 1;
        }

        /**
         * @return its piers and openings: {from, to, opening or null, name after the walls and openings}; only its length if there is no more to tell
         */
        List<Object[]> getPieces()
        {
            List<Object[]> pieces = new ArrayList<Object[]>();
            List<WallGeometry> inOrder = new ArrayList<WallGeometry>(this.walls);
            inOrder.sort(Comparator.comparingDouble(aWall -> Math.min(getAlong(aWall.start), getAlong(aWall.end))));
            for (WallGeometry aWall : inOrder)
            {
                double last = Math.min(getAlong(aWall.start), getAlong(aWall.end));
                double end = Math.max(getAlong(aWall.start), getAlong(aWall.end));
                List<Object[]> cuts = new ArrayList<Object[]>();
                for (OpeningNode anOpening : getOpenings(aWall.wall))
                {
                    double a = getAlong(aWall.at(anOpening.getOffsetAlong(), 0));
                    double b = getAlong(aWall.at(anOpening.getOffsetAlong() + anOpening.getWidth(), 0));
                    cuts.add(new Object[] { Math.min(a, b), Math.max(a, b), anOpening });
                }
                cuts.sort(Comparator.comparingDouble(aCut -> (Double) aCut[0]));
                // Named after the opening beside them, they keep their style wherever this one slides
                String next = cuts.isEmpty() ? aWall.wall.getId().getValue() + ":whole" : getName(cuts.get(0)[2], "outbefore");
                for (Object[] aCut : cuts)
                {
                    double a = Math.max(last, (Double) aCut[0]);
                    double b = Math.min(end, (Double) aCut[1]);
                    addPiece(pieces, last, a, null, next);
                    addPiece(pieces, a, b, aCut[2], getName(aCut[2], "out"));
                    next = getName(aCut[2], "outafter");
                    last = Math.max(last, b);
                }
                addPiece(pieces, last, end, null, next);
            }
            return pieces;
        }

        private void addPiece(List<Object[]> pieces, double a, double b, Object opening, String name)
        {
            if (b - a > 0.5)
            {
                pieces.add(new Object[] { a, b, opening, name });
            }
        }

        final List<WallGeometry> walls;

        final double ux;

        final double uy;

        /** How far out it stands */
        final double position;

        double from = Double.MAX_VALUE;

        double to = -Double.MAX_VALUE;
    }

    /**
     * A side of the building: the facades looking the same way, none before another one. Its dimensions are written on common lines, as
     * on the plans of a building permit: the openings and piers of all of them (the width of an opening above the line, its height
     * below it), then the length of each, then the whole.
     */
    private final class Side
    {
        /**
         * @param hidingFacade the one standing before its only facade, null if none
         */
        Side(Facade hidingFacade)
        {
            this.hidingFacade = hidingFacade;
        }

        boolean isFacing(Facade facade)
        {
            Facade first = this.facades.get(0);
            return first.ux * facade.ux + first.uy * facade.uy > 1 - 1e-6 && getStyle() == facade.walls.get(0).wall.getDimensionStyle();
        }

        DimensionStyle getStyle()
        {
            return DimensionStyle.of(this.facades.get(0).walls.get(0).wall.getDimensionStyle());
        }

        boolean isHolding(WallNode wall)
        {
            return this.facades.stream().anyMatch(aFacade -> aFacade.walls.stream().anyMatch(aWall -> aWall.wall == wall));
        }

        private double getFarthestOut()
        {
            return this.facades.stream().mapToDouble(aFacade -> aFacade.position).max().orElse(0);
        }

        /**
         * @return how far from a wall it writes, for its bounds
         */
        double getReach(WallNode wall)
        {
            Facade facade = this.facades.stream().filter(aFacade -> aFacade.walls.stream().anyMatch(aWall -> aWall.wall == wall)).findFirst()
                    .orElseThrow();
            Rectangle2D lower = getLowerExtent();
            double beside = lower == null ? 0 : Math.max(facade.from - lower.getMinX(), lower.getMaxX() - facade.to);
            return Math.max(beside, getFarthestOut() - facade.position + getReachBefore() + SECOND_CHAIN + CHAIN_GAP) + TEXT_SIZE * 2;
        }

        /**
         * @return how far what stands before its facades goes beyond the farthest one, 0 if nothing does
         */
        private double getReachBefore()
        {
            double base = getFarthestOut();
            double reach = 0;
            List<Rectangle2D> boxes = new ArrayList<Rectangle2D>();
            for (Area aShape : WallLayout.this.outsideShapes.get())
            {
                for (Facade aFacade : this.facades)
                {
                    // Along the facade, then away from it
                    Area before = aShape.createTransformedArea(new AffineTransform(aFacade.ux, aFacade.uy, aFacade.uy, -aFacade.ux, 0, 0));
                    before.intersect(new Area(new Rectangle2D.Double(aFacade.from + 1, aFacade.position - 1, aFacade.to - aFacade.from - 2, FAR)));
                    if (!before.isEmpty())
                    {
                        boxes.add(before.getBounds2D());
                    }
                }
            }
            boxes.sort(Comparator.comparingDouble(Rectangle2D::getMinY));
            for (Rectangle2D aBox : boxes)
            {
                if (aBox.getMinY() - base < reach + SECOND_CHAIN)
                {
                    reach = Math.max(reach, aBox.getMaxY() - base);
                }
            }
            return reach;
        }

        /**
         * @return where the storey below lies along this side, null if there is none or it goes no farther
         */
        private Rectangle2D getLowerExtent()
        {
            Facade first = this.facades.get(0);
            Area lower = WallLayout.this.lowerStorey.get();
            return lower.isEmpty() ? null
                    : lower.createTransformedArea(new AffineTransform(first.ux, first.uy, first.uy, -first.ux, 0, 0)).getBounds2D();
        }

        void paint(Graphics2D g2)
        {
            DimensionStyle style = getStyle();
            String id = getId(this.facades.get(0));
            double base = getFarthestOut();
            double from = this.facades.get(0).from;
            double to = this.facades.stream().mapToDouble(aFacade -> aFacade.to).max().orElse(from);
            boolean isDetailed = this.facades.stream().anyMatch(aFacade -> aFacade.getPieces().size() > 1);
            if (this.hidingFacade != null)
            {
                if (isDetailed)
                {
                    this.facades.forEach(aFacade -> aFacade.getPieces().forEach(aPiece -> paintPiece(g2, aPiece, base + HIDDEN_CHAIN, base, style, id + ":pieces")));
                }
                if (!isDetailed || this.hidingFacade.position - base > HIDDEN_ROOM)
                {
                    paintPiece(g2, new Object[] { from, to, null, id + ":total" }, base + HIDDEN_CHAIN + (isDetailed ? HIDDEN_CHAIN_GAP : 0), base, style,
                            id + ":whole");
                }
                return;
            }
            double clear = base + getReachBefore();
            double line = clear + FIRST_CHAIN;
            if (isDetailed)
            {
                for (Facade aFacade : this.facades)
                {
                    for (Object[] aPiece : aFacade.getPieces())
                    {
                        paintPiece(g2, aPiece, line, clear, style, id + ":pieces");
                    }
                }
                line += CHAIN_GAP;
            }
            if (this.facades.size() > 1)
            {
                for (Facade aFacade : this.facades)
                {
                    paintPiece(g2, new Object[] { aFacade.from, aFacade.to, null, getId(aFacade) + ":facade" }, line, clear, style, id + ":facades");
                }
                line += CHAIN_GAP;
            }
            Rectangle2D lower = getLowerExtent();
            if (lower != null && from - lower.getMinX() > 1)
            {
                paintPiece(g2, new Object[] { lower.getMinX(), from, null, id + ":setbackbefore" }, line, clear, style, id + ":whole");
            }
            if (lower != null && lower.getMaxX() - to > 1)
            {
                paintPiece(g2, new Object[] { to, lower.getMaxX(), null, id + ":setbackafter" }, line, clear, style, id + ":whole");
            }
            paintPiece(g2, new Object[] { from, to, null, id + ":total" }, line, clear, style, id + ":whole");
        }

        private String getId(Facade facade)
        {
            return facade.walls.get(0).wall.getId().getValue();
        }

        /**
         * @param position of the dimension line, away from the building
         * @param clear up to where something stands before the facades: the lines tying the dimension to them start there
         */
        private void paintPiece(Graphics2D g2, Object[] piece, double position, double clear, DimensionStyle style, String row)
        {
            Facade first = this.facades.get(0);
            double a = (Double) piece[0];
            double b = (Double) piece[1];
            Color color = WallLayout.this.dimensionStyles.getInk(g2, row, (String) piece[3], style, first.at(a, position), first.at(b, position), null);
            if (color == null)
            {
                return;
            }
            PlanDrawing.drawDimensionLine(g2, first.at(a, clear), first.at(b, clear), position - clear, color);
            double angle = PlanDrawing.getReadableAngle(Math.atan2(first.uy, first.ux));
            double upX = Math.sin(angle);
            double upY = -Math.cos(angle);
            Point2D onLine = first.at((a + b) / 2, position);
            if (piece[2] == null)
            {
                drawLabel(g2, PlanDrawing.formatCentimeters(b - a), onLine, upX, upY, 1, angle, TEXT_SIZE, color);
                return;
            }
            OpeningNode opening = (OpeningNode) piece[2];
            drawLabel(g2, opening.getWidthText(), onLine, upX, upY, 1, angle, TEXT_SIZE, color);
            drawLabel(g2, opening.getHeightText(), onLine, upX, upY, -1, angle, TEXT_SIZE, color);
        }

        /** Along the building */
        final List<Facade> facades = new ArrayList<Facade>();

        final Facade hidingFacade;

        private static final double FAR = 1e5;
    }

    /**
     * @return a wall and the exterior walls going on in line from its ends, their outside on the same side, their dimensions
     *         written in the same style
     */
    private List<WallGeometry> getFacade(WallGeometry w)
    {
        List<WallGeometry> facade = new ArrayList<WallGeometry>();
        facade.add(w);
        for (int i = 0; i < facade.size(); i++)
        {
            for (WallGeometry v : this.geometries.values())
            {
                if (!facade.contains(v) && isSameFacade(facade.get(i), v))
                {
                    facade.add(v);
                }
            }
        }
        return facade;
    }

    private boolean isSameFacade(WallGeometry w, WallGeometry v)
    {
        if (v.wall.getKind() != WallKind.EXTERIOR || !v.wall.getDimensions() || v.length < 1
                || v.wall.getDimensionStyle() != w.wall.getDimensionStyle() || Math.abs(w.dx * v.dy - w.dy * v.dx) > 1e-3)
        {
            return false;
        }
        boolean isSameWay = w.dx * v.dx + w.dy * v.dy > 0;
        if (w.wall.getInsideSign() != (isSameWay ? v.wall.getInsideSign() : -v.wall.getInsideSign()))
        {
            return false;
        }
        // One goes on where the other stops
        Point2D next = isSameWay ? v.start : v.end;
        Point2D previous = isSameWay ? v.end : v.start;
        return next.distance(w.end) < WallNode.JOINT_TOLERANCE || previous.distance(w.start) < WallNode.JOINT_TOLERANCE;
    }

    /**
     * Writes a number beside a dimension line, above it (side 1) or below it (side -1) as read
     */
    private void drawLabel(Graphics2D g2, String text, Point2D onLine, double upX, double upY, int side, double angle,
            double size, Color color)
    {
        double distance = side * size * 0.75;
        Point2D center = new Point2D.Double(onLine.getX() + upX * distance, onLine.getY() + upY * distance);
        PlanDrawing.drawText(g2, text, size, false, center, angle, color);
    }

    /**
     * @return the box around the walls and their dimension chains
     */
    public Rectangle2D getDrawnBounds(WallNode wall)
    {
        Rectangle2D bounds = getOutline(wall).getBounds2D();
        if (wall.getKind() == WallKind.EXTERIOR && wall.getDimensions())
        {
            double reach = getSides().stream().filter(aSide -> aSide.isHolding(wall)).mapToDouble(aSide -> aSide.getReach(wall)).max()
                    .orElse(0);
            bounds = new Rectangle2D.Double(bounds.getX() - reach, bounds.getY() - reach, bounds.getWidth() + 2 * reach,
                    bounds.getHeight() + 2 * reach);
        }
        Rectangle2D rooms = getRoomsBounds();
        if (rooms != null)
        {
            // The dimensions inside the rooms are drawn with the walls: every wall shows wherever they are
            bounds.add(rooms);
        }
        return bounds;
    }

    /**
     * @return the rooms: the free surfaces the walls enclose (openings closed), largest first
     */
    public List<Area> getRooms()
    {
        if (this.rooms == null)
        {
            this.rooms = computeRooms();
        }
        return this.rooms;
    }

    private List<Area> computeRooms()
    {
        List<Area> found = new ArrayList<Area>();
        Area solid = getSolidUnion();
        if (solid.isEmpty())
        {
            return found;
        }
        Rectangle2D bounds = solid.getBounds2D();
        Rectangle2D around = new Rectangle2D.Double(bounds.getX() - 100, bounds.getY() - 100, bounds.getWidth() + 200,
                bounds.getHeight() + 200);
        Area free = new Area(around);
        free.subtract(solid);
        List<List<Point2D>> loops = PlanGeometry.getLoops(free);
        double aroundArea = around.getWidth() * around.getHeight();
        double outerSign = 0;
        for (List<Point2D> aLoop : loops)
        {
            double signed = PlanGeometry.getSignedArea(aLoop);
            if (Math.abs(signed) > aroundArea * 0.999)
            {
                outerSign = Math.signum(signed);
            }
        }
        for (List<Point2D> aLoop : loops)
        {
            double signed = PlanGeometry.getSignedArea(aLoop);
            // The outer boundary of a free piece turns like the frame around the walls; the others are walls seen from outside
            if (Math.abs(signed) > aroundArea * 0.999 || Math.signum(signed) != outerSign || Math.abs(signed) < MIN_ROOM_AREA)
            {
                continue;
            }
            Area room = new Area(PlanGeometry.toPath(aLoop));
            room.intersect(free);
            Rectangle2D roomBounds = room.getBounds2D();
            if (room.isEmpty() || roomBounds.getMinX() <= around.getMinX() + 1 || roomBounds.getMaxX() >= around.getMaxX() - 1
                    || roomBounds.getMinY() <= around.getMinY() + 1 || roomBounds.getMaxY() >= around.getMaxY() - 1)
            {
                continue;
            }
            found.add(room);
        }
        found.sort(Comparator.comparingDouble((Area a) -> -PlanDrawing.getSurface(a)));
        return found;
    }

    /**
     * @return the box around the rooms, null if the walls enclose none
     */
    private Rectangle2D getRoomsBounds()
    {
        Rectangle2D bounds = null;
        for (Area aRoom : getRooms())
        {
            Rectangle2D roomBounds = aRoom.getBounds2D();
            if (bounds == null)
            {
                bounds = roomBounds;
            }
            else
            {
                bounds.add(roomBounds);
            }
        }
        return bounds;
    }

    /**
     * A side of a room: a straight piece of its outline, the face of a wall
     */
    private static final class RoomSide
    {
        RoomSide(int room, Point2D p, Point2D q, Point2D inside)
        {
            this.room = room;
            this.p = p;
            this.q = q;
            this.length = p.distance(q);
            this.dx = (q.getX() - p.getX()) / this.length;
            this.dy = (q.getY() - p.getY()) / this.length;
            this.inside = inside;
        }

        /** Index of its room in the rooms of the layout */
        final int room;

        /** Its index among the sides of all the rooms */
        int index;

        final Point2D p;

        final Point2D q;

        final double length;

        final double dx;

        final double dy;

        final Point2D inside;

        /** The wall whose face it is, null if none */
        WallGeometry wall;

        /** Its name in that wall: face, rank among the sides of rooms lying on that face */
        String name;

        /** Where its start lies along the wall, from the start of the wall */
        double startOnWall;

        /** 1 if it goes the way of the wall, -1 otherwise */
        double wallSign;
    }

    /**
     * @return the sides of all the rooms, each with the wall whose face it is
     */
    private List<RoomSide> getRoomSides()
    {
        if (this.roomSides != null)
        {
            return this.roomSides;
        }
        List<RoomSide> sides = new ArrayList<RoomSide>();
        List<Area> allRooms = getRooms();
        for (int r = 0; r < allRooms.size(); r++)
        {
            Area room = allRooms.get(r);
            for (List<Point2D> aLoop : PlanGeometry.getLoops(room))
            {
                List<Point2D> corners = removeAlignedPoints(aLoop);
                for (int i = 0; i < corners.size(); i++)
                {
                    Point2D p = corners.get(i);
                    Point2D q = corners.get((i + 1) % corners.size());
                    double length = p.distance(q);
                    if (length < 1)
                    {
                        continue;
                    }
                    double dx = (q.getX() - p.getX()) / length;
                    double dy = (q.getY() - p.getY()) / length;
                    double mx = (p.getX() + q.getX()) / 2;
                    double my = (p.getY() + q.getY()) / 2;
                    Point2D inside = room.contains(mx + dy * 0.5, my - dx * 0.5) ? new Point2D.Double(dy, -dx)
                            : new Point2D.Double(-dy, dx);
                    RoomSide aSide = new RoomSide(r, p, q, inside);
                    aSide.index = sides.size();
                    sides.add(aSide);
                }
            }
        }
        // Each side on the face of a wall
        for (RoomSide aSide : sides)
        {
            Point2D middle = new Point2D.Double((aSide.p.getX() + aSide.q.getX()) / 2, (aSide.p.getY() + aSide.q.getY()) / 2);
            double bestGap = FACE_TOLERANCE;
            for (WallGeometry w : this.geometries.values())
            {
                if (Math.abs(w.dx * aSide.dy - w.dy * aSide.dx) > 0.02)
                {
                    continue;
                }
                double rx = middle.getX() - w.start.getX();
                double ry = middle.getY() - w.start.getY();
                double along = rx * w.dx + ry * w.dy;
                double across = -rx * w.dy + ry * w.dx;
                double reach = w.wall.getThickness() + w.startExtension + w.endExtension + 1;
                if (along < -reach || along > w.length + reach)
                {
                    continue;
                }
                for (int f = 0; f < 2; f++)
                {
                    double gap = Math.abs(across - w.faces[f]);
                    if (gap < bestGap)
                    {
                        bestGap = gap;
                        aSide.wall = w;
                        aSide.name = String.valueOf(f);
                    }
                }
            }
            if (aSide.wall != null)
            {
                WallGeometry w = aSide.wall;
                aSide.startOnWall = (aSide.p.getX() - w.start.getX()) * w.dx + (aSide.p.getY() - w.start.getY()) * w.dy;
                aSide.wallSign = aSide.dx * w.dx + aSide.dy * w.dy > 0 ? 1 : -1;
            }
        }
        this.roomSides = sides;
        return sides;
    }

    /**
     * @param roomsWithoutDimensions points of the rooms whose dimensions are not drawn
     * @return the dimensions drawn inside the rooms: from each side to the side facing it (once for two sides facing each
     *         other), near its top or left end unless the user moved it; along each side holding doors or windows, the chain
     *         of its piers and openings
     */
    public List<RoomDimension> getRoomDimensions(List<Point2D> roomsWithoutDimensions)
    {
        List<RoomDimension> dimensions = new ArrayList<RoomDimension>();
        List<Area> allRooms = getRooms();
        List<RoomSide> sides = getRoomSides();
        Map<String, Object[]> acrossByPair = new LinkedHashMap<String, Object[]>();
        Map<RoomSide, RoomDimension> chains = new LinkedHashMap<RoomSide, RoomDimension>();
        for (RoomSide aSide : findChainSides(allRooms, sides, roomsWithoutDimensions))
        {
            RoomDimension chain = createOpeningChain(aSide);
            if (chain != null && aSide.length >= MIN_DIMENSION)
            {
                chains.put(aSide, chain);
            }
        }
        dimensions.addAll(chains.values());
        for (RoomSide aSide : sides)
        {
            Area room = allRooms.get(aSide.room);
            if (roomsWithoutDimensions.stream().anyMatch(room::contains) || aSide.length < MIN_DIMENSION)
            {
                continue;
            }
            // Across: from a point of the side, straight to the side in front
            boolean isFromStart = aSide.dx + aSide.dy > 1e-6;
            double inset = Math.min(ROOM_DIMENSION_INSET, aSide.length / 3);
            double defaultAlong = isFromStart ? inset : aSide.length - inset;
            defaultAlong = keepOffStairs(aSide, keepOffChains(aSide, defaultAlong, chains));
            double[] stored = getStored(aSide, "A");
            double along = stored == null || Double.isNaN(stored[1]) ? defaultAlong
                    : Math.max(1, Math.min(aSide.length - 1, (stored[1] - aSide.startOnWall) * aSide.wallSign));
            Point2D from = new Point2D.Double(aSide.p.getX() + aSide.dx * along, aSide.p.getY() + aSide.dy * along);
            Object[] hit = castRay(from, aSide.inside, aSide);
            if (hit != null && ((Point2D) hit[0]).distance(from) >= MIN_DIMENSION && (stored != null || aSide.length > RECESS))
            {
                RoomDimension across = createDimension(aSide, "A", false, along, defaultAlong, stored);
                // No wall keeps the style of one starting from none
                across.addPiece(from, (Point2D) hit[0],
                        aSide.wall != null ? null : "across" + Math.round(from.getX()) + "," + Math.round(from.getY()));
                RoomSide facing = (RoomSide) hit[1];
                int a = aSide.index;
                int b = facing.index;
                String pair = Math.min(a, b) + "-" + Math.max(a, b);
                Object[] former = acrossByPair.get(pair);
                double preference = (stored != null ? 10 : 0) + aSide.inside.getX() + aSide.inside.getY();
                if (former == null || preference > (Double) former[1])
                {
                    acrossByPair.put(pair, new Object[] { across, preference, getLineKey(aSide.room, from, (Point2D) hit[0]) });
                }
            }
        }
        // A room whose sides are cut by doors or corners would tell the same distance several times
        Map<String, Object[]> acrossByLine = new LinkedHashMap<String, Object[]>();
        for (Object[] anAcross : acrossByPair.values())
        {
            acrossByLine.merge((String) anAcross[2], anAcross, (a, b) -> (Double) b[1] > (Double) a[1] ? b : a);
        }
        for (Object[] anAcross : acrossByLine.values())
        {
            dimensions.add((RoomDimension) anAcross[0]);
        }
        return dimensions;
    }

    /**
     * @return what two dimensions of a same room measuring the same thing share: their direction, where they start and end
     */
    private String getLineKey(int room, Point2D p, Point2D q)
    {
        double length = Math.max(1e-9, p.distance(q));
        double dx = (q.getX() - p.getX()) / length;
        double dy = (q.getY() - p.getY()) / length;
        double sign = dx + dy < -1e-9 || Math.abs(dx + dy) < 1e-9 && dx < 0 ? -1 : 1;
        long from = Math.round((p.getX() * dx + p.getY() * dy) * sign);
        long to = Math.round((q.getX() * dx + q.getY() * dy) * sign);
        return room + ":" + Math.round(dx * sign * 100) + ":" + Math.round(dy * sign * 100) + ":" + Math.min(from, to) + ":" + Math.max(from, to);
    }

    /**
     * A door opens between two rooms: it is dimensioned once, in the larger one that shows its dimensions
     *
     * @return the sides whose openings are dimensioned, with those whose chain the user moved
     */
    private Set<RoomSide> findChainSides(List<Area> allRooms, List<RoomSide> sides, List<Point2D> roomsWithoutDimensions)
    {
        Set<RoomSide> found = new HashSet<RoomSide>();
        Map<OpeningNode, RoomSide> sideByOpening = new HashMap<OpeningNode, RoomSide>();
        Map<Integer, Double> surfaces = new HashMap<Integer, Double>();
        for (RoomSide aSide : sides)
        {
            Area room = allRooms.get(aSide.room);
            if (roomsWithoutDimensions.stream().anyMatch(room::contains))
            {
                continue;
            }
            if (getStored(aSide, "C") != null)
            {
                found.add(aSide);
            }
            double surface = surfaces.computeIfAbsent(aSide.room, anIndex -> PlanDrawing.getSurface(room));
            for (OpeningNode anOpening : findOpeningsAlong(aSide).keySet())
            {
                RoomSide known = sideByOpening.get(anOpening);
                if (known == null || surface > surfaces.get(known.room))
                {
                    sideByOpening.put(anOpening, aSide);
                }
            }
        }
        found.addAll(sideByOpening.values());
        return found;
    }

    /**
     * @return the place the nearest to the wanted one where a dimension going across a room isn't written upon the chain of its doors and
     *         windows; the farthest from them if there is too little room
     */
    private double keepOffChains(RoomSide side, double wanted, Map<RoomSide, RoomDimension> chains)
    {
        List<Double> places = new ArrayList<Double>();
        for (Map.Entry<RoomSide, RoomDimension> aChain : chains.entrySet())
        {
            RoomSide other = aChain.getKey();
            if (other.room == side.room && Math.abs(other.dx * side.dx + other.dy * side.dy) < 0.05)
            {
                Line2D line = aChain.getValue().getLines().get(0);
                places.add((line.getX1() - side.p.getX()) * side.dx + (line.getY1() - side.p.getY()) * side.dy);
            }
        }
        double farthest = wanted;
        double largestGap = 0;
        for (double aShift = 0; !places.isEmpty() && aShift < side.length; aShift += 1)
        {
            for (double anAlong : new double[] { wanted + aShift, wanted - aShift })
            {
                double gap = places.stream().mapToDouble(aPlace -> Math.abs(aPlace - anAlong)).min().orElse(0);
                boolean isInside = anAlong > SIDE_GAP && anAlong < side.length - SIDE_GAP;
                if (isInside && gap >= MIN_CHAIN_GAP)
                {
                    return anAlong;
                }
                if (isInside && gap > largestGap + 0.5)
                {
                    farthest = anAlong;
                    largestGap = gap;
                }
            }
        }
        return farthest;
    }

    /** The end of a wall sticking out by so little tells nothing of the room */
    private static final double RECESS = 25;

    /** So that the numbers of a line aren't written upon those of the next one */
    private static final double MIN_CHAIN_GAP = 32;

    private static final double SIDE_GAP = 16;

    /**
     * @return the place the nearest to the wanted one where a dimension going across a room from one of its sides crosses no
     *         staircase; the wanted one if there is none
     */
    private double keepOffStairs(RoomSide side, double wanted)
    {
        List<Area> stairs = this.stairsShapes.get();
        for (double aMargin : stairs.isEmpty() ? new double[0] : STAIRS_MARGINS)
        {
            for (double aShift = 0; aShift < side.length; aShift += 5)
            {
                for (double anAlong : new double[] { wanted + aShift, wanted - aShift })
                {
                    if (anAlong >= Math.min(wanted, STAIRS_MARGINS[0]) && anAlong <= side.length - Math.min(side.length - wanted, STAIRS_MARGINS[0])
                            && !isCrossingStairs(side, anAlong, aMargin, stairs))
                    {
                        return anAlong;
                    }
                }
            }
        }
        return wanted;
    }

    private boolean isCrossingStairs(RoomSide side, double along, double margin, List<Area> stairs)
    {
        Point2D from = new Point2D.Double(side.p.getX() + side.dx * along, side.p.getY() + side.dy * along);
        Object[] hit = castRay(from, side.inside, side);
        if (hit == null)
        {
            return true;
        }
        Line2D line = new Line2D.Double(from, (Point2D) hit[0]);
        for (Area aStaircase : stairs)
        {
            Rectangle2D box = aStaircase.getBounds2D();
            if (line.intersects(box.getX() - margin, box.getY() - margin, box.getWidth() + 2 * margin, box.getHeight() + 2 * margin))
            {
                return true;
            }
        }
        return false;
    }

    /**
     * @return what the user chose for a dimension of a side: {anchor, place or NaN, style index}, null if nothing
     */
    private double[] getStored(RoomSide side, String kind)
    {
        return side.wall == null ? null
                : side.wall.wall.getInsideDimension(side.name + kind, side.startOnWall,
                        side.startOnWall + side.wallSign * side.length);
    }

    private RoomDimension createDimension(RoomSide side, String kind, boolean isChain, double value, double defaultValue,
            double[] stored)
    {
        int styleIndex = stored == null ? 0 : (int) stored[2];
        DimensionStyle style = styleIndex >= 0 && styleIndex < DimensionStyle.values().length
                ? DimensionStyle.values()[styleIndex] : DimensionStyle.NORMAL;
        return new RoomDimension(side.wall == null ? null : side.wall.wall, side.name + kind, isChain, side.p,
                new Point2D.Double(side.dx, side.dy), side.inside, side.length, value, defaultValue, side.startOnWall,
                side.wallSign, style);
    }

    /**
     * @return {the point where a ray from a point of a side of a room, toward its inside, leaves the room; the side it reaches
     *         there}, null if none
     */
    private Object[] castRay(Point2D from, Point2D direction, RoomSide start)
    {
        double best = Double.MAX_VALUE;
        RoomSide reached = null;
        for (RoomSide aSide : getRoomSides())
        {
            if (aSide.room != start.room || aSide == start)
            {
                continue;
            }
            double ex = aSide.q.getX() - aSide.p.getX();
            double ey = aSide.q.getY() - aSide.p.getY();
            double cross = direction.getX() * ey - direction.getY() * ex;
            if (Math.abs(cross) < 1e-9)
            {
                continue;
            }
            double wx = aSide.p.getX() - from.getX();
            double wy = aSide.p.getY() - from.getY();
            double t = (wx * ey - wy * ex) / cross;
            double u = (wx * direction.getY() - wy * direction.getX()) / cross;
            if (t > 0.5 && t < best && u >= -1e-6 && u <= 1 + 1e-6)
            {
                best = t;
                reached = aSide;
            }
        }
        if (reached == null)
        {
            return null;
        }
        return new Object[] { new Point2D.Double(from.getX() + direction.getX() * best, from.getY() + direction.getY() * best),
                reached };
    }

    /**
     * @return the chain of the piers and openings of a side of a room, null if it has no opening
     */
    private RoomDimension createOpeningChain(RoomSide side)
    {
        return createOpeningChain(side, new ArrayList<Map.Entry<OpeningNode, double[]>>(findOpeningsAlong(side).entrySet()));
    }

    /**
     * @return the doors and windows of a side of a room, with where they start and end along it
     */
    private Map<OpeningNode, double[]> findOpeningsAlong(RoomSide side)
    {
        Map<OpeningNode, double[]> openingsAlong = new LinkedHashMap<OpeningNode, double[]>();
        for (OpeningNode anOpening : this.openings)
        {
            WallNode wall = anOpening.getWall();
            WallGeometry w = wall == null ? null : this.geometries.get(wall);
            Shape cut = getOpeningCut(anOpening);
            if (w == null || cut == null || Math.abs(w.dx * side.dy - w.dy * side.dx) > 0.05)
            {
                continue;
            }
            double from = Double.MAX_VALUE;
            double to = -Double.MAX_VALUE;
            double nearest = Double.MAX_VALUE;
            for (List<Point2D> aCutLoop : PlanGeometry.getLoops(cut))
            {
                for (Point2D c : aCutLoop)
                {
                    double along = (c.getX() - side.p.getX()) * side.dx + (c.getY() - side.p.getY()) * side.dy;
                    double across = Math.abs(-(c.getX() - side.p.getX()) * side.dy + (c.getY() - side.p.getY()) * side.dx);
                    from = Math.min(from, along);
                    to = Math.max(to, along);
                    nearest = Math.min(nearest, across);
                }
            }
            from = Math.max(0, from);
            to = Math.min(side.length, to);
            if (nearest < 3 && to - from > 1)
            {
                openingsAlong.put(anOpening, new double[] { from, to });
            }
        }
        return openingsAlong;
    }

    private RoomDimension createOpeningChain(RoomSide side, List<Map.Entry<OpeningNode, double[]>> openingsAlong)
    {
        if (openingsAlong.isEmpty())
        {
            return null;
        }
        openingsAlong.sort(Comparator.comparingDouble(anEntry -> anEntry.getValue()[0]));
        double[] stored = getStored(side, "C");
        RoomDimension chain = createDimension(side, "C", true,
                stored == null || Double.isNaN(stored[1]) ? OPENING_CHAIN : stored[1], OPENING_CHAIN, stored);
        double last = 0;
        String next = getName(openingsAlong.get(0).getKey(), side.name + "before");
        for (Map.Entry<OpeningNode, double[]> anEntry : openingsAlong)
        {
            double[] anOpening = anEntry.getValue();
            if (anOpening[0] - last > 0.5)
            {
                addPiece(chain, side, last, anOpening[0], next);
            }
            if (anOpening[1] - Math.max(last, anOpening[0]) > 0.5)
            {
                addPiece(chain, side, Math.max(last, anOpening[0]), anOpening[1], getName(anEntry.getKey(), side.name));
            }
            last = Math.max(last, anOpening[1]);
            next = getName(anEntry.getKey(), side.name + "after");
        }
        if (side.length - last > 0.5)
        {
            addPiece(chain, side, last, side.length, next);
        }
        return chain;
    }

    private String getName(Object opening, String name)
    {
        return ((OpeningNode) opening).getId().getValue() + ":" + name;
    }

    private void addPiece(RoomDimension chain, RoomSide side, double from, double to, String name)
    {
        chain.addPiece(new Point2D.Double(side.p.getX() + side.dx * from, side.p.getY() + side.dy * from),
                new Point2D.Double(side.p.getX() + side.dx * to, side.p.getY() + side.dy * to), name);
    }

    /**
     * @return the corners of a polygon, without the points lying on the line of their neighbors
     */
    private List<Point2D> removeAlignedPoints(List<Point2D> loop)
    {
        List<Point2D> corners = new ArrayList<Point2D>(loop);
        boolean removed = true;
        while (removed && corners.size() > 3)
        {
            removed = false;
            for (int i = 0; i < corners.size(); i++)
            {
                Point2D a = corners.get((i + corners.size() - 1) % corners.size());
                Point2D b = corners.get(i);
                Point2D c = corners.get((i + 1) % corners.size());
                double cross = (b.getX() - a.getX()) * (c.getY() - b.getY()) - (b.getY() - a.getY()) * (c.getX() - b.getX());
                if (a.distance(b) < 0.01 || Math.abs(cross) < 0.01 * Math.max(1, a.distance(c)))
                {
                    corners.remove(i);
                    removed = true;
                    break;
                }
            }
        }
        return corners;
    }

    /**
     * @param point a point of the plan
     * @return the free surface enclosed by the walls around the point (openings closed), null if the walls don't enclose it
     */
    public Area findEnclosure(Point2D point)
    {
        String key = point.getX() + ";" + point.getY();
        if (this.enclosures.containsKey(key))
        {
            Area found = this.enclosures.get(key);
            return found == null ? null : (Area) found.clone();
        }
        Area found = computeEnclosure(point);
        this.enclosures.put(key, found);
        return found == null ? null : (Area) found.clone();
    }

    private Area computeEnclosure(Point2D point)
    {
        Area solid = getSolidUnion();
        if (solid.isEmpty() || solid.contains(point))
        {
            return null;
        }
        Rectangle2D bounds = solid.getBounds2D();
        if (!bounds.contains(point))
        {
            return null;
        }
        Rectangle2D around = new Rectangle2D.Double(bounds.getX() - 100, bounds.getY() - 100, bounds.getWidth() + 200,
                bounds.getHeight() + 200);
        Area free = new Area(around);
        free.subtract(solid);
        List<Point2D> smallest = null;
        double smallestArea = Double.MAX_VALUE;
        double aroundArea = around.getWidth() * around.getHeight();
        for (List<Point2D> aLoop : PlanGeometry.getLoops(free))
        {
            double area = Math.abs(PlanGeometry.getSignedArea(aLoop));
            if (area > aroundArea * 0.999 || area >= smallestArea || !PlanGeometry.toPath(aLoop).contains(point))
            {
                continue;
            }
            smallest = aLoop;
            smallestArea = area;
        }
        if (smallest == null)
        {
            return null;
        }
        Area enclosure = new Area(PlanGeometry.toPath(smallest));
        enclosure.intersect(free);
        // The outside of the building is no room: it reaches the frame around the walls
        Rectangle2D enclosureBounds = enclosure.getBounds2D();
        if (enclosureBounds.getMinX() <= around.getMinX() + 1 || enclosureBounds.getMaxX() >= around.getMaxX() - 1
                || enclosureBounds.getMinY() <= around.getMinY() + 1 || enclosureBounds.getMaxY() >= around.getMaxY() - 1)
        {
            return null;
        }
        return enclosure;
    }

    private final Map<String, Area> enclosures = new java.util.HashMap<String, Area>();

    private final List<WallNode> walls;

    private final List<OpeningNode> openings;

    private final Map<WallNode, WallGeometry> geometries = new IdentityHashMap<WallNode, WallGeometry>();

    private final Map<WallNode, Shape> partitionOutlines = new IdentityHashMap<WallNode, Shape>();

    private Area solidUnion;

    private Area footprint;

    /** Of all the walls, made at the first drawing */
    private Materials materials;

    private List<Area> rooms;

    private List<RoomSide> roomSides;

    private Area openingCuts;

    private List<Side> sides;

    private Supplier<Area> lowerStorey = Area::new;

    private Supplier<List<Area>> outsideShapes = List::of;

    private Supplier<List<Area>> stairsShapes = List::of;

    /** Room left beside the stairs by the dimensions of a room: for their own dimensions if possible */
    private static final double[] STAIRS_MARGINS = { 60, 8 };

    /** Distance of the chain of openings and piers from the outside face */
    static final double FIRST_CHAIN = 60;

    /** Distance of the chain of the whole length */
    static final double SECOND_CHAIN = 110;

    /** Between a chain and the next one */
    private static final double CHAIN_GAP = SECOND_CHAIN - FIRST_CHAIN;

    /** Same as the first two, for a facade standing behind another one */
    private static final double HIDDEN_CHAIN = 30;

    private static final double HIDDEN_CHAIN_GAP = 34;

    /** Room asked before such a facade to write its whole length too */
    private static final double HIDDEN_ROOM = 130;

    static final double TEXT_SIZE = 14;

    /** Size of the dimensions written inside the building (partitions, rooms) */
    static final double INNER_TEXT_SIZE = 12;

    /** Distance of the chain of the openings of a side of a room from its face */
    private static final double OPENING_CHAIN = 25;

    /** Distance of the width and the depth of a room from the top and the left of the room: beyond the swing of the leaves */
    private static final double ROOM_DIMENSION_INSET = 100;

    /** A free surface smaller than this (cm²) is no room: no dimension */
    private static final double MIN_ROOM_AREA = 5000;

    /** A side of a room lies on the face of a wall within this distance */
    private static final double FACE_TOLERANCE = 1;

    /** A side of a room or a piece of it shorter than this is not measured */
    private static final double MIN_DIMENSION = 20;

    /** A partition stopping this short of an exterior or bearing wall still goes into it */
    static final double ABUTMENT_REACH = 15;

    /** An end lying deeper than this in another wall goes through it */
    private static final double WITHIN = 0.6;

    /** Sine of the angle from which two walls are square to each other */
    private static final double SQUARE_SINE = 0.98;

    /** Sine of the smallest angle under which a wall stops on another one, instead of going along it */
    static final double ABUTMENT_SINE = 0.25;

    private static final double HATCH_SPACING = 6;
}
