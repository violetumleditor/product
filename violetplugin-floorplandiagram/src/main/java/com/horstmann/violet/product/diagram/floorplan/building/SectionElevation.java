package com.horstmann.violet.product.diagram.floorplan.building;

import java.awt.Color;
import java.awt.geom.Area;
import java.awt.geom.Path2D;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.horstmann.violet.product.diagram.abstracts.node.INode;

/**
 * The outside of the building laid flat: the volumes and the openings seen looking straight at it, the nearest ones hiding the
 * others. The shapes are given as in the section: distance along it, altitude upwards.
 */
final class SectionElevation
{
    /**
     * A flat part of the outside: a facade, whatever the storeys it is made of, or a slope
     */
    static final class Part
    {
        /** What is seen of it */
        final Area shape = new Area();

        /** All of it, for each plan it is made from */
        final Map<PlanSheet, Area> plans = new LinkedHashMap<PlanSheet, Area>();

        /** True for a terrace, a balcony or outside steps */
        boolean isOutsideWalls;

        /** All of what stands outside the walls, hidden or not */
        final Area whole = new Area();

        boolean isSlope;

        Color color;
    }

    /**
     * What is seen of a window or a door, with its shutters
     */
    record Opening(PlanSheet plan, INode node, Area shape)
    {
    }

    /**
     * What is seen of a face of the building
     */
    record Seen(VolumeFace face, Area shape)
    {
    }

    /**
     * What is seen of a guard rail, face on, and all its bars
     */
    record Rail(Area shape, List<Path2D> bars)
    {
    }

    /**
     * @return true for what only shows through the hairline between two nearer faces
     */
    private boolean isSliver(Area seen)
    {
        Rectangle2D bounds = seen.getBounds2D();
        return seen.isEmpty() || PlanDrawing.getSurface(seen) < 0.3 * (bounds.getWidth() + bounds.getHeight());
    }

    SectionElevation(VolumeModel volume, SectionLine line)
    {
        this.start = line.start();
        this.along = line.getDirection();
        Point2D view = line.getViewDirection();
        double[] toViewer = { -view.getX(), -view.getY(), 0 };
        this.toViewer = toViewer;
        List<VolumeFace> faces = new ArrayList<VolumeFace>();
        if (volume.getTree() != null)
        {
            volume.getTree().visit(toViewer, faces::addAll);
        }
        Collections.reverse(faces); // the nearest first
        Area hidden = new Area();
        Map<List<Object>, Part> partsByPlane = new LinkedHashMap<List<Object>, Part>();
        for (VolumeFace aFace : faces)
        {
            double[] normal = aFace.getNormal();
            if (aFace.getPlan() instanceof PlanSite)
            {
                continue; // the trees and hedges would hide the building
            }
            if (normal[0] * toViewer[0] + normal[1] * toViewer[1] < MIN_FACING || normal[2] < -MIN_FACING)
            {
                continue;
            }
            if (VolumeModel.isRail(aFace.getColor()))
            {
                // It hides nothing
                List<Path2D> bars = new ArrayList<Path2D>();
                aFace.getDecals().forEach(aBar -> bars.add(toPath(aBar)));
                Area rail = new Area(toPath(aFace));
                rail.subtract(hidden);
                if (!rail.isEmpty())
                {
                    this.rails.add(new Rail(rail, bars));
                }
                continue;
            }
            Area shape = new Area(toPath(aFace));
            Rectangle2D bounds = shape.getBounds2D();
            if (bounds.getWidth() < 0.5 || bounds.getHeight() < 0.5)
            {
                continue;
            }
            Part part = partsByPlane.computeIfAbsent(List.of(Math.round(normal[0] * 1000), Math.round(normal[1] * 1000),
                    Math.round(normal[2] * 1000), Math.round(aFace.getDistance(new double[] { 0, 0, 0 })), aFace.getColor()), aKey -> new Part());
            part.isSlope = normal[2] > MIN_FACING;
            part.color = aFace.getColor();
            if (VolumeModel.isOutsideWalls(aFace.getColor()))
            {
                part.isOutsideWalls = true;
                part.whole.add(shape);
            }
            else if (aFace.getPlan() != null)
            {
                part.plans.computeIfAbsent(aFace.getPlan(), aPlan -> new Area()).add(shape);
            }
            Area seen = (Area) shape.clone();
            seen.subtract(hidden);
            if (!isSliver(seen))
            {
                part.shape.add(seen);
                this.seenFaces.add(new Seen(aFace, seen));
                addOpenings(aFace, seen);
            }
            hidden.add(shape);
        }
        this.parts.addAll(partsByPlane.values());
        this.outline = hidden;
    }

