package com.horstmann.violet.workspace.editorpart.behavior;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.Stroke;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.PathIterator;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import com.horstmann.violet.product.diagram.abstracts.IGraph;
import com.horstmann.violet.product.diagram.abstracts.node.AbstractNode;
import com.horstmann.violet.product.diagram.abstracts.node.INode;
import com.horstmann.violet.product.diagram.common.IStrokeNode;

/**
 * Magnets of a drag ("grid + magnets", user's choice among the modes of a mockup inspired by draw.io, PowerPoint and Visio): within
 * a few pixels of the screen, what aligns the dragged nodes on the other nodes wins over the grid, and the nodes leave the grid
 * exactly there. Magnets: edges and centers of the other nodes (their bounds), equal gaps to the gaps already between two nodes,
 * and, for a single dragged node, the real outline of the nodes: vertices upon vertices, a vertex on a slanting side or its
 * extension (stacked slices of a pyramid), the visual center of a polygon (a free text in a triangle), the center of the circle
 * inscribed in a triangle (two similar triangles so centered have the same margin on their three sides). A resize (see
 * {@link #findResize}) has the same magnets for the dragged edges, plus the proportions of a node of the same shape (its sides
 * become parallel). Far from them, the grid applies as before (left to the caller). Computed from the nodes as they are when the
 * gesture starts.
 */
public class NodeMagnets
{

    /**
     * @param graph the graph whose nodes attract
     * @param movedNodes the dragged nodes (with the nodes they carry), which attract nothing
     */
    public NodeMagnets(IGraph graph, Collection<INode> movedNodes)
    {
        Set<INode> moved = new HashSet<>(movedNodes);
        for (INode aNode : graph.getAllNodes())
        {
            if (isMovedWith(aNode, moved) || aNode instanceof IStrokeNode)
            {
                continue;
            }
            this.targets.add(new Outline(aNode, aNode.getParent() == null));
        }
        List<INode> topNodes = movedNodes.stream().filter(n -> !moved.contains(n.getParent())).toList();
        Rectangle2D box = null;
        for (INode aNode : topNodes)
        {
            Rectangle2D bounds = BehaviorUtils.getBoundsOnGraph(aNode);
            if (box == null)
            {
                box = bounds;
            }
            else
            {
                box.add(bounds);
            }
        }
        this.moving = topNodes.size() == 1 ? new Outline(topNodes.get(0), topNodes.get(0).getParent() == null)
                : new Outline(box != null ? box : new Rectangle2D.Double());
        findGaps();
    }

    private boolean isMovedWith(INode node, Set<INode> moved)
    {
        for (INode n = node; n != null; n = n.getParent())
        {
            if (moved.contains(n))
            {
                return true;
            }
        }
        return false;
    }

    /**
     * Gaps between two nodes facing each other (they overlap across the axis), which a dragged node may repeat
     */
    private void findGaps()
    {
        if (this.targets.size() > MAX_NODES_FOR_GAPS)
        {
            return;
        }
        Set<Long> sizes = new HashSet<>(); // one gap of each size per axis is enough
        for (Outline a : this.targets)
        {
            for (Outline b : this.targets)
            {
                for (int axis = 0; axis < 2; axis++)
                {
                    if (a == b || !overlap(a.bounds, b.bounds, 1 - axis))
                    {
                        continue;
                    }
                    double gap = min(b.bounds, axis) - max(a.bounds, axis);
                    long key = Math.round(gap * 2) * 2 + axis;
                    if (gap > 1 && gap < MAX_GAP && !sizes.contains(key) && !isNodeBetween(a, b, axis))
                    {
                        sizes.add(key);
                        this.gaps.add(new Gap(gap, a, b, axis));
                    }
                }
            }
        }
    }

    /**
     * @return true if another node lies in the gap between a and b, facing them: the gap isn't seen as such
     */
    private boolean isNodeBetween(Outline a, Outline b, int axis)
    {
        for (Outline c : this.targets)
        {
            if (c != a && c != b && min(c.bounds, axis) < min(b.bounds, axis) && max(c.bounds, axis) > max(a.bounds, axis)
                    && overlap(c.bounds, a.bounds, 1 - axis) && overlap(c.bounds, b.bounds, 1 - axis))
            {
                return true;
            }
        }
        return false;
    }

