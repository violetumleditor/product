package com.horstmann.violet.product.diagram.floorplan.building;

import java.awt.geom.Area;
import java.awt.geom.Point2D;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * What stands in a room, its back to a wall by itself: a cupboard, a piece of furniture. Dropped from the tools or dragged, it turns
 * after the wall it is near.
 */
abstract class StandingNode extends BoxNode
{
    /**
     * @return false for what stands anywhere: a table, a car
     */
    protected boolean isStandingAgainstWalls()
    {
        return true;
    }

    /**
     * @return true for what goes along a side of the plot, as long as it: a fence, a hedge
     */
    protected boolean isStretchedAlongItsSide()
    {
        return false;
    }

    /**
     * @return true if it takes the width of the short wall it is dropped near, as in an alcove
     */
    protected boolean isFillingAlcoves()
    {
        return false;
    }

    @Override
    protected List<PlanFace> getBackFaces(PlanLevel level)
    {
        return Collections.emptyList();
    }

    /**
     * @return the sides of the rooms of its level
     */
    private List<PlanFace> getRoomFaces()
    {
        List<PlanFace> faces = new ArrayList<PlanFace>();
        if (getLevel() != null)
        {
            getLevel().getWallLayout().getRooms().forEach(aRoom -> faces.addAll(PlanFace.around(aRoom, true)));
        }
        else if (getPlot() != null)
        {
            faces.addAll(getPlot().getSides());
        }
        return faces;
    }

    @Override
    protected List<PlanFace> getAttractingFaces()
    {
        List<PlanFace> faces = getRoomFaces();
        for (StandingNode another : getGraph() instanceof PlanSheet ? PlacedNode.findAll((PlanSheet) getGraph(), StandingNode.class) : List.<StandingNode> of())
        {
            if (another != this)
            {
                faces.addAll(PlanFace.around(another.getArea(), false));
            }
        }
        return faces;
    }

    @Override
    PlanFace findBackFace()
    {
        for (PlanFace aFace : getLevel() == null || !isStandingAgainstWalls() ? List.<PlanFace> of() : getRoomFaces())
        {
            Point2D back = getBackMiddle();
            if (Math.abs(aFace.getAhead(back)) < TOUCHING && aFace.getDistance(back) < TOUCHING && isSameAngle(aFace.getAngle(), getAngle()))
            {
                return aFace;
            }
        }
        return null;
    }

    /**
     * @return the plot it lies on, null on another plan
     */
    private PlotNode getPlot()
    {
        return getGraph() instanceof PlanSite ? ((PlanSite) getGraph()).getPlot() : null;
    }

    /**
     * @return the side of the room a point lies in it is the nearest to, null if it is too far or in no room
     */
    private PlanFace findFace(Point2D point, double reach)
    {
        PlanFace nearest = null;
        for (PlanFace aSide : getPlot() == null ? List.<PlanFace> of() : getPlot().getSides())
        {
            boolean isNearer = aSide.getDistance(point) < (nearest == null ? reach : nearest.getDistance(point));
            nearest = isNearer ? aSide : nearest;
        }
        for (Area aRoom : getLevel() == null ? List.<Area> of() : getLevel().getWallLayout().getRooms())
        {
            for (PlanFace aFace : aRoom.contains(point) ? PlanFace.around(aRoom, true) : List.<PlanFace> of())
            {
                boolean isNearer = aFace.getDistance(point) < (nearest == null ? reach : nearest.getDistance(point));
                nearest = isNearer ? aFace : nearest;
            }
        }
        return nearest;
    }

    @Override
    public void setLocation(Point2D aPoint)
    {
        super.setLocation(aPoint);
        if (this.isFollowingMouse && getGraph() != null)
        {
            this.width = null;
            PlanFace face = isStandingAgainstWalls() ? findFace(aPoint, TOOL_REACH) : null;
            if (face == null)
            {
                setAngle(0);
                putCenter(aPoint);
                return;
            }
            if (isFillingAlcoves() && face.getLength() >= MIN_SIZE && face.getLength() <= ALCOVE)
            {
                setWidth((int) Math.floor(face.getLength() + 0.01));
            }
            standAgainst(getLevel(), face, face.getAlong(aPoint), 0);
            lineUp(getLevel(), CORNER_REACH);
        }
    }

    /**
     * It goes from wall to wall, its back to the one it is near; away from them, it keeps its direction
     */
    @Override
    void dragTo(Point2D center, boolean wasOutside, boolean wasStanding, double reach)
    {
        PlanFace face = getGraph() == null || reach <= 0 || !isStandingAgainstWalls() ? null : findFace(center, getDepth() / 2.0 + DRAG_REACH);
        if (face == null)
        {
            putCenter(center);
            return;
        }
        standAgainst(getLevel(), face, face.getAlong(center), 0);
        lineUp(getLevel(), reach);
    }

    @Override
    List<Rail> getRails()
    {
        return Collections.emptyList();
    }

    @Override
    protected List<Object> getSettings()
    {
        return Arrays.asList(this.width, this.depth);
    }

    @Override
    protected void setSettings(List<?> settings)
    {
        this.width = (Integer) settings.get(0);
        this.depth = (Integer) settings.get(1);
    }

    @Override
    public int getZ()
    {
        return -21;
    }

    @Override
    public boolean isPropertyShown(String propertyName)
    {
        return true;
    }

    /** A wall as short as this is the back of an alcove */
    private static final double ALCOVE = 250;

    private static final double TOOL_REACH = 250;

    private static final double DRAG_REACH = 60;

    private static final double CORNER_REACH = 40;

    private static final double TOUCHING = 1.5;
}
