package com.horstmann.violet.framework.file.export;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.AffineTransform;
import java.awt.geom.Path2D;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.horstmann.violet.framework.shape.VectorDrawing;
import com.horstmann.violet.framework.shape.VectorRecordingGraphics2D;
import com.horstmann.violet.framework.util.LineThickness;
import com.horstmann.violet.framework.graphics.Point;
import com.horstmann.violet.product.diagram.abstracts.IGraph;
import com.horstmann.violet.product.diagram.abstracts.edge.IEdge;
import com.horstmann.violet.product.diagram.abstracts.edge.SegmentedLineEdge;
import com.horstmann.violet.product.diagram.abstracts.node.INode;
import com.horstmann.violet.product.diagram.abstracts.property.ArrowHead;
import com.horstmann.violet.product.diagram.abstracts.property.LineStyle;
import com.horstmann.violet.product.diagram.abstracts.property.text.TextCapture;
import com.horstmann.violet.product.diagram.abstracts.property.text.TextRun;
import com.horstmann.violet.product.diagram.abstracts.property.text.TextStyle;

/**
 * A diagram as another editor (draw.io, Visio) can take it: each node is a shape drawn as Violet draws it (vector figures, see
 * {@link VectorRecordingGraphics2D}), holding its texts as texts of their own so that they stay editable, and inside its
 * parent; each plain link ({@link SegmentedLineEdge} drawing nothing of its own) is a connector attached to its two nodes, with
 * its path, color, thickness, dashes, arrow heads and texts; any other link (crow's feet, curves...) is a shape drawn as it is,
 * not attached. Everything in graph coordinates.
 */
public final class DiagramExport
{
    /**
     * A text, to write as a text of the other editor
     *
     * @param lines its lines of styled pieces
     * @param lineJustifications the alignment of each line, null where a line has none of its own
     * @param justification the alignment of the other lines, one of MultiLineString.Justification
     * @param size the size of the pieces without one of their own
     * @param bold true if the whole text is bold
     * @param underlined true if the whole text is underlined
     * @param color the color of the pieces without one of their own
     * @param box the rectangle its lines are aligned in, centered vertically, before its rotation, on the graph
     * @param rotation degrees clockwise around the center of the box
     */
    public record Text(List<List<TextRun>> lines, List<Integer> lineJustifications, int justification, float size, boolean bold,
            boolean underlined, com.horstmann.violet.framework.graphics.Color color, Rectangle2D box, double rotation)
    {
    }

    /**
     * A node, or a link drawn as it is
     */
    public static final class ExportedShape
    {
        ExportedShape(String id, INode node, ExportedShape parent)
        {
            this.id = id;
            this.node = node;
            this.parent = parent;
        }

        /** @return an identifier, unique in the export */
        public String getId()
        {
            return this.id;
        }

        /** @return the node, null for a link drawn as it is */
        public INode getNode()
        {
            return this.node;
        }

        /** @return the shape of the parent node, null on the graph */
        public ExportedShape getParent()
        {
            return this.parent;
        }

        /** @return the box of the shape on the graph: the node's bounds and all it draws; null for a link drawing nothing */
        public Rectangle2D getBox()
        {
            return this.box;
        }

        /** @return what it draws, its texts left out, on the graph */
        public List<VectorDrawing.Figure> getFigures()
        {
            return this.figures;
        }

        /** @return its texts */
        public List<Text> getTexts()
        {
            return this.texts;
        }

        private final String id;
        private final INode node;
        private final ExportedShape parent;
        private Rectangle2D box;
        private final List<VectorDrawing.Figure> figures = new ArrayList<VectorDrawing.Figure>();
        private final List<Text> texts = new ArrayList<Text>();
    }

    /**
     * A link attached to its nodes
     */
    public static final class ExportedConnector
    {
        ExportedConnector(String id, SegmentedLineEdge edge, ExportedShape start, ExportedShape end)
        {
            this.id = id;
            this.edge = edge;
            this.start = start;
            this.end = end;
            this.points = new ArrayList<Point>();
            for (Point2D point : edge.getPoints())
            {
                this.points.add(new Point(point.getX(), point.getY()));
            }
        }

        /** @return an identifier, unique in the export */
        public String getId()
        {
            return this.id;
        }

        /** @return the shape it starts from */
        public ExportedShape getStart()
        {
            return this.start;
        }

        /** @return the shape it ends at */
        public ExportedShape getEnd()
        {
            return this.end;
        }

