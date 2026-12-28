package com.horstmann.violet.product.diagram.floorplan.building;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.Stroke;
import java.awt.geom.AffineTransform;
import java.awt.geom.Area;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import com.horstmann.violet.framework.propertyeditor.IDynamicPropertyBean;
import com.horstmann.violet.product.diagram.abstracts.edge.IEdge;
import com.horstmann.violet.product.diagram.abstracts.node.IContainingNode;
import com.horstmann.violet.product.diagram.abstracts.node.INode;
import com.horstmann.violet.product.diagram.abstracts.node.IUndoableStateNode;
import com.horstmann.violet.product.diagram.abstracts.node.RectangularNode;

/**
 * A roof seen from above, on the sheet of the roofs: an outline, at the outside faces of the walls, and for each of its sides
 * either a slope rising from it or a gable, an overhang, a pitch, a height it starts at. One slope, two, four, a mansard or a flat
 * roof only differ by their sides. Laid on a building it takes the outline of its walls; a building that is no simple shape gets
 * several roofs, which cut each other by themselves. It belongs to a level, and starts at any height above its floor: on the top of
 * the walls, or lower, the storey then being in the roof.
 */
public class RoofNode extends RectangularNode implements IDynamicPropertyBean, IContainingNode, IUndoableStateNode
{
    public RoofNode()
    {
        this(RoofKind.TWO_SLOPES);
    }

    public RoofNode(RoofKind kind)
    {
        this.newKind = kind;
    }

    /**
     * @return its form, as its sides tell it
     */
    public RoofKind getKind()
    {
        List<RoofSide> all = getSides();
        List<Integer> slopes = new ArrayList<Integer>();
        for (int i = 0; i < all.size(); i++)
        {
            if (all.get(i).isSloping())
            {
                slopes.add(i);
            }
        }
        if (slopes.isEmpty())
        {
            return RoofKind.FLAT;
        }
        if (slopes.size() == all.size())
        {
            return getBreakHeight() > 0 ? RoofKind.MANSARD : RoofKind.FOUR_SLOPES;
        }
        if (getBreakHeight() > 0)
        {
            return RoofKind.CUSTOM;
        }
        if (all.size() == 4 && slopes.size() == 3)
        {
            return RoofKind.THREE_SLOPES;
        }
        if (slopes.size() == 1)
        {
            return RoofKind.ONE_SLOPE;
        }
        return slopes.size() == 2 && findOpposite(getOutline(), slopes.get(0)) == slopes.get(1) ? RoofKind.TWO_SLOPES : RoofKind.CUSTOM;
    }

    /**
     * Gives its sides what the form says; the sides it had come back with their form
     */
    public void setKind(RoofKind newValue)
    {
        RoofKind former = getKind();
        if (newValue == null || newValue == former)
        {
            return;
        }
        this.formerForms.put(former, new Object[] { RoofSide.format(getSides()), this.breakHeight, this.start });
        Object[] known = this.formerForms.get(newValue);
        if (known != null)
        {
            this.sides = (String) known[0];
            this.breakHeight = (Integer) known[1];
            if (findHost() != null)
            {
                this.start = (Integer) known[2]; // raised with three slopes only
            }
        }
        else if (goInto(newValue))
        {
            this.breakHeight = null;
        }
        else if (newValue != RoofKind.CUSTOM)
        {
            applyForm(newValue, getOutline());
        }
    }

    /**
     * @return the roof it goes into, null if it stands by itself
     */
    private RoofNode findHost()
    {
        if (getGraph() instanceof PlanRoofs)
        {
            for (RoofNode aRoof : ((PlanRoofs) getGraph()).getRoofNodes())
            {
                if (RoofDimensions.findEndIn(this, aRoof) >= 0 && aRoof.findLevel() == findLevel())
                {
                    return aRoof;
                }
            }
        }
        return null;
    }

    /**
     * Gives two or three slopes to the roof of a bay or gable, after the roof it goes into. With three slopes on a facade, its wall
     * goes up straight, as the front of a dormer: starting at the eaves, its third slope would lie in the one of the other roof.
     *
     * @return false for another form, or for a roof going into none
     */
    private boolean goInto(RoofKind form)
    {
        RoofNode host = form == RoofKind.TWO_SLOPES || form == RoofKind.THREE_SLOPES ? findHost() : null;
        RoofFitter fitter = host == null ? null : new RoofFitter(getBuilding(), this);
        List<RoofSide> newSides = host == null ? null : fitter.fitSides(getOutlineOnGraph(), host);
        if (newSides == null)
        {
            return false;
        }
        goInto(host, newSides);
        if (form == RoofKind.THREE_SLOPES)
        {
            int front = (RoofDimensions.findEndIn(this, host) + 2) % 4;
            List<Point2D> corners = getOutlineOnGraph();
            Point2D p = corners.get(front);
            Point2D q = corners.get((front + 1) % 4);
            boolean isOnFacade = RoofFitter.getDepth(host.getOutlineOnGraph(), (p.getX() + q.getX()) / 2, (p.getY() + q.getY()) / 2) > -FLAT_BAY;
            RoofSide side = newSides.get((front + 1) % 4);
            int newPitch = side.pitch();
            if (isOnFacade)
            {
                double rise = fitter.getRise(host);
                int raise = (int) Math.round(Math.min(RAISE, rise / 2));
                newPitch = (int) Math.max(1, Math.min(newPitch, Math.floor((rise - raise) / (p.distance(q) / 2) * 100)));
                this.start = getStart() + raise;
            }
            for (int i = 0; i < 4; i++)
            {
                newSides.set(i, newSides.get(i).withPitch(newPitch));
            }
            newSides.set(front, new RoofSide(true, newPitch, side.overhang(), null));
            this.sides = RoofSide.format(newSides);
        }
        return true;
    }

