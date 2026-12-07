package com.horstmann.violet.framework.shape;

import java.awt.BasicStroke;
import java.awt.Stroke;
import java.awt.geom.AffineTransform;
import java.awt.geom.Area;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.PathIterator;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.horstmann.violet.framework.shape.ShapeDefinition.Arrow;
import com.horstmann.violet.framework.shape.ShapeDefinition.Chain;
import com.horstmann.violet.framework.shape.ShapeDefinition.Fill;
import com.horstmann.violet.framework.shape.ShapeDefinition.FillKind;
import com.horstmann.violet.framework.shape.ShapeDefinition.Spot;
import com.horstmann.violet.framework.shape.ShapeDefinition.Guide;
import com.horstmann.violet.framework.shape.ShapeDefinition.Label;
import com.horstmann.violet.framework.shape.ShapeDefinition.Pin;
import com.horstmann.violet.framework.shape.ShapeDefinition.Vertex;
import com.horstmann.violet.framework.shape.ShapeDefinition.VertexKind;
import com.horstmann.violet.framework.shape.ShapeDefinition.Zone;

/**
 * A shape placed at a given size, from (0, 0): its contour, inner lines, text zones, labels, pins and handles. Each column (and
 * row) of the drawing stretches with the size, except between two "=" of its ruler (fixed size) and where a handle puts it.
 */
public class ShapeGeometry
{
    /** Largest radius of a rounded corner ( . and ' ) */
    private static final double MAX_CORNER_RADIUS = 10;

    /** Radius of a rounded corner, in cells of the drawing at its size at creation */
    private static final double CORNER_RADIUS_IN_CELLS = 1.5;

    /** Length and half width of an arrow head, in cells */
    private static final double ARROW_LENGTH_IN_CELLS = 2.4;
    private static final double ARROW_HALF_WIDTH_IN_CELLS = 1.1;

    /** Radius of a dot ( o ), in cells */
    private static final double DOT_RADIUS_IN_CELLS = 0.6;

    /** Width of a thin line, for the area a drawn line covers */
    private static final float DRAWN_LINE_WIDTH = 1.5f;

    /** Largest gap between the curves of the drawn area and the polygons links look for */
    private static final double DRAWN_OUTLINE_FLATNESS = 0.1;