    /**
     * @param dx move asked by the mouse since the press, on the graph
     * @param dy idem
     * @param threshold distance of attraction, on the graph (a few pixels divided by the zoom)
     * @return the corrections the magnets bring to this move, axis by axis (none: the grid applies), with what to draw
     */
    public Result find(double dx, double dy, double threshold)
    {
        Result result = new Result();
        double[] delta = { dx, dy };
        AxisSnap[] best = new AxisSnap[2];
        for (int axis = 0; axis < 2; axis++)
        {
            double bestScore = Double.MAX_VALUE;
            for (Outline target : this.targets)
            {
                for (Anchor t : target.getAnchors(axis))
                {
                    for (Anchor m : this.moving.getAnchors(axis))
                    {
                        double d = t.value - (m.value + delta[axis]);
                        // Two visual centers, or two centers of inscribed circles, matter more than the frames around them
                        double score = Math.abs(d) * (t.kind != m.kind ? 1 : t.kind == INSCRIBED_CENTER ? INSCRIBED_CENTER_FACTOR : t.kind == VISUAL_CENTER ? PREFERRED_CENTER_FACTOR : 1);
                        if (Math.abs(d) < threshold && score < bestScore)
                        {
                            bestScore = score;
                            best[axis] = new AxisSnap(d, t.value, target, null, 0);
                        }
                    }
                }
            }
            findEqualGap(axis, delta, threshold, best);
        }
        Double cx = best[0] != null ? best[0].d : null;
        Double cy = best[1] != null ? best[1].d : null;
        if (!this.moving.vertices.isEmpty())
        {
            double px = dx + (cx != null ? cx : 0);
            double py = dy + (cy != null ? cy : 0);
            List<Point2D> movingVertices = this.moving.getVertices(px, py);
            Point2D[] vertexSnap = findVertexOnVertex(movingVertices, threshold);
            if (vertexSnap != null)
            {
                cx = px - dx + vertexSnap[1].getX() - vertexSnap[0].getX();
                cy = py - dy + vertexSnap[1].getY() - vertexSnap[0].getY();
                best[0] = null;
                best[1] = null;
                result.marks.add(vertexSnap[1]);
            }
            else
            {
                LineSnap line = findVertexOnSide(movingVertices, cx != null, cy != null, threshold);
                if (line != null)
                {
                    cx = px - dx + line.dx;
                    cy = py - dy + line.dy;
                    Point2D onLine = new Point2D.Double(line.vertex.getX() + line.dx, line.vertex.getY() + line.dy);
                    Point2D far = line.t > 0.5 ? line.side.getP1() : line.side.getP2();
                    result.guides.add(new Line2D.Double(far, onLine));
                    result.marks.add(onLine);
                }
            }
        }
        result.correctionX = cx;
        result.correctionY = cy;
        Rectangle2D box = this.moving.bounds;
        Rectangle2D finalBox = new Rectangle2D.Double(box.getX() + dx + (cx != null ? cx : 0), box.getY() + dy + (cy != null ? cy : 0),
                box.getWidth(), box.getHeight());
        for (int axis = 0; axis < 2; axis++)
        {
            if (best[axis] != null)
            {
                addGuides(result, best[axis], finalBox, axis);
            }
        }
        return result;
    }

