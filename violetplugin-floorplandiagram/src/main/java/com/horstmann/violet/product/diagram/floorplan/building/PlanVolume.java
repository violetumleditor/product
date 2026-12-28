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
import java.util.List;

import com.horstmann.violet.framework.util.ScreenDrawing;
import com.horstmann.violet.product.diagram.abstracts.node.INode;

/**
 * The building seen from outside, in volume, made from its plans and its roofs: turned by dragging it ({@link TurnVolumeBehavior}).
 * It is drawn without perspective, with plain shapes, so it prints as sharp as the plans.
 */
public class PlanVolume extends PlanPictureSheet
{
    @Override
    public String getTitle()
    {
        return PlanDrawing.getString("plan.sheet.volume");
    }

    /**
     * @return the direction it is looked at from, in degrees around the building: 0 from the bottom of the plan, 90 from its right
     */
    public double getAzimuth()
    {
        return this.azimuth;
    }

    /**
     * @return how high it is looked at from, in degrees: 90 from right above
     */
    public double getHeightAngle()
    {
        return this.heightAngle;
    }

    /**
     * Turns the building
     */
    public void lookFrom(double newAzimuth, double newHeightAngle)
    {
        this.azimuth = ((newAzimuth % 360) + 360) % 360;
        this.heightAngle = Math.max(MIN_HEIGHT_ANGLE, Math.min(90, newHeightAngle));
    }

    /**
     * Turns the building as the mouse is dragged, in pixels
     */
    void turn(int right, int down)
    {
        lookFrom(this.azimuth - right * DEGREES_PER_PIXEL, this.heightAngle + down * DEGREES_PER_PIXEL);
    }

    /**
     * Back to the direction it is first seen from
     */
    public void resetDirection()
    {
        lookFrom(DEFAULT_AZIMUTH, DEFAULT_HEIGHT_ANGLE);
    }

    /**
     * @param isTurning true while the mouse turns it
     */
    void setTurning(boolean isTurning)
    {
        this.isTurning = isTurning;
    }

    /**
     * @return the faces of the building, computed once while nothing they depend on changes
     */
    VolumeModel getModel()
    {
        return PlanCache.get(this, "volume", this::findModel);
    }

    private VolumeModel findModel()
    {
        List<Object> key = createModelKey();
        if (this.model == null || !key.equals(this.modelKey))
        {
            this.model = new VolumeModel(getBuilding(), getGround());
            this.modelKey = key;
            this.box = null;
            this.foot = null;
        }
        return this.model;
    }

    private List<Object> createModelKey()
    {
        double ground = getGround();
        List<Object> key = new ArrayList<Object>();
        key.add(getBuilding().getRoofs().getRoofModel());
        key.add(ground);
        if (getBuilding().getSite() != null)
        {
            key.add(getBuilding().getSite().getVolumeKey());
        }
        for (RoofElementNode anElement : getBuilding().getRoofs().getElements())
        {
            for (OpeningNode aWindow : anElement.getWindows())
            {
                key.add(aWindow.getFaceKey());
                key.add(aWindow.getOffset());
            }
        }
        for (PlanLevel aLevel : getBuilding().getLevels())
        {
            key.add(aLevel.getWallLayout());
            key.add(aLevel.getElevation());
            key.add(aLevel.getSettings());
            key.add(aLevel.getPlacedKey());
            for (INode aNode : aLevel.getAllNodes())
            {
                if (aNode instanceof OpeningNode)
                {
                    key.add(((OpeningNode) aNode).getFaceKey());
                }
                else if (aNode instanceof WallNode)
                {
                    key.add(((WallNode) aNode).getHeight());
                    key.add(((WallNode) aNode).getCladding());
                }
                else if (aNode instanceof RoomNode)
                {
                    // The openings stand on the floors of the rooms
                    key.add(((RoomNode) aNode).getSeed());
                    key.add(((RoomNode) aNode).getFloorOffset());
                }
            }
        }
        return key;
    }

    @Override
    List<Object> getDrawingKey()
    {
        List<Object> key = createModelKey();
        key.add(this.azimuth);
        key.add(this.heightAngle);
        return key;
    }