    /**
     * @param shape the shape
     * @param width of the node
     * @param height of the node
     * @param handleValues position of each handle moved by the user, as a fraction of the size; the others are at their default
     */
    public ShapeGeometry(ShapeDefinition shape, double width, double height, Map<Character, Double> handleValues)
    {
        this.shape = shape;
        if (shape.isVector())
        {
            // No contour: links stop on what is drawn, the node's frame catches the mouse
            this.outline = new Path2D.Double();
            this.inner = new Path2D.Double();
            AffineTransform toSize = AffineTransform.getScaleInstance(width, height);
            for (VectorDrawing.Figure aFigure : shape.getVectorDrawing().getFigures())
            {
                Path2D placed = new Path2D.Double(aFigure.path(), toSize);
                placed.setWindingRule(Path2D.WIND_EVEN_ODD);
                this.vectorFigures.add(placed);
                if (aFigure.line() != null)
                {
                    this.inner.append(placed, false);
                }
                if (aFigure.fill() != null || aFigure.image() != null)
                {
                    this.fills.add(new Area(aFigure.image() != null ? placed.getBounds2D() : placed));
                    this.fillKinds.add(FillKind.LIGHT);
                }
            }
            for (Zone z : shape.getZones())
            {
                // Inside: the whole node, 6 px off its left and right sides, as every text in an element
                this.zones.add(z.isOutside() ? new Rectangle2D.Double(0, 0, width, height)
                        : new Rectangle2D.Double(Math.min(6, width / 4), 0, Math.max(4, width - 2 * Math.min(6, width / 4)), height));
            }
            return;
        }
        if (shape.isPoint())
        {
            double r = Math.min(width, height) / 2;
            this.outline = new Path2D.Double(new Ellipse2D.Double(width / 2 - r, height / 2 - r, 2 * r, 2 * r));
            this.inner = new Path2D.Double();
            this.pins.add(new PlacedPin(new Point2D.Double(width / 2, height / 2), 0, 0, null, null));
            return;
        }
        double unitX = shape.getUnitX() > 0 ? shape.getUnitX()
                : shape.getWidth() / Math.max(1, shape.getLastColumn() - shape.getFirstColumn());
        double unitY = shape.getUnitY() > 0 ? shape.getUnitY()
                : shape.getHeight() / Math.max(1, shape.getLastRow() - shape.getFirstRow());
        double defaultCellX = shape.getWidth() / Math.max(1, shape.getLastColumn() - shape.getFirstColumn());
        double defaultCellY = shape.getHeight() / Math.max(1, shape.getLastRow() - shape.getFirstRow());
        this.cornerRadius = shape.getCornerRadius() >= 0 ? shape.getCornerRadius()
                : Math.min(MAX_CORNER_RADIUS, CORNER_RADIUS_IN_CELLS * Math.min(defaultCellX, defaultCellY));
        List<Guide> horizontal = new ArrayList<Guide>();
        List<Guide> vertical = new ArrayList<Guide>();
        for (Guide g : shape.getGuides())
        {
            (g.horizontal() ? horizontal : vertical).add(g);
        }
        this.xs = new Axis(shape.getColumnRuler(), shape.getFirstColumn(), shape.getLastColumn(), unitX, width, horizontal, handleValues);
        this.ys = new Axis(shape.getRowRuler(), shape.getFirstRow(), shape.getLastRow(), unitY, height, vertical, handleValues);
        this.outline = loop(shape.getContour());
        this.inner = new Path2D.Double();
        for (Chain aChain : shape.getInnerLines())
        {
            this.inner.append(aChain.closed() ? loop(aChain.vertices()) : roundedPath(place(aChain.vertices()), false,
                    isSmoothLine(aChain.vertices())), false);
        }
        for (Fill aFill : shape.getFills())
        {
            Area area = new Area(loop(aFill.polygon()));
            for (List<Vertex> aHole : aFill.holes())
            {
                area.subtract(new Area(loop(aHole)));
            }
            this.fills.add(area);
            this.fillKinds.add(aFill.kind());
        }
        Area blockArea = new Area();
        for (Spot aSpot : shape.getBlocks())
        {
            double x1 = this.xs.at(aSpot.column() - 0.5);
            double x2 = this.xs.at(aSpot.column() + 0.5);
            double y1 = this.ys.at(aSpot.row() - 0.5);
            double y2 = this.ys.at(aSpot.row() + 0.5);
            blockArea.add(new Area(new Rectangle2D.Double(x1, y1, x2 - x1, y2 - y1)));
        }
        this.blocks = blockArea;
        for (Arrow anArrow : shape.getArrows())
        {
            double cellX = this.xs.at(anArrow.column() + 0.5) - this.xs.at(anArrow.column() - 0.5);
            double cellY = this.ys.at(anArrow.row() + 0.5) - this.ys.at(anArrow.row() - 0.5);
            double m = Math.min(cellX, cellY);
            double cx = this.xs.at(anArrow.column());
            double cy = this.ys.at(anArrow.row());
            // The tip at the middle of the next cell, the base back along the line
            double tipX = this.xs.at(anArrow.column() + anArrow.dx());
            double tipY = this.ys.at(anArrow.row() + anArrow.dy());
            double ux = tipX - cx;
            double uy = tipY - cy;
            double norm = Math.max(1e-6, Math.hypot(ux, uy));
            ux /= norm;
            uy /= norm;
            double length = ARROW_LENGTH_IN_CELLS * m;
            double half = ARROW_HALF_WIDTH_IN_CELLS * m;
            double baseX = tipX - ux * length;
            double baseY = tipY - uy * length;
            Path2D.Double head = new Path2D.Double();
            head.moveTo(tipX, tipY);
            head.lineTo(baseX - uy * half, baseY + ux * half);
            head.lineTo(baseX + uy * half, baseY - ux * half);
            head.closePath();
            this.arrowHeads.append(head, false);
        }
        this.dots = new Path2D.Double();
        for (Spot aSpot : shape.getDots())
        {
            double cellX = this.xs.at(aSpot.column() + 0.5) - this.xs.at(aSpot.column() - 0.5);
            double cellY = this.ys.at(aSpot.row() + 0.5) - this.ys.at(aSpot.row() - 0.5);
            double r = DOT_RADIUS_IN_CELLS * Math.min(cellX, cellY);
            double cx = this.xs.at(aSpot.column());
            double cy = this.ys.at(aSpot.row());
            this.dots.append(new Ellipse2D.Double(cx - r, cy - r, 2 * r, 2 * r), false);
        }
        for (Zone z : shape.getZones())
        {
            this.zones.add(band(z.firstColumn(), z.lastColumn(), z.firstRow(), z.lastRow(), height));
        }
        for (Label l : shape.getLabels())
        {
            this.labels.add(band(l.firstColumn(), l.lastColumn(), l.row(), l.row(), height));
        }
        for (Pin p : shape.getPins())
        {
            this.pins.add(new PlacedPin(new Point2D.Double(this.xs.at(p.column()), this.ys.at(p.row())), p.dx(), p.dy(), p.name(), p.role()));
        }
        for (Guide g : shape.getGuides())
        {
            Point2D handle = g.horizontal() ? new Point2D.Double(this.xs.at(g.indexes().get(0)), this.ys.at(g.at()))
                    : new Point2D.Double(this.xs.at(g.at()), this.ys.at(g.indexes().get(0)));
            this.handles.add(handle);
        }
    }

