package com.horstmann.violet.product.diagram.floorplan.building;

import java.awt.Color;
import java.awt.Shape;
import java.awt.geom.Area;
import java.awt.geom.Line2D;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.TreeSet;

import com.horstmann.violet.product.diagram.abstracts.node.INode;

/**
 * The outside of a building in volume, made from the plans of its levels and from its roofs: the faces of the walls up to the roof,
 * with their openings, the slopes with their edges, the dormers and the chimneys
 */
final class VolumeModel
{
    /**
     * @param ground altitude of the natural ground: only the basements are seen below it
     */
    VolumeModel(IBuilding building, double ground)
    {
        this.roofModel = building.getRoofs().getRoofModel();
        this.ground = ground;
        this.relief = building.getSite() == null ? null : building.getSite().getRelief();
        this.isBuried = building.getLevels().get(0).getElevation() < 0;
        this.foot = ground;
        if (this.relief != null)
        {
            double[] range = this.relief.getRange(getGroundFloor(building).getFootprint());
            this.foot = ground + (range == null ? 0 : Math.min(0, range[0]));
        }
        List<PlanLevel> levels = building.getLevels();
        for (int i = 0; i < levels.size(); i++)
        {
            addLevel(levels.get(i), i + 1 < levels.size() ? levels.get(i + 1) : null, i > 0 ? levels.get(i - 1) : null);
            addPlatforms(levels.get(i));
            addCanopies(levels.get(i));
            addFrame(levels.get(i));
            for (StairsNode aStaircase : levels.get(i).getStairs())
            {
                int first = this.faces.size();
                if (aStaircase.isOutside())
                {
                    addSteps(aStaircase);
                }
                setNode(first, aStaircase);
            }
            setPlan(levels.get(i));
        }
        addRoofs(building.getRoofs());
        for (RoofModel.Dormer aDormer : this.roofModel.getDormers())
        {
            int first = this.faces.size();
            addDormerWalls(aDormer);
            setNode(first, aDormer.element());
        }
        for (RoofNode aRoof : building.getRoofs().getRoofNodes())
        {
            int first = this.faces.size();
            addSidesAbove(aRoof, building.getRoofs().getRoofNodes());
            setNode(first, aRoof);
        }
        for (RoofElementNode anElement : building.getRoofs().getElements())
        {
            if (anElement.getKind() == RoofElementKind.CHIMNEY && anElement.findHost() != null)
            {
                int first = this.faces.size();
                addChimney(anElement, anElement.findHost());
                setNode(first, anElement);
            }
        }
        for (RoofPosts.Post aPost : RoofPosts.find(building))
        {
            int first = this.faces.size();
            PlanFace.around(aPost.shape(), false).forEach(aSide -> addUpright(aSide, getGround(aSide.p()), getGround(aSide.q()), aPost.top(),
                    aPost.top(), POST));
            setNode(first, aPost.roof());
        }
        for (RoofNode aRoof : building.getRoofs().getRoofNodes())
        {
            int first = this.faces.size();
            RoofTerrace terrace = new RoofTerrace(aRoof);
            addRails(terrace.getRails(), terrace.getRailHeight());
            setNode(first, aRoof);
        }
        setPlan(building.getRoofs());
        if (building.getSite() != null && !this.faces.isEmpty())
        {
            addSite(building.getSite());
            setPlan(building.getSite());
        }
        List<VolumeFace> buried = new ArrayList<VolumeFace>();
        if (this.relief == null && (levels.get(0).getElevation() < 0 || this.faces.stream().anyMatch(aFace -> aFace.getPoints().stream().anyMatch(p -> p[2] < ground - 0.5)
                && aFace.getPlan() == building.getSite() && building.getSite() != null)))
        {
            bury(buried);
        }
        joinWalls(this.faces);
        joinWalls(buried);
        this.tree = this.faces.isEmpty() ? null : new VolumeTree(this.faces);
        this.buriedTree = buried.isEmpty() ? null : new VolumeTree(buried);
        this.faces.addAll(buried);
    }

    private PlanLevel getGroundFloor(IBuilding building)
    {
        return building.getLevels().stream().filter(aLevel -> building.getLevelNumber(aLevel) == 0).findFirst().get();
    }

    /**
     * @return the altitude of the ground at a point
     */
    private double getGround(Point2D point)
    {
        return this.ground + (this.relief == null ? 0 : this.relief.getHeight(point));
    }

    /**
     * @return true when the ground isn't flat: it belongs to the faces then, with the earth below it
     */
    boolean isOnRelief()
    {
        return this.relief != null && this.plot != null;
    }

    /**
     * Tells the faces just added which plan they are made from
     */
    private void setPlan(PlanSheet plan)
    {
        for (VolumeFace aFace : this.faces)
        {
            if (aFace.getPlan() == null)
            {
                aFace.setPlan(plan);
            }
        }
    }

    /**
     * @return its faces above the ground, sorted; null if there is nothing to see
     */
    VolumeTree getTree()
    {
        return this.tree;
    }

    /**
     * @return its faces below the ground, those of the basements, sorted; null if there are none
     */
    VolumeTree getBuriedTree()
    {
        return this.buriedTree;
    }

    /**
     * @return all its faces, those below the ground included
     */
    List<VolumeFace> getFaces()
    {
        return this.faces;
    }

    /**
     * Cuts the faces at the ground
     *
     * @param buried receives what lies below it
     */
    private void bury(List<VolumeFace> buried)
    {
        List<VolumeFace> above = new ArrayList<VolumeFace>();
        for (VolumeFace aFace : this.faces)
        {
            if (aFace.getPoints().stream().anyMatch(p -> p[2] > this.ground + 0.5))
            {
                above.add(outlineAtGround(aFace.clip(UP, -this.ground)));
            }
            if (aFace.getPoints().stream().anyMatch(p -> p[2] < this.ground - 0.5))
            {
                buried.add(aFace.clip(new double[] { 0, 0, -1 }, this.ground));
            }
        }
        this.faces.clear();
        this.faces.addAll(above);
    }

    /**
     * @return a face, the line where it meets the ground drawn
     */
    private VolumeFace outlineAtGround(VolumeFace face)
    {
        List<double[]> points = face.getPoints();
        List<Boolean> outlined = new ArrayList<Boolean>();
        for (int i = 0; i < points.size(); i++)
        {
            outlined.add(face.isOutlined(i) || Math.abs(points.get(i)[2] - this.ground) < 0.1
                    && Math.abs(points.get((i + 1) % points.size())[2] - this.ground) < 0.1);
        }
        VolumeFace result = new VolumeFace(points, outlined, face.getNormal(), face.getColor());
        result.setPlan(face.getPlan());
        result.setNode(face.getNode());
        result.copyCovering(face);
        face.getDecals().forEach(result::addDecal);
        return result;
    }

    /**
     * Tells which element the last faces made show
     */
    private void setNode(int first, INode node)
    {
        this.faces.subList(first, this.faces.size()).forEach(aFace -> aFace.setNode(node));
    }

    private void addLevel(PlanLevel level, PlanLevel above, PlanLevel below)
    {
        Area footprint = level.getFootprint();
        if (footprint.isEmpty())
        {
            return;
        }
        double wallTop = level.getElevation() + level.getStructureHeight();
        double top = above == null ? wallTop : Math.max(wallTop, above.getElevation() - above.getFloorThickness());
        double floor = level.getElevation() - level.getFloorThickness();
        double bottom = level.getElevation() < 0 ? floor
                : below == null ? this.foot : level.getElevation() == 0 ? Math.min(this.foot, floor) : Math.max(this.ground, floor);
        List<RoofBody> roofs = new ArrayList<RoofBody>(this.roofModel.getCeiling(level));
        roofs.removeIf(aBody -> aBody.getDormer() != null);
        for (List<Point2D> aLoop : PlanGeometry.getLoops(footprint))
        {
            List<Point2D> corners = new ArrayList<Point2D>(aLoop);
            if (PlanGeometry.getSignedArea(corners) < 0)
            {
                Collections.reverse(corners);
            }
            for (int i = 0; i < corners.size(); i++)
            {
                Point2D p = corners.get(i);
                Point2D q = corners.get((i + 1) % corners.size());
                List<Point2D> parts = p.distance(q) > 0.5 ? splitByCladding(level, p, q) : List.<Point2D> of();
                for (int j = 0; j + 1 < parts.size(); j++)
                {
                    addOutsideWall(level, parts.get(j), parts.get(j + 1), getFoot(level, below, parts.get(j), parts.get(j + 1), bottom), top, roofs);
                }
            }
        }
        if (top > this.ground || level.getElevation() < 0)
        {
            // What no roof covers is closed at the top of the walls
            Area open = new Area(footprint);
            roofs.forEach(aBody -> open.subtract(new Area(aBody.getDomain().toCleanPath())));
            if (above != null)
            {
                open.subtract(above.getFootprint());
            }
            addPlates(open, top);
        }
    }