    private void applyForm(RoofKind form, List<Point2D> corners)
    {
        Set<Integer> slopes = new HashSet<Integer>();
        int longest = 0;
        for (int i = 0; i < corners.size(); i++)
        {
            if (getSideLength(corners, i) > getSideLength(corners, longest) + 0.5)
            {
                longest = i;
            }
        }
        switch (form)
        {
        case FOUR_SLOPES:
        case MANSARD:
            for (int i = 0; i < corners.size(); i++)
            {
                slopes.add(i);
            }
            break;
        case TWO_SLOPES:
            slopes.add(longest);
            slopes.add(findOpposite(corners, longest));
            break;
        case THREE_SLOPES:
        {
            // The gable at the end of the building nearest to the others, or at the top of the plan
            int end = (longest + 1) % corners.size();
            int gable = findOpposite(corners, findLowSide(corners, end, findOpposite(corners, end)));
            for (int i = 0; i < corners.size(); i++)
            {
                if (i != gable)
                {
                    slopes.add(i);
                }
            }
            break;
        }
        case ONE_SLOPE:
            slopes.add(findLowSide(corners, longest, findOpposite(corners, longest)));
            break;
        default:
        }
        int newPitch = form == RoofKind.MANSARD ? MANSARD_PITCH : form == RoofKind.ONE_SLOPE ? LEAN_TO_PITCH : RoofSide.DEFAULT_PITCH;
        // The overhangs chosen stay when only the form changes
        List<RoofSide> formerSides = RoofSide.parse(this.sides);
        List<RoofSide> newSides = new ArrayList<RoofSide>();
        for (int i = 0; i < corners.size(); i++)
        {
            int newOverhang = formerSides.size() == corners.size() ? formerSides.get(i).overhang() : RoofSide.DEFAULT_OVERHANG;
            newSides.add(new RoofSide(slopes.contains(i), newPitch, newOverhang, null));
        }
        this.sides = RoofSide.format(newSides);
        this.breakHeight = form == RoofKind.MANSARD ? MANSARD_BREAK : null;
    }

    private double getSideLength(List<Point2D> corners, int side)
    {
        return corners.get(side).distance(corners.get((side + 1) % corners.size()));
    }

    private int findOpposite(List<Point2D> corners, int side)
    {
        double[] direction = getDirection(corners, side);
        int opposite = side;
        double lowest = Double.MAX_VALUE;
        for (int i = 0; i < corners.size(); i++)
        {
            double[] other = getDirection(corners, i);
            double cos = direction[0] * other[0] + direction[1] * other[1];
            if (i != side && cos < lowest - 1e-6)
            {
                lowest = cos;
                opposite = i;
            }
        }
        return opposite;
    }

    /**
     * A lean-to goes down away from the building; a building by itself, to the bottom of the plan
     */
    private int findLowSide(List<Point2D> corners, int first, int second)
    {
        Rectangle2D walls = null;
        IBuilding building = getBuilding();
        for (PlanLevel aLevel : building == null ? List.<PlanLevel> of() : building.getLevels())
        {
            Rectangle2D box = aLevel.getFootprint().getBounds2D();
            walls = box.isEmpty() ? walls : walls == null ? box : walls.createUnion(box);
        }
        Point2D p = getMiddle(corners, first);
        Point2D q = getMiddle(corners, second);
        if (walls != null)
        {
            Point2D location = getLocationOnGraph();
            Point2D center = new Point2D.Double(walls.getCenterX() - location.getX(), walls.getCenterY() - location.getY());
            double gap = p.distance(center) - q.distance(center);
            if (Math.abs(gap) > 10)
            {
                return gap > 0 ? first : second;
            }
        }
        return p.getY() + p.getX() / 1000 > q.getY() + q.getX() / 1000 ? first : second;
    }

    private Point2D getMiddle(List<Point2D> corners, int side)
    {
        Point2D p = corners.get(side);
        Point2D q = corners.get((side + 1) % corners.size());
        return new Point2D.Double((p.getX() + q.getX()) / 2, (p.getY() + q.getY()) / 2);
    }

    /**
     * @return the direction of a side, the inside of the roof on its right (clockwise on the screen)
     */
    private double[] getDirection(List<Point2D> corners, int side)
    {
        Point2D p = corners.get(side);
        Point2D q = corners.get((side + 1) % corners.size());
        double length = Math.max(1e-9, p.distance(q));
        return new double[] { (q.getX() - p.getX()) / length, (q.getY() - p.getY()) / length };
    }

    /**
     * @return its corners from its location, clockwise on the screen
     */
    private List<Point2D> getOutline()
    {
        List<Point2D> points = PlanGeometry.parsePoints(this.outline);
        return points.size() >= 3 ? points
                : new ArrayList<Point2D>(List.of(new Point2D.Double(0, 0), new Point2D.Double(DEFAULT_WIDTH, 0),
                        new Point2D.Double(DEFAULT_WIDTH, DEFAULT_DEPTH), new Point2D.Double(0, DEFAULT_DEPTH)));
    }

    /**
     * @return its corners on the plan, clockwise on the screen: at the outside faces of the walls, its overhangs lie beyond
     */
    public List<Point2D> getOutlineOnGraph()
    {
        Point2D location = getLocationOnGraph();
        List<Point2D> points = new ArrayList<Point2D>();
        for (Point2D p : getOutline())
        {
            points.add(new Point2D.Double(location.getX() + p.getX(), location.getY() + p.getY()));
        }
        return points;
    }

    /**
     * Changes its corners (clockwise on the screen); its sides stay what they are when there are as many
     *
     * @return false, and nothing changed, if a roof can't have this outline: each corner must point outside
     */
    public boolean setOutlineOnGraph(List<Point2D> points)
    {
        if (!PlanGeometry.isConvex(points))
        {
            return false;
        }
        List<RoofSide> formerSides = getSides();
        Rectangle2D box = PlanGeometry.toPath(points).getBounds2D();
        List<Point2D> relative = new ArrayList<Point2D>();
        for (Point2D p : points)
        {
            relative.add(new Point2D.Double(p.getX() - box.getX(), p.getY() - box.getY()));
        }
        this.outline = PlanGeometry.formatPoints(relative);
        super.setLocation(new Point2D.Double(box.getX(), box.getY()));
        if (formerSides.size() != points.size())
        {
            applyForm(getNewKind(), relative);
        }
        this.formerForms.clear();
        return true;
    }

