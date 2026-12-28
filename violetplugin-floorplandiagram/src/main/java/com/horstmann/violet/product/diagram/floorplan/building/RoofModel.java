package com.horstmann.violet.product.diagram.floorplan.building;

import java.awt.geom.Area;
import java.awt.geom.Point2D;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The roofs of a building as they cut each other: at each point the highest one is seen, their ridges, hips and valleys are where
 * their planes meet. Computed exactly, once for a state of the building; the plans, the sections and the volume are all drawn from
 * it.
 */
final class RoofModel
{
    RoofModel(IBuilding building, List<RoofNode> roofs, List<RoofElementNode> elements)
    {
        this.building = building;
        for (RoofNode aRoof : roofs)
        {
            this.bodies.put(aRoof, aRoof.createBody());
            this.levels.put(aRoof, aRoof.findLevel());
        }
        Map<RoofNode, RoofBody> stopped = new LinkedHashMap<RoofNode, RoofBody>();
        this.bodies.forEach((aRoof, aBody) -> stopped.put(aRoof, stopInOtherRoofs(aBody)));
        this.bodies.putAll(stopped);
        for (RoofNode aRoof : roofs)
        {
            findOpenings(aRoof);
        }
        for (RoofElementNode anElement : elements)
        {
            Host host = anElement.getKind() == RoofElementKind.DORMER ? findHost(anElement.getAnchor()) : null;
            if (host != null)
            {
                this.dormers.add(createDormer(anElement, host));
            }
        }
    }

    private Dormer createDormer(RoofElementNode element, Host host)
    {
        RoofBody inner = element.createDormerBody(host, true);
        return new Dormer(element, host, element.createDormerBody(host, false), inner, element.createDormerOpening(host, inner));
    }

    /**
     * Stops a wing in the roof it goes into: past the ridge of this one, its end has no overhang, and no tip of it comes out of the
     * other slope
     */
    private RoofBody stopInOtherRoofs(RoofBody body)
    {
        List<RoofBody> others = new ArrayList<RoofBody>(this.bodies.values());
        others.removeIf(aBody -> aBody == body || getIndex(aBody) != getIndex(body));
        if (others.isEmpty() || body.getParapet() > 0)
        {
            return body;
        }
        RoofBody stopped = body;
        List<Point2D> corners = body.getRoof().getOutlineOnGraph();
        for (int i = 0; i < corners.size(); i++)
        {
            Point2D p = corners.get(i);
            Point2D q = corners.get((i + 1) % corners.size());
            double overhang = body.getRoof().getSides().get(i).overhang();
            double[] half = body.getHalves().get(i);
            for (RoofBody anOther : others)
            {
                double x = (p.getX() + q.getX()) / 2;
                double y = (p.getY() + q.getY()) / 2;
                double outX = x - half[0] * overhang;
                double outY = y - half[1] * overhang;
                // A gable on the facade of the other one comes out before it, over its eaves
                boolean isInside = RoofFitter.getDepth(anOther.getRoof().getOutlineOnGraph(), x, y) > 1;
                if (overhang > 0 && isInside && anOther.contains(p.getX(), p.getY()) && anOther.contains(q.getX(), q.getY()) && anOther.contains(outX, outY)
                        && anOther.getTop(outX, outY) < anOther.getTop(x, y) - 1e-6)
                {
                    stopped = stopped.stopBefore(i, overhang);
                    break;
                }
            }
        }
        for (RoofBody anOther : others)
        {
            stopped = removeTips(stopped, anOther, others);
        }
        return stopped;
    }