    /**
     * Magnets of a resize: the dragged edges (one or two) go on the edges and centers of the other nodes, and a dragged corner gives
     * the node the proportions of another node of the same shape (its sides become parallel to those of that node), unless both
     * edges are already held
     *
     * @param mouse the mouse, on the graph: where the dragged edges go
     * @param isXMoving true if a vertical edge is dragged (E, W or a corner)
     * @param isYMoving true if a horizontal edge is dragged (N, S or a corner)
     * @param reference what stays: the opposite edges, or the center when the node is resized from its center
     * @param isFromCenter true if the opposite edges move the other way (the center stays)
     * @param threshold distance of attraction, on the graph
     * @return the corrections to bring to the mouse, axis by axis (none: the grid applies), with what to draw
     */
    public Result findResize(Point2D mouse, boolean isXMoving, boolean isYMoving, Point2D reference, boolean isFromCenter,
            double threshold)
    {
        Result result = new Result();
        double[] position = { mouse.getX(), mouse.getY() };
        double[] fixed = { reference.getX(), reference.getY() };
        boolean[] isMoving = { isXMoving, isYMoving };
        AxisSnap[] best = new AxisSnap[2];
        for (int axis = 0; axis < 2; axis++)
        {
            if (!isMoving[axis])
            {
                continue;
            }
            for (Outline target : this.targets)
            {
                for (Anchor t : target.getAnchors(axis))
                {
                    double d = t.value - position[axis];
                    if (isFromCenter)
                    {
                        // The opposite edge may reach it instead
                        double opposite = 2 * fixed[axis] - position[axis];
                        if (Math.abs(opposite - t.value) < Math.abs(d))
                        {
                            d = opposite - t.value;
                        }
                    }
                    if (Math.abs(d) < threshold && (best[axis] == null || Math.abs(d) < Math.abs(best[axis].d)))
                    {
                        best[axis] = new AxisSnap(d, t.value, target, null, 0);
                    }
                }
            }
        }
        double x = position[0] + (best[0] != null ? best[0].d : 0);
        double y = position[1] + (best[1] != null ? best[1].d : 0);
        Outline sameShape = null;
        if (isXMoving && isYMoving && (best[0] == null || best[1] == null))
        {
            double factor = isFromCenter ? 2 : 1;
            String signature = this.moving.getShapeSignature();
            double bestDistance = threshold;
            double[] proportioned = null;
            for (Outline target : this.targets)
            {
                if (target.bounds.getHeight() <= 0 || !signature.equals(target.getShapeSignature()))
                {
                    continue;
                }
                double ratio = target.bounds.getWidth() / target.bounds.getHeight();
                double w = Math.abs(x - fixed[0]) * factor;
                double h = Math.abs(y - fixed[1]) * factor;
                if (best[1] == null)
                {
                    double wantedY = fixed[1] + Math.signum(y - fixed[1] == 0 ? 1 : y - fixed[1]) * w / ratio / factor;
                    if (Math.abs(wantedY - y) < bestDistance)
                    {
                        bestDistance = Math.abs(wantedY - y);
                        proportioned = new double[] { x, wantedY };
                        sameShape = target;
                    }
                }
                if (best[0] == null)
                {
                    double wantedX = fixed[0] + Math.signum(x - fixed[0] == 0 ? 1 : x - fixed[0]) * h * ratio / factor;
                    if (Math.abs(wantedX - x) < bestDistance)
                    {
                        bestDistance = Math.abs(wantedX - x);
                        proportioned = new double[] { wantedX, y };
                        sameShape = target;
                    }
                }
            }
            if (proportioned != null)
            {
                x = proportioned[0];
                y = proportioned[1];
            }
        }
        boolean isXHeld = best[0] != null || sameShape != null;
        boolean isYHeld = best[1] != null || sameShape != null;
        result.correctionX = isXMoving && isXHeld ? x - position[0] : null;
        result.correctionY = isYMoving && isYHeld ? y - position[1] : null;
        Rectangle2D frame = isFromCenter
                ? new Rectangle2D.Double(Math.min(x, 2 * fixed[0] - x), Math.min(y, 2 * fixed[1] - y), Math.abs(x - fixed[0]) * 2,
                        Math.abs(y - fixed[1]) * 2)
                : new Rectangle2D.Double(Math.min(x, fixed[0]), Math.min(y, fixed[1]), Math.abs(x - fixed[0]), Math.abs(y - fixed[1]));
        for (int axis = 0; axis < 2; axis++)
        {
            if (best[axis] != null)
            {
                addGuides(result, best[axis], frame, axis);
            }
        }
        if (sameShape != null)
        {
            // Both diagonals, of the same slope
            result.guides.add(new Line2D.Double(frame.getMinX(), frame.getMinY(), frame.getMaxX(), frame.getMaxY()));
            Rectangle2D b = sameShape.bounds;
            result.guides.add(new Line2D.Double(b.getMinX(), b.getMinY(), b.getMaxX(), b.getMaxY()));
        }
        return result;
    }