        /** @return its corner points, ends included, on the graph */
        public List<Point> getPoints()
        {
            return this.points;
        }

        /** @return the color of its line */
        public com.horstmann.violet.framework.graphics.Color getColor()
        {
            Color color = this.edge.getBorderColor();
            return new com.horstmann.violet.framework.graphics.Color(color.getRed(), color.getGreen(), color.getBlue(),
                    color.getAlpha());
        }

        /** @return the width of its line as drawn */
        public float getWidth()
        {
            return LineThickness.getDrawnWidth(this.edge.getBorderWidth());
        }

        /** @return its line style */
        public LineStyle getLineStyle()
        {
            return this.edge.getLineStyle();
        }

        /** @return the head at its start */
        public ArrowHead getStartArrowHead()
        {
            return this.edge.getStartArrowHead();
        }

        /** @return the head at its end */
        public ArrowHead getEndArrowHead()
        {
            return this.edge.getEndArrowHead();
        }

        /** @return the radius of its rounded corners, 0 for sharp ones */
        public int getCornerRadius()
        {
            return this.edge.getAngleStyle().getRadius();
        }

        /** @return its texts, on the graph */
        public List<Text> getTexts()
        {
            return this.texts;
        }

        private final String id;
        private final SegmentedLineEdge edge;
        private final ExportedShape start;
        private final ExportedShape end;
        private final List<Point> points;
        private final List<Text> texts = new ArrayList<Text>();
    }

    private DiagramExport()
    {
    }

    /**
     * @param graph a diagram
     * @return what it draws, ready to be written for another editor
     */
    public static DiagramExport of(IGraph graph)
    {
        DiagramExport export = new DiagramExport();
        export.read(graph);
        return export;
    }

    /**
     * @return the shapes and connectors, in drawing order (bottom to top), a node's shape before those of its children
     */
    public List<Object> getElements()
    {
        return this.elements;
    }

    /**
     * @return the box of everything drawn, on the graph
     */
    public Rectangle2D getBounds()
    {
        return this.bounds;
    }

    private void read(IGraph graph)
    {
        VectorRecordingGraphics2D recorder = new VectorRecordingGraphics2D();
        // A parent draws its children again after them: their figures belong to the children
        recorder.skipRepeatedFigures();
        Map<Object, String> ids = new IdentityHashMap<Object, String>();
        List<Object> drawn = new ArrayList<Object>();
        TextCapture capture = TextCapture.begin();
        try
        {
            graph.draw((Graphics2D) recorder, anElement -> {
                String id = ids.get(anElement);
                if (id == null)
                {
                    id = (anElement instanceof IEdge ? "e" : "n") + ids.size();
                    ids.put(anElement, id);
                    drawn.add(anElement);
                }
                recorder.setPart(id);
                capture.setOwner(anElement);
                return true;
            });
        }
        finally
        {
            TextCapture.end();
        }
        List<TextCapture.CapturedText> capturedTexts = capture.getTexts();
        Map<String, List<VectorRecordingGraphics2D.RecordedFigure>> figuresByElement = new LinkedHashMap<String, List<VectorRecordingGraphics2D.RecordedFigure>>();
        for (VectorRecordingGraphics2D.RecordedFigure aFigure : recorder.getFigures())
        {
            figuresByElement.computeIfAbsent(aFigure.part(), k -> new ArrayList<VectorRecordingGraphics2D.RecordedFigure>()).add(aFigure);
        }

        // The shapes of the nodes, a parent first, then the connectors and the links drawn as they are, in drawing order
        Map<INode, ExportedShape> shapes = new IdentityHashMap<INode, ExportedShape>();
        Map<Object, Object> exported = new IdentityHashMap<Object, Object>();
        Set<Object> isDrawn = Collections.newSetFromMap(new IdentityHashMap<Object, Boolean>());
        isDrawn.addAll(drawn);
        for (Object anElement : drawn)
        {
            if (anElement instanceof INode)
            {
                INode root = (INode) anElement;
                while (root.getParent() != null && isDrawn.contains(root.getParent()))
                {
                    root = root.getParent();
                }
                if (!shapes.containsKey(root))
                {
                    addNodeShapes(root, null, ids, isDrawn, figuresByElement, shapes, exported);
                }
            }
        }
        for (Object anElement : drawn)
        {
            if (anElement instanceof IEdge)
            {
                IEdge edge = (IEdge) anElement;
                ExportedShape start = shapes.get(edge.getStartNode());
                ExportedShape end = shapes.get(edge.getEndNode());
                Object element;
                if (start != null && end != null && isPlainLine(edge))
                {
                    element = new ExportedConnector(ids.get(edge), (SegmentedLineEdge) edge, start, end);
                }
                else
                {
                    ExportedShape shape = new ExportedShape(ids.get(edge), null, null);
                    addFigures(shape, figuresByElement.get(ids.get(edge)));
                    shape.box = getFiguresBounds(shape.figures);
                    element = shape;
                }
                exported.put(edge, element);
            }
        }
        // In drawing order: a node's shapes where its outermost drawn ancestor was first drawn
        Set<Object> placed = Collections.newSetFromMap(new IdentityHashMap<Object, Boolean>());
        for (Object anElement : drawn)
        {
            if (anElement instanceof IEdge)
            {
                this.elements.add(exported.get(anElement));
                continue;
            }
            INode root = (INode) anElement;
            while (root.getParent() != null && isDrawn.contains(root.getParent()))
            {
                root = root.getParent();
            }
            if (placed.add(root))
            {
                addInOrder(root, isDrawn, shapes);
            }
        }

        addTexts(capturedTexts, exported);
        computeBounds();
    }