    /**
     * @return a roof stopped before its parts coming out of the slopes of another one, all within its edges, apart from the rest
     */
    private RoofBody removeTips(RoofBody body, RoofBody other, List<RoofBody> others)
    {
        List<RoofPiece> pieces = body.createPieces();
        for (RoofBody aBody : others)
        {
            List<RoofPiece> left = new ArrayList<RoofPiece>();
            pieces.forEach(aPiece -> left.addAll(aPiece.subtract(aBody.getHiding(aPiece.getPlane(), true))));
            pieces = left;
        }
        Area seen = new Area();
        pieces.forEach(aPiece -> seen.add(new Area(aPiece.toCleanPath())));
        List<List<Point2D>> tips = new ArrayList<List<Point2D>>();
        List<List<Point2D>> rest = new ArrayList<List<Point2D>>();
        for (List<Point2D> aLoop : PlanGeometry.getLoops(seen))
        {
            boolean isWithin = aLoop.stream().allMatch(p -> other.contains(p.getX(), p.getY()));
            (isWithin ? tips : rest).add(aLoop);
        }
        if (rest.isEmpty())
        {
            return body; // a small roof on a large one
        }
        RoofBody stopped = body;
        for (List<Point2D> aTip : tips)
        {
            for (int i = 0; i < stopped.getHalves().size(); i++)
            {
                double[] half = stopped.getHalves().get(i);
                double start = aTip.stream().mapToDouble(p -> half[0] * p.getX() + half[1] * p.getY() + half[2]).max().orElse(0);
                double end = rest.stream().flatMap(List::stream).mapToDouble(p -> half[0] * p.getX() + half[1] * p.getY() + half[2]).min()
                        .orElse(0);
                if (start > 0 && end > start - 1)
                {
                    stopped = stopped.stopBefore(i, start);
                    break;
                }
            }
        }
        return stopped;
    }

    /**
     * Finds the storeys a roof goes around: it is open inside their walls. A storey in the roof (an attic) is no such one: it has no
     * roof of its own, and one can stand in it under this one.
     */
    private void findOpenings(RoofNode roof)
    {
        Area roofed = new Area();
        Area bare = new Area();
        RoofBody body = this.bodies.get(roof);
        int index = getIndex(body);
        List<PlanLevel> all = this.building == null ? List.of() : this.building.getLevels();
        for (int i = index + 1; i > 0 && i < all.size(); i++)
        {
            if (all.get(i).isAttic())
            {
                continue;
            }
            for (List<Point2D> aLoop : PlanGeometry.getLoops(all.get(i).getFootprint()))
            {
                Area storey = PlanGeometry.toArea(aLoop);
                Area covered = new Area();
                for (RoofBody aBody : this.bodies.values())
                {
                    if (getIndex(aBody) >= i)
                    {
                        covered.add(PlanGeometry.toArea(aBody.getRoof().getOutlineOnGraph()));
                    }
                }
                covered.intersect(storey);
                Area high = getHighPart(body, all.get(i).getElevation() + LIVING_HEIGHT);
                high.intersect(storey);
                if (PlanDrawing.getSurface(covered) > PlanDrawing.getSurface(storey) / 2)
                {
                    roofed.add(storey);
                }
                else if (high.isEmpty())
                {
                    bare.add(storey);
                }
            }
        }
        this.roofedStoreys.put(roof, roofed);
        this.bareStoreys.put(roof, bare);
    }

    private int getIndex(RoofBody body)
    {
        return this.building == null ? 0 : this.building.getLevels().indexOf(this.levels.get(body.getRoof()));
    }

    /**
     * @return where the underside of a roof lies above an altitude
     */
    private Area getHighPart(RoofBody body, double altitude)
    {
        RoofPiece part = body.getDomain();
        for (RoofPlane aPlane : body.getPlanes())
        {
            part = part.clip(new double[] { aPlane.a(), aPlane.b(), aPlane.c() - altitude }, RoofPiece.Side.BORDER);
        }
        return part.isEmpty() ? new Area() : new Area(part.toCleanPath());
    }

    /**
     * @return true if the roof is there at a point of the plan: within its edges, and not inside the walls of a higher storey, where
     *         the roof of this storey is the one, but where this one comes out of it
     */
    private boolean isCovering(RoofBody body, double x, double y)
    {
        if (!body.contains(x, y) || this.bareStoreys.get(body.getRoof()).contains(x, y))
        {
            return false;
        }
        for (Dormer aDormer : this.dormers)
        {
            if (aDormer.host().body() == body && aDormer.opening() != aDormer.inner() && aDormer.opening().contains(x, y)
                    && !aDormer.inner().contains(x, y))
            {
                return false; // no eaves before its front
            }
        }
        if (this.roofedStoreys.get(body.getRoof()).contains(x, y))
        {
            for (RoofBody aBody : this.bodies.values())
            {
                if (getIndex(aBody) > getIndex(body) && aBody.contains(x, y) && aBody.getTop(x, y) > body.getTop(x, y))
                {
                    return false;
                }
            }
        }
        return true;
    }