    /**
     * Only the height it takes seen from the present direction, for a small frame
     */
    @Override
    Rectangle2D getFrameBounds()
    {
        Rectangle2D bounds = getPictureBounds();
        if (isEmpty())
        {
            return bounds;
        }
        double[][] b = getBox();
        double up = Math.toRadians(this.heightAngle);
        double height = Math.min(bounds.getHeight(), bounds.getWidth() * Math.sin(up) + (b[1][2] - b[0][2]) * SCALE * Math.cos(up));
        return new Rectangle2D.Double(bounds.getX(), bounds.getCenterY() - height / 2, bounds.getWidth(), height);
    }

    /**
     * @param point a point of the picture
     * @return the plan of what is seen there: a level, or the roofs; null beside the building
     */
    @Override
    PlanSheet findPlan(Point2D point)
    {
        if (isEmpty())
        {
            return null;
        }
        Projection projection = createProjection();
        PlanSheet[] found = new PlanSheet[1];
        for (VolumeTree aTree : new VolumeTree[] { getModel().getBuriedTree(), getModel().getTree() })
        {
            if (aTree != null)
            {
                // The last one drawn there hides the others
                aTree.visit(projection.toViewer, coplanarFaces -> coplanarFaces.forEach(aFace -> {
                    if (projection.isSeen(aFace) && toPath(aFace.getPoints(), projection).contains(point))
                    {
                        // The bare ground is no storey
                        found[0] = aFace.getNode() instanceof PlotNode ? null : aFace.getPlan();
                    }
                }));
            }
        }
        return found[0];
    }

    private Projection createProjection()
    {
        return new Projection(getExtent(), getPictureBounds(), this.azimuth, this.heightAngle);
    }

    /**
     * On the screen, the plan being drawn is told from the others
     */
    @Override
    void drawInFrame(Graphics2D g2, double scale)
    {
        this.lineScale = Math.max(1, FRAME_LINES / scale);
        try
        {
            drawPicture(g2);
        }
        finally
        {
            this.lineScale = 1;
        }
    }

    /**
     * @return the altitude of the natural ground: the one of the section
     */
    private double getGround()
    {
        return getBuilding().getSection().getDrawing().getGround();
    }

    /**
     * @return {minimum, maximum} of x, y and the altitude
     */
    private double[][] getBox()
    {
        VolumeModel current = getModel();
        if (this.box == null)
        {
            double[][] newBox = { { Double.MAX_VALUE, Double.MAX_VALUE, Double.MAX_VALUE },
                    { -Double.MAX_VALUE, -Double.MAX_VALUE, -Double.MAX_VALUE } };
            for (VolumeFace aFace : current.getFaces())
            {
                for (double[] p : aFace.getPoints())
                {
                    for (int i = 0; i < 3; i++)
                    {
                        newBox[0][i] = Math.min(newBox[0][i], p[i]);
                        newBox[1][i] = Math.max(newBox[1][i], p[i]);
                    }
                }
            }
            this.box = newBox;
        }
        return this.box;
    }

    /**
     * @return true while no wall is drawn
     */
    public boolean isEmpty()
    {
        return getBuilding() == null || getModel().getFaces().isEmpty();
    }

    /**
     * The room it takes whatever the direction, so that nothing moves around it while it turns
     */
    @Override
    protected Rectangle2D getPictureBounds()
    {
        if (isEmpty())
        {
            return new Rectangle2D.Double(0, 0, 1, 1);
        }
        double[][] b = getExtent();
        double across = Math.hypot(b[1][0] - b[0][0], b[1][1] - b[0][1]);
        double tall = Math.hypot(across, b[1][2] - b[0][2]);
        return new Rectangle2D.Double(0, 0, Math.ceil(across * SCALE), Math.ceil(tall * SCALE));
    }

    /**
     * @return where the building stands on the ground: a storey coming out over the entrance casts no line there
     */
    private Area getFoot()
    {
        if (this.foot == null)
        {
            Area newFoot = new Area();
            for (PlanLevel aLevel : getBuilding().getLevels())
            {
                // Below the ground, or upon a storey already standing on it
                if (aLevel.getElevation() + aLevel.getStructureHeight() <= getGround()
                        || getBuilding().getLevelNumber(aLevel) > 0 && !newFoot.isEmpty())
                {
                    continue;
                }
                for (List<Point2D> aLoop : PlanGeometry.getLoops(aLevel.getFootprint()))
                {
                    Path2D.Double path = new Path2D.Double();
                    path.moveTo(aLoop.get(0).getX(), aLoop.get(0).getY());
                    aLoop.forEach(p -> path.lineTo(p.getX(), p.getY()));
                    path.closePath();
                    newFoot.add(new Area(path));
                }
            }
            this.foot = newFoot;
        }
        return this.foot;
    }