    private RoofKind getNewKind()
    {
        return this.newKind == null ? RoofKind.TWO_SLOPES : this.newKind;
    }

    /**
     * @return what each of its sides is, from its first corner to the second, and so on
     */
    public List<RoofSide> getSides()
    {
        List<RoofSide> all = RoofSide.parse(this.sides);
        if (all.size() != getOutline().size())
        {
            applyForm(getNewKind(), getOutline());
            all = RoofSide.parse(this.sides);
        }
        return all;
    }

    public void setSides(List<RoofSide> newValue)
    {
        this.sides = RoofSide.format(newValue);
        this.formerForms.clear();
    }

    /**
     * Gives each side the slope or the gable of the side before it: the ridge goes across, above the same walls. The overhangs stay
     * where they are.
     */
    public void turnSlopes()
    {
        List<RoofSide> former = getSides();
        List<RoofSide> newSides = new ArrayList<RoofSide>();
        for (int i = 0; i < former.size(); i++)
        {
            newSides.add(former.get((i + former.size() - 1) % former.size()).withOverhang(former.get(i).overhang()));
        }
        setSides(newSides);
    }

    /**
     * Turns its slopes and its ridge above the same walls, which cut them: its outline and its overhangs stay where they are. On a
     * rectangle, the slopes go to the next walls past half a quarter of a turn, so that each one stays the one of the nearest wall.
     *
     * @param degrees clockwise on the screen, from where its slopes are now
     */
    public void turnSlopes(double degrees)
    {
        double total = getTurn() + degrees;
        if (isRectangle())
        {
            long quarters = Math.round(total / 90);
            for (int i = 0; i < Math.floorMod(quarters, 4L); i++)
            {
                turnSlopes();
            }
            total -= quarters * 90;
        }
        double rounded = Math.round(Math.IEEEremainder(total, 360) * 100) / 100.0;
        this.turn = Math.abs(rounded) < 0.01 ? null : rounded;
    }

    /**
     * @return how far its slopes are turned from the walls they rise from, in degrees, clockwise on the screen
     */
    public double getTurn()
    {
        return this.turn == null ? 0 : this.turn;
    }

    /**
     * @return the direction of its first slope along its foot, so the one of its ridge, in degrees, clockwise on the screen
     */
    double getSlopeDirection()
    {
        List<RoofSide> all = getSides();
        int first = 0;
        while (first < all.size() - 1 && !all.get(first).isSloping())
        {
            first++;
        }
        double[] direction = getDirection(getOutline(), first);
        return Math.toDegrees(Math.atan2(direction[1], direction[0])) + getTurn();
    }

    private boolean isRectangle()
    {
        List<Point2D> corners = getOutline();
        for (int i = 0; i < corners.size(); i++)
        {
            double[] side = getDirection(corners, i);
            double[] next = getDirection(corners, (i + 1) % corners.size());
            if (Math.abs(side[0] * next[0] + side[1] * next[1]) > 1e-3)
            {
                return false;
            }
        }
        return corners.size() == 4;
    }

    /**
     * Adds a corner in the middle of a side, both halves of which stay as it was
     */
    public void addCorner(int side)
    {
        List<Point2D> points = getOutlineOnGraph();
        List<RoofSide> newSides = getSides();
        points.add(side + 1, getMiddle(points, side));
        newSides.add(side + 1, newSides.get(side));
        changeCorners(points, newSides);
    }

    /**
     * Removes a corner, the side before it going straight to the next one
     */
    public void removeCorner(int corner)
    {
        List<Point2D> points = getOutlineOnGraph();
        if (points.size() > 3)
        {
            List<RoofSide> newSides = getSides();
            points.remove(corner);
            newSides.remove(corner);
            changeCorners(points, newSides);
        }
    }

    private void changeCorners(List<Point2D> points, List<RoofSide> newSides)
    {
        if (setOutlineOnGraph(points))
        {
            this.sides = RoofSide.format(newSides);
        }
    }

    private IBuilding getBuilding()
    {
        return getGraph() instanceof IBuildingPlan ? ((IBuildingPlan) getGraph()).getBuilding() : null;
    }

    /**
     * @return the level it belongs to: the one chosen, else the highest one whose walls carry it. A storey over a part of the house
     *         only doesn't carry the roof of the whole house.
     */
    public PlanLevel findLevel()
    {
        IBuilding building = getBuilding();
        if (building == null)
        {
            return null;
        }
        List<PlanLevel> levels = building.getLevels();
        PlanLevel attic = building.getAttic();
        Area whole = PlanGeometry.toArea(getOutlineOnGraph());
        double margin = PlanDrawing.getSurface(whole) * LEVEL_MARGIN;
        double widest = margin;
        PlanLevel highest = null;
        for (PlanLevel aLevel : levels)
        {
            if (this.level != null && building.getLevelNumber(aLevel) == this.level)
            {
                return aLevel;
            }
            if (aLevel == attic)
            {
                continue; // the roof goes over it, down to the walls below
            }
            Area carried = aLevel.getFootprint();
            carried.intersect(whole);
            double surface = PlanDrawing.getSurface(carried);
            highest = surface > widest - margin && surface > margin ? aLevel : highest;
            widest = Math.max(widest, surface);
        }
        return highest == null ? levels.get(levels.size() - (attic == null ? 1 : 2)) : highest;
    }