    /**
     * The slope lying at a point: what is laid there lies on it
     */
    record Host(RoofBody body, RoofPlane plane)
    {
    }

    /**
     * A dormer on its slope
     *
     * @param outer its roof, with its overhangs
     * @param inner its roof inside its walls
     * @param opening where the slope is open: inside its walls, and through the eaves before the front of a dormer on the facade
     */
    record Dormer(RoofElementNode element, Host host, RoofBody outer, RoofBody inner, RoofBody opening)
    {
    }

    /**
     * A part of a line across the roofs, along which the same slope is the highest one
     *
     * @param from distance along the line, in cm, as to
     */
    record Span(double from, double to, RoofBody body, RoofPlane plane, double undersideFrom, double undersideTo)
    {
        double getUnderside(double t)
        {
            return this.undersideFrom + (this.undersideTo - this.undersideFrom) * (t - this.from) / Math.max(1e-9, this.to - this.from);
        }
    }

    boolean isEmpty()
    {
        return this.bodies.isEmpty();
    }

    RoofBody getBody(RoofNode roof)
    {
        RoofBody body = this.bodies.get(roof);
        return body == null ? roof.createBody() : body;
    }

    List<RoofBody> getRoofBodies()
    {
        return new ArrayList<RoofBody>(this.bodies.values());
    }

    List<Dormer> getDormers()
    {
        return this.dormers;
    }

    PlanLevel getLevel(RoofNode roof)
    {
        return this.levels.get(roof);
    }

    /**
     * @return the dormer of an element, null if it lies on no roof
     */
    Dormer findDormer(RoofElementNode element)
    {
        for (Dormer aDormer : this.dormers)
        {
            if (aDormer.element() == element)
            {
                return aDormer;
            }
        }
        return null;
    }

    /**
     * @return the highest slope at a point of the plan, dormers aside; null if no roof covers it
     */
    Host findHost(Point2D point)
    {
        double highest = -Double.MAX_VALUE;
        RoofBody found = null;
        for (RoofBody aBody : this.bodies.values())
        {
            if (isCovering(aBody, point.getX(), point.getY()) && aBody.getTop(point.getX(), point.getY()) > highest)
            {
                highest = aBody.getTop(point.getX(), point.getY());
                found = aBody;
            }
        }
        return found == null ? null : new Host(found, found.getPlaneAt(point.getX(), point.getY()));
    }

    /**
     * The altitudes of the lowest edge and of the highest point of a roof
     */
    record Heights(double eaves, double ridge, boolean isFlat)
    {
    }

    /**
     * @return those of the roof rising the highest, null if there is no roof
     */
    Heights getMainHeights()
    {
        List<Heights> all = getAllHeights();
        return all.isEmpty() ? null : all.get(0);
    }

    /**
     * @return the heights of each roof, the highest first
     */
    List<Heights> getAllHeights()
    {
        List<Heights> all = new ArrayList<Heights>();
        for (RoofBody aBody : getRoofBodies())
        {
            double highest = -Double.MAX_VALUE;
            double lowest = Double.MAX_VALUE;
            for (RoofPiece aPiece : aBody.createPieces())
            {
                for (Point2D aPoint : aPiece.getPoints())
                {
                    double top = aPiece.getPlane().getTop(aPoint.getX(), aPoint.getY());
                    highest = Math.max(highest, top);
                    lowest = Math.min(lowest, top);
                }
            }
            if (highest > -Double.MAX_VALUE)
            {
                all.add(new Heights(lowest, highest, aBody.getPlanes().get(0).getSlope() < 1e-6));
            }
        }
        all.sort((h1, h2) -> Double.compare(h2.ridge(), h1.ridge()));
        return all;
    }

    /**
     * @return the altitude of the highest point of a roof
     */
    double getRidgeAltitude(RoofBody body)
    {
        double highest = -Double.MAX_VALUE;
        for (RoofPiece aPiece : body.createPieces())
        {
            for (Point2D p : aPiece.getPoints())
            {
                highest = Math.max(highest, aPiece.getPlane().getTop(p.getX(), p.getY()));
            }
        }
        return highest;
    }