    /**
     * @return the ends of a facade, and where one wall in line gives way to another one covered with something else
     */
    private List<Point2D> splitByCladding(PlanLevel level, Point2D p, Point2D q)
    {
        List<WallNode> walls = new ArrayList<WallNode>();
        for (INode aNode : level.getAllNodes())
        {
            if (aNode instanceof WallNode && ((WallNode) aNode).getKind() != WallKind.PARTITION)
            {
                walls.add((WallNode) aNode);
            }
        }
        if (walls.stream().allMatch(aWall -> aWall.getCladding() == WallCladding.RENDER))
        {
            return List.of(p, q);
        }
        PlanFace face = new PlanFace(p, q, 0, 0);
        TreeSet<Double> cuts = new TreeSet<Double>();
        for (WallNode aWall : walls)
        {
            for (Point2D anEnd : List.of(aWall.getStartOnGraph(), aWall.getEndOnGraph()))
            {
                double along = face.getAlong(anEnd);
                if (face.getDistance(anEnd) < WALL_REACH && along > 1 && along < face.getLength() - 1)
                {
                    cuts.add(along);
                }
            }
        }
        List<Point2D> parts = new ArrayList<Point2D>(List.of(p));
        cuts.forEach(aCut -> parts.add(face.getPoint(aCut)));
        parts.add(q);
        for (int i = parts.size() - 2; i > 0; i--)
        {
            WallNode before = findWall(walls, parts.get(i - 1), parts.get(i));
            WallNode after = findWall(walls, parts.get(i), parts.get(i + 1));
            if (before == after || before != null && after != null && before.getCladding() == after.getCladding())
            {
                parts.remove(i);
            }
        }
        return parts;
    }

    private WallNode findWall(List<WallNode> walls, Point2D p, Point2D q)
    {
        Point2D middle = new Point2D.Double((p.getX() + q.getX()) / 2, (p.getY() + q.getY()) / 2);
        double nearest = WALL_REACH;
        WallNode found = null;
        for (WallNode aWall : walls)
        {
            if (aWall.getDistanceTo(middle) < nearest)
            {
                nearest = aWall.getDistanceTo(middle);
                found = aWall;
            }
        }
        return found;
    }

    /**
     * @return true for the color of what stands outside the walls: it tells nothing about the size of the building
     */
    static boolean isOutsideWalls(Color color)
    {
        return color.equals(TERRACE) || color.equals(STEP) || color.equals(RAIL) || color.equals(POST) || color.equals(CANOPY)
                || color.equals(BEAM);
    }

    static boolean isRail(Color color)
    {
        return color.equals(RAIL);
    }

    private void addPlatforms(PlanLevel level)
    {
        Area footprint = level.getFootprint();
        for (PlatformNode aPlatform : level.getPlatforms())
        {
            int first = this.faces.size();
            Area obstacles = new Area(footprint);
            for (PlatformNode another : level.getPlatforms())
            {
                if (another != aPlatform && another.getTopAltitude() == aPlatform.getTopAltitude())
                {
                    obstacles.add(another.getArea());
                }
            }
            Area area = aPlatform.getArea();
            double top = aPlatform.getTopAltitude();
            double bottom = aPlatform.getBottomAltitude();
            for (PlanFace aSide : PlanFace.around(area, false))
            {
                aSide.getFreeParts(obstacles).forEach(aPart -> addUpright(aPart, bottom, bottom, top, top, TERRACE));
            }
            addPlates(area, top, TERRACE);
            for (Area aPost : aPlatform.getPostShapes())
            {
                PlanFace.around(aPost, false).forEach(aSide -> addUpright(aSide, getGround(aSide.p()), getGround(aSide.q()), bottom, bottom, TERRACE));
            }
            addRails(aPlatform.getRails(), PlacedNode.RAIL_HEIGHT);
            setNode(first, aPlatform);
        }
    }

    private void addCanopies(PlanLevel level)
    {
        for (CanopyNode aCanopy : level.getCanopies())
        {
            int first = this.faces.size();
            Area footprint = level.getFootprint();
            double bottom = aCanopy.getUnderside();
            double top = aCanopy.getTop();
            Color color = aCanopy.getKind() == CanopyKind.PERGOLA ? BEAM : CANOPY;
            for (Area aBeam : aCanopy.getBeams())
            {
                for (PlanFace aSide : PlanFace.around(aBeam, false))
                {
                    aSide.getFreeParts(footprint).forEach(aPart -> addUpright(aPart, bottom, bottom, top, top, color));
                }
                addPlates(aBeam, top, color);
            }
            for (Area aPost : aCanopy.getPostShapes())
            {
                PlanFace.around(aPost, false).forEach(aSide -> addUpright(aSide, this.ground, this.ground, bottom, bottom,
                        aCanopy.getKind() == CanopyKind.PERGOLA ? BEAM : POST));
            }
            setNode(first, aCanopy);
        }
    }

    /**
     * Adds the posts and beams seen from outside
     */
    private void addFrame(PlanLevel level)
    {
        Area footprint = level.getFootprint();
        for (BeamNode aBeam : level.getBeams())
        {
            int first = this.faces.size();
            Area area = aBeam.getArea();
            area.subtract(footprint);
            double bottom = aBeam.getUnderside();
            double top = aBeam.getTopAltitude();
            for (PlanFace aSide : PlanFace.around(area, false))
            {
                aSide.getFreeParts(footprint).forEach(aPart -> addUpright(aPart, bottom, bottom, top, top, POST));
            }
            setNode(first, aBeam);
        }
        for (PostNode aPost : level.getPosts())
        {
            if (aPost.isInOpenAir())
            {
                int first = this.faces.size();
                double bottom = aPost.getBottomAltitude();
                double top = aPost.getTopAltitude();
                PlanFace.around(aPost.getArea(), false).forEach(aSide -> addUpright(aSide, bottom, bottom, top, top, POST));
                setNode(first, aPost);
            }
        }
    }

    /**
     * Adds an upright face between two lines, each one given by its altitudes at both ends
     */
    private VolumeFace addUpright(PlanFace face, double bottomP, double bottomQ, double topP, double topQ, Color color)
    {
        List<double[]> points = new ArrayList<double[]>(
                List.of(new double[] { face.p().getX(), face.p().getY(), bottomP }, new double[] { face.q().getX(), face.q().getY(), bottomQ },
                        new double[] { face.q().getX(), face.q().getY(), topQ }, new double[] { face.p().getX(), face.p().getY(), topP }));
        VolumeFace upright = new VolumeFace(points, Arrays.asList(true, true, true, true), new double[] { face.nx(), face.ny(), 0 }, color);
        this.faces.add(upright);
        return upright;
    }

    /**
     * Adds the guard rails of a terrace, a flat roof or steps, seen from both sides: their bars let what is behind show through
     */
    /**
     * The part of the plot around the building, with what is laid on it: flat, slightly above the ground which is painted first
     */
    private void addSite(PlanSite site)
    {
        PlotNode plot = site.getPlot();
        if (plot == null)
        {
            return;
        }
        Rectangle2D house = null;
        for (VolumeFace aFace : this.faces)
        {
            for (double[] p : aFace.getPoints())
            {
                house = house == null ? new Rectangle2D.Double(p[0], p[1], 0, 0) : house;
                house.add(p[0], p[1]);
            }
        }
        Area around = new Area(new Rectangle2D.Double(house.getX() - SITE_AROUND, house.getY() - SITE_AROUND,
                house.getWidth() + 2 * SITE_AROUND, house.getHeight() + 2 * SITE_AROUND));
        around.intersect(plot.getArea());
        if (!around.contains(house.getCenterX(), house.getCenterY()))
        {
            return;
        }
        for (List<Point2D> aLoop : PlanGeometry.getLoops(around))
        {
            if (this.plot == null || Math.abs(PlanGeometry.getSignedArea(aLoop)) > Math.abs(PlanGeometry.getSignedArea(this.plot)))
            {
                this.plot = aLoop;
            }
        }
        if (this.relief != null)
        {
            int first = this.faces.size();
            addRelief(site, around);
            setNode(first, plot);
        }
        for (DrivewayNode aDriveway : PlacedNode.findAll(site, DrivewayNode.class))
        {
            addDriveway(aDriveway, around);
        }
        for (ParkingNode aParking : PlacedNode.findAll(site, ParkingNode.class))
        {
            for (int i = 0; i < aParking.getSpaces(); i++)
            {
                double x = -aParking.getWidth() / 2.0 + i * aParking.getSpaceWidth();
                addFlat(aParking, around, x, 0, x + aParking.getSpaceWidth(), aParking.getDepth(), ParkingNode.GROUND);
            }
        }
        for (FenceNode aFence : PlacedNode.findAll(site, FenceNode.class))
        {
            for (FenceNode.Part aPart : aFence.getParts())
            {
                addFence(aFence, aPart, around);
            }
        }
        for (FurnitureNode aPlant : site.getGarden())
        {
            double w = aPlant.getWidth() / 2.0;
            double d = aPlant.getDepth();
            if (!around.contains(aPlant.getCenter()) || aPlant.getKind() == FurnitureKind.CAR)
            {
                continue;
            }
            if (aPlant.getKind() == FurnitureKind.POOL && this.relief != null)
            {
                // Level, whatever the ground around it
                double top = this.ground + this.relief.getRange(aPlant.getArea())[1] + ABOVE_GROUND;
                VolumeFace rim = createFlat(aPlant, -w, 0, w, d, top, POOL_RIM);
                rim.addDecal(createFlat(aPlant, -w + 30, 30, w - 30, d - 30, top, POOL_WATER));
                this.faces.add(rim);
                PlanFace.around(aPlant.getArea(), false)
                        .forEach(aSide -> addUpright(aSide, getGround(aSide.p()), getGround(aSide.q()), top, top, POOL_RIM));
            }
            else if (aPlant.getKind() == FurnitureKind.POOL)
            {
                VolumeFace rim = createFlat(aPlant, -w, 0, w, d, this.ground + ABOVE_GROUND, POOL_RIM);
                rim.addDecal(createFlat(aPlant, -w + 30, 30, w - 30, d - 30, this.ground + ABOVE_GROUND, POOL_WATER));
                this.faces.add(rim);
            }
            else if (aPlant.getStyle() == FurnitureStyle.HEDGE)
            {
                List<Double> cuts = getCuts(aPlant, -w, w, d / 2);
                for (int i = 0; i + 1 < cuts.size(); i++)
                {
                    addHedge(aPlant, cuts.get(i), cuts.get(i + 1), d, i == 0, i + 2 == cuts.size());
                }
            }
            else
            {
                addPlant(aPlant, w, d / 2);
            }
        }
    }