    /**
     * @return the area of a text zone or label: from its opening to its closing character, half a row above and below, kept in
     *         the node
     */
    private Rectangle2D band(int c1, int c2, int r1, int r2, double height)
    {
        double x1 = this.xs.at(c1);
        double x2 = this.xs.at(c2);
        double y1 = Math.max(0, this.ys.at(r1 - 0.5));
        double y2 = Math.min(height, this.ys.at(r2 + 0.5));
        return new Rectangle2D.Double(x1, y1, Math.max(4, x2 - x1), Math.max(4, y2 - y1));
    }

    /**
     * @return true for a closed line whose soft corners become curves through the middle of their sides ("smoothing: yes"); its
     *         sharp corners ( + ) stay sharp
     */
    private boolean isSmoothLoop(List<Vertex> vertices)
    {
        return this.shape.isSmooth();
    }

    /**
     * @return true for an open line whose soft turns become curves ("smoothing: yes": waves, arcs)
     */
    private boolean isSmoothLine(List<Vertex> vertices)
    {
        return this.shape.isSmooth() && vertices.size() >= 3;
    }

    /**
     * @return a closed line placed: the ellipse within its bounds if an O marks it, else through its corners
     */
    private Path2D loop(List<Vertex> vertices)
    {
        List<PlacedVertex> placed = place(vertices);
        if ((this.shape.isEllipse(vertices) || this.shape.isCloud(vertices)) && !placed.isEmpty())
        {
            double x1 = Double.MAX_VALUE;
            double y1 = Double.MAX_VALUE;
            double x2 = -Double.MAX_VALUE;
            double y2 = -Double.MAX_VALUE;
            for (PlacedVertex v : placed)
            {
                x1 = Math.min(x1, v.x);
                y1 = Math.min(y1, v.y);
                x2 = Math.max(x2, v.x);
                y2 = Math.max(y2, v.y);
            }
            if (this.shape.isCloud(vertices))
            {
                return cloud(x1, y1, x2 - x1, y2 - y1);
            }
            return new Path2D.Double(new Ellipse2D.Double(x1, y1, x2 - x1, y2 - y1));
        }
        return roundedPath(placed, true, isSmoothLoop(vertices));
    }

    /**
     * @return a cloud filling a rectangle: bumps made of true arcs (the union of ellipses, circles in a box twice as wide as
     *         high) on a flat base
     */
    private Path2D cloud(double x, double y, double w, double h)
    {
        // Ellipses in a 2 x 1 box: left bump, big top bump, right bump, small right end; the base joins their bottoms
        double[][] bumps = { { 0.42, 0.66, 0.40, 0.30 }, { 0.90, 0.42, 0.44, 0.40 }, { 1.36, 0.52, 0.34, 0.32 },
                { 1.62, 0.70, 0.26, 0.24 } };
        Area area = new Area();
        for (double[] b : bumps)
        {
            area.add(new Area(new Ellipse2D.Double(b[0] - b[2], b[1] - b[3], 2 * b[2], 2 * b[3])));
        }
        area.add(new Area(new Rectangle2D.Double(0.42, 0.60, 1.20, 0.34)));
        Rectangle2D bounds = area.getBounds2D();
        AffineTransform transform = AffineTransform.getTranslateInstance(x, y);
        transform.scale(w / bounds.getWidth(), h / bounds.getHeight());
        transform.translate(-bounds.getX(), -bounds.getY());
        return new Path2D.Double(area.createTransformedArea(transform));
    }