    /**
     * @return the level it belongs to, among those of the building
     */
    public RoofChoice getLevelChoice()
    {
        List<Integer> numbers = new ArrayList<Integer>();
        List<String> names = new ArrayList<String>();
        numbers.add(null);
        names.add(PlanDrawing.getString("plan.roof.level.auto"));
        IBuilding building = getBuilding();
        for (PlanLevel aLevel : building == null ? List.<PlanLevel> of() : building.getLevels())
        {
            numbers.add(building.getLevelNumber(aLevel));
            names.add(aLevel.getName());
        }
        return new RoofChoice(this.level, numbers, names, false);
    }

    public void setLevelChoice(RoofChoice newValue)
    {
        this.level = newValue == null ? null : newValue.value();
    }

    /**
     * @return how high above the floor of its level its slopes start, in cm: by default on the top of the walls
     */
    public int getStart()
    {
        PlanLevel itsLevel = this.start == null ? findLevel() : null;
        return this.start != null ? this.start : itsLevel == null ? PlanLevel.DEFAULT_CEILING_HEIGHT : itsLevel.getStructureHeight();
    }

    /**
     * @param newValue null for the top of the walls
     */
    public void setStart(Integer newValue)
    {
        this.start = newValue == null ? null : Math.max(0, Math.min(MAX_START, newValue));
    }

    public RoofChoice getStartChoice()
    {
        return new RoofChoice(this.start, Arrays.asList(null, KNEE_WALL, 0), List.of(PlanDrawing.getString("plan.roof.start.walls"),
                PlanDrawing.getString("plan.roof.start.storey"), PlanDrawing.getString("plan.roof.start.floor")), true);
    }

    public void setStartChoice(RoofChoice newValue)
    {
        setStart(newValue == null ? null : newValue.value());
    }

    /**
     * @return the pitch of its slopes, in percent (of the first one if they differ)
     */
    public Integer getPitch()
    {
        for (RoofSide aSide : getSides())
        {
            if (aSide.isSloping())
            {
                return aSide.pitch();
            }
        }
        return 0;
    }

    public void setPitch(Integer newValue)
    {
        List<RoofSide> newSides = new ArrayList<RoofSide>();
        for (RoofSide aSide : getSides())
        {
            newSides.add(newValue != null && aSide.isSloping() ? aSide.withPitch(newValue) : aSide);
        }
        this.sides = RoofSide.format(newSides);
    }

    /**
     * @return how far it goes beyond the walls on every side, in cm (on the first one if they differ)
     */
    public Integer getOverhang()
    {
        return getSides().get(0).overhang();
    }

    public void setOverhang(Integer newValue)
    {
        List<RoofSide> newSides = new ArrayList<RoofSide>();
        for (RoofSide aSide : getSides())
        {
            newSides.add(newValue == null ? aSide : aSide.withOverhang(newValue));
        }
        this.sides = RoofSide.format(newSides);
    }

    /**
     * @return how high above their start its slopes become flatter (a mansard roof), in cm, 0 if they don't
     */
    public Integer getBreakHeight()
    {
        return this.breakHeight == null ? 0 : this.breakHeight;
    }

    public void setBreakHeight(Integer newValue)
    {
        this.breakHeight = newValue == null || newValue <= 0 ? null : newValue;
    }

    /**
     * @return the pitch of its slopes above the break, in percent
     */
    public Integer getUpperPitch()
    {
        return this.upperPitch == null ? UPPER_PITCH : this.upperPitch;
    }

    public void setUpperPitch(Integer newValue)
    {
        this.upperPitch = newValue == null || newValue == UPPER_PITCH ? null : Math.max(0, Math.min(RoofSide.MAX_PITCH, newValue));
    }

    /**
     * @return its thickness, in cm
     */
    public Integer getThickness()
    {
        return this.thickness == null ? DEFAULT_THICKNESS : this.thickness;
    }

    public void setThickness(Integer newValue)
    {
        this.thickness = newValue == null || newValue == DEFAULT_THICKNESS ? null : Math.max(5, Math.min(100, newValue));
    }

    /**
     * @return the height of the parapets of a flat roof, in cm
     */
    public Integer getParapet()
    {
        return this.parapet == null ? DEFAULT_PARAPET : this.parapet;
    }

    public void setParapet(Integer newValue)
    {
        this.parapet = newValue == null || newValue == DEFAULT_PARAPET ? null : Math.max(0, Math.min(200, newValue));
    }

    /**
     * @return true if posts carry it where it goes far beyond the walls
     */
    public Boolean getPosts()
    {
        return this.posts == null || this.posts;
    }

    public void setPosts(Boolean newValue)
    {
        this.posts = newValue == null || newValue ? null : newValue;
    }

    /**
     * @return true if a guard rail goes around a flat roof: by default once a door opens onto it
     */
    public Boolean getGuardRail()
    {
        return this.guardRail == null ? new RoofTerrace(this).isBehindDoor() : this.guardRail;
    }

    public void setGuardRail(Boolean newValue)
    {
        this.guardRail = null;
        this.guardRail = newValue == null || newValue.equals(getGuardRail()) ? null : newValue;
    }

    /**
     * @return true if the storey goes up to the roof, without a ceiling under it
     */
    public Boolean getOpenCeiling()
    {
        return Boolean.TRUE.equals(this.openCeiling);
    }

    public void setOpenCeiling(Boolean newValue)
    {
        this.openCeiling = Boolean.TRUE.equals(newValue) ? Boolean.TRUE : null;
    }

    /**
     * @return what covers it: what suits its slopes unless the user chose
     */
    public RoofCovering getCovering()
    {
        for (RoofCovering aCovering : RoofCovering.values())
        {
            if (aCovering.name().equals(this.covering))
            {
                return aCovering;
            }
        }
        return getUsualCovering();
    }

    public void setCovering(RoofCovering newValue)
    {
        this.covering = newValue == null || newValue == getUsualCovering() ? null : newValue.name();
    }

