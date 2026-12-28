package com.horstmann.violet.product.diagram.floorplan.building;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Stroke;
import java.awt.geom.Area;
import java.awt.geom.Line2D;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * A post, inside or outside, drawn as a crossed square: it goes from the floor (the terrace, the ground) up to what it carries, a beam,
 * the floor above or the roof. While it is moved its sides and its middle line up with the walls, the beams and the other posts.
 */
public class PostNode extends BoxNode
{
    @Override
    protected int getDefaultWidth()
    {
        return SIZE;
    }

    @Override
    protected int getDefaultDepth()
    {
        return SIZE;
    }

    @Override
    protected int getSmallest()
    {
        return SMALLEST;
    }

    /**
     * @return true if it stands in the open air: it is seen from outside
     */
    boolean isInOpenAir()
    {
        PlanLevel level = getLevel();
        return level != null && !level.getFootprint().contains(getCenter());
    }

    /**
     * @return the altitude of its foot
     */
    double getBottomAltitude()
    {
        PlanLevel level = getLevel();
        if (level == null)
        {
            return 0;
        }
        if (!isInOpenAir())
        {
            return level.getFloorAt(getCenter());
        }
        for (PlatformNode aPlatform : level.getPlatforms())
        {
            if (aPlatform.getArea().contains(getCenter()))
            {
                return aPlatform.getTopAltitude();
            }
        }
        return getGroundAt(getCenter());
    }

    /**
     * @return the altitude of the underside of what it carries
     */
    double getTopAltitude()
    {
        PlanLevel level = getLevel();
        if (level == null)
        {
            return PlanLevel.DEFAULT_CEILING_HEIGHT;
        }
        double top = level.getUndersideAbove(getCenter());
        for (BeamNode aBeam : level.getBeams())
        {
            if (aBeam.getArea().intersects(getArea().getBounds2D()))
            {
                top = Math.min(top, aBeam.getUnderside());
            }
        }
        return Math.max(getBottomAltitude() + 1, top);
    }

    @Override
    protected List<PlanFace> getBackFaces(PlanLevel level)
    {
        return Collections.emptyList();
    }

    @Override
    protected List<PlanFace> getAttractingFaces()
    {
        return Collections.emptyList();
    }

    @Override
    PlanFace findBackFace()
    {
        return null;
    }

    @Override
    public void setLocation(Point2D aPoint)
    {
        super.setLocation(aPoint);
        if (this.isFollowingMouse && getLevel() != null)
        {
            setAngle(0);
            putCenter(aPoint);
            lineUp(getLevel(), REACH);
        }
    }

    @Override
    void dragTo(Point2D center, boolean wasOutside, boolean wasStanding, double reach)
    {
        putCenter(center);
        if (getLevel() != null && reach > 0)
        {
            lineUp(getLevel(), Math.min(reach, REACH));
        }
    }

    /**
     * Its sides come in line with the faces of the walls and beams and with the sides of the other posts, its middle with theirs
     */
    @Override
    protected void lineUp(PlanLevel level, double reach)
    {
        List<Point2D> corners = new ArrayList<Point2D>();
        PlanGeometry.getLoops(level.getWallLayout().getSolidUnion()).forEach(corners::addAll);
        level.getBeams().forEach(aBeam -> PlanGeometry.getLoops(aBeam.getArea()).forEach(corners::addAll));
        for (PostNode another : level.getPosts())
        {
            if (another != this)
            {
                PlanGeometry.getLoops(another.getArea()).forEach(corners::addAll);
            }
        }
        Rectangle2D box = getArea().getBounds2D();
        double dx = findShift(corners.stream().mapToDouble(Point2D::getX).toArray(), box.getMinX(), box.getMaxX(), reach);
        double dy = findShift(corners.stream().mapToDouble(Point2D::getY).toArray(), box.getMinY(), box.getMaxY(), reach);
        layAt(PlanGeometry.clean(new Point2D.Double(getAnchor().getX() + dx, getAnchor().getY() + dy)));
    }

    /**
     * @return the smallest move bringing one of its sides onto a line, 0 if none is near
     */
    private double findShift(double[] lines, double low, double high, double reach)
    {
        double shift = 0;
        double nearest = reach;
        for (double aLine : lines)
        {
            for (double aSide : new double[] { low, high })
            {
                if (Math.abs(aLine - aSide) < nearest)
                {
                    nearest = Math.abs(aLine - aSide);
                    shift = aLine - aSide;
                }
            }
        }
        return shift;
    }

    /**
     * Too small for handles: its size is typed
     */
    @Override
    List<Handle> getHandles()
    {
        return Collections.emptyList();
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

    /**
     * Upon the walls: it may stand at their end or in them
     */
    @Override
    public int getZ()
    {
        return WallNode.WALL_Z + 2;
    }

    @Override
    public void draw(Graphics2D g2)
    {
        if (isToolIcon())
        {
            new PlanToolIcons(g2).drawPost(super.getLocation());
            return;
        }
        Color oldColor = g2.getColor();
        Stroke oldStroke = g2.getStroke();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        Area area = getArea();
        g2.setColor(Color.WHITE);
        g2.fill(area);
        g2.setColor(PlanDrawing.INK);
        g2.setStroke(new BasicStroke(0.9f));
        double w = getWidth() / 2.0;
        g2.draw(new Line2D.Double(toPlan(-w, 0), toPlan(w, getDepth())));
        g2.draw(new Line2D.Double(toPlan(w, 0), toPlan(-w, getDepth())));
        g2.setStroke(new BasicStroke(1.6f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER));
        g2.draw(area);
        g2.setColor(oldColor);
        g2.setStroke(oldStroke);
    }

    @Override
    public boolean isPropertyShown(String propertyName)
    {
        return true;
    }

    @Override
    protected String getTitlePrefix()
    {
        return "post";
    }

    @Override
    public PostNode clone()
    {
        return (PostNode) super.clone();
    }

    static final int SIZE = 20;

    private static final int SMALLEST = 5;

    private static final double REACH = 10;
}
