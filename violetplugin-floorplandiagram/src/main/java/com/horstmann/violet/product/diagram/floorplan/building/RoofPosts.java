package com.horstmann.violet.product.diagram.floorplan.building;

import java.awt.geom.Area;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.List;

/**
 * The posts of a building: where a roof, or a storey coming out over the entrance, goes far beyond the walls below it, its free corners
 * stand on posts, and its long free edges too (a porch hollowed under the roof, a gallery, a gable before the door)
 */
final class RoofPosts
{
    /**
     * @param shape the square it takes on the plan
     */
    record Post(Area shape, double top, RoofNode roof)
    {
    }

    /**
     * @return all the posts of a building, from the ground up to what they carry
     */
    static List<Post> find(IBuilding building)
    {
        List<Post> posts = new ArrayList<Post>();
        RoofModel model = building.getRoofs().getRoofModel();
        for (RoofNode aRoof : building.getRoofs().getRoofNodes())
        {
            if (aRoof.getPosts())
            {
                RoofBody body = model.getBody(aRoof);
                for (Point2D p : findPlaces(aRoof))
                {
                    posts.add(new Post(createShape(p), body.getUnderside(p.getX(), p.getY()), aRoof));
                }
            }
        }
        List<PlanLevel> levels = building.getLevels();
        for (int i = 1; i < levels.size(); i++)
        {
            if (building.getLevelNumber(levels.get(i)) <= 0)
            {
                continue; // a basement under a part of the house only
            }
            for (List<Point2D> aLoop : PlanGeometry.getLoops(levels.get(i).getFootprint()))
            {
                for (Point2D p : findPlaces(aLoop, levels.get(i - 1).getFootprint(), CARRIED_STOREY))
                {
                    posts.add(new Post(createShape(p), levels.get(i).getElevation() - levels.get(i).getFloorThickness(), null));
                }
            }
        }
        posts.removeIf(aPost -> isCarriedOtherwise(building, aPost.shape()));
        return posts;
    }

    /**
     * @return true near a beam or a post the user laid: they carry it as they want
     */
    private static boolean isCarriedOtherwise(IBuilding building, Area shape)
    {
        Rectangle2D near = shape.getBounds2D();
        near.setRect(near.getX() - SIZE, near.getY() - SIZE, near.getWidth() + 2 * SIZE, near.getHeight() + 2 * SIZE);
        for (PlanLevel aLevel : building.getLevels())
        {
            if (aLevel.getBeams().stream().anyMatch(aBeam -> aBeam.getArea().intersects(near))
                    || aLevel.getPosts().stream().anyMatch(aPost -> aPost.getArea().intersects(near)))
            {
                return true;
            }
        }
        return false;
    }

    /**
     * @return where posts carry a roof, if it has some
     */
    static List<Point2D> findPlaces(RoofNode roof)
    {
        PlanLevel level = roof.findLevel();
        IBuilding building = level == null ? null : level.getBuilding();
        if (building == null)
        {
            return List.of();
        }
        Area walls = new Area();
        building.getLevels().forEach(aLevel -> walls.add(aLevel.getFootprint()));
        // The other roofs carry it too: a gable going into the main roof
        List<Point2D> places = walls.isEmpty() ? new ArrayList<Point2D>() : findPlaces(roof.getOutlineOnGraph(), walls, CARRIED_ROOF);
        places.removeIf(p -> building.getRoofs().getRoofNodes().stream()
                .anyMatch(anOther -> anOther != roof && RoofFitter.getDepth(anOther.getOutlineOnGraph(), p.getX(), p.getY()) > SIZE));
        return places;
    }

    private static Area createShape(Point2D p)
    {
        return new Area(new Rectangle2D.Double(p.getX() - SIZE / 2, p.getY() - SIZE / 2, SIZE, SIZE));
    }

    /**
     * @param outline of what is carried
     * @param reach how far beyond the walls it goes without any post
     */
    private static List<Point2D> findPlaces(List<Point2D> outline, Area walls, double reach)
    {
        List<Point2D> places = new ArrayList<Point2D>();
        List<Point2D> corners = PlanGeometry.inset(outline, SIZE / 2);
        if (corners.size() < 3)
        {
            corners = outline;
        }
        for (int i = 0; i < corners.size(); i++)
        {
            Point2D p = corners.get(i);
            Point2D q = corners.get((i + 1) % corners.size());
            if (isFree(p, walls, reach))
            {
                places.add(p);
            }
            double length = p.distance(q);
            for (double[] aFree : SectionCuts.subtract(List.of(new double[] { 0, 1 }), PlanGeometry.getInsideIntervals(p, q, walls)))
            {
                int gaps = (int) Math.ceil((aFree[1] - aFree[0]) * length / WIDEST_GAP);
                for (int j = 1; j < gaps; j++)
                {
                    double share = aFree[0] + (aFree[1] - aFree[0]) * j / gaps;
                    Point2D post = new Point2D.Double(p.getX() + (q.getX() - p.getX()) * share, p.getY() + (q.getY() - p.getY()) * share);
                    if (isFree(post, walls, reach))
                    {
                        places.add(post);
                    }
                }
            }
        }
        return places;
    }

    private static boolean isFree(Point2D p, Area walls, double reach)
    {
        return !walls.intersects(p.getX() - reach, p.getY() - reach, 2 * reach, 2 * reach);
    }

    static final double SIZE = 20;

    private static final double CARRIED_ROOF = 100;

    private static final double CARRIED_STOREY = 200;

    private static final double WIDEST_GAP = 500;
}