    private RoofCovering getUsualCovering()
    {
        RoofKind form = getKind();
        if (form == RoofKind.FLAT || form == RoofKind.MANSARD)
        {
            return form == RoofKind.FLAT ? RoofCovering.TERRACE : RoofCovering.SLATE;
        }
        int steepest = getSides().stream().filter(RoofSide::isSloping).mapToInt(RoofSide::pitch).max().orElse(0);
        return steepest < MIN_TILES_PITCH ? RoofCovering.METAL : steepest <= MAX_CANAL_PITCH ? RoofCovering.CANAL : RoofCovering.INTERLOCKING;
    }

    /**
     * @return what covers a slope of it: a flat part has nothing to be seen
     */
    RoofCovering getCovering(RoofPlane plane)
    {
        return plane.getSlope() < 1e-6 ? RoofCovering.TERRACE : getCovering();
    }

    /**
     * @return its covering as written along it on the sections and facades
     */
    String getCoveringText()
    {
        return getCovering().getName();
    }

    /**
     * @return its slopes, as they lie above the plan
     */
    RoofBody createBody()
    {
        List<Point2D> points = getOutlineOnGraph();
        List<RoofSide> all = getSides();
        PlanLevel itsLevel = findLevel();
        double floor = itsLevel == null ? 0 : itsLevel.getElevation();
        double base = floor + getStart();
        List<double[]> halves = new ArrayList<double[]>();
        List<Boolean> gables = new ArrayList<Boolean>();
        List<RoofPlane> planes = new ArrayList<RoofPlane>();
        double cos = Math.cos(Math.toRadians(getTurn()));
        double sin = Math.sin(Math.toRadians(getTurn()));
        for (int i = 0; i < points.size(); i++)
        {
            RoofSide side = all.get(i);
            Point2D p = points.get(i);
            double[] direction = getDirection(points, i);
            double inX = -direction[1];
            double inY = direction[0];
            halves.add(new double[] { inX, inY, side.overhang() - p.getX() * inX - p.getY() * inY });
            // Turned, the slopes start no longer along the walls, which all rise up to them
            gables.add(!side.isSloping() || this.turn != null);
            if (!side.isSloping())
            {
                continue;
            }
            double upX = inX * cos - inY * sin;
            double upY = inX * sin + inY * cos;
            Point2D foot = this.turn == null ? p : findFoot(points, upX, upY);
            double altitude = side.start() == null ? base : floor + side.start();
            double slope = side.pitch() / 100.0;
            planes.add(RoofPlane.rising(foot, upX, upY, slope, altitude, getThickness()));
            double upperSlope = getUpperPitch() / 100.0;
            if (getBreakHeight() > 0 && slope > upperSlope)
            {
                double distance = getBreakHeight() / slope;
                planes.add(RoofPlane.rising(new Point2D.Double(foot.getX() + upX * distance, foot.getY() + upY * distance), upX, upY,
                        upperSlope, altitude + getBreakHeight(), getThickness()));
            }
        }
        boolean isFlat = planes.isEmpty();
        if (isFlat)
        {
            planes.add(new RoofPlane(0, 0, base, getThickness()));
        }
        return new RoofBody(this, null, halves, gables, planes, isFlat ? getParapet() : 0);
    }

    /**
     * @param plane number of one of the planes of its body
     * @return the side this slope rises from, then 1 for the slope above the break of this side, else 0; null for a flat roof
     */
    int[] findSide(int plane)
    {
        int rank = 0;
        List<RoofSide> all = getSides();
        for (int i = 0; i < all.size(); i++)
        {
            boolean isBroken = getBreakHeight() > 0 && all.get(i).pitch() > getUpperPitch();
            int count = !all.get(i).isSloping() ? 0 : isBroken ? 2 : 1;
            if (plane < rank + count)
            {
                return new int[] { i, plane - rank };
            }
            rank += count;
        }
        return null;
    }

    /**
     * @return the corner a slope rising in a direction starts from: the whole outline lies above it
     */
    private Point2D findFoot(List<Point2D> points, double upX, double upY)
    {
        Point2D foot = points.get(0);
        for (Point2D p : points)
        {
            foot = p.getX() * upX + p.getY() * upY < foot.getX() * upX + foot.getY() * upY ? p : foot;
        }
        return foot;
    }

    private RoofBody getBody()
    {
        return getGraph() instanceof PlanRoofs ? ((PlanRoofs) getGraph()).getRoofModel().getBody(this) : createBody();
    }

    /**
     * Gives it the outline of the walls around a point; where there are none, a usual size centered on the point
     */
    private void fitAt(Point2D point)
    {
        IBuilding building = getBuilding();
        RoofFitter fitter = building == null ? null : new RoofFitter(building, this);
        List<Point2D> walls = fitter == null ? null : fitter.fit(point);
        this.sides = null;
        this.outline = null;
        this.start = null;
        if (walls == null)
        {
            super.setLocation(new Point2D.Double(Math.round(point.getX() - DEFAULT_WIDTH / 2.0), Math.round(point.getY() - DEFAULT_DEPTH / 2.0)));
        }
        else
        {
            setOutlineOnGraph(walls);
        }
        applyForm(getNewKind(), getOutline());
        List<RoofSide> fittedSides = walls == null || getNewKind() != RoofKind.TWO_SLOPES ? null : fitter.fitSides(walls);
        if (fittedSides != null)
        {
            goInto(fitter.getHost(), fittedSides);
        }
    }

    /**
     * Makes it the roof of a bay, or a gable: it starts at the same height as the roof it goes into
     */
    void goInto(RoofNode host, List<RoofSide> newSides)
    {
        this.sides = RoofSide.format(newSides);
        this.start = host.start;
    }

    /**
     * @return true for a new roof of two slopes: on walls that have their roof already, it is a gable
     */
    boolean isMakingGables()
    {
        return this.isFitting && getNewKind() == RoofKind.TWO_SLOPES;
    }

    /**
     * A new roof, never laid, takes the walls under the mouse wherever it goes, until {@link #settle()}
     */
    void startFitting()
    {
        this.isFitting = this.outline == null;
    }