    /**
     * @param isBuilt false for what is seen from above, where the roof of a storey hides the lower roofs under its overhangs too; true
     *            for the roofs as they are built, where it stops them at the walls of its storey
     * @return the parts of the slopes of some roofs that none of the others hides
     */
    private List<RoofPiece> getPieces(List<RoofBody> roofs, boolean isBuilt)
    {
        List<RoofPiece> visible = new ArrayList<RoofPiece>();
        for (int i = 0; i < roofs.size(); i++)
        {
            int index = getIndex(roofs.get(i));
            List<List<double[]>> bare = getParts(this.bareStoreys.get(roofs.get(i).getRoof()));
            List<List<double[]>> roofed = getParts(this.roofedStoreys.get(roofs.get(i).getRoof()));
            for (RoofPiece aPiece : roofs.get(i).createPieces())
            {
                List<RoofPiece> parts = new ArrayList<RoofPiece>(List.of(aPiece));
                for (int j = 0; j < roofs.size(); j++)
                {
                    if (j == i)
                    {
                        continue;
                    }
                    List<double[]> hiding = roofs.get(j).getHiding(aPiece.getPlane(), j < i);
                    if (isBuilt && getIndex(roofs.get(j)) > index)
                    {
                        for (List<double[]> aStorey : roofed)
                        {
                            List<double[]> both = new ArrayList<double[]>(hiding);
                            both.addAll(aStorey);
                            parts = subtract(parts, both);
                        }
                    }
                    else
                    {
                        parts = subtract(parts, hiding);
                    }
                }
                for (List<double[]> aStorey : bare)
                {
                    parts = subtract(parts, aStorey);
                }
                visible.addAll(parts);
            }
        }
        return visible;
    }

    private List<RoofPiece> subtract(List<RoofPiece> pieces, List<double[]> halves)
    {
        List<RoofPiece> left = new ArrayList<RoofPiece>();
        pieces.forEach(aPiece -> left.addAll(aPiece.subtract(halves)));
        return left;
    }

    private List<List<double[]>> getParts(Area area)
    {
        List<List<double[]>> parts = new ArrayList<List<double[]>>();
        PlanGeometry.getConvexParts(area).forEach(aPart -> parts.add(PlanGeometry.getHalfPlanes(aPart)));
        return parts;
    }

    /**
     * @return what is seen from above of all the roofs
     */
    List<RoofPiece> getVisiblePieces()
    {
        if (this.visiblePieces == null)
        {
            // The eaves are open before the front of a dormer on the facade
            List<RoofBody> openings = new ArrayList<RoofBody>();
            this.dormers.stream().filter(aDormer -> aDormer.opening() != aDormer.inner()).forEach(aDormer -> openings.add(aDormer.opening()));
            List<RoofBody> all = getBodies();
            all.addAll(openings);
            this.visiblePieces = getPieces(all, false);
            this.visiblePieces.removeIf(aPiece -> openings.contains(aPiece.getBody()));
        }
        return this.visiblePieces;
    }

    /**
     * @return the roofs, then those of the dormers, with their overhangs
     */
    private List<RoofBody> getBodies()
    {
        List<RoofBody> all = getRoofBodies();
        this.dormers.forEach(aDormer -> all.add(aDormer.outer()));
        return all;
    }

    /**
     * @return the slopes as they are built: the roofs open only inside the walls of their dormers, not below the overhangs of these
     */
    List<RoofPiece> getBuiltPieces()
    {
        List<RoofBody> opened = getRoofBodies();
        this.dormers.forEach(aDormer -> opened.add(aDormer.opening()));
        List<RoofPiece> pieces = getPieces(opened, true);
        pieces.removeIf(aPiece -> aPiece.getBody().getDormer() != null);
        getPieces(getBodies(), true).stream().filter(aPiece -> aPiece.getBody().getDormer() != null).forEach(pieces::add);
        return pieces;
    }

    /**
     * @return what is seen from above of a roof, without its dormers
     */
    List<RoofPiece> getVisiblePieces(RoofNode roof)
    {
        List<RoofPiece> pieces = new ArrayList<RoofPiece>(getVisiblePieces());
        pieces.removeIf(aPiece -> aPiece.getBody().getRoof() != roof || aPiece.getBody().getDormer() != null);
        return pieces;
    }