    /**
     * @return a face, or what is painted on it, laid flat
     */
    Path2D.Double toPath(VolumeFace face)
    {
        Path2D.Double path = new Path2D.Double();
        for (double[] p : face.getPoints())
        {
            // Rounded, so that two faces ending at the same place leave no hairline between them
            Point2D q = toPoint(p);
            double t = Math.round(q.getX() * 100) / 100.0;
            if (path.getCurrentPoint() == null)
            {
                path.moveTo(t, p[2]);
            }
            else
            {
                path.lineTo(t, p[2]);
            }
        }
        path.closePath();
        return path;
    }

    /**
     * @return where a point {x, y, altitude} of the building lies
     */
    Point2D toPoint(double[] p)
    {
        return new Point2D.Double((p[0] - this.start.getX()) * this.along.getX() + (p[1] - this.start.getY()) * this.along.getY(), p[2]);
    }

    /**
     * @return true if a face is turned to the viewer
     */
    boolean isFacing(VolumeFace face)
    {
        double[] normal = face.getNormal();
        return normal[0] * this.toViewer[0] + normal[1] * this.toViewer[1] >= MIN_FACING;
    }

    /**
     * Finds the openings painted on a face: one lying across two faces of a wall is a single one
     */
    private void addOpenings(VolumeFace face, Area seen)
    {
        for (VolumeFace aDecal : face.getDecals())
        {
            if (aDecal.getNode() == null)
            {
                continue;
            }
            Area shape = new Area(toPath(aDecal));
            shape.intersect(seen);
            if (!shape.isEmpty())
            {
                this.openings.computeIfAbsent(aDecal.getNode(), aNode -> new Opening(face.getPlan(), aNode, new Area())).shape().add(shape);
            }
        }
    }

    /**
     * @return the facades and the slopes turned to the viewer, the nearest first
     */
    List<Part> getParts()
    {
        return this.parts;
    }

    /**
     * @return what is seen of each face, the nearest first
     */
    List<Seen> getSeenFaces()
    {
        return this.seenFaces;
    }

    List<Rail> getRails()
    {
        return this.rails;
    }

    Collection<Opening> getOpenings()
    {
        return this.openings.values();
    }

    /**
     * @return all the building covers
     */
    Area getOutline()
    {
        return this.outline;
    }

    /**
     * @return all that is made from a plan, hidden or not
     */
    Area getShape(PlanSheet plan)
    {
        Area shape = new Area();
        for (Part aPart : this.parts)
        {
            if (aPart.plans.containsKey(plan))
            {
                shape.add(aPart.plans.get(plan));
            }
        }
        return shape;
    }

    private final Point2D start;

    private final Point2D along;

    private final List<Part> parts = new ArrayList<Part>();

    private final List<Seen> seenFaces = new ArrayList<Seen>();

    private final List<Rail> rails = new ArrayList<Rail>();

    private final Map<INode, Opening> openings = new LinkedHashMap<INode, Opening>();

    private final Area outline;

    /** A face nearly along the way one looks isn't seen */
    private final double[] toViewer;

    private static final double MIN_FACING = 0.03;
}