    /**
     * Shows the margins between the sides of a polygon and the parallel sides of the polygon around it, if all its sides have one:
     * magenta when they are all equal (a sign, a frame), grey otherwise
     *
     * @param result where to add them
     * @param node the node as it now is
     */
    public void showMargins(Result result, INode node)
    {
        Outline inner = new Outline(node, node.getParent() == null);
        int count = inner.vertices.size();
        if (count < 3)
        {
            return;
        }
        for (Outline outer : this.targets)
        {
            if (outer.vertices.size() < 3 || outer.bounds.getMinX() > inner.bounds.getMinX() + 0.5
                    || outer.bounds.getMinY() > inner.bounds.getMinY() + 0.5 || outer.bounds.getMaxX() < inner.bounds.getMaxX() - 0.5
                    || outer.bounds.getMaxY() < inner.bounds.getMaxY() - 0.5)
            {
                continue;
            }
            List<Line2D> margins = new ArrayList<>();
            for (int i = 0; i < count; i++)
            {
                Line2D margin = findMargin(inner.vertices.get(i), inner.vertices.get((i + 1) % count), outer);
                if (margin == null)
                {
                    break;
                }
                margins.add(margin);
            }
            if (margins.size() != count)
            {
                continue;
            }
            double shortest = margins.stream().mapToDouble(m -> m.getP1().distance(m.getP2())).min().orElse(0);
            double longest = margins.stream().mapToDouble(m -> m.getP1().distance(m.getP2())).max().orElse(0);
            Color color = longest - shortest < 0.6 ? MAGNET_COLOR : UNEQUAL_MARGIN_COLOR;
            for (Line2D aMargin : margins)
            {
                result.addMeasure(aMargin, String.valueOf(Math.round(aMargin.getP1().distance(aMargin.getP2()))), color);
            }
            return;
        }
    }

    /**
     * @return from the middle of a side to the closest side of the outer polygon parallel to it, null if none
     */
    private Line2D findMargin(Point2D a, Point2D b, Outline outer)
    {
        double sx = b.getX() - a.getX(), sy = b.getY() - a.getY(), sl = Math.hypot(sx, sy);
        Point2D middle = new Point2D.Double((a.getX() + b.getX()) / 2, (a.getY() + b.getY()) / 2);
        Line2D best = null;
        int count = outer.vertices.size();
        for (int i = 0; i < count; i++)
        {
            Point2D c = outer.vertices.get(i);
            Point2D d = outer.vertices.get((i + 1) % count);
            double tx = d.getX() - c.getX(), ty = d.getY() - c.getY(), tl = Math.hypot(tx, ty);
            if (sl == 0 || tl == 0 || Math.abs((sx * ty - sy * tx) / (sl * tl)) > 0.01)
            {
                continue;
            }
            double k = ((middle.getX() - c.getX()) * tx + (middle.getY() - c.getY()) * ty) / (tl * tl);
            Point2D foot = new Point2D.Double(c.getX() + k * tx, c.getY() + k * ty);
            if (middle.distance(foot) > 0.5 && (best == null || middle.distance(foot) < best.getP1().distance(best.getP2())))
            {
                best = new Line2D.Double(middle, foot);
            }
        }
        return best;
    }