    /**
     * Where the points of the building are drawn, seen from a direction: computed once for each drawing, as finding out whether the
     * plans changed is far longer than placing a point
     */
    private static final class Projection
    {
        Projection(double[][] box, Rectangle2D bounds, double azimuth, double heightAngle)
        {
            double around = Math.toRadians(azimuth);
            double up = Math.toRadians(heightAngle);
            this.toViewer = new double[] { Math.sin(around) * Math.cos(up), Math.cos(around) * Math.cos(up), Math.sin(up) };
            this.across = new double[] { Math.cos(around) * SCALE, -Math.sin(around) * SCALE, 0 };
            this.down = new double[] { Math.sin(around) * Math.sin(up) * SCALE, Math.cos(around) * Math.sin(up) * SCALE, -Math.cos(up) * SCALE };
            double x = bounds.getCenterX();
            double y = bounds.getCenterY();
            for (int i = 0; i < 3; i++)
            {
                double center = (box[0][i] + box[1][i]) / 2;
                x -= center * this.across[i];
                y -= center * this.down[i];
            }
            this.x0 = x;
            this.y0 = y;
        }

        double getX(double[] p)
        {
            return this.x0 + p[0] * this.across[0] + p[1] * this.across[1];
        }

        double getY(double[] p)
        {
            return this.y0 + p[0] * this.down[0] + p[1] * this.down[1] + p[2] * this.down[2];
        }

        /**
         * @return places what lies flat at an altitude
         */
        AffineTransform getTransform(double altitude)
        {
            return new AffineTransform(this.across[0], this.down[0], this.across[1], this.down[1], this.x0, this.y0 + altitude * this.down[2]);
        }

        boolean isSeen(VolumeFace face)
        {
            double[] normal = face.getNormal();
            return normal[0] * this.toViewer[0] + normal[1] * this.toViewer[1] + normal[2] * this.toViewer[2] >= 1e-6;
        }

        private final double[] toViewer;

        private final double[] across;

        private final double[] down;

        private final double x0;

        private final double y0;
    }