    /**
     * Dropped: its outline is its own from now on
     */
    void settle()
    {
        if (this.isFitting)
        {
            this.isFitting = false;
            this.outline = PlanGeometry.formatPoints(getOutline());
        }
    }

    @Override
    public void setLocation(Point2D aPoint)
    {
        if (this.isFitting)
        {
            fitAt(aPoint);
        }
        else
        {
            super.setLocation(aPoint);
        }
    }

    /**
     * @return true if its dimensions and its distances to the ends of the facade or roof are drawn
     */
    public Boolean getDimensions()
    {
        return this.dimensions == null;
    }

    public void setDimensions(Boolean newValue)
    {
        this.dimensions = Boolean.FALSE.equals(newValue) ? Boolean.FALSE : null;
    }

    @Override
    public Object getUndoState()
    {
        return Arrays.asList(getLocation(), this.outline, RoofSide.format(getSides()), this.level, this.start, this.breakHeight,
                this.upperPitch, this.thickness, this.parapet, this.openCeiling, this.covering, this.turn, this.posts, this.guardRail, this.dimensions);
    }

    @Override
    public void setUndoState(Object state)
    {
        List<?> values = (List<?>) state;
        this.isFitting = false;
        super.setLocation((Point2D) values.get(0));
        this.outline = (String) values.get(1);
        this.sides = (String) values.get(2);
        this.level = (Integer) values.get(3);
        this.start = (Integer) values.get(4);
        this.breakHeight = (Integer) values.get(5);
        this.upperPitch = (Integer) values.get(6);
        this.thickness = (Integer) values.get(7);
        this.parapet = (Integer) values.get(8);
        this.openCeiling = (Boolean) values.get(9);
        this.covering = (String) values.get(10);
        this.turn = (Double) values.get(11);
        this.posts = (Boolean) values.get(12);
        this.guardRail = (Boolean) values.get(13);
        this.dimensions = (Boolean) values.get(14);
        this.formerForms.clear();
    }

    @Override
    public Rectangle2D getBounds()
    {
        Point2D location = getLocation();
        if (this.toolIcon)
        {
            return new Rectangle2D.Double(location.getX(), location.getY(), TOOL_ICON_SIZE, TOOL_ICON_SIZE);
        }
        Rectangle2D box = PlanGeometry.toPath(getOutline()).getBounds2D();
        return new Rectangle2D.Double(location.getX(), location.getY(), box.getWidth(), box.getHeight());
    }

    /**
     * @return what it covers, its overhangs included, with the dimensions written on the roofs
     */
    @Override
    public Rectangle2D getOutsideLabelBounds()
    {
        if (this.toolIcon)
        {
            return null;
        }
        Rectangle2D bounds = getShape().getBounds2D();
        Rectangle2D written = getGraph() instanceof PlanRoofs ? ((PlanRoofs) getGraph()).getDimensions().getBounds() : null;
        return written == null ? bounds : bounds.createUnion(written);
    }

    @Override
    public Shape getShape()
    {
        return this.toolIcon ? getBounds() : getBody().getDomain().toCleanPath();
    }

    @Override
    public boolean contains(Point2D p)
    {
        return getShape().contains(p);
    }

    /**
     * @return what lies on its slopes, which moves with it
     */
    @Override
    public List<INode> getContainedNodes()
    {
        List<INode> contained = new ArrayList<INode>();
        if (getGraph() instanceof PlanRoofs)
        {
            for (RoofElementNode anElement : ((PlanRoofs) getGraph()).getElements())
            {
                RoofModel.Host host = anElement.findHost();
                if (host != null && host.body().getRoof() == this)
                {
                    contained.add(anElement);
                }
            }
        }
        return contained;
    }

    @Override
    public double getArea()
    {
        Rectangle2D bounds = getBounds();
        return bounds.getWidth() * bounds.getHeight();
    }

    @Override
    public boolean addConnection(IEdge e)
    {
        return false;
    }

    @Override
    public void draw(Graphics2D g2)
    {
        Color oldColor = g2.getColor();
        Stroke oldStroke = g2.getStroke();
        if (this.toolIcon)
        {
            drawToolIcon(g2);
        }
        else
        {
            List<RoofPiece> pieces = getGraph() instanceof PlanRoofs ? ((PlanRoofs) getGraph()).getRoofModel().getVisiblePieces(this)
                    : createBody().createPieces();
            drawPieces(g2, pieces);
            drawPitches(g2, pieces);
            drawTerraceRails(g2, pieces);
        }
        g2.setColor(oldColor);
        g2.setStroke(oldStroke);
    }

    /**
     * Draws the guard rails of a flat roof, but where a higher roof hides them
     */
    private void drawTerraceRails(Graphics2D g2, List<RoofPiece> pieces)
    {
        List<PlacedNode.Rail> rails = new RoofTerrace(this).getRails();
        if (!rails.isEmpty())
        {
            Area seen = new Area();
            pieces.forEach(aPiece -> seen.add(new Area(aPiece.toCleanPath())));
            Shape oldClip = g2.getClip();
            g2.clip(seen);
            rails.forEach(aRail -> PlacedNode.drawRail(g2, aRail.p(), aRail.q()));
            g2.setClip(oldClip);
        }
    }