    private void findEqualGap(int axis, double[] delta, double threshold, AxisSnap[] best)
    {
        Rectangle2D box = this.moving.bounds;
        Rectangle2D moved = new Rectangle2D.Double(box.getX() + delta[0], box.getY() + delta[1], box.getWidth(), box.getHeight());
        double movedMin = min(moved, axis);
        for (Outline b : this.targets)
        {
            if (!overlap(moved, b.bounds, 1 - axis))
            {
                continue;
            }
            for (Gap gap : this.gaps)
            {
                if (gap.axis != axis)
                {
                    continue;
                }
                double after = max(b.bounds, axis) + gap.size - movedMin;
                double before = min(b.bounds, axis) - gap.size - size(moved, axis) - movedMin;
                for (int side : new int[] { 1, -1 })
                {
                    double d = side == 1 ? after : before;
                    if (Math.abs(d) < threshold && (best[axis] == null || Math.abs(d) < Math.abs(best[axis].d) - 0.01))
                    {
                        best[axis] = new AxisSnap(d, 0, b, gap, side);
                    }
                }
            }
        }
    }

    /**
     * @return the moving vertex and the vertex of another node it reaches, null if none
     */
    private Point2D[] findVertexOnVertex(List<Point2D> movingVertices, double threshold)
    {
        Point2D[] best = null;
        double bestDistance = threshold;
        for (Outline target : this.targets)
        {
            for (Point2D t : target.vertices)
            {
                for (Point2D m : movingVertices)
                {
                    double distance = m.distance(t);
                    if (distance < bestDistance)
                    {
                        bestDistance = distance;
                        best = new Point2D[] { m, t };
                    }
                }
            }
        }
        return best;
    }

    /**
     * A moving vertex on a slanting side of another node, or on its extension. An axis already held by a magnet stays: the vertex
     * then slides along the other axis only (centered slices of a pyramid, the side of the one below extended).
     */
    private LineSnap findVertexOnSide(List<Point2D> movingVertices, boolean isXHeld, boolean isYHeld, double threshold)
    {
        if (isXHeld && isYHeld)
        {
            return null;
        }
        LineSnap best = null;
        for (Outline target : this.targets)
        {
            for (Line2D side : target.slantingSides)
            {
                double ax = side.getX1(), ay = side.getY1();
                double vx = side.getX2() - ax, vy = side.getY2() - ay;
                for (Point2D m : movingVertices)
                {
                    double t;
                    double dx = 0;
                    double dy = 0;
                    if (isXHeld)
                    {
                        t = (m.getX() - ax) / vx;
                        dy = ay + t * vy - m.getY();
                    }
                    else if (isYHeld)
                    {
                        t = (m.getY() - ay) / vy;
                        dx = ax + t * vx - m.getX();
                    }
                    else
                    {
                        t = ((m.getX() - ax) * vx + (m.getY() - ay) * vy) / (vx * vx + vy * vy);
                        dx = ax + t * vx - m.getX();
                        dy = ay + t * vy - m.getY();
                    }
                    double distance = Math.hypot(dx, dy);
                    if (t > -SIDE_EXTENSION && t < 1 + SIDE_EXTENSION && distance < threshold
                            && (best == null || distance < Math.hypot(best.dx, best.dy)))
                    {
                        best = new LineSnap(m, side, t, dx, dy);
                    }
                }
            }
        }
        return best;
    }

    private void addGuides(Result result, AxisSnap snap, Rectangle2D finalBox, int axis)
    {
        if (snap.gap != null)
        {
            Gap gap = snap.gap;
            addGapGuide(result, max(gap.a.bounds, axis), min(gap.b.bounds, axis), middleAcross(gap.a.bounds, gap.b.bounds, axis), axis,
                    gap.size);
            Rectangle2D b = snap.target.bounds;
            double across = middleAcross(b, finalBox, axis);
            if (snap.side == 1)
            {
                addGapGuide(result, max(b, axis), min(finalBox, axis), across, axis, gap.size);
            }
            else
            {
                addGapGuide(result, max(finalBox, axis), min(b, axis), across, axis, gap.size);
            }
            return;
        }
        Rectangle2D b = snap.target.bounds;
        if (axis == 0)
        {
            result.guides.add(new Line2D.Double(snap.value, Math.min(b.getMinY(), finalBox.getMinY()) - GUIDE_EXTENSION, snap.value,
                    Math.max(b.getMaxY(), finalBox.getMaxY()) + GUIDE_EXTENSION));
        }
        else
        {
            result.guides.add(new Line2D.Double(Math.min(b.getMinX(), finalBox.getMinX()) - GUIDE_EXTENSION, snap.value,
                    Math.max(b.getMaxX(), finalBox.getMaxX()) + GUIDE_EXTENSION, snap.value));
        }
    }