    /**
     * @return where something going along a sloping ground is cut to follow it, both ends included, in its own coordinates
     */
    private List<Double> getCuts(PlacedNode node, double from, double to, double y)
    {
        List<Double> cuts = new ArrayList<Double>();
        if (this.relief == null)
        {
            return List.of(from, to);
        }
        this.relief.getProfile(node.toPlan(from, y), node.toPlan(to, y)).forEach(p -> cuts.add(from + p[0]));
        return cuts;
    }

    private void addHedge(PlacedNode hedge, double x1, double x2, double depth, boolean isFirst, boolean isLast)
    {
        List<double[]> top = new ArrayList<double[]>();
        for (double[] aCorner : new double[][] { { x1, 0 }, { x2, 0 }, { x2, depth }, { x1, depth } })
        {
            Point2D point = hedge.toPlan(aCorner[0], aCorner[1]);
            top.add(new double[] { point.getX(), point.getY(), getGround(point) + HEDGE_HEIGHT });
        }
        addLeaves(top, UP, LEAVES);
        Area area = new Area(new Rectangle2D.Double(x1, 0, x2 - x1, depth)).createTransformedArea(hedge.getToPlan());
        for (PlanFace aSide : PlanFace.around(area, false))
        {
            // Nothing between two parts: leaves are seen through
            double x = hedge.toOwn(aSide.getPoint(aSide.getLength() / 2)).getX();
            if (Math.abs(x - x1) < 0.1 && !isFirst || Math.abs(x - x2) < 0.1 && !isLast)
            {
                continue;
            }
            double p = getGround(aSide.p());
            double q = getGround(aSide.q());
            addLeaves(List.of(new double[] { aSide.p().getX(), aSide.p().getY(), p }, new double[] { aSide.q().getX(), aSide.q().getY(), q },
                    new double[] { aSide.q().getX(), aSide.q().getY(), q + HEDGE_HEIGHT },
                    new double[] { aSide.p().getX(), aSide.p().getY(), p + HEDGE_HEIGHT }), new double[] { aSide.nx(), aSide.ny(), 0 }, LEAVES);
        }
    }

    /**
     * The sloping ground of the plot, what has its own slope left out, and the earth below it
     */
    private void addRelief(PlanSite site, Area around)
    {
        double bottom = this.ground + this.relief.getRange(around)[0];
        for (VolumeFace aFace : this.faces)
        {
            for (double[] p : aFace.getPoints())
            {
                bottom = Math.min(bottom, p[2]);
            }
        }
        for (DrivewayNode aDriveway : PlacedNode.findAll(site, DrivewayNode.class))
        {
            bottom = Math.min(bottom, this.ground + aDriveway.getDoorAltitude());
        }
        bottom -= EARTH_BELOW;
        Area bare = new Area(around);
        bare.subtract(GroundRelief.fill(getGroundFloor(site.getBuilding()).getFootprint()));
        // The foot of the walls and the end of the plot; what lies on the ground draws its own outline
        Area outline = new Area(bare);
        PlacedNode.findAll(site, DrivewayNode.class).forEach(aNode -> bare.subtract(aNode.getArea()));
        PlacedNode.findAll(site, ParkingNode.class).forEach(aNode -> bare.subtract(aNode.getArea()));
        addGround(bare, outline, getEarthColor(PlanVolume.GROUND));
        for (PlanFace aSide : PlanFace.around(around, false))
        {
            List<double[]> profile = this.relief.getProfile(aSide.p(), aSide.q());
            for (int i = 0; i + 1 < profile.size(); i++)
            {
                PlanFace part = new PlanFace(aSide.getPoint(profile.get(i)[0]), aSide.getPoint(profile.get(i + 1)[0]), aSide.nx(), aSide.ny());
                VolumeFace face = addUpright(part, bottom, bottom, this.ground + profile.get(i)[1], this.ground + profile.get(i + 1)[1],
                        getEarthColor(PlanVolume.EARTH));
                this.faces.set(this.faces.size() - 1, new VolumeFace(face.getPoints(), Arrays.asList(true, i + 2 == profile.size(), true, i == 0),
                        face.getNormal(), face.getColor()));
            }
        }
    }

    /**
     * @return a color of the ground, seen through above a basement
     */
    private Color getEarthColor(Color color)
    {
        return this.isBuried ? new Color(color.getRed(), color.getGreen(), color.getBlue(), PlanVolume.EARTH_ALPHA) : color;
    }

    /**
     * @param outline whose sides are drawn as lines, here too: the ground, painted after the earth below it, would cover half of
     *            the line they share
     */
    private void addGround(Area area, Area outline, Color color)
    {
        for (GroundRelief.Patch aPatch : this.relief.getPatches(area, outline))
        {
            List<double[]> points = new ArrayList<double[]>();
            aPatch.points().forEach(p -> points.add(new double[] { p[0], p[1], this.ground + p[2] }));
            this.faces.add(new VolumeFace(points, aPatch.isOutline(), aPatch.normal(),
                    color));
        }
    }

    /**
     * A part of a fence, as far as the plot is shown: its masonry, then what stands upon it
     */
    private void addFence(FenceNode fence, FenceNode.Part part, Area around)
    {
        double middle = FenceNode.THICKNESS / 2.0;
        double masonry = part.isGate() ? 0 : fence.getMasonryHeight();
        double length = part.to() - part.from();
        for (double[] anInterval : PlanGeometry.getInsideIntervals(fence.toPlan(part.from(), middle), fence.toPlan(part.to(), middle), around))
        {
            double from = part.from() + anInterval[0] * length;
            double to = part.from() + anInterval[1] * length;
            List<Double> cuts = getCuts(fence, from, to, middle);
            for (int i = 0; i + 1 < cuts.size(); i++)
            {
                addFence(fence, cuts.get(i), cuts.get(i + 1), masonry);
            }
        }
    }

    private void addFence(FenceNode fence, double from, double to, double masonry)
    {
        double middle = FenceNode.THICKNESS / 2.0;
        if (masonry > 0)
        {
            addBlock(fence, from, 0, to, FenceNode.THICKNESS, masonry, FENCE_WALL);
        }
        if (fence.getKind() == FenceKind.WOOD)
        {
            addBlock(fence, from, middle - 3, to, middle + 3, fence.getHeight(), BEAM);
        }
        else if (masonry < fence.getHeight() - 1)
        {
            addPanels(fence.toPlan(from, middle), fence.toPlan(to, middle), masonry, fence.getHeight());
        }
    }

    /**
     * @param height above the ground, which it follows
     */
    private void addBlock(PlacedNode node, double x1, double y1, double x2, double y2, double height, Color color)
    {
        List<double[]> top = new ArrayList<double[]>();
        for (double[] aCorner : new double[][] { { x1, y1 }, { x2, y1 }, { x2, y2 }, { x1, y2 } })
        {
            Point2D point = node.toPlan(aCorner[0], aCorner[1]);
            top.add(new double[] { point.getX(), point.getY(), getGround(point) + height });
        }
        this.faces.add(createFace(top, color));
        Area area = new Area(new Rectangle2D.Double(x1, y1, x2 - x1, y2 - y1)).createTransformedArea(node.getToPlan());
        PlanFace.around(area, false).forEach(aSide -> addUpright(aSide, getGround(aSide.p()), getGround(aSide.q()),
                getGround(aSide.p()) + height, getGround(aSide.q()) + height, color));
    }

    /**
     * Panels one sees through, between their posts
     *
     * @param bottom above the ground, which they follow, as their top
     */
    private void addPanels(Point2D p, Point2D q, double bottom, double top)
    {
        double length = Math.max(1e-6, p.distance(q));
        double nx = (q.getY() - p.getY()) / length;
        double ny = -(q.getX() - p.getX()) / length;
        int gaps = (int) Math.max(1, Math.round(length / FenceNode.POST_GAP));
        for (int aSign : new int[] { 1, -1 })
        {
            PlanFace side = new PlanFace(p, q, nx * aSign, ny * aSign);
            double base = getGround(p);
            double slope = (getGround(q) - base) / length;
            VolumeFace face = addUpright(side, base + bottom, base + slope * length + bottom, base + top, base + slope * length + top, RAIL);
            for (int i = 1; i < gaps; i++)
            {
                double from = length * i / gaps - BAR_WIDTH;
                List<double[]> post = new ArrayList<double[]>();
                for (double[] aCorner : new double[][] { { from, bottom }, { from + 2 * BAR_WIDTH, bottom }, { from + 2 * BAR_WIDTH, top }, { from, top } })
                {
                    Point2D foot = side.getPoint(aCorner[0]);
                    post.add(new double[] { foot.getX(), foot.getY(), base + slope * aCorner[0] + aCorner[1] });
                }
                face.addDecal(new VolumeFace(post, Arrays.asList(false, false, false, false), face.getNormal(), BAR));
            }
        }
    }