    /**
     * @return what is seen from above of the roof of a dormer
     */
    List<RoofPiece> getVisiblePieces(RoofElementNode dormer)
    {
        List<RoofPiece> pieces = new ArrayList<RoofPiece>(getVisiblePieces());
        pieces.removeIf(aPiece -> aPiece.getBody().getDormer() != dormer);
        return pieces;
    }

    /**
     * @return the roofs of a level, with the roofs of its dormers, as they are seen
     */
    List<RoofBody> getRoofsOf(PlanLevel level)
    {
        List<RoofBody> roofs = new ArrayList<RoofBody>();
        this.bodies.values().stream().filter(aBody -> this.levels.get(aBody.getRoof()) == level).forEach(roofs::add);
        this.dormers.stream().filter(aDormer -> this.levels.get(aDormer.host().body().getRoof()) == level)
                .forEach(aDormer -> roofs.add(aDormer.outer()));
        return roofs;
    }

    /**
     * @return the roofs the rooms of a level are under: its own, and those starting lower that rise through it (an attic of two
     *         storeys), open where their dormers are
     */
    List<RoofBody> getCeiling(PlanLevel level)
    {
        return this.ceilings.computeIfAbsent(level, aLevel -> {
            List<RoofBody> ceiling = new ArrayList<RoofBody>();
            int index = this.building.getLevels().indexOf(aLevel);
            for (RoofBody aBody : this.bodies.values())
            {
                int roofIndex = this.building.getLevels().indexOf(this.levels.get(aBody.getRoof()));
                if (roofIndex == index || (roofIndex < index && isRisingThrough(aBody, aLevel)))
                {
                    ceiling.add(aBody);
                }
            }
            for (Dormer aDormer : this.dormers)
            {
                if (ceiling.contains(aDormer.host().body()))
                {
                    ceiling.add(aDormer.inner());
                }
            }
            return ceiling;
        });
    }

    /**
     * The roof of a lower part of the building, beside this level, doesn't rise through it
     */
    private boolean isRisingThrough(RoofBody body, PlanLevel level)
    {
        Area common = PlanGeometry.toArea(body.getRoof().getOutlineOnGraph());
        double whole = PlanDrawing.getSurface(common);
        common.intersect(level.getFootprint());
        common.subtract(this.roofedStoreys.get(body.getRoof()));
        common.subtract(this.bareStoreys.get(body.getRoof()));
        return PlanDrawing.getSurface(common) > whole * 0.1;
    }

    /**
     * @return the altitude of the underside of the roof above a point of a level, infinite if no roof of its own covers it
     */
    double getUnderside(PlanLevel level, double x, double y)
    {
        double highest = -Double.MAX_VALUE;
        double underside = Double.POSITIVE_INFINITY;
        for (RoofBody aBody : getCeiling(level))
        {
            if (isCovering(aBody, x, y) && aBody.getTop(x, y) > highest)
            {
                highest = aBody.getTop(x, y);
                underside = aBody.getUnderside(x, y);
            }
        }
        return underside;
    }

    /**
     * @return where the roof is lower than a height above the floor of a level
     */
    Area getLowZone(PlanLevel level, double height)
    {
        List<Object> key = List.of(level, height);
        Area known = this.lowZones.get(key);
        if (known == null)
        {
            known = new Area();
            double altitude = level.getElevation() + height;
            Area high = new Area();
            for (RoofBody aBody : getCeiling(level))
            {
                Area covered = new Area(aBody.getDomain().toCleanPath());
                covered.subtract(this.roofedStoreys.get(aBody.getRoof()));
                covered.subtract(this.bareStoreys.get(aBody.getRoof()));
                known.add(covered);
                // High where all its slopes are; one high roof is enough
                high.add(getHighPart(aBody, altitude));
            }
            known.subtract(high);
            this.lowZones.put(key, known);
        }
        return known;
    }