    private void addNodeShapes(INode node, ExportedShape parent, Map<Object, String> ids, Set<Object> isDrawn,
            Map<String, List<VectorRecordingGraphics2D.RecordedFigure>> figuresByElement, Map<INode, ExportedShape> shapes,
            Map<Object, Object> exported)
    {
        ExportedShape shape = new ExportedShape(ids.get(node), node, parent);
        addFigures(shape, figuresByElement.get(ids.get(node)));
        Point2D location = node.getLocationOnGraph();
        Rectangle2D bounds = node.getBounds();
        Rectangle2D box = new Rectangle2D.Double(location.getX(), location.getY(), bounds.getWidth(), bounds.getHeight());
        Rectangle2D figuresBounds = getFiguresBounds(shape.figures);
        shape.box = figuresBounds == null ? box : box.createUnion(figuresBounds);
        shapes.put(node, shape);
        exported.put(node, shape);
        for (INode aChild : node.getChildren())
        {
            if (isDrawn.contains(aChild))
            {
                addNodeShapes(aChild, shape, ids, isDrawn, figuresByElement, shapes, exported);
            }
        }
    }

    private void addInOrder(INode node, Set<Object> isDrawn, Map<INode, ExportedShape> shapes)
    {
        this.elements.add(shapes.get(node));
        for (INode aChild : node.getChildren())
        {
            if (isDrawn.contains(aChild))
            {
                addInOrder(aChild, isDrawn, shapes);
            }
        }
    }

    /**
     * @return true if the edge is a plain line between two nodes: a {@link SegmentedLineEdge} drawing nothing of its own (no crow's
     *         foot, no clock), which a connector of the other editor draws the same
     */
    private boolean isPlainLine(IEdge edge)
    {
        if (!(edge instanceof SegmentedLineEdge) || ((SegmentedLineEdge) edge).getPoints().size() < 2)
        {
            return false;
        }
        try
        {
            return edge.getClass().getMethod("draw", Graphics2D.class).getDeclaringClass() == SegmentedLineEdge.class;
        }
        catch (NoSuchMethodException e)
        {
            return false;
        }
    }

    private void addFigures(ExportedShape shape, List<VectorRecordingGraphics2D.RecordedFigure> figures)
    {
        if (figures == null)
        {
            return;
        }
        for (VectorRecordingGraphics2D.RecordedFigure aFigure : figures)
        {
            VectorDrawing.Picture picture = aFigure.png() == null ? null : new VectorDrawing.Picture(aFigure.png());
            shape.figures.add(new VectorDrawing.Figure(new Path2D.Double(aFigure.path()), aFigure.fill(), aFigure.line(),
                    aFigure.weight(), aFigure.dashed(), null, picture, null));
        }
    }

    private Rectangle2D getFiguresBounds(List<VectorDrawing.Figure> figures)
    {
        Rectangle2D bounds = null;
        for (VectorDrawing.Figure aFigure : figures)
        {
            Rectangle2D figureBounds = aFigure.path().getBounds2D();
            if (aFigure.line() != null)
            {
                double half = aFigure.weight() / 2;
                figureBounds.setRect(figureBounds.getX() - half, figureBounds.getY() - half, figureBounds.getWidth() + 2 * half,
                        figureBounds.getHeight() + 2 * half);
            }
            bounds = bounds == null ? figureBounds : bounds.createUnion(figureBounds);
        }
        return bounds;
    }