    private void addFlat(PlacedNode node, Area around, double x1, double y1, double x2, double y2, Color color)
    {
        if (this.relief != null)
        {
            Area area = new Area(new Rectangle2D.Double(x1, y1, x2 - x1, y2 - y1)).createTransformedArea(node.getToPlan());
            area.intersect(around);
            addGround(area, area, color);
        }
        else if (around.contains(node.getCenter()))
        {
            this.faces.add(createFlat(node, x1, y1, x2, y2, this.ground + ABOVE_GROUND, color));
        }
    }

    private VolumeFace createFlat(PlacedNode node, double x1, double y1, double x2, double y2, double altitude, Color color)
    {
        List<double[]> points = new ArrayList<double[]>();
        for (Point2D aPoint : new Point2D[] { node.toPlan(x1, y1), node.toPlan(x2, y1), node.toPlan(x2, y2), node.toPlan(x1, y2) })
        {
            points.add(new double[] { aPoint.getX(), aPoint.getY(), altitude });
        }
        return new VolumeFace(points, Arrays.asList(true, true, true, true), UP, color);
    }

    /**
     * From the ground to the threshold of the garage; below the ground, between its walls
     */
    private void addDriveway(DrivewayNode driveway, Area around)
    {
        double w = driveway.getWidth() / 2.0;
        double end = driveway.getLength();
        // No farther than what is shown of the plot
        Point2D foot = driveway.toPlan(0, 1);
        List<double[]> inside = PlanGeometry.getInsideIntervals(foot, driveway.toPlan(0, end), around);
        double shown = inside.isEmpty() ? 0 : end * inside.get(0)[1];
        if (shown < 10)
        {
            return;
        }
        if (this.relief != null)
        {
            addDrivewayOnRelief(driveway, w, end, shown);
            return;
        }
        double altitude = driveway.getDoorAltitude();
        double low = this.ground + ABOVE_GROUND;
        double atDoor = low + altitude;
        double atEnd = low + altitude * (1 - shown / end);
        double[][] corners = { toSite(driveway, -w, 0, atDoor), toSite(driveway, w, 0, atDoor), toSite(driveway, w, shown, atEnd),
                toSite(driveway, -w, shown, atEnd) };
        this.faces.add(createFace(List.of(corners), driveway.getSurface().getColor()));
        if (Math.abs(altitude) < 1)
        {
            return;
        }
        for (int aSide : new int[] { -1, 1 })
        {
            // Seen from outside when it rises, from the ramp when it goes down
            List<double[]> side = List.of(toSite(driveway, aSide * w, 0, atDoor), toSite(driveway, aSide * w, shown, atEnd),
                    toSite(driveway, aSide * w, shown, low), toSite(driveway, aSide * w, 0, low));
            double radians = Math.toRadians(driveway.getAngle());
            double sign = altitude > 0 ? aSide : -aSide;
            List<double[]> corner = new ArrayList<double[]>(side);
            if (Math.abs(atEnd - low) < 0.5)
            {
                corner.remove(1);
            }
            this.faces.add(new VolumeFace(corner, new ArrayList<Boolean>(Collections.nCopies(corner.size(), true)),
                    new double[] { sign * Math.cos(radians), sign * Math.sin(radians), 0 }, TERRACE));
        }
    }

    /**
     * Straight from the garage to the ground at its other end; between them its sides hold the earth, whichever is the higher
     */
    private void addDrivewayOnRelief(DrivewayNode driveway, double w, double end, double shown)
    {
        double atDoor = this.ground + driveway.getDoorAltitude();
        double slope = -driveway.getRise() / end;
        this.faces.add(createFace(List.of(toSite(driveway, -w, 0, atDoor), toSite(driveway, w, 0, atDoor),
                toSite(driveway, w, shown, atDoor + slope * shown), toSite(driveway, -w, shown, atDoor + slope * shown)),
                driveway.getSurface().getColor()));
        double radians = Math.toRadians(driveway.getAngle());
        for (int aSide : new int[] { -1, 1 })
        {
            List<double[]> profile = new ArrayList<double[]>(this.relief.getProfile(driveway.toPlan(aSide * w, 0), driveway.toPlan(aSide * w, shown)));
            for (int i = 0; i + 1 < profile.size(); i++)
            {
                double[] a = profile.get(i);
                double[] b = profile.get(i + 1);
                double over = atDoor + slope * a[0] - this.ground - a[1];
                double overNext = atDoor + slope * b[0] - this.ground - b[1];
                if (over * overNext < -1e-6)
                {
                    double share = over / (over - overNext);
                    profile.add(i + 1, new double[] { a[0] + share * (b[0] - a[0]), a[1] + share * (b[1] - a[1]) });
                    i--;
                    continue;
                }
                if (Math.abs(over) < 1 && Math.abs(overNext) < 1)
                {
                    continue;
                }
                List<double[]> corners = new ArrayList<double[]>();
                corners.add(toSite(driveway, aSide * w, a[0], atDoor + slope * a[0]));
                corners.add(toSite(driveway, aSide * w, b[0], atDoor + slope * b[0]));
                if (Math.abs(overNext) > 0.01)
                {
                    corners.add(toSite(driveway, aSide * w, b[0], this.ground + b[1]));
                }
                if (Math.abs(over) > 0.01)
                {
                    corners.add(toSite(driveway, aSide * w, a[0], this.ground + a[1]));
                }
                double sign = over + overNext > 0 ? aSide : -aSide;
                this.faces.add(new VolumeFace(corners, new ArrayList<Boolean>(Collections.nCopies(corners.size(), false)),
                        new double[] { sign * Math.cos(radians), sign * Math.sin(radians), 0 }, TERRACE));
            }
        }
    }

    private double[] toSite(PlacedNode node, double x, double y, double altitude)
    {
        Point2D point = node.toPlan(x, y);
        return new double[] { point.getX(), point.getY(), altitude };
    }

    /**
     * @return a face seen from above
     */
    private VolumeFace createFace(List<double[]> points, Color color)
    {
        double[] n = getNormal(points);
        double sign = n[2] < 0 ? -1 : 1;
        return new VolumeFace(points, new ArrayList<Boolean>(Collections.nCopies(points.size(), true)),
                new double[] { n[0] * sign, n[1] * sign, n[2] * sign }, color);
    }

    private double[] getNormal(List<double[]> points)
    {
        double[] a = points.get(0);
        double[] b = points.get(1);
        double[] c = points.get(2);
        double ux = b[0] - a[0];
        double uy = b[1] - a[1];
        double uz = b[2] - a[2];
        double vx = c[0] - b[0];
        double vy = c[1] - b[1];
        double vz = c[2] - b[2];
        double x = uy * vz - uz * vy;
        double y = uz * vx - ux * vz;
        double z = ux * vy - uy * vx;
        double length = Math.max(1e-9, Math.sqrt(x * x + y * y + z * z));
        return new double[] { x / length, y / length, z / length };
    }

    /**
     * A tree or a bush, as tall as its kind usually is for its width: rings of six sides
     */
    private void addPlant(FurnitureNode plant, double rx, double ry)
    {
        boolean isConifer = plant.getStyle() == FurnitureStyle.CONIFER;
        boolean isShrub = plant.getStyle() == FurnitureStyle.SHRUB;
        double height = (rx + ry) * (isConifer ? 2.2 : isShrub ? 0.9 : 1.5);
        double[][] rings = isConifer ? new double[][] { { 0.12, 1 }, { 1, 0 } }
                : isShrub ? new double[][] { { 0, 0.75 }, { 0.5, 1 }, { 1, 0.4 } }
                        : new double[][] { { 0.3, 0.55 }, { 0.6, 1 }, { 0.88, 0.7 }, { 1, 0.25 } };
        Point2D center = plant.getCenter();
        if (!isShrub)
        {
            double trunk = Math.max(6, Math.min(rx, ry) * 0.09);
            Area foot = new Area(new Rectangle2D.Double(center.getX() - trunk, center.getY() - trunk, 2 * trunk, 2 * trunk));
            double top = getGround(center) + height * (rings[0][0] + 0.02);
            PlanFace.around(foot, false).forEach(aSide -> addUpright(aSide, getGround(aSide.p()), getGround(aSide.q()), top, top, TRUNK));
        }
        Color color = isConifer ? NEEDLES : LEAVES;
        for (int i = 0; i + 1 < rings.length; i++)
        {
            for (int k = 0; k < PLANT_SIDES; k++)
            {
                List<double[]> points = new ArrayList<double[]>();
                points.add(toRing(center, rx, ry, height, rings[i], k));
                points.add(toRing(center, rx, ry, height, rings[i], k + 1));
                points.add(toRing(center, rx, ry, height, rings[i + 1], k + 1));
                if (rings[i + 1][1] > 0)
                {
                    points.add(toRing(center, rx, ry, height, rings[i + 1], k));
                }
                double[] n = getNormal(points);
                double middle = 2 * Math.PI * (k + 0.5) / PLANT_SIDES;
                double sign = n[0] * Math.cos(middle) + n[1] * Math.sin(middle) < 0 ? -1 : 1;
                addLeaves(points, new double[] { n[0] * sign, n[1] * sign, n[2] * sign }, color);
            }
        }
        double[] last = rings[rings.length - 1];
        if (last[1] > 0)
        {
            List<double[]> top = new ArrayList<double[]>();
            for (int k = 0; k < PLANT_SIDES; k++)
            {
                top.add(toRing(center, rx, ry, height, last, k));
            }
            addLeaves(top, UP, color);
        }
    }