    private void addGapGuide(Result result, double from, double to, double across, int axis, double size)
    {
        Line2D line = axis == 0 ? new Line2D.Double(from, across, to, across) : new Line2D.Double(across, from, across, to);
        result.addMeasure(line, String.valueOf(Math.round(size)), MAGNET_COLOR);
    }

    private double middleAcross(Rectangle2D a, Rectangle2D b, int axis)
    {
        int across = 1 - axis;
        return (Math.max(min(a, across), min(b, across)) + Math.min(max(a, across), max(b, across))) / 2;
    }

    private boolean overlap(Rectangle2D a, Rectangle2D b, int axis)
    {
        return Math.min(max(a, axis), max(b, axis)) - Math.max(min(a, axis), min(b, axis)) > 1;
    }

    private double min(Rectangle2D r, int axis)
    {
        return axis == 0 ? r.getMinX() : r.getMinY();
    }

    private double max(Rectangle2D r, int axis)
    {
        return axis == 0 ? r.getMaxX() : r.getMaxY();
    }

    private double size(Rectangle2D r, int axis)
    {
        return axis == 0 ? r.getWidth() : r.getHeight();
    }

    /**
     * What the magnets of one step of a drag found
     */
    public class Result
    {

        /**
         * @return what the magnets add to the move along x, null if none (the grid applies)
         */
        public Double getCorrectionX()
        {
            return this.correctionX;
        }

        /**
         * @return what the magnets add to the move along y, null if none (the grid applies)
         */
        public Double getCorrectionY()
        {
            return this.correctionY;
        }

        /**
         * @return true if nothing is drawn
         */
        public boolean isEmpty()
        {
            return this.guides.isEmpty() && this.marks.isEmpty() && this.measures.isEmpty();
        }

        /**
         * Draws why the nodes are where they are: magenta dashed alignment lines and extended sides, rings on the vertices reached,
         * gaps with their size. Same size on screen at any zoom.
         */
        public void draw(Graphics2D g2, double zoom)
        {
            Color oldColor = g2.getColor();
            Stroke oldStroke = g2.getStroke();
            Font oldFont = g2.getFont();
            g2.setColor(MAGNET_COLOR);
            g2.setStroke(new BasicStroke((float) (1 / zoom), BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10,
                    new float[] { (float) (4 / zoom), (float) (3 / zoom) }, 0));
            for (Line2D aLine : this.guides)
            {
                g2.draw(aLine);
            }
            g2.setStroke(new BasicStroke((float) (1.2 / zoom)));
            for (Measure aMeasure : this.measures)
            {
                g2.setColor(aMeasure.color);
                g2.draw(aMeasure.line);
            }
            g2.setFont(oldFont.deriveFont(Font.BOLD, (float) (10 / zoom)));
            FontMetrics metrics = g2.getFontMetrics();
            for (Measure aMeasure : this.measures)
            {
                Point2D center = new Point2D.Double((aMeasure.line.getX1() + aMeasure.line.getX2()) / 2,
                        (aMeasure.line.getY1() + aMeasure.line.getY2()) / 2);
                double w = metrics.stringWidth(aMeasure.text) + 10 / zoom;
                double h = 15 / zoom;
                g2.setColor(aMeasure.color);
                g2.fill(new RoundRectangle2D.Double(center.getX() - w / 2, center.getY() - h / 2, w, h, h, h));
                g2.setColor(Color.WHITE);
                g2.drawString(aMeasure.text, (float) (center.getX() - metrics.stringWidth(aMeasure.text) / 2.0),
                        (float) (center.getY() + (metrics.getAscent() - metrics.getDescent()) / 2.0));
            }
            g2.setStroke(new BasicStroke((float) (1.6 / zoom)));
            double r = 4 / zoom;
            for (Point2D aMark : this.marks)
            {
                Ellipse2D ring = new Ellipse2D.Double(aMark.getX() - r, aMark.getY() - r, 2 * r, 2 * r);
                g2.setColor(Color.WHITE);
                g2.fill(ring);
                g2.setColor(MAGNET_COLOR);
                g2.draw(ring);
            }
            g2.setFont(oldFont);
            g2.setStroke(oldStroke);
            g2.setColor(oldColor);
        }