    private List<PlacedVertex> place(List<Vertex> vertices)
    {
        List<PlacedVertex> result = new ArrayList<PlacedVertex>();
        for (Vertex v : vertices)
        {
            result.add(new PlacedVertex(this.xs.at(v.column()), this.ys.at(v.row()), v.kind()));
        }
        return result;
    }

    /**
     * @param smoothAll true to make every soft corner a curve through the middle of both its sides
     * @return the line through the vertices, its rounded corners and curves made of quadratic segments
     */
    private Path2D roundedPath(List<PlacedVertex> p, boolean closed, boolean smoothAll)
    {
        Path2D.Double path = new Path2D.Double();
        int n = p.size();
        if (n == 0)
        {
            return path;
        }
        Point2D[] a = new Point2D[n];
        Point2D[] b = new Point2D[n];
        for (int k = 0; k < n; k++)
        {
            PlacedVertex v = p.get(k);
            boolean isEnd = !closed && (k == 0 || k == n - 1);
            Point2D here = new Point2D.Double(v.x, v.y);
            if (v.kind == VertexKind.SHARP || isEnd)
            {
                a[k] = here;
                b[k] = here;
                continue;
            }
            PlacedVertex before = p.get((k - 1 + n) % n);
            PlacedVertex after = p.get((k + 1) % n);
            double l1 = Math.max(1e-6, Math.hypot(before.x - v.x, before.y - v.y));
            double l2 = Math.max(1e-6, Math.hypot(after.x - v.x, after.y - v.y));
            double r1;
            double r2;
            if (smoothAll)
            {
                r1 = l1 / 2;
                r2 = l2 / 2;
            }
            else if (v.kind == VertexKind.SMOOTH)
            {
                r1 = Math.min(l1 / 2, Math.max(l2 / 2, this.cornerRadius));
                r2 = Math.min(l2 / 2, Math.max(l1 / 2, this.cornerRadius));
            }
            else
            {
                r1 = Math.min(this.cornerRadius, Math.min(l1 / 2, l2 / 2));
                r2 = r1;
            }
            a[k] = new Point2D.Double(v.x + (before.x - v.x) * r1 / l1, v.y + (before.y - v.y) * r1 / l1);
            b[k] = new Point2D.Double(v.x + (after.x - v.x) * r2 / l2, v.y + (after.y - v.y) * r2 / l2);
        }
        path.moveTo(b[0].getX(), b[0].getY());
        int last = closed ? n : n - 1;
        for (int k = 1; k <= last; k++)
        {
            int j = k % n;
            path.lineTo(a[j].getX(), a[j].getY());
            if (a[j] != b[j])
            {
                path.quadTo(p.get(j).x, p.get(j).y, b[j].getX(), b[j].getY());
            }
        }
        if (closed)
        {
            path.closePath();
        }
        return path;
    }

    /**
     * Positions along one axis: stretching parts share what the fixed parts and the handles leave
     */
    private static class Axis
    {
        Axis(String ruler, int min, int max, double unit, double length, List<Guide> guides, Map<Character, Double> values)
        {
            this.min = min;
            this.max = max;
            this.length = length;
            if (max <= min)
            {
                return;
            }
            List<double[]> anchors = new ArrayList<double[]>();
            anchors.add(new double[] { min, 0 });
            anchors.add(new double[] { max, length });
            for (Guide g : guides)
            {
                Double value = values == null ? null : values.get(g.letter());
                double v = value != null ? value : g.defaultValue();
                anchors.add(new double[] { g.indexes().get(0), v * length });
                if (g.isMirrored())
                {
                    anchors.add(new double[] { g.indexes().get(1), length - v * length });
                }
            }
            anchors.sort((x, y) -> Double.compare(x[0], y[0]));
            for (int k = 1; k < anchors.size(); k++)
            {
                anchors.get(k)[1] = Math.max(anchors.get(k)[1], anchors.get(k - 1)[1]);
            }
            for (int k = 0; k < anchors.size() - 1; k++)
            {
                int from = (int) anchors.get(k)[0];
                int to = (int) anchors.get(k + 1)[0];
                if (to == from)
                {
                    continue;
                }
                int fixedCount = 0;
                int stretchCount = 0;
                for (int i = from; i < to; i++)
                {
                    if (isFixed(ruler, i))
                    {
                        fixedCount++;
                    }
                    else
                    {
                        stretchCount++;
                    }
                }
                double available = anchors.get(k + 1)[1] - anchors.get(k)[1];
                double fixedLength;
                double stretchLength;
                if (stretchCount == 0)
                {
                    fixedLength = available / fixedCount;
                    stretchLength = 0;
                }
                else if (available >= fixedCount * unit)
                {
                    fixedLength = unit;
                    stretchLength = (available - fixedCount * unit) / stretchCount;
                }
                else
                {
                    fixedLength = fixedCount == 0 ? 0 : available / fixedCount;
                    stretchLength = 0;
                }
                double position = anchors.get(k)[1];
                this.positions.put(from, position);
                for (int i = from; i < to; i++)
                {
                    position += isFixed(ruler, i) ? fixedLength : stretchLength;
                    this.positions.put(i + 1, position);
                }
            }
        }