    /**
     * Leaves are seen through, without any line, so that the plants never hide the house
     */
    private void addLeaves(List<double[]> points, double[] normal, Color color)
    {
        this.faces.add(new VolumeFace(points, new ArrayList<Boolean>(Collections.nCopies(points.size(), false)), normal, color));
    }

    private double[] toRing(Point2D center, double rx, double ry, double height, double[] ring, int k)
    {
        double angle = 2 * Math.PI * k / PLANT_SIDES;
        return new double[] { center.getX() + rx * ring[1] * Math.cos(angle), center.getY() + ry * ring[1] * Math.sin(angle),
                getGround(center) + height * ring[0] };
    }

    /**
     * @return the outline of the ground shown, null where the building has no plot
     */
    List<Point2D> getPlot()
    {
        return this.plot;
    }

    private void addRails(List<PlacedNode.Rail> rails, double height)
    {
        for (PlacedNode.Rail aRail : rails)
        {
            double length = aRail.p().distance(aRail.q());
            double nx = (aRail.q().getY() - aRail.p().getY()) / length;
            double ny = -(aRail.q().getX() - aRail.p().getX()) / length;
            for (int aSign : new int[] { 1, -1 })
            {
                PlanFace side = new PlanFace(aRail.p(), aRail.q(), nx * aSign, ny * aSign);
                VolumeFace face = addUpright(side, aRail.pBottom(), aRail.qBottom(), aRail.pBottom() + height, aRail.qBottom() + height, RAIL);
                int gaps = (int) Math.max(1, Math.round(length / BAR_GAP));
                double slope = (aRail.qBottom() - aRail.pBottom()) / length;
                for (int i = 1; i < gaps; i++)
                {
                    double from = length * i / gaps - BAR_WIDTH / 2;
                    double low = aRail.pBottom() + slope * from;
                    List<double[]> bar = new ArrayList<double[]>();
                    for (double[] aCorner : new double[][] { { from, 0 }, { from + BAR_WIDTH, 0 }, { from + BAR_WIDTH, height }, { from, height } })
                    {
                        Point2D p = side.getPoint(aCorner[0]);
                        bar.add(new double[] { p.getX(), p.getY(), low + aCorner[1] });
                    }
                    face.addDecal(new VolumeFace(bar, Arrays.asList(false, false, false, false), face.getNormal(), BAR));
                }
            }
        }
    }

    private void addSteps(StairsNode staircase)
    {
        StairsLayout layout = staircase.getLayout();
        double base = staircase.getBottomAltitude();
        for (StairsLayout.Step aStep : layout.getSteps())
        {
            double top = base + aStep.top();
            double front = base + layout.getUnderside(aStep, true);
            double back = base + layout.getUnderside(aStep, false);
            List<Point2D> corners = new ArrayList<Point2D>();
            aStep.getCorners().forEach(p -> corners.add(staircase.toPlan(p.getX(), p.getY())));
            List<double[]> plate = new ArrayList<double[]>();
            corners.forEach(p -> plate.add(new double[] { p.getX(), p.getY(), top }));
            this.faces.add(new VolumeFace(plate, Collections.nCopies(plate.size(), true), UP, STEP));
            double sign = Math.signum(PlanGeometry.getSignedArea(corners));
            int leftSize = aStep.left().size();
            int size = corners.size();
            for (int i = 0; i < size; i++)
            {
                Point2D p = corners.get(i);
                Point2D q = corners.get((i + 1) % size);
                double length = p.distance(q);
                if (length < 0.5)
                {
                    continue;
                }
                PlanFace side = new PlanFace(p, q, (q.getY() - p.getY()) / length * sign, -(q.getX() - p.getX()) / length * sign);
                if (i == size - 1)
                {
                    // The next steps hide the rest of what rises before this one
                    double bottom = Math.max(front, top - layout.getRiser());
                    addUpright(side, bottom, bottom, top, top, STEP);
                }
                else if (i == leftSize - 1)
                {
                    if (aStep == layout.getSteps().get(layout.getSteps().size() - 1))
                    {
                        addUpright(side, back, back, top, top, STEP);
                    }
                }
                else
                {
                    boolean isLeft = i < leftSize - 1;
                    // From the front to the back on the left, from the back to the front on the right
                    double from = isLeft ? i / (leftSize - 1.0) : 1 - (i - leftSize) / (aStep.right().size() - 1.0);
                    double to = isLeft ? (i + 1) / (leftSize - 1.0) : 1 - (i + 1 - leftSize) / (aStep.right().size() - 1.0);
                    VolumeFace face = addUpright(side, front + (back - front) * from, front + (back - front) * to, top, top, STEP);
                    this.faces.set(this.faces.size() - 1,
                            new VolumeFace(face.getPoints(), Arrays.asList(true, false, true, false), face.getNormal(), STEP));
                }
            }
        }
        addRails(staircase.getRails(), PlacedNode.RAIL_HEIGHT);
    }

    /**
     * @return the altitudes an outside wall of a level starts at: its floor, but the roof of the level below where it stands within the
     *         walls of that one (the rest would be hidden in its attic); the ground floor stands on the walls of the basement, but goes
     *         down to the ground beyond it: upon them, it would hide their windows and doors where it is covered with something else
     */
    private List<double[]> getFoot(PlanLevel level, PlanLevel below, Point2D p, Point2D q, double bottom)
    {
        double length = p.distance(q);
        List<double[]> foot = new ArrayList<double[]>();
        List<double[]> onBasement = new ArrayList<double[]>();
        double floor = level.getElevation() - level.getFloorThickness();
        if (below != null && below.getElevation() < 0)
        {
            // Just inside, the walls of both levels being usually in line
            double nx = (q.getY() - p.getY()) / length * INSIDE;
            double ny = -(q.getX() - p.getX()) / length * INSIDE;
            for (double[] aPart : PlanGeometry.getInsideIntervals(new Point2D.Double(p.getX() - nx, p.getY() - ny),
                    new Point2D.Double(q.getX() - nx, q.getY() - ny), below.getFootprint()))
            {
                onBasement.add(new double[] { aPart[0] * length, aPart[1] * length });
            }
        }
        if (below != null)
        {
            List<RoofBody> lower = new ArrayList<RoofBody>(this.roofModel.getCeiling(below));
            lower.removeAll(this.roofModel.getCeiling(level));
            lower.removeIf(aBody -> aBody.getDormer() != null);
            // Just outside, the roof being open inside the walls of this level
            double nx = (q.getY() - p.getY()) / length * INSIDE;
            double ny = -(q.getX() - p.getX()) / length * INSIDE;
            Point2D a = new Point2D.Double(p.getX() + nx, p.getY() + ny);
            Point2D b = new Point2D.Double(q.getX() + nx, q.getY() + ny);
            List<double[]> within = PlanGeometry.getInsideIntervals(a, b, below.getFootprint());
            for (RoofModel.Span aSpan : this.roofModel.getSpans(lower, a, b))
            {
                for (double[] anInterval : within)
                {
                    double from = Math.max(aSpan.from(), anInterval[0] * length);
                    double to = Math.min(aSpan.to(), anInterval[1] * length);
                    if (to - from > 1e-3)
                    {
                        foot.add(new double[] { from, to, aSpan.getUnderside(from), aSpan.getUnderside(to) });
                    }
                }
            }
            foot.sort((c, d) -> Double.compare(c[0], d[0]));
        }
        List<double[]> profile = new ArrayList<double[]>();
        double reached = 0;
        for (double[] aPart : foot)
        {
            if (aPart[0] - reached > 1e-3)
            {
                addFoot(profile, reached, aPart[0], onBasement, bottom, floor);
            }
            profile.add(aPart);
            reached = aPart[1];
        }
        if (length - reached > 1e-3)
        {
            addFoot(profile, reached, length, onBasement, bottom, floor);
        }
        return profile;
    }

    /**
     * Adds the foot of a part of a wall, higher where it stands on a basement
     *
     * @param onBasement the parts standing on it, from the start of the wall, in order
     */
    private void addFoot(List<double[]> profile, double from, double to, List<double[]> onBasement, double bottom, double floor)
    {
        double reached = from;
        for (double[] aPart : onBasement)
        {
            double start = Math.max(reached, aPart[0]);
            double end = Math.min(to, aPart[1]);
            if (end - start <= 1e-3)
            {
                continue;
            }
            if (start - reached > 1e-3)
            {
                profile.add(new double[] { reached, start, bottom, bottom });
            }
            profile.add(new double[] { start, end, floor, floor });
            reached = end;
        }
        if (to - reached > 1e-3)
        {
            profile.add(new double[] { reached, to, bottom, bottom });
        }
    }