    /**
     * Draws slopes seen from above: each in the light it gets, its ridges and valleys, the edge of the roof
     */
    static void drawPieces(Graphics2D g2, List<RoofPiece> pieces)
    {
        for (RoofPiece aPiece : pieces)
        {
            RoofCovering covering = aPiece.getBody().getCovering(aPiece.getPlane());
            g2.setColor(aPiece.getPlane().shade(covering.getColor()));
            g2.fill(aPiece.toPath());
            // The seam between two parts of a slope leaves no hairline
            g2.setStroke(new BasicStroke(2.5f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND));
            for (int i = 0; i < aPiece.getPoints().size(); i++)
            {
                if (aPiece.getSide(i) == RoofPiece.Side.SEAM)
                {
                    g2.draw(new Line2D.Double(aPiece.getPoints().get(i), aPiece.getPoints().get((i + 1) % aPiece.getPoints().size())));
                }
            }
        }
        for (RoofPiece aPiece : pieces)
        {
            drawTiles(g2, aPiece);
        }
        g2.setColor(PlanDrawing.INK);
        for (RoofPiece aPiece : pieces)
        {
            for (int i = 0; i < aPiece.getPoints().size(); i++)
            {
                if (aPiece.getSide(i) != RoofPiece.Side.SEAM)
                {
                    g2.setStroke(new BasicStroke(aPiece.getSide(i) == RoofPiece.Side.BORDER ? 1.8f : 1.2f, BasicStroke.CAP_ROUND,
                            BasicStroke.JOIN_ROUND));
                    g2.draw(new Line2D.Double(aPiece.getPoints().get(i),
                            aPiece.getPoints().get((i + 1) % aPiece.getPoints().size())));
                }
            }
        }
    }

    /**
     * Draws slopes around a higher storey, on its plan: what is cut there must stay the most visible
     */
    static void drawPalePieces(Graphics2D g2, List<RoofPiece> pieces)
    {
        Color oldColor = g2.getColor();
        Stroke oldStroke = g2.getStroke();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        for (RoofPiece aPiece : pieces)
        {
            drawTiles(g2, aPiece, PALE_TILES);
        }
        g2.setColor(PALE_EDGES);
        g2.setStroke(new BasicStroke(1f));
        for (RoofPiece aPiece : pieces)
        {
            for (int i = 0; i < aPiece.getPoints().size(); i++)
            {
                if (aPiece.getSide(i) != RoofPiece.Side.SEAM)
                {
                    g2.draw(new Line2D.Double(aPiece.getPoints().get(i), aPiece.getPoints().get((i + 1) % aPiece.getPoints().size())));
                }
            }
        }
        g2.setColor(oldColor);
        g2.setStroke(oldStroke);
    }

    private static final Color PALE_TILES = new Color(0xD9CFC8);

    private static final Color PALE_EDGES = new Color(0x8A8A8A);

    private static void drawTiles(Graphics2D g2, RoofPiece piece)
    {
        drawTiles(g2, piece, null);
    }

    /**
     * @param color null for the one of the covering
     */
    private static void drawTiles(Graphics2D g2, RoofPiece piece, Color color)
    {
        RoofCovering covering = piece.getBody().getCovering(piece.getPlane());
        RoofCovering.Detail detail = covering.getDetail(PlanDrawing.getScale(g2));
        if (detail == null)
        {
            return;
        }
        Path2D.Double path = new Path2D.Double();
        for (RoofPattern.Line aLine : new RoofPattern(covering).createLines(piece.getPoints(), piece.getPlane().a(), piece.getPlane().b(), detail))
        {
            path.moveTo(aLine.x1(), aLine.y1());
            path.lineTo(aLine.x2(), aLine.y2());
        }
        g2.setColor(color == null ? covering.getLineColor() : color);
        g2.setStroke(new BasicStroke(0.7f));
        g2.draw(path);
    }

    /**
     * Draws, on each slope, the arrow of its way down and its pitch
     */
    private void drawPitches(Graphics2D g2, List<RoofPiece> pieces)
    {
        Map<RoofPlane, RoofPiece> largest = new LinkedHashMap<RoofPlane, RoofPiece>();
        for (RoofPiece aPiece : pieces)
        {
            RoofPiece known = largest.get(aPiece.getPlane());
            if (aPiece.getPlane().getSlope() > 1e-6 && (known == null || known.getSurface() < aPiece.getSurface()))
            {
                largest.put(aPiece.getPlane(), aPiece);
            }
        }
        for (RoofPiece aPiece : largest.values())
        {
            double slope = aPiece.getPlane().getSlope();
            double downX = -aPiece.getPlane().a() / slope;
            double downY = -aPiece.getPlane().b() / slope;
            Point2D center = PlanGeometry.getCentroid(aPiece.getPoints());
            double half = ARROW_LENGTH / 2;
            while (half > 10 && (!aPiece.contains(center.getX() + downX * (half + 8), center.getY() + downY * (half + 8))
                    || !aPiece.contains(center.getX() - downX * (half + 8), center.getY() - downY * (half + 8))))
            {
                half -= 5;
            }
            Point2D tip = new Point2D.Double(center.getX() + downX * half, center.getY() + downY * half);
            g2.setColor(PlanDrawing.INK);
            g2.setStroke(new BasicStroke(1.2f));
            g2.draw(new Line2D.Double(center.getX() - downX * half, center.getY() - downY * half, tip.getX(), tip.getY()));
            Path2D.Double head = new Path2D.Double();
            head.moveTo(tip.getX(), tip.getY());
            head.lineTo(tip.getX() - downX * 12 - downY * 5, tip.getY() - downY * 12 + downX * 5);
            head.lineTo(tip.getX() - downX * 12 + downY * 5, tip.getY() - downY * 12 - downX * 5);
            head.closePath();
            g2.fill(head);
            double angle = PlanDrawing.getReadableAngle(Math.atan2(downY, downX));
            Point2D place = new Point2D.Double(center.getX() + Math.sin(angle) * LABEL_SIZE, center.getY() - Math.cos(angle) * LABEL_SIZE);
            PlanDrawing.drawText(g2, PlanDrawing.formatPitch(slope), LABEL_SIZE, false, place, angle, PlanDrawing.INK);
        }
    }