    @Override
    protected void drawPicture(Graphics2D g2)
    {
        if (isEmpty())
        {
            return;
        }
        Color oldColor = g2.getColor();
        Stroke oldStroke = g2.getStroke();
        Object oldHint = g2.getRenderingHint(RenderingHints.KEY_STROKE_CONTROL);
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        VolumeModel current = getModel();
        Projection projection = createProjection();
        this.highlightedPlan = ScreenDrawing.isOnScreen(g2) && getBuilding().getLevels().size() > 1 ? getBuilding().getSelectedPlan() : null;
        // Never seen from below: what is buried lies behind the ground, which lets it show through
        if (current.getBuriedTree() != null)
        {
            current.getBuriedTree().visit(projection.toViewer, coplanarFaces -> drawFaces(g2, coplanarFaces, projection));
            drawEarth(g2, projection);
        }
        if (!current.isOnRelief())
        {
            drawGround(g2, projection, current.getBuriedTree() != null);
        }
        if (current.getTree() != null)
        {
            current.getTree().visit(projection.toViewer, coplanarFaces -> drawFaces(g2, coplanarFaces, projection));
        }
        g2.setColor(oldColor);
        g2.setStroke(oldStroke);
        if (oldHint != null)
        {
            g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, oldHint);
        }
    }

    /**
     * @return {minimum, maximum} of x, y and the altitude, with the ground around the building
     */
    private double[][] getExtent()
    {
        double[][] b = getBox();
        double[][] extent = { b[0].clone(), b[1].clone() };
        for (double[] aCorner : getGroundCorners(b[0][2]))
        {
            for (int i = 0; i < 2; i++)
            {
                extent[0][i] = Math.min(extent[0][i], aCorner[i]);
                extent[1][i] = Math.max(extent[1][i], aCorner[i]);
            }
        }
        return extent;
    }

    /**
     * @return the corners of the piece of ground around the building, at an altitude: the plot, if there is one
     */
    private double[][] getGroundCorners(double altitude)
    {
        List<Point2D> plot = getModel().getPlot();
        if (plot != null)
        {
            return plot.stream().map(p -> new double[] { p.getX(), p.getY(), altitude }).toArray(double[][]::new);
        }
        double[][] b = getBox();
        return new double[][] { { b[0][0] - GROUND_MARGIN, b[0][1] - GROUND_MARGIN, altitude },
                { b[1][0] + GROUND_MARGIN, b[0][1] - GROUND_MARGIN, altitude }, { b[1][0] + GROUND_MARGIN, b[1][1] + GROUND_MARGIN, altitude },
                { b[0][0] - GROUND_MARGIN, b[1][1] + GROUND_MARGIN, altitude } };
    }

    /**
     * The sides of the block of earth the basements are buried in, down to their floor, seen through
     */
    private void drawEarth(Graphics2D g2, Projection projection)
    {
        for (VolumeFace aSide : getEarthSides())
        {
            if (projection.isSeen(aSide))
            {
                Color color = light(EARTH, aSide.getNormal());
                g2.setColor(new Color(color.getRed(), color.getGreen(), color.getBlue(), EARTH_ALPHA));
                g2.fill(toPath(aSide.getPoints(), projection));
                g2.setColor(EARTH_LINE);
                g2.setStroke(new BasicStroke(1));
                g2.draw(toPath(aSide.getPoints(), projection));
            }
        }
    }

    private List<VolumeFace> getEarthSides()
    {
        List<VolumeFace> sides = new ArrayList<VolumeFace>();
        double[][] top = getGroundCorners(getGround());
        double[][] bottom = getGroundCorners(getBox()[0][2]);
        List<Point2D> corners = new ArrayList<Point2D>();
        for (double[] aCorner : top)
        {
            corners.add(new Point2D.Double(aCorner[0], aCorner[1]));
        }
        double sign = PlanGeometry.getSignedArea(corners) > 0 ? 1 : -1;
        for (int i = 0; i < top.length; i++)
        {
            int next = (i + 1) % top.length;
            double length = Math.max(1e-6, corners.get(i).distance(corners.get(next)));
            double[] normal = { sign * (top[next][1] - top[i][1]) / length, -sign * (top[next][0] - top[i][0]) / length, 0 };
            sides.add(new VolumeFace(List.of(top[i], top[next], bottom[next], bottom[i]), List.of(true, true, true, true), normal, EARTH));
        }
        return sides;
    }

    private Color getGroundColor(boolean isSeenThrough)
    {
        return isSeenThrough ? new Color(GROUND.getRed(), GROUND.getGreen(), GROUND.getBlue(), EARTH_ALPHA) : GROUND;
    }

    /**
     * The ground around the building, with the shadow of its foot
     */
    private void drawGround(Graphics2D g2, Projection projection, boolean isSeenThrough)
    {
        double ground = getGround();
        double[][] corners = getGroundCorners(ground);
        g2.setColor(getGroundColor(isSeenThrough));
        g2.fill(toPath(List.of(corners), projection));
        g2.setColor(SHADOW);
        g2.setStroke(new BasicStroke(SHADOW_WIDTH, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.draw(projection.getTransform(ground).createTransformedShape(getFoot()));
    }

    /**
     * @return the building as the page of the saved file draws it, turned by its reader, in JSON; seen first from where it is seen now
     */
    public String toViewerData()
    {
        double[][] b = getExtent();
        double ground = getGround();
        Rectangle2D frame = getFrameBounds();
        VolumeWriter writer = new VolumeWriter().number("azimuth", this.azimuth).number("heightAngle", this.heightAngle)
                .number("firstAzimuth", this.azimuth).number("firstHeightAngle", this.heightAngle).number("scale", SCALE)
                .number("width", frame.getWidth()).number("height", frame.getHeight())
                .numbers("center", (b[0][0] + b[1][0]) / 2, (b[0][1] + b[1][1]) / 2, (b[0][2] + b[1][2]) / 2)
                .text("ink", VolumeWriter.toCss(PlanDrawing.INK));
        boolean isBuried = getModel().getBuriedTree() != null;
        if (isBuried)
        {
            writer.tree("buried", getModel().getBuriedTree(), this::light).openList("earth");
            for (VolumeFace aSide : getEarthSides())
            {
                Color color = light(EARTH, aSide.getNormal());
                writer.openItem().points("p", aSide.getPoints()).numbers("n", aSide.getNormal())
                        .text("c", VolumeWriter.toCss(new Color(color.getRed(), color.getGreen(), color.getBlue(), EARTH_ALPHA)))
                        .text("l", VolumeWriter.toCss(EARTH_LINE)).close();
            }
            writer.closeList();
        }
        boolean isOnRelief = getModel().isOnRelief(); // its ground is among its faces
        double[][] corners = getGroundCorners(ground);
        writer.open("ground").points("p", isOnRelief ? List.of(corners[0]) : List.of(corners)).text("c", VolumeWriter.toCss(getGroundColor(isBuried))).close();
        writer.open("shadow").text("c", VolumeWriter.toCss(SHADOW)).number("w", SHADOW_WIDTH).openList("p");
        for (List<Point2D> aLoop : isOnRelief ? List.<List<Point2D>> of() : PlanGeometry.getLoops(getFoot()))
        {
            writer.item(aLoop.stream().map(p -> new double[] { p.getX(), p.getY(), ground }).toList());
        }
        return writer.closeList().close().tree("tree", getModel().getTree(), this::light).finish();
    }

    private Path2D.Double toPath(List<double[]> points, Projection projection)
    {
        Path2D.Double path = new Path2D.Double();
        for (int i = 0; i < points.size(); i++)
        {
            double x = projection.getX(points.get(i));
            double y = projection.getY(points.get(i));
            if (i == 0)
            {
                path.moveTo(x, y);
            }
            else
            {
                path.lineTo(x, y);
            }
        }
        path.closePath();
        return path;
    }

    /**
     * Draws faces of a same plane. Those of a same color are drawn as one: none hides the windows nor the lines of another.
     */
    private void drawFaces(Graphics2D g2, List<VolumeFace> faces, Projection projection)
    {
        List<VolumeFace> seen = new ArrayList<VolumeFace>(faces);
        // Seen from behind, something hides a face
        seen.removeIf(aFace -> !projection.isSeen(aFace));
        int from = 0;
        for (int i = 1; i <= seen.size(); i++)
        {
            if (i == seen.size() || !seen.get(i).getColor().equals(seen.get(from).getColor()))
            {
                List<VolumeFace> alike = seen.subList(from, i);
                alike.forEach(aFace -> fillFace(g2, aFace, projection));
                alike.forEach(aFace -> drawTiles(g2, aFace, projection));
                alike.forEach(aFace -> aFace.getDecals().forEach(aDecal -> {
                    fillFace(g2, aDecal, projection);
                    drawInside(g2, aDecal, projection);
                    drawLines(g2, aDecal, projection);
                }));
                alike.forEach(aFace -> drawLines(g2, aFace, projection));
                from = i;
            }
        }
    }

    /**
     * Draws what is seen through a hole of a wall
     */
    private void drawInside(Graphics2D g2, VolumeFace hole, Projection projection)
    {
        if (hole.getInside().isEmpty() || hole.getPoints().size() < 3)
        {
            return;
        }
        Shape oldClip = g2.getClip();
        g2.clip(toPath(hole.getPoints(), projection));
        for (VolumeFace aFace : hole.getInside())
        {
            if (projection.isSeen(aFace))
            {
                fillFace(g2, aFace, projection);
                drawLines(g2, aFace, projection);
            }
        }
        g2.setClip(oldClip);
    }

    private void fillFace(Graphics2D g2, VolumeFace face, Projection projection)
    {
        Color color = light(face.getColor(), face.getNormal());
        g2.setColor(face.getPlan() != null && face.getPlan() == this.highlightedPlan ? highlight(color) : color);
        g2.fill(toPath(face.getPoints(), projection));
        if (color.getAlpha() < 255)
        {
            // Drawn twice, a side would show darker
            return;
        }
        // Two parts of the same face leave no hairline
        g2.setStroke(new BasicStroke(1.2f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND));
        drawSides(g2, face, false, projection);
    }

    private void drawTiles(Graphics2D g2, VolumeFace face, Projection projection)
    {
        if (face.getCovering() == null)
        {
            return;
        }
        Path2D.Double path = new Path2D.Double();
        for (double[][] aLine : face.getTiles(face.getCovering().getDetail(PlanDrawing.getScale(g2) * SCALE)))
        {
            path.moveTo(projection.getX(aLine[0]), projection.getY(aLine[0]));
            path.lineTo(projection.getX(aLine[1]), projection.getY(aLine[1]));
        }
        g2.setColor(light(face.getCovering().getLineColor(), face.getNormal()));
        g2.setStroke(new BasicStroke(0.5f));
        if (!this.isTurning)
        {
            g2.draw(path);
            return;
        }
        // Thousands of lines: quickly drawn while they move, smoothly once they stop
        Object antialiasing = g2.getRenderingHint(RenderingHints.KEY_ANTIALIASING);
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);
        g2.draw(path);
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, antialiasing);
    }

    private void drawLines(Graphics2D g2, VolumeFace face, Projection projection)
    {
        g2.setColor(PlanDrawing.INK);
        g2.setStroke(new BasicStroke((float) (1.3 * this.lineScale), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        drawSides(g2, face, true, projection);
    }

    private Color highlight(Color color)
    {
        Color violet = PlanDrawing.VIOLET;
        if (color.getAlpha() < 255)
        {
            return color;
        }
        return new Color((int) Math.round(color.getRed() + (violet.getRed() - color.getRed()) * HIGHLIGHT),
                (int) Math.round(color.getGreen() + (violet.getGreen() - color.getGreen()) * HIGHLIGHT),
                (int) Math.round(color.getBlue() + (violet.getBlue() - color.getBlue()) * HIGHLIGHT));
    }

    private void drawSides(Graphics2D g2, VolumeFace face, boolean isOutlined, Projection projection)
    {
        int size = face.getPoints().size();
        for (int i = 0; i < size; i++)
        {
            if (face.isOutlined(i) == isOutlined)
            {
                double[] p = face.getPoints().get(i);
                double[] q = face.getPoints().get((i + 1) % size);
                g2.draw(new Line2D.Double(projection.getX(p), projection.getY(p), projection.getX(q), projection.getY(q)));
            }
        }
    }

    /**
     * @return a color as the sun lights it, from the front left, whatever the direction it is looked at from
     */
    private Color light(Color color, double[] normal)
    {
        double factor = Math.min(1, 0.85 + 0.17 * (normal[0] * SUN[0] + normal[1] * SUN[1] + normal[2] * SUN[2]));
        return new Color((int) Math.round(color.getRed() * factor), (int) Math.round(color.getGreen() * factor),
                (int) Math.round(color.getBlue() * factor), color.getAlpha());
    }

    private transient boolean isTurning;

    private transient double azimuth = DEFAULT_AZIMUTH;

    private transient double heightAngle = DEFAULT_HEIGHT_ANGLE;

    private transient VolumeModel model;

    private transient List<Object> modelKey;

    private transient double[][] box;

    private transient Area foot;

    /** The plan told from the others by its color in the drawing going on, null for none */
    private transient PlanSheet highlightedPlan;

    /** How much thicker the lines are drawn, for a small frame */
    private transient double lineScale = 1;

    private static final double HIGHLIGHT = 0.36;

    /** Thickness of the lines in a small frame, compared with those of the full size */
    private static final double FRAME_LINES = 0.6;

    private static final double DEFAULT_AZIMUTH = 325;

    private static final double DEFAULT_HEIGHT_ANGLE = 28;

    private static final double DEGREES_PER_PIXEL = 0.4;

    /** Never from below the ground, where the building is open */
    private static final double MIN_HEIGHT_ANGLE = 5;

    /** Half the plans: the whole building is seen where a plan fills the view */
    private static final double SCALE = 0.5;

    private static final double GROUND_MARGIN = 120;

    private static final double[] SUN = { -0.45, 0.6, 0.66 };

    static final Color GROUND = new Color(0xEDF0E8);

    /** The earth around the basements */
    static final Color EARTH = new Color(0xD9CDB8);

    private static final Color EARTH_LINE = new Color(0xB5A88F);

    static final int EARTH_ALPHA = 125;

    private static final Color SHADOW = new Color(0, 0, 0, 26);

    private static final float SHADOW_WIDTH = 14;
}