    private void addOutsideWall(PlanLevel level, Point2D p, Point2D q, List<double[]> foot, double top, List<RoofBody> roofs)
    {
        double length = p.distance(q);
        double ux = (q.getX() - p.getX()) / length;
        double uy = (q.getY() - p.getY()) / length;
        double wallTop = top;
        double nearest = WALL_REACH;
        WallNode nearestWall = null;
        Point2D middle = new Point2D.Double((p.getX() + q.getX()) / 2, (p.getY() + q.getY()) / 2);
        WallLayout layout = level.getWallLayout();
        List<VolumeFace> decals = new ArrayList<VolumeFace>();
        double[] normal = new double[] { uy, -ux, 0 };
        for (INode aNode : level.getAllNodes())
        {
            if (!(aNode instanceof WallNode))
            {
                continue;
            }
            WallNode wall = (WallNode) aNode;
            if (wall.getKind() != WallKind.PARTITION && wall.getDistanceTo(middle) < nearest)
            {
                nearest = wall.getDistanceTo(middle);
                nearestWall = wall;
                wallTop = wall.getHeight() == null ? top : level.getElevation() + wall.getHeight();
            }
            for (OpeningNode anOpening : layout.getOpenings(wall))
            {
                int first = decals.size();
                addOpening(decals, anOpening, layout.getOpeningCut(anOpening), p, q, normal);
                decals.subList(first, decals.size()).forEach(aDecal -> aDecal.setNode(anOpening));
            }
        }
        int first = this.faces.size();
        addWall(p, q, normal, foot, getProfile(roofs, p, q, normal, wallTop, 0),
                (nearestWall == null ? WallCladding.RENDER : nearestWall.getCladding()).getPattern(), decals);
        setNode(first, nearestWall);
    }

    /**
     * Paints an opening on the outside face from p to q, if it opens through it
     */
    private void addOpening(List<VolumeFace> decals, OpeningNode opening, Shape cut, Point2D p, Point2D q, double[] normal)
    {
        if (cut == null)
        {
            return;
        }
        double from = Double.MAX_VALUE;
        double to = -Double.MAX_VALUE;
        for (Point2D aCorner : PlanGeometry.getLoops(cut).get(0))
        {
            // The cut goes a little beyond both faces of the wall
            if (Line2D.ptLineDist(p.getX(), p.getY(), q.getX(), q.getY(), aCorner.getX(), aCorner.getY()) < 1.5)
            {
                double along = (aCorner.getX() - p.getX()) * -normal[1] + (aCorner.getY() - p.getY()) * normal[0];
                from = Math.min(from, along);
                to = Math.max(to, along);
            }
        }
        if (to - from < 1)
        {
            return;
        }
        double bottom = opening.getBottomAltitude();
        OpeningFace face = new OpeningFace(opening);
        double top = bottom + face.getTop();
        if (face.getTop() < 1)
        {
            return;
        }
        boolean isDoor = opening.getKind() == OpeningKind.ENTRY_DOOR || opening.getKind() == OpeningKind.INTERIOR_DOOR;
        boolean isEmpty = opening.getKind() == OpeningKind.DOORWAY;
        boolean isGarage = opening.getKind() == OpeningKind.GARAGE_DOOR;
        boolean isThroughFace = to > 0 && from < p.distance(q);
        double depth = opening.getRevealDepth(normal[0], normal[1]);
        if (isGarage)
        {
            List<VolumeFace> panels = new ArrayList<VolumeFace>();
            for (int i = 0; isThroughFace && i < GARAGE_PANELS; i++)
            {
                panels.add(createPanel(p, normal, from, to, bottom + (top - bottom) * i / GARAGE_PANELS,
                        bottom + (top - bottom) * (i + 1) / GARAGE_PANELS, GARAGE_DOOR));
            }
            if (isThroughFace)
            {
                addPanels(decals, createPanel(p, normal, from, to, bottom, top, GARAGE_DOOR), panels, depth);
            }
            return;
        }
        // The face may go along its wall or the other way
        double start = getAlong(p, normal, opening.getCutPoint(0));
        double sign = Math.signum(getAlong(p, normal, opening.getCutPoint(1)) - start);
        if (isThroughFace)
        {
            VolumeFace whole = createPanel(p, normal, face.getOutline(0), start, sign, bottom, isDoor ? DOOR : isEmpty ? HOLE : FRAME);
            List<VolumeFace> panels = new ArrayList<VolumeFace>(List.of(whole));
            for (List<Point2D> aPane : isDoor || isEmpty ? List.<List<Point2D>> of() : face.getPanes(FRAME_WIDTH))
            {
                panels.add(createPanel(p, normal, aPane, start, sign, bottom, GLASS));
            }
            addPanels(decals, whole, panels, depth);
        }
        for (List<Point2D> aShutter : face.getShutters())
        {
            // They may go on beyond this face, upon the next one or beside the building
            Area shape = new Area(PlanGeometry.toPath(aShutter));
            double x1 = -start * sign;
            double x2 = (p.distance(q) - start) * sign;
            shape.intersect(new Area(new Rectangle2D.Double(Math.min(x1, x2), 0, Math.abs(x2 - x1), face.getTop())));
            for (List<Point2D> aPart : PlanGeometry.getLoops(shape))
            {
                decals.add(createPanel(p, normal, aPart, start, sign, bottom, SHUTTER));
            }
        }
    }

    /**
     * Paints the panels of an opening on its wall or, when they lie deeper in it, a hole through which they are seen with the sides of
     * the wall around them
     *
     * @param whole the opening as a whole
     * @param depth how far behind the face of the wall the panels lie
     */
    private void addPanels(List<VolumeFace> decals, VolumeFace whole, List<VolumeFace> panels, double depth)
    {
        if (depth < MIN_DEPTH || whole.getPoints().size() < 3)
        {
            decals.addAll(panels);
            return;
        }
        double[] n = whole.getNormal();
        List<double[]> points = whole.getPoints();
        double[] middle = new double[3];
        points.forEach(aPoint -> {
            for (int i = 0; i < 3; i++)
            {
                middle[i] += aPoint[i] / points.size();
            }
        });
        List<VolumeFace> inside = new ArrayList<VolumeFace>();
        // Many short sides are those of an arch: no line between them
        boolean isRound = points.size() > MAX_CORNERS;
        for (int i = 0; i < points.size(); i++)
        {
            double[] a = points.get(i);
            double[] b = points.get((i + 1) % points.size());
            double[] d = { b[0] - a[0], b[1] - a[1], b[2] - a[2] };
            double length = Math.sqrt(d[0] * d[0] + d[1] * d[1] + d[2] * d[2]);
            if (length < 0.1)
            {
                continue;
            }
            // Turned to the middle of the opening
            double[] m = { (n[1] * d[2] - n[2] * d[1]) / length, (n[2] * d[0] - n[0] * d[2]) / length, (n[0] * d[1] - n[1] * d[0]) / length };
            if (m[0] * (middle[0] - a[0]) + m[1] * (middle[1] - a[1]) + m[2] * (middle[2] - a[2]) < 0)
            {
                m = new double[] { -m[0], -m[1], -m[2] };
            }
            inside.add(new VolumeFace(List.of(a, b, moveBack(b, n, depth), moveBack(a, n, depth)),
                    Arrays.asList(false, !isRound, false, !isRound), m, REVEAL));
        }
        for (VolumeFace aPanel : panels)
        {
            List<double[]> moved = new ArrayList<double[]>();
            aPanel.getPoints().forEach(aPoint -> moved.add(moveBack(aPoint, n, depth)));
            inside.add(new VolumeFace(moved, new ArrayList<Boolean>(Collections.nCopies(moved.size(), true)), n, aPanel.getColor()));
        }
        VolumeFace hole = new VolumeFace(points, new ArrayList<Boolean>(Collections.nCopies(points.size(), true)), n, REVEAL);
        hole.setInside(inside);
        decals.add(hole);
    }

    private double[] moveBack(double[] point, double[] normal, double depth)
    {
        return new double[] { point[0] - normal[0] * depth, point[1] - normal[1] * depth, point[2] - normal[2] * depth };
    }

    private double getAlong(Point2D p, double[] normal, Point2D point)
    {
        return (point.getX() - p.getX()) * -normal[1] + (point.getY() - p.getY()) * normal[0];
    }

    /**
     * @param shape seen from the front, from the first side of its opening
     * @param start where this side lies along the wall starting at p
     * @param sign 1 if the opening goes the same way as the wall, else -1
     */
    private VolumeFace createPanel(Point2D p, double[] normal, List<Point2D> shape, double start, double sign, double bottom, Color color)
    {
        List<double[]> points = new ArrayList<double[]>();
        shape.forEach(aPoint -> points.add(toPoint(p, normal, start + sign * aPoint.getX(), bottom + aPoint.getY())));
        return new VolumeFace(points, new ArrayList<Boolean>(Collections.nCopies(points.size(), true)), normal, color);
    }

    /**
     * @return true for the shutters of the openings
     */
    static boolean isShutter(Color color)
    {
        return SHUTTER.equals(color);
    }

    /**
     * @return a rectangle on the wall starting at p, between two distances along it and two altitudes
     */
    private VolumeFace createPanel(Point2D p, double[] normal, double from, double to, double bottom, double top, Color color)
    {
        List<double[]> points = new ArrayList<double[]>();
        points.add(toPoint(p, normal, from, bottom));
        points.add(toPoint(p, normal, to, bottom));
        points.add(toPoint(p, normal, to, top));
        points.add(toPoint(p, normal, from, top));
        return new VolumeFace(points, Arrays.asList(true, true, true, true), normal, color);
    }

    private double[] toPoint(Point2D p, double[] normal, double along, double altitude)
    {
        return new double[] { p.getX() - normal[1] * along, p.getY() + normal[0] * along, altitude };
    }

