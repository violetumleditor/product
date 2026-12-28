package com.horstmann.violet.product.diagram.floorplan.building;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.Stroke;
import java.awt.geom.Area;
import java.awt.geom.Line2D;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.text.MessageFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * A part of a floor left open, for a living room as high as two levels. What it opens follows from the level it is laid on: upstairs
 * the floor of this level, on the ground floor or in a basement the floor above; below the roof, the ceiling. The guard rail around
 * it stands by itself where one could fall.
 */
public class VoidNode extends BoxNode
{
    /**
     * @return true if the ceiling above it is open too, up to the roof: always where there is nothing else to open
     */
    public Boolean getOpenCeiling()
    {
        return isUnderRoof() && (this.openCeiling != null || getOpenedLevel() == null);
    }

    public void setOpenCeiling(Boolean newValue)
    {
        this.openCeiling = Boolean.TRUE.equals(newValue) ? Boolean.TRUE : null;
    }

    private boolean isUnderRoof()
    {
        return getLevel() != null && getLevel().getLevelAbove() == null;
    }

    /**
     * @return the level whose floor it opens, null if none
     */
    PlanLevel getOpenedLevel()
    {
        PlanLevel level = getLevel();
        if (level == null || level.getBuilding() == null)
        {
            return null;
        }
        return level.getBuilding().getLevelNumber(level) > 0 ? level : level.getLevelAbove();
    }

    /**
     * @return what it opens in the floor of a level: the walls and what lies outside them stay
     */
    Area getHole(PlanLevel level)
    {
        Area hole = getArea();
        Area inside = level.getFootprint();
        if (inside.isEmpty() && level.getLevelBelow() != null)
        {
            inside = level.getLevelBelow().getFootprint();
        }
        hole.intersect(inside);
        hole.subtract(level.getWallLayout().getSolidUnion());
        return hole;
    }

    @Override
    protected List<PlanFace> getBackFaces(PlanLevel level)
    {
        return Collections.emptyList();
    }

    /**
     * Dropped from the tools, it goes into the corner of the room it is near
     */
    @Override
    public void setLocation(Point2D aPoint)
    {
        super.setLocation(aPoint);
        if (this.isFollowingMouse && getLevel() != null)
        {
            // Its width across the plan, or as near as the walls allow
            double turned = getAngle() % 90;
            setAngle(turned > 45 ? turned - 90 : turned);
            putCenter(aPoint);
            lineUp(getLevel(), CORNER_REACH);
        }
    }

    /**
     * Those around it stand with those of the stairs, on the level it opens
     */
    @Override
    List<Rail> getRails()
    {
        return Collections.emptyList();
    }

    /**
     * @return the walls of the rooms, and the sides of the other holes
     */
    @Override
    protected List<PlanFace> getAttractingFaces()
    {
        List<PlanFace> faces = new ArrayList<PlanFace>();
        PlanLevel level = getLevel();
        PlanLevel opened = getOpenedLevel();
        for (PlanLevel aLevel : opened == null || opened == level ? List.of(level) : List.of(level, opened))
        {
            aLevel.getWallLayout().getRooms().forEach(aRoom -> faces.addAll(PlanFace.around(aRoom, true)));
        }
        for (VoidNode another : PlacedNode.findAll(level, VoidNode.class))
        {
            if (another != this)
            {
                faces.addAll(PlanFace.around(another.getArea(), false));
            }
        }
        if (opened != null)
        {
            faces.addAll(PlanFace.around(opened.getStairsWell(), false));
        }
        return faces;
    }

    @Override
    protected List<Object> getSettings()
    {
        return Arrays.asList(this.width, this.depth, this.openCeiling);
    }

    @Override
    protected void setSettings(List<?> settings)
    {
        this.width = (Integer) settings.get(0);
        this.depth = (Integer) settings.get(1);
        this.openCeiling = (Boolean) settings.get(2);
    }

    @Override
    public int getZ()
    {
        return -22;
    }

    /**
     * What it opens above the plan catches the mouse by its outline and its text only: the room below it stays within reach
     */
    @Override
    public boolean contains(Point2D p)
    {
        if (isToolIcon() || getOpenedLevel() == getLevel())
        {
            return super.contains(p);
        }
        double reach = 2 * OUTLINE_REACH;
        return getArea().intersects(p.getX() - OUTLINE_REACH, p.getY() - OUTLINE_REACH, reach, reach)
                && (!getArea().contains(p.getX() - OUTLINE_REACH, p.getY() - OUTLINE_REACH, reach, reach) || getLabelBox().contains(p));
    }