    /**
     * @param roofs some roofs
     * @return the slopes that lie highest along the line from a to b, in order; nothing where no roof covers it
     */
    List<Span> getSpans(List<RoofBody> roofs, Point2D a, Point2D b)
    {
        double length = a.distance(b);
        List<Span> spans = new ArrayList<Span>();
        if (length < 1e-6)
        {
            return spans;
        }
        double dx = (b.getX() - a.getX()) / length;
        double dy = (b.getY() - a.getY()) / length;
        List<Double> cuts = new ArrayList<Double>(List.of(0.0, length));
        List<RoofPlane> planes = new ArrayList<RoofPlane>();
        for (RoofBody aBody : roofs)
        {
            for (double[] aHalf : aBody.getHalves())
            {
                addCut(cuts, aHalf[0] * a.getX() + aHalf[1] * a.getY() + aHalf[2], aHalf[0] * dx + aHalf[1] * dy, length);
            }
            planes.addAll(aBody.getPlanes());
            Area storeys = new Area(this.roofedStoreys.get(aBody.getRoof()));
            storeys.add(this.bareStoreys.get(aBody.getRoof()));
            if (storeys.isEmpty())
            {
                continue;
            }
            for (double[] anInterval : PlanGeometry.getInsideIntervals(a, b, storeys))
            {
                cuts.add(anInterval[0] * length);
                cuts.add(anInterval[1] * length);
            }
            // The roofs of these storeys may stop it, even if they are not asked for
            this.bodies.values().stream().filter(anOther -> !roofs.contains(anOther)).forEach(anOther -> planes.addAll(anOther.getPlanes()));
        }
        for (int i = 0; i < planes.size(); i++)
        {
            for (int j = 0; j < i; j++)
            {
                RoofPlane p = planes.get(i);
                RoofPlane q = planes.get(j);
                addCut(cuts, p.getTop(a.getX(), a.getY()) - q.getTop(a.getX(), a.getY()), (p.a() - q.a()) * dx + (p.b() - q.b()) * dy,
                        length);
            }
        }
        cuts.sort(null);
        for (int i = 0; i + 1 < cuts.size(); i++)
        {
            double from = cuts.get(i);
            double to = cuts.get(i + 1);
            if (to - from < 1e-6)
            {
                continue;
            }
            double x = a.getX() + dx * (from + to) / 2;
            double y = a.getY() + dy * (from + to) / 2;
            RoofBody highest = null;
            for (RoofBody aBody : roofs)
            {
                if (isCovering(aBody, x, y) && (highest == null || aBody.getTop(x, y) > highest.getTop(x, y) + 1e-6))
                {
                    highest = aBody;
                }
            }
            if (highest == null)
            {
                continue;
            }
            RoofPlane plane = highest.getPlaneAt(x, y);
            Span last = spans.isEmpty() ? null : spans.get(spans.size() - 1);
            double end = plane.getUnderside(a.getX() + dx * to, a.getY() + dy * to);
            if (last != null && last.body() == highest && last.plane() == plane && Math.abs(last.to() - from) < 1e-6)
            {
                spans.set(spans.size() - 1, new Span(last.from(), to, highest, plane, last.undersideFrom(), end));
            }
            else
            {
                spans.add(new Span(from, to, highest, plane, plane.getUnderside(a.getX() + dx * from, a.getY() + dy * from), end));
            }
        }
        return spans;
    }

    /**
     * Adds where value + slope t is 0, between 0 and the length
     */
    private void addCut(List<Double> cuts, double value, double slope, double length)
    {
        if (Math.abs(slope) > 1e-12)
        {
            double t = -value / slope;
            if (t > 0 && t < length)
            {
                cuts.add(t);
            }
        }
    }

    private final IBuilding building;

    private final Map<RoofNode, RoofBody> bodies = new LinkedHashMap<RoofNode, RoofBody>();

    private final Map<RoofNode, PlanLevel> levels = new HashMap<RoofNode, PlanLevel>();

    /** Higher storeys a roof goes around, which have their own roof, and those which have none yet */
    private final Map<RoofNode, Area> roofedStoreys = new HashMap<RoofNode, Area>();

    private final Map<RoofNode, Area> bareStoreys = new HashMap<RoofNode, Area>();

    private final List<Dormer> dormers = new ArrayList<Dormer>();

    private final Map<PlanLevel, List<RoofBody>> ceilings = new HashMap<PlanLevel, List<RoofBody>>();

    private final Map<List<Object>, Area> lowZones = new HashMap<List<Object>, Area>();

    private List<RoofPiece> visiblePieces;

    /** Below this height under a roof, in cm, the floor doesn't count in the surface of a room */
    static final double LIVING_HEIGHT = 180;
}