    /**
     * @param altitude where no roof lies, not a number to leave it out
     * @param lift 0 for the underside of the roofs, 1 for their top
     * @return the altitudes along a wall: {from, to, altitude at from, altitude at to}
     */
    private List<double[]> getProfile(List<RoofBody> roofs, Point2D p, Point2D q, double[] normal, double altitude, int lift)
    {
        // A little inside, the edge of a roof without overhang being right on the wall
        Point2D a = new Point2D.Double(p.getX() - normal[0] * INSIDE, p.getY() - normal[1] * INSIDE);
        Point2D b = new Point2D.Double(q.getX() - normal[0] * INSIDE, q.getY() - normal[1] * INSIDE);
        List<double[]> profile = new ArrayList<double[]>();
        double reached = 0;
        for (RoofModel.Span aSpan : this.roofModel.getSpans(roofs, a, b))
        {
            if (aSpan.from() - reached > 1e-3 && !Double.isNaN(altitude))
            {
                profile.add(new double[] { reached, aSpan.from(), altitude, altitude });
            }
            double above = lift * aSpan.plane().lift();
            profile.add(new double[] { aSpan.from(), aSpan.to(), aSpan.undersideFrom() + above, aSpan.undersideTo() + above });
            reached = aSpan.to();
        }
        double length = p.distance(q);
        if (length - reached > 1e-3 && !Double.isNaN(altitude))
        {
            profile.add(new double[] { reached, length, altitude, altitude });
        }
        return profile;
    }

    /**
     * Adds an upright wall from p to q between two profiles, in convex parts
     */
    private void addWall(Point2D p, Point2D q, double[] normal, List<double[]> bottom, List<double[]> top, SurfacePattern covering,
            List<VolumeFace> decals)
    {
        TreeSet<Double> cuts = new TreeSet<Double>();
        for (List<double[]> aProfile : List.of(bottom, top))
        {
            for (double[] aPart : aProfile)
            {
                cuts.add(aPart[0]);
                cuts.add(aPart[1]);
            }
        }
        for (double[] aBottom : bottom)
        {
            for (double[] aTop : top)
            {
                double from = Math.max(aBottom[0], aTop[0]);
                double to = Math.min(aBottom[1], aTop[1]);
                double gap1 = getAltitude(aTop, from) - getAltitude(aBottom, from);
                double gap2 = getAltitude(aTop, to) - getAltitude(aBottom, to);
                if (to > from && gap1 * gap2 < 0)
                {
                    cuts.add(from + (to - from) * gap1 / (gap1 - gap2));
                }
            }
        }
        List<Double> ts = new ArrayList<Double>(cuts);
        for (int i = 0; i + 1 < ts.size(); i++)
        {
            double from = ts.get(i);
            double to = ts.get(i + 1);
            double[] low = findPart(bottom, (from + to) / 2);
            double[] high = findPart(top, (from + to) / 2);
            if (to - from < 1e-3 || low == null || high == null
                    || getAltitude(high, (from + to) / 2) - getAltitude(low, (from + to) / 2) < 0.5)
            {
                continue;
            }
            List<double[]> points = new ArrayList<double[]>();
            List<Boolean> outlined = new ArrayList<Boolean>();
            points.add(toPoint(p, normal, from, getAltitude(low, from)));
            outlined.add(true);
            points.add(toPoint(p, normal, to, getAltitude(low, to)));
            outlined.add(true);
            points.add(toPoint(p, normal, to, Math.max(getAltitude(low, to), getAltitude(high, to))));
            outlined.add(true);
            points.add(toPoint(p, normal, from, Math.max(getAltitude(low, from), getAltitude(high, from))));
            outlined.add(true);
            VolumeFace face = new VolumeFace(points, outlined, normal, covering.getColor());
            face.setCovering(covering, null);
            double[] along = new double[] { -normal[1], normal[0], 0 };
            double start = along[0] * p.getX() + along[1] * p.getY();
            double slope = (getAltitude(high, to) - getAltitude(high, from)) / (to - from);
            for (VolumeFace aDecal : decals)
            {
                // Only what lies in this part of the wall, below the roof
                VolumeFace part = aDecal.clip(along, -start - from).clip(new double[] { -along[0], -along[1], 0 }, start + to);
                face.addDecal(part.clip(new double[] { along[0] * slope, along[1] * slope, -1 },
                        getAltitude(high, from) - slope * (start + from)));
            }
            this.faces.add(face);
        }
    }

    /**
     * Makes one face to look at of the walls lying in the same plane, whatever they are made of (parts below different slopes, walls
     * in line, storeys above each other): the line around each one is left out where another one goes on
     */
    private void joinWalls(List<VolumeFace> someFaces)
    {
        List<VolumeFace> walls = new ArrayList<VolumeFace>(someFaces);
        walls.removeIf(aFace -> !aFace.isWall());
        someFaces.replaceAll(aFace -> aFace.isWall() ? aFace.joinTo(walls) : aFace);
    }

    private double[] findPart(List<double[]> profile, double t)
    {
        for (double[] aPart : profile)
        {
            if (t >= aPart[0] && t <= aPart[1])
            {
                return aPart;
            }
        }
        return null;
    }

    private double getAltitude(double[] part, double t)
    {
        return part[2] + (part[3] - part[2]) * (t - part[0]) / Math.max(1e-9, part[1] - part[0]);
    }

    /**
     * Closes an area of the plan at an altitude, in convex strips. Its outline is the one of the walls below it, already drawn.
     */
    private void addPlates(Area area, double altitude)
    {
        addPlates(area, altitude, PLATE);
    }

    private void addPlates(Area area, double altitude, Color color)
    {
        for (List<Point2D> aPart : PlanGeometry.getConvexParts(area))
        {
            List<double[]> points = new ArrayList<double[]>();
            aPart.forEach(p -> points.add(new double[] { p.getX(), p.getY(), altitude }));
            this.faces.add(new VolumeFace(points, Collections.nCopies(points.size(), false), UP, color));
        }
    }

    private void addRoofs(PlanRoofs roofs)
    {
        for (RoofPiece aPiece : this.roofModel.getBuiltPieces())
        {
            int first = this.faces.size();
            RoofPlane plane = aPiece.getPlane();
            boolean isFlat = plane.getSlope() < 1e-6;
            RoofCovering covering = aPiece.getBody().getCovering(plane);
            Color color = covering.getColor();
            List<double[]> points = new ArrayList<double[]>();
            List<Boolean> outlined = new ArrayList<Boolean>();
            for (int i = 0; i < aPiece.getPoints().size(); i++)
            {
                Point2D p = aPiece.getPoints().get(i);
                points.add(new double[] { p.getX(), p.getY(), plane.getTop(p.getX(), p.getY()) });
                outlined.add(aPiece.getSide(i) != RoofPiece.Side.SEAM);
            }
            double size = Math.sqrt(1 + plane.a() * plane.a() + plane.b() * plane.b());
            double[] normal = new double[] { -plane.a() / size, -plane.b() / size, 1 / size };
            VolumeFace face = new VolumeFace(points, outlined, normal, color);
            face.setCovering(covering, plane);
            for (RoofElementNode anElement : roofs.getElements())
            {
                boolean isPanel = anElement.getKind() == RoofElementKind.SOLAR_PANELS;
                RoofModel.Host host = isPanel || anElement.getKind() == RoofElementKind.SKYLIGHT ? anElement.findHost() : null;
                if (host != null && host.plane() == plane && aPiece.getBody() == host.body())
                {
                    int decal = face.getDecals().size();
                    List<Point2D> outline = anElement.getOutline(host);
                    for (List<Point2D> aPart : isPanel ? anElement.getPanels(outline) : List.of(outline))
                    {
                        addOnSlope(face, aPiece, aPart, isPanel ? RoofElementNode.PANEL : GLASS);
                    }
                    face.getDecals().subList(decal, face.getDecals().size()).forEach(aDecal -> aDecal.setNode(anElement));
                }
            }
            this.faces.add(face);
            if (!isFlat)
            {
                // Seen below the overhang of a gable, its slope rising away from the viewer
                List<double[]> below = new ArrayList<double[]>();
                points.forEach(p -> below.add(new double[] { p[0], p[1], p[2] - plane.lift() }));
                this.faces.add(new VolumeFace(below, outlined, new double[] { -normal[0], -normal[1], -normal[2] }, EDGE));
            }
            addEdges(aPiece, color);
            setNode(first, aPiece.getBody().getDormer() == null ? aPiece.getBody().getRoof() : aPiece.getBody().getDormer());
        }
    }

    /**
     * Paints a roof window or a solar panel on its slope
     */
    private void addOnSlope(VolumeFace face, RoofPiece piece, List<Point2D> outline, Color color)
    {
        RoofPiece window = new RoofPiece(outline, Collections.nCopies(outline.size(), RoofPiece.Side.BORDER), piece.getPlane(), piece.getBody());
        double sign = Math.signum(PlanGeometry.getSignedArea(piece.getPoints()));
        for (int i = 0; i < piece.getPoints().size(); i++)
        {
            Point2D p = piece.getPoints().get(i);
            Point2D q = piece.getPoints().get((i + 1) % piece.getPoints().size());
            double a = -(q.getY() - p.getY()) * sign;
            double b = (q.getX() - p.getX()) * sign;
            window = window.clip(new double[] { a, b, -a * p.getX() - b * p.getY() }, RoofPiece.Side.SEAM);
        }
        List<double[]> points = new ArrayList<double[]>();
        List<Boolean> outlined = new ArrayList<Boolean>();
        for (int i = 0; i < window.getPoints().size(); i++)
        {
            Point2D p = window.getPoints().get(i);
            points.add(new double[] { p.getX(), p.getY(), piece.getPlane().getTop(p.getX(), p.getY()) });
            outlined.add(window.getSide(i) != RoofPiece.Side.SEAM);
        }
        face.addDecal(new VolumeFace(points, outlined, face.getNormal(), color));
    }