        /**
         * @return true between two "=" of the ruler, or a "=" and a handle letter
         */
        private boolean isFixed(String ruler, int i)
        {
            char a = i >= 0 && i < ruler.length() ? ruler.charAt(i) : ' ';
            char b = i + 1 >= 0 && i + 1 < ruler.length() ? ruler.charAt(i + 1) : ' ';
            boolean aFixed = a == '=' || Character.isLetter(a);
            boolean bFixed = b == '=' || Character.isLetter(b);
            return aFixed && bFixed && (a == '=' || b == '=');
        }

        /**
         * @return the position of a column (or row), fractions between two of them included
         */
        double at(double index)
        {
            if (this.max <= this.min)
            {
                return this.length / 2;
            }
            int i0 = (int) Math.floor(index);
            i0 = Math.max(this.min, Math.min(this.max - 1, i0));
            double p0 = this.positions.get(i0);
            double p1 = this.positions.get(i0 + 1);
            return p0 + (p1 - p0) * (index - i0);
        }

        private final int min;
        private final int max;
        private final double length;
        private final Map<Integer, Double> positions = new HashMap<Integer, Double>();
    }

    private record PlacedVertex(double x, double y, VertexKind kind)
    {
    }

    /**
     * A pin at its place
     *
     * @param dx direction outwards
     * @param dy direction outwards
     * @param name given by a label of the drawing, or null
     * @param role given by a label of the drawing, or null
     */
    public record PlacedPin(Point2D location, int dx, int dy, String name, String role)
    {
    }

    public ShapeDefinition getShape()
    {
        return this.shape;
    }

    /**
     * @return the closed contour
     */
    public Path2D getOutline()
    {
        return this.outline;
    }

    /**
     * @return all that is drawn of the shape, as one area: contour, inner lines (as wide as a thin line), fills, filled cells,
     *         dots and arrow heads, but no text. Links stop on its outside, so that they never cover a part of the drawing.
     */
    public Area getDrawnArea()
    {
        if (this.drawnArea == null)
        {
            Area area = new Area(getOutline());
            if (!this.shape.isPoint())
            {
                Stroke line = new BasicStroke(DRAWN_LINE_WIDTH, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND);
                area.add(new Area(line.createStrokedShape(getOutline())));
                area.add(new Area(line.createStrokedShape(getInnerLines())));
                for (Chain aChain : this.shape.getInnerLines())
                {
                    if (aChain.closed())
                    {
                        area.add(new Area(loop(aChain.vertices())));
                    }
                }
                for (Area aFill : getFills())
                {
                    area.add(aFill);
                }
                area.add(getBlocks());
                area.add(new Area(getDots()));
            }
            this.drawnArea = area;
        }
        return this.drawnArea;
    }

    /**
     * @return {@link #getDrawnArea()} as polygons, finely enough that a link grazing a thin curved line still meets it: what
     *         links look for, and fast to look through
     */
    public Path2D getDrawnOutline()
    {
        if (this.drawnOutline == null)
        {
            Path2D.Double outline = new Path2D.Double();
            outline.append(getDrawnArea().getPathIterator(null, DRAWN_OUTLINE_FLATNESS), false);
            this.drawnOutline = outline;
        }
        return this.drawnOutline;
    }

    /**
     * @return the convex hull of {@link #getDrawnArea()}: the general contour of a drawing made of parts that don't touch, where
     *         a link aiming between them stops (an empty path for an empty drawing)
     */
    public Path2D getDrawnHull()
    {
        if (this.drawnHull == null)
        {
            List<Point2D> points = new ArrayList<Point2D>();
            double[] coords = new double[6];
            for (PathIterator it = getDrawnOutline().getPathIterator(null); !it.isDone(); it.next())
            {
                if (it.currentSegment(coords) != PathIterator.SEG_CLOSE)
                {
                    points.add(new Point2D.Double(coords[0], coords[1]));
                }
            }
            this.drawnHull = convexHull(points);
        }
        return this.drawnHull;
    }