    @Override
    public void draw(Graphics2D g2)
    {
        if (isToolIcon())
        {
            new PlanToolIcons(g2).drawVoid(super.getLocation());
            return;
        }
        PlanLevel opened = getOpenedLevel();
        boolean isOpenedHere = opened != null && opened == getLevel();
        Area hole = isOpenedHere ? getHole(opened) : getArea();
        drawSign(g2, hole.isEmpty() ? getArea() : hole, isOpenedHere && !hole.isEmpty(), true);
        if (isOpenedHere)
        {
            opened.drawWellRails(g2); // upon its border
        }
    }

    /**
     * Draws it on the plan of the level it opens, when it is laid on the level below
     */
    void drawFromAbove(Graphics2D g2)
    {
        Area hole = getOpenedLevel() == null ? new Area() : getHole(getOpenedLevel());
        if (!hole.isEmpty())
        {
            drawSign(g2, hole, true, false);
        }
    }

    /**
     * Draws, in dashes, where it opens what lies above the plan of the level below
     */
    void drawFromBelow(Graphics2D g2)
    {
        Color oldColor = g2.getColor();
        Stroke oldStroke = g2.getStroke();
        g2.setColor(PlanDrawing.THIN);
        g2.setStroke(DASHES);
        g2.draw(getHole(getLevel()));
        g2.setColor(oldColor);
        g2.setStroke(oldStroke);
    }

    /**
     * The usual sign of a hole: a cross from corner to corner
     */
    private void drawSign(Graphics2D g2, Area hole, boolean isInFloor, boolean isAtHome)
    {
        Color oldColor = g2.getColor();
        Stroke oldStroke = g2.getStroke();
        Shape oldClip = g2.getClip();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        if (isInFloor)
        {
            g2.setColor(Color.WHITE);
            g2.fill(hole);
        }
        g2.setColor(PlanDrawing.THIN);
        g2.setStroke(isInFloor ? new BasicStroke(0.8f) : DASHES);
        g2.clip(hole);
        double w = getWidth() / 2.0;
        g2.draw(new Line2D.Double(toPlan(-w, 0), toPlan(w, getDepth())));
        g2.draw(new Line2D.Double(toPlan(w, 0), toPlan(-w, getDepth())));
        g2.setClip(oldClip);
        g2.setColor(PlanDrawing.INK);
        g2.setStroke(isInFloor ? new BasicStroke(1.2f) : DASHES);
        g2.draw(hole);
        drawLabel(g2, getLabel(isAtHome && !isInFloor), getSizeText(), getWidth(), getDepth(), Color.WHITE);
        g2.setColor(oldColor);
        g2.setStroke(oldStroke);
    }

    private Rectangle2D getLabelBox()
    {
        Point2D center = getCenter();
        double w = PlanDrawing.getTextWidth(getLabel(true), 14, true) / 2 + 4;
        return new Rectangle2D.Double(center.getX() - w, center.getY() - 20, 2 * w, 40);
    }

    /**
     * @return what it is, as seen on a plan: a hole one looks down through, or no floor or ceiling above
     */
    private String getLabel(boolean isAbove)
    {
        PlanLevel opened = getOpenedLevel();
        if (isAbove)
        {
            return PlanDrawing.getString(opened == null ? "plan.void.ceiling" : "plan.void.above");
        }
        PlanLevel below = opened == null ? null : opened.getLevelBelow();
        RoomNode room = null;
        if (below != null)
        {
            for (Area aRoom : below.getWallLayout().getRooms())
            {
                room = aRoom.contains(getCenter()) ? below.findRoomNode(aRoom) : room;
            }
        }
        String name = room == null ? "" : room.getPlainName();
        return name.isEmpty() ? PlanDrawing.getString("plan.void") : MessageFormat.format(PlanDrawing.getString("plan.void.over"), name);
    }

    @Override
    public boolean isPropertyShown(String propertyName)
    {
        return !"openCeiling".equals(propertyName) || isUnderRoof() && getOpenedLevel() != null;
    }

    @Override
    protected int getDefaultWidth()
    {
        return 400;
    }

    @Override
    protected int getDefaultDepth()
    {
        return 300;
    }

    @Override
    protected String getTitlePrefix()
    {
        return "void";
    }

    @Override
    public VoidNode clone()
    {
        return (VoidNode) super.clone();
    }

    private Boolean openCeiling;

    private static final double CORNER_REACH = 100;

    private static final double OUTLINE_REACH = 8;

    private static final Stroke DASHES = new BasicStroke(1f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10, new float[] { 10, 6 }, 0);
}