    private void drawToolIcon(Graphics2D g2)
    {
        double[][] points;
        switch (getNewKind())
        {
        case ONE_SLOPE:
            points = new double[][] { { 4, 28 }, { 36, 12 }, { 36, 17 }, { 4, 33 } };
            break;
        case TWO_SLOPES:
            points = new double[][] { { 3, 28 }, { 20, 11 }, { 37, 28 }, { 37, 33 }, { 20, 16 }, { 3, 33 } };
            break;
        case FOUR_SLOPES:
            points = new double[][] { { 3, 31 }, { 13, 12 }, { 27, 12 }, { 37, 31 } };
            break;
        case MANSARD:
            points = new double[][] { { 5, 33 }, { 10, 17 }, { 20, 11 }, { 30, 17 }, { 35, 33 } };
            break;
        default:
            points = new double[][] { { 4, 16 }, { 8, 16 }, { 8, 23 }, { 32, 23 }, { 32, 16 }, { 36, 16 }, { 36, 28 }, { 4, 28 } };
        }
        List<Point2D> corners = new ArrayList<Point2D>();
        for (double[] aPoint : points)
        {
            corners.add(new Point2D.Double(aPoint[0], aPoint[1]));
        }
        AffineTransform saved = g2.getTransform();
        g2.translate(getLocation().getX(), getLocation().getY());
        g2.setColor(ROOF_FILL);
        g2.fill(PlanGeometry.toPath(corners));
        g2.setColor(PlanDrawing.INK);
        g2.setStroke(new BasicStroke(1.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.draw(PlanGeometry.toPath(corners));
        if (getNewKind() == RoofKind.FOUR_SLOPES)
        {
            g2.draw(new Line2D.Double(13, 12, 19, 31));
        }
        if (getNewKind() == RoofKind.MANSARD)
        {
            g2.draw(new Line2D.Double(10, 17, 30, 17));
        }
        g2.setTransform(saved);
    }

    @Override
    public boolean isPropertyShown(String propertyName)
    {
        boolean isFlat = getKind() == RoofKind.FLAT;
        Set<Integer> values = new HashSet<Integer>();
        switch (propertyName)
        {
        case "dimensions":
            return getGraph() instanceof PlanRoofs
                    && ((PlanRoofs) getGraph()).getRoofNodes().stream().anyMatch(aRoof -> RoofDimensions.findEndIn(this, aRoof) >= 0);
        case "posts":
            return !RoofPosts.findPlaces(this).isEmpty();
        case "guardRail":
        case "parapet":
            return isFlat;
        case "breakHeight":
        case "openCeiling":
            return !isFlat;
        case "upperPitch":
            return !isFlat && getBreakHeight() > 0;
        case "pitch":
            getSides().stream().filter(RoofSide::isSloping).forEach(aSide -> values.add(aSide.pitch()));
            return values.size() == 1; // else side by side only
        case "overhang":
            getSides().forEach(aSide -> values.add(aSide.overhang()));
            return values.size() == 1;
        default:
            return true;
        }
    }

    @Override
    public String getPropertyTitle(String propertyName)
    {
        return PlanDrawing.getString("plan.property.roof" + propertyName.toLowerCase(Locale.ROOT));
    }

    /**
     * Makes this node drawn as an icon of the tool bar (only for its prototype)
     */
    public void enableToolIcon()
    {
        this.toolIcon = true;
    }

    @Override
    public RoofNode clone()
    {
        RoofNode cloned = (RoofNode) super.clone();
        cloned.toolIcon = false;
        cloned.isFitting = false;
        cloned.formerForms = new EnumMap<RoofKind, Object[]>(RoofKind.class);
        return cloned;
    }

    /** False to hide them */
    private Boolean dimensions;

    /** Its corners from its location, "x,y x,y...", clockwise on the screen; null until it is laid */
    private String outline;

    /** Its sides, see {@link RoofSide#format(List)} */
    private String sides;

    /** Number of its level, null for the highest one with walls under it */
    private Integer level;

    /** Null for the top of the walls */
    private Integer start;

    private Integer breakHeight;

    private Integer upperPitch;

    private Integer thickness;

    private Integer parapet;

    private Boolean openCeiling;

    private Boolean posts;

    /** Null when it depends on the doors */
    private Boolean guardRail;

    private String covering;

    /** How far its slopes are turned from the walls they rise from, in degrees, clockwise on the screen; null when they aren't */
    private Double turn;

    /** The form a new roof takes when it is laid */
    private transient RoofKind newKind;

    /** The sides it had with another form, which come back with it: choosing a form is undone this way */
    private transient Map<RoofKind, Object[]> formerForms = new EnumMap<RoofKind, Object[]>(RoofKind.class);

    private transient boolean isFitting;

    private transient boolean toolIcon;

    /** How far the wall of a facade goes up below three slopes, in cm */
    private static final double RAISE = 100;

    /** A bay coming out less than this, in cm, is only a part of the facade */
    private static final double FLAT_BAY = 5;

    /** Part of a roof that may lie beyond the walls of its level while a lower level carries it */
    private static final double LEVEL_MARGIN = 0.15;

    private static final int DEFAULT_WIDTH = 1000;

    private static final int DEFAULT_DEPTH = 800;

    private static final int LEAN_TO_PITCH = 15;

    private static final int MANSARD_PITCH = 250;

    /** Of the upper slopes of a mansard roof */
    private static final int UPPER_PITCH = 40;

    /** Below this pitch, in percent, water would come in between tiles */
    private static final int MIN_TILES_PITCH = 16;

    /** Steeper, canal tiles would slide */
    private static final int MAX_CANAL_PITCH = 40;

    private static final int MANSARD_BREAK = 210;

    private static final int DEFAULT_THICKNESS = 25;

    private static final int DEFAULT_PARAPET = 40;

    /** Where the roof of a storey in the roof usually starts */
    private static final Integer KNEE_WALL = 100;

    private static final int MAX_START = 1000;

    private static final double ARROW_LENGTH = 90;

    private static final double LABEL_SIZE = 15;

    private static final int TOOL_ICON_SIZE = 40;

    static final Color ROOF_FILL = new Color(0xF2DDCF);
}