    /**
     * @return the convex hull of the points (Andrew's monotone chain)
     */
    private Path2D convexHull(List<Point2D> points)
    {
        Path2D.Double hull = new Path2D.Double();
        if (points.size() < 3)
        {
            return hull;
        }
        points.sort((a, b) -> a.getX() != b.getX() ? Double.compare(a.getX(), b.getX()) : Double.compare(a.getY(), b.getY()));
        Point2D[] chain = new Point2D[2 * points.size()];
        int k = 0;
        for (int i = 0; i < points.size(); i++)
        {
            while (k >= 2 && cross(chain[k - 2], chain[k - 1], points.get(i)) <= 0)
            {
                k--;
            }
            chain[k++] = points.get(i);
        }
        for (int i = points.size() - 2, lower = k + 1; i >= 0; i--)
        {
            while (k >= lower && cross(chain[k - 2], chain[k - 1], points.get(i)) <= 0)
            {
                k--;
            }
            chain[k++] = points.get(i);
        }
        if (k < 4)
        {
            return hull;
        }
        hull.moveTo(chain[0].getX(), chain[0].getY());
        for (int i = 1; i < k - 1; i++)
        {
            hull.lineTo(chain[i].getX(), chain[i].getY());
        }
        hull.closePath();
        return hull;
    }

    private double cross(Point2D o, Point2D a, Point2D b)
    {
        return (a.getX() - o.getX()) * (b.getY() - o.getY()) - (a.getY() - o.getY()) * (b.getX() - o.getX());
    }

    /**
     * @return the paths of the figures of a vector shape at the size of the node, in the order of
     *         {@link VectorDrawing#getFigures()}; empty for a shape drawn in ASCII
     */
    public List<Path2D> getVectorFigures()
    {
        return this.vectorFigures;
    }

    /**
     * @return the inner lines (compartments, folds...)
     */
    public Path2D getInnerLines()
    {
        return this.inner;
    }

    /**
     * @return the areas filled, the largest first, in the order of {@link #getFillKinds()}
     */
    public List<Area> getFills()
    {
        return this.fills;
    }

    public List<FillKind> getFillKinds()
    {
        return this.fillKinds;
    }

    /**
     * @return the filled cells ( # ), as one area
     */
    public Area getBlocks()
    {
        return this.blocks;
    }

    /**
     * @return the dots ( o ) and the arrow heads, filled with the line color
     */
    public Path2D getDots()
    {
        Path2D.Double result = new Path2D.Double(this.dots);
        result.append(this.arrowHeads, false);
        return result;
    }

    /**
     * @return the area of each text zone, in the order of the shape's zones
     */
    public List<Rectangle2D> getZones()
    {
        return this.zones;
    }

    /**
     * @return the area of each label, in the order of the shape's labels
     */
    public List<Rectangle2D> getLabels()
    {
        return this.labels;
    }

    public List<PlacedPin> getPins()
    {
        return this.pins;
    }

    /**
     * @return the place of each handle, in the order of the shape's guides
     */
    public List<Point2D> getHandles()
    {
        return this.handles;
    }

    private final ShapeDefinition shape;
    private Axis xs;
    private Axis ys;
    private final Path2D outline;
    private final Path2D.Double inner;
    private double cornerRadius = MAX_CORNER_RADIUS;
    private final List<Area> fills = new ArrayList<Area>();
    private final List<FillKind> fillKinds = new ArrayList<FillKind>();
    private Area blocks = new Area();
    private Path2D.Double dots = new Path2D.Double();
    private final Path2D.Double arrowHeads = new Path2D.Double();
    private final List<Rectangle2D> zones = new ArrayList<Rectangle2D>();
    private final List<Rectangle2D> labels = new ArrayList<Rectangle2D>();
    private final List<PlacedPin> pins = new ArrayList<PlacedPin>();
    private final List<Point2D> handles = new ArrayList<Point2D>();
    private final List<Path2D> vectorFigures = new ArrayList<Path2D>();
    private Area drawnArea;
    private Path2D drawnOutline;
    private Path2D drawnHull;
}