    /**
     * Gives each element the texts met while drawing it, each text once (a parent draws the texts of its children again)
     */
    private void addTexts(List<TextCapture.CapturedText> capturedTexts, Map<Object, Object> exported)
    {
        Map<Object, List<TextCapture.CapturedText>> met = new IdentityHashMap<Object, List<TextCapture.CapturedText>>();
        for (TextCapture.CapturedText aText : capturedTexts)
        {
            List<TextCapture.CapturedText> same = met.computeIfAbsent(aText.source(), k -> new ArrayList<TextCapture.CapturedText>());
            boolean isRepeated = false;
            for (TextCapture.CapturedText anOther : same)
            {
                if (anOther.transform().equals(aText.transform()) && anOther.area().equals(aText.area()))
                {
                    isRepeated = true;
                    break;
                }
            }
            if (isRepeated)
            {
                continue;
            }
            same.add(aText);
            Object element = exported.get(aText.owner());
            Text text = toText(aText);
            if (element instanceof ExportedShape)
            {
                ((ExportedShape) element).texts.add(text);
            }
            else if (element instanceof ExportedConnector)
            {
                ((ExportedConnector) element).texts.add(text);
            }
        }
    }

    private Text toText(TextCapture.CapturedText captured)
    {
        com.horstmann.violet.framework.graphics.Transform transform = captured.transform();
        com.horstmann.violet.framework.graphics.Rectangle area = captured.area();
        double centerX = area.x() + area.width() / 2;
        double centerY = area.y() + area.height() / 2;
        double transformedCenterX = transform.m00() * centerX + transform.m01() * centerY + transform.m02();
        double transformedCenterY = transform.m10() * centerX + transform.m11() * centerY + transform.m12();
        double determinant = transform.m00() * transform.m11() - transform.m01() * transform.m10();
        double scale = Math.sqrt(Math.abs(determinant));
        double width = area.width() * scale;
        double height = area.height() * scale;
        double rotation = Math.toDegrees(Math.atan2(transform.m10(), transform.m00()));
        rotation = Math.abs(rotation) < 1e-6 ? 0 : (rotation + 360) % 360;
        List<List<TextRun>> lines = captured.lines();
        com.horstmann.violet.framework.graphics.Color color = captured.color();
        if (captured.white())
        {
            // Drawn white upon a node filled with its border color, whatever the colors of its characters
            color = com.horstmann.violet.framework.graphics.Color.WHITE;
            List<List<TextRun>> whiteLines = new ArrayList<List<TextRun>>();
            for (List<TextRun> aLine : lines)
            {
                List<TextRun> whiteLine = new ArrayList<TextRun>();
                for (TextRun aRun : aLine)
                {
                    TextStyle style = aRun.style();
                    whiteLine.add(new TextRun(aRun.text(), style.withColor(null)));
                }
                whiteLines.add(whiteLine);
            }
            lines = whiteLines;
        }
        return new Text(lines, captured.lineJustifications(), captured.justification(), captured.size() * (float) scale,
                captured.bold(), captured.underlined(), color == null ? com.horstmann.violet.framework.graphics.Color.BLACK : color,
                new Rectangle2D.Double(transformedCenterX - width / 2, transformedCenterY - height / 2, width, height),
                rotation);
    }

    private void computeBounds()
    {
        Rectangle2D result = null;
        for (Object anElement : this.elements)
        {
            List<Rectangle2D> boxes = new ArrayList<Rectangle2D>();
            if (anElement instanceof ExportedShape)
            {
                ExportedShape shape = (ExportedShape) anElement;
                if (shape.box != null)
                {
                    boxes.add(shape.box);
                }
                for (Text aText : shape.texts)
                {
                    boxes.add(aText.box());
                }
            }
            else
            {
                ExportedConnector connector = (ExportedConnector) anElement;
                for (Point aPoint : connector.points)
                {
                    boxes.add(new Rectangle2D.Double(aPoint.x(), aPoint.y(), 0, 0));
                }
                for (Text aText : connector.texts)
                {
                    boxes.add(aText.box());
                }
            }
            for (Rectangle2D aBox : boxes)
            {
                result = result == null ? (Rectangle2D) aBox.clone() : result.createUnion(aBox);
            }
        }
        this.bounds = result == null ? new Rectangle2D.Double() : result;
    }

    private final List<Object> elements = new ArrayList<Object>();
    private Rectangle2D bounds;
}