    /**
     * Adds the upright faces at the edges of a slope: the thickness of the roof, the inside of a parapet
     */
    private void addEdges(RoofPiece piece, Color color)
    {
        RoofBody body = piece.getBody();
        RoofPlane plane = piece.getPlane();
        boolean isParapet = body.getParapet() > 0 && plane.lift() > body.getPlanes().get(0).lift() + 0.5;
        double sign = Math.signum(PlanGeometry.getSignedArea(piece.getPoints()));
        for (int i = 0; i < piece.getPoints().size(); i++)
        {
            double height = piece.getSide(i) == RoofPiece.Side.BORDER ? plane.lift()
                    : piece.getSide(i) == RoofPiece.Side.FOLD && isParapet ? body.getParapet() : 0;
            Point2D p = piece.getPoints().get(i);
            Point2D q = piece.getPoints().get((i + 1) % piece.getPoints().size());
            double length = p.distance(q);
            if (height < 0.5 || length < 0.5)
            {
                continue;
            }
            double[] normal = new double[] { (q.getY() - p.getY()) / length * sign, -(q.getX() - p.getX()) / length * sign, 0 };
            double z1 = plane.getTop(p.getX(), p.getY());
            double z2 = plane.getTop(q.getX(), q.getY());
            List<double[]> points = new ArrayList<double[]>(List.of(new double[] { p.getX(), p.getY(), z1 },
                    new double[] { q.getX(), q.getY(), z2 }, new double[] { q.getX(), q.getY(), z2 - height },
                    new double[] { p.getX(), p.getY(), z1 - height }));
            this.faces.add(new VolumeFace(points, Arrays.asList(true, false, true, false), normal, plane.getSlope() < 1e-6 ? color : EDGE));
        }
    }

    /**
     * Adds the front of a dormer, with its window, its sides, and its back where it is higher than the ridge, from the slope up to
     * its own roof
     */
    private void addDormerWalls(RoofModel.Dormer dormer)
    {
        List<Point2D> outline = dormer.element().getOutline(dormer.host());
        double sign = Math.signum(PlanGeometry.getSignedArea(outline));
        int[][] walls = { { 0, 1 }, { 1, 2 }, { 2, 3 }, { 3, 0 } };
        for (int[] aWall : walls)
        {
            // Clockwise on the plan, as the outside walls
            Point2D p = outline.get(sign > 0 ? aWall[0] : aWall[1]);
            Point2D q = outline.get(sign > 0 ? aWall[1] : aWall[0]);
            double length = p.distance(q);
            if (length < 1)
            {
                continue;
            }
            double[] normal = new double[] { (q.getY() - p.getY()) / length, -(q.getX() - p.getX()) / length, 0 };
            // On the facade, its front goes on from the wall below
            boolean isInFacade = aWall[0] == 0 && dormer.opening() != dormer.inner();
            List<VolumeFace> decals = new ArrayList<VolumeFace>();
            for (OpeningNode aWindow : aWall[0] == 0 ? dormer.element().getWindows() : List.<OpeningNode> of())
            {
                int first = decals.size();
                addOpening(decals, aWindow, aWindow.getCutShape(), p, q, normal);
                decals.subList(first, decals.size()).forEach(aDecal -> aDecal.setNode(aWindow));
            }
            addWall(p, q, normal, getProfile(List.of(dormer.host().body()), p, q, normal, Double.NaN, isInFacade ? 0 : 1),
                    getProfile(List.of(dormer.inner()), p, q, normal, Double.NaN, 0),
                    WallCladding.RENDER.getPattern(), decals);
        }
    }

    /**
     * Closes the sides of a roof that starts higher than the one it goes into, from the slope up to it, as those of a dormer
     */
    private void addSidesAbove(RoofNode roof, List<RoofNode> roofs)
    {
        List<Point2D> outline = roof.getOutlineOnGraph();
        for (RoofNode aHost : roofs)
        {
            if (RoofDimensions.findEndIn(roof, aHost) < 0 || this.roofModel.getLevel(aHost) != this.roofModel.getLevel(roof))
            {
                continue;
            }
            for (int i = 0; i < outline.size(); i++)
            {
                Point2D p = outline.get(i);
                Point2D q = outline.get((i + 1) % outline.size());
                double length = p.distance(q);
                // Not along the facade, whose wall goes up by itself
                if (length > 1 && RoofFitter.getDepth(aHost.getOutlineOnGraph(), (p.getX() + q.getX()) / 2, (p.getY() + q.getY()) / 2) > 1)
                {
                    double[] normal = new double[] { (q.getY() - p.getY()) / length, -(q.getX() - p.getX()) / length, 0 };
                    addWall(p, q, normal, getProfile(List.of(this.roofModel.getBody(aHost)), p, q, normal, Double.NaN, 1),
                            getProfile(List.of(this.roofModel.getBody(roof)), p, q, normal, Double.NaN, 0), WallCladding.RENDER.getPattern(),
                            new ArrayList<VolumeFace>());
                }
            }
            return;
        }
    }

    private void addChimney(RoofElementNode chimney, RoofModel.Host host)
    {
        List<Point2D> outline = new ArrayList<Point2D>(chimney.getOutline(host));
        if (PlanGeometry.getSignedArea(outline) < 0)
        {
            Collections.reverse(outline);
        }
        double top = chimney.getChimneyTop(host);
        double bottom = top;
        for (Point2D aCorner : outline)
        {
            bottom = Math.min(bottom, host.plane().getTop(aCorner.getX(), aCorner.getY()));
        }
        List<double[]> cap = new ArrayList<double[]>();
        List<double[]> flue = new ArrayList<double[]>();
        Point2D center = PlanGeometry.getCenter(outline);
        for (int i = 0; i < outline.size(); i++)
        {
            Point2D p = outline.get(i);
            Point2D q = outline.get((i + 1) % outline.size());
            double length = Math.max(1e-9, p.distance(q));
            double[] normal = new double[] { (q.getY() - p.getY()) / length, -(q.getX() - p.getX()) / length, 0 };
            this.faces.add(createPanel(p, normal, 0, length, bottom, top, RoofElementNode.MASONRY));
            cap.add(new double[] { p.getX(), p.getY(), top });
            flue.add(new double[] { center.getX() + (p.getX() - center.getX()) * 0.6, center.getY() + (p.getY() - center.getY()) * 0.6, top });
        }
        VolumeFace capFace = new VolumeFace(cap, Arrays.asList(true, true, true, true), UP, RoofElementNode.MASONRY);
        capFace.addDecal(new VolumeFace(flue, Arrays.asList(true, true, true, true), UP, RoofElementNode.FLUE));
        this.faces.add(capFace);
    }

    private final RoofModel roofModel;

    private final double ground;

    private List<Point2D> plot;

    /** How much of the plot is shown around the building */
    static final double SITE_AROUND = 800;

    private static final double ABOVE_GROUND = 1;

    private static final double HEDGE_HEIGHT = 160;

    private static final int PLANT_SIDES = 6;

    /** The ground sloping on the plot, null while it is flat */
    private GroundRelief relief;

    /** Where the outside walls go down to */
    private double foot;

    private boolean isBuried;

    private static final double EARTH_BELOW = 30;

    private static final Color LEAVES = new Color(0x8F, 0xBC, 0x74, 95);

    private static final Color NEEDLES = new Color(0x5F, 0x92, 0x6C, 95);

    private static final Color TRUNK = new Color(0xA98D70);

    private static final Color POOL_RIM = new Color(0xF0F3F5);

    private static final Color POOL_WATER = new Color(0xA9D3E8);

    private final List<VolumeFace> faces = new ArrayList<VolumeFace>();

    private final VolumeTree tree;

    private final VolumeTree buriedTree;

    private static final double[] UP = { 0, 0, 1 };

    /** How far from an outside face its wall is looked for, in cm */
    private static final double WALL_REACH = 60;

    private static final double INSIDE = 0.5;

    private static final double FRAME_WIDTH = 5;

    private static final int GARAGE_PANELS = 4;

    /** The dark inside seen through an opening nothing closes */
    private static final Color HOLE = new Color(0x6F6B66);

    private static final Color PLATE = new Color(0xE4E2DC);

    private static final Color TERRACE = new Color(0xDDD5C5);

    private static final Color POST = new Color(0xEFEBE2);

    private static final Color CANOPY = new Color(0xDAD9D5);

    private static final Color FENCE_WALL = new Color(0xF1EDE6);

    private static final Color BEAM = new Color(0xC2A27C);

    private static final Color STEP = new Color(0xE9E3D8);

    /** Seen through */
    private static final Color RAIL = new Color(0xC9, 0xD3, 0xDC, 70);

    private static final Color BAR = new Color(0x5E656C);

    private static final double BAR_GAP = 14;

    private static final double BAR_WIDTH = 2;

    private static final Color EDGE = new Color(0xE9E2D8);

    private static final Color GLASS = new Color(0xB9D5E6);

    /** The sides of a wall around a window lying deeper in it */
    private static final Color REVEAL = new Color(0xDCD6CB);

    /** A window nearer to the face of its wall is painted on it, in cm */
    private static final double MIN_DEPTH = 1;

    /** More corners make a curve */
    private static final int MAX_CORNERS = 8;

    private static final Color FRAME = new Color(0xFFFFFF);

    private static final Color DOOR = new Color(0xA98B72);

    private static final Color SHUTTER = new Color(0x8FA8A3);

    private static final Color GARAGE_DOOR = new Color(0xDEDBD4);
}