        private void addMeasure(Line2D line, String text, Color color)
        {
            this.measures.add(new Measure(line, text, color));
        }

        private Double correctionX;

        private Double correctionY;

        private final List<Line2D> guides = new ArrayList<>();

        /** Gaps and margins, with their size */
        private final List<Measure> measures = new ArrayList<>();

        private final List<Point2D> marks = new ArrayList<>();
    }

    /**
     * What attracts in a node: its bounds on the graph and, for a node on the graph whose outline is a polygon (no curve), its
     * vertices, slanting sides and visual center
     */
    private class Outline
    {
        Outline(Rectangle2D bounds)
        {
            this.bounds = bounds;
            this.nodeClass = "";
        }

        Outline(INode node, boolean isOutlineUsed)
        {
            this.bounds = BehaviorUtils.getBoundsOnGraph(node);
            this.nodeClass = node.getClass().getName();
            if (isOutlineUsed && node instanceof AbstractNode)
            {
                readPolygon(((AbstractNode) node).getShape());
            }
        }

        private void readPolygon(Shape shape)
        {
            if (shape == null || shape.getBounds2D().isEmpty())
            {
                return;
            }
            List<Point2D> points = new ArrayList<>();
            double[] coords = new double[6];
            Point2D start = null;
            for (PathIterator it = shape.getPathIterator(null); !it.isDone(); it.next())
            {
                int type = it.currentSegment(coords);
                if (type == PathIterator.SEG_QUADTO || type == PathIterator.SEG_CUBICTO)
                {
                    return; // curves: only the bounds attract
                }
                if (type == PathIterator.SEG_MOVETO || type == PathIterator.SEG_LINETO)
                {
                    Point2D p = new Point2D.Double(coords[0], coords[1]);
                    if (type == PathIterator.SEG_MOVETO)
                    {
                        start = p;
                    }
                    if (points.isEmpty() || points.get(points.size() - 1).distance(p) > 0.01)
                    {
                        points.add(p);
                    }
                }
                else if (type == PathIterator.SEG_CLOSE && start != null && !points.isEmpty()
                        && points.get(points.size() - 1).distance(start) <= 0.01 && points.size() > 1)
                {
                    points.remove(points.size() - 1);
                }
            }
            if (points.size() < 3 || points.size() > MAX_VERTICES)
            {
                return;
            }
            this.vertices.addAll(points);
            double sumX = 0;
            double sumY = 0;
            for (int i = 0; i < points.size(); i++)
            {
                Point2D a = points.get(i);
                Point2D b = points.get((i + 1) % points.size());
                if (Math.abs(b.getX() - a.getX()) > 0.01 && Math.abs(b.getY() - a.getY()) > 0.01)
                {
                    this.slantingSides.add(new Line2D.Double(a, b));
                }
                sumX += a.getX();
                sumY += a.getY();
            }
            if (!this.slantingSides.isEmpty())
            {
                this.visualCenter = new Point2D.Double(sumX / points.size(), sumY / points.size());
            }
            if (points.size() == 3)
            {
                Point2D a = points.get(0), b = points.get(1), c = points.get(2);
                double la = b.distance(c), lb = a.distance(c), lc = a.distance(b), sum = la + lb + lc;
                if (sum > 0)
                {
                    this.incenter = new Point2D.Double((la * a.getX() + lb * b.getX() + lc * c.getX()) / sum,
                            (la * a.getY() + lb * b.getY() + lc * c.getY()) / sum);
                }
            }
        }

        /**
         * @return the coordinates that attract along this axis: both edges and the center of the bounds, the visual center, the
         *         center of the inscribed circle
         */
        List<Anchor> getAnchors(int axis)
        {
            double low = min(this.bounds, axis);
            double high = max(this.bounds, axis);
            double middle = (low + high) / 2;
            List<Anchor> anchors = new ArrayList<>(List.of(new Anchor(low, EDGE), new Anchor(middle, CENTER), new Anchor(high, EDGE)));
            // Where the center of the inscribed circle is nearly the visual center (nearly equilateral triangle), it alone
            Double inscribed = this.incenter == null ? null : axis == 0 ? this.incenter.getX() : this.incenter.getY();
            if (inscribed != null && Math.abs(inscribed - middle) > 0.5)
            {
                anchors.add(new Anchor(inscribed, INSCRIBED_CENTER));
            }
            if (this.visualCenter != null)
            {
                double visual = axis == 0 ? this.visualCenter.getX() : this.visualCenter.getY();
                if (Math.abs(visual - middle) > 0.5 && (inscribed == null || Math.abs(visual - inscribed) > 0.5))
                {
                    anchors.add(new Anchor(visual, VISUAL_CENTER));
                }
            }
            return anchors;
        }

        /**
         * @return what two nodes share when they have the same shape whatever their size: their class and their vertices relative
         *         to their bounds
         */
        String getShapeSignature()
        {
            StringBuilder signature = new StringBuilder(this.nodeClass);
            for (Point2D p : this.vertices)
            {
                signature.append(';').append(Math.round((p.getX() - this.bounds.getX()) / this.bounds.getWidth() * 1000)).append(',')
                        .append(Math.round((p.getY() - this.bounds.getY()) / this.bounds.getHeight() * 1000));
            }
            return signature.toString();
        }

        List<Point2D> getVertices(double dx, double dy)
        {
            return this.vertices.stream().map(p -> (Point2D) new Point2D.Double(p.getX() + dx, p.getY() + dy)).toList();
        }

        final Rectangle2D bounds;

        final List<Point2D> vertices = new ArrayList<>();

        final List<Line2D> slantingSides = new ArrayList<>();

        final String nodeClass;

        Point2D visualCenter;

        Point2D incenter;
    }

    private record Anchor(double value, int kind)
    {
    }

    private record Gap(double size, Outline a, Outline b, int axis)
    {
    }

    private record AxisSnap(double d, double value, Outline target, Gap gap, int side)
    {
    }

    private record LineSnap(Point2D vertex, Line2D side, double t, double dx, double dy)
    {
    }

    private record Measure(Line2D line, String text, Color color)
    {
    }

    private final List<Outline> targets = new ArrayList<>();

    private final List<Gap> gaps = new ArrayList<>();

    private final Outline moving;

    private static final int EDGE = 0;

    private static final int CENTER = 1;

    private static final int VISUAL_CENTER = 2;

    private static final int INSCRIBED_CENTER = 3;

    /** Distance of two centers of the same kind multiplied by this when compared with the other magnets: they win */
    private static final double PREFERRED_CENTER_FACTOR = 0.4;

    /** Same for the centers of the inscribed circles of two triangles, which win over their visual centers: equal margins */
    private static final double INSCRIBED_CENTER_FACTOR = 0.2;

    /** Color of margins that differ */
    private static final Color UNEQUAL_MARGIN_COLOR = new Color(138, 132, 160);

    /** Magnets of a drag, in pixels on the screen (as tldraw); divided by the zoom */
    public static final double ATTRACTION_PIXELS = 8;

    /** Same color as the attraction of a dragged segment (MoveSegmentBehavior) */
    private static final Color MAGNET_COLOR = new Color(194, 65, 124);

    /** Gaps larger than this are not repeated */
    private static final double MAX_GAP = 250;

    /** How far a side attracts beyond its ends, in lengths of the side */
    private static final double SIDE_EXTENSION = 2.5;

    /** How far an alignment line goes beyond the nodes it ties */
    private static final double GUIDE_EXTENSION = 10;

    /** Above this number of nodes, equal gaps are not looked for (their search grows as the cube of the number of nodes) */
    private static final int MAX_NODES_FOR_GAPS = 300;

    /** Outlines with more vertices than this only attract by their bounds */
    private static final int MAX_VERTICES = 64;
}
