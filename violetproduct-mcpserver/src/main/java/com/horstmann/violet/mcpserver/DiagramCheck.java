package com.horstmann.violet.mcpserver;

import java.awt.geom.Rectangle2D;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import com.horstmann.violet.product.diagram.abstracts.IGraph;
import com.horstmann.violet.product.diagram.abstracts.edge.IEdge;
import com.horstmann.violet.product.diagram.abstracts.node.IContainingNode;
import com.horstmann.violet.product.diagram.abstracts.node.INode;
import com.horstmann.violet.product.diagram.abstracts.property.MultiLineString;
import com.horstmann.violet.product.diagram.common.FreeTextNode;
import com.horstmann.violet.product.diagram.common.IStrokeNode;

/**
 * Tells an assistant what is wrong in a diagram it wrote, so that it corrects it before showing it: links the rules of the
 * diagram refuse, links without ends, elements lying upon each other. Also describes where every element lies.
 */
public class DiagramCheck
{
    /** Overlaps smaller than this, in graph units, are left out: borders touching each other */
    private static final double OVERLAP_TOLERANCE = 2;

    private static final int MAX_REPORTED = 30;

    private final DiagramFiles diagramFiles;

    /**
     * @param diagramFiles copies the diagrams whose links are checked
     */
    public DiagramCheck(DiagramFiles diagramFiles)
    {
        this.diagramFiles = diagramFiles;
    }

    /**
     * @return the problems found, one sentence each, empty if none
     */
    public List<String> findProblems(IGraph graph)
    {
        List<String> problems = new ArrayList<String>();
        if (graph.getAllNodes().isEmpty())
        {
            problems.add("The diagram has no element.");
        }
        addEdgeProblems(graph, problems);
        addOverlaps(graph, problems);
        return problems;
    }

    /**
     * @return one line per element: kind, text, bounds on the graph, parent; then one line per link
     */
    public String describeLayout(IGraph graph)
    {
        StringBuilder out = new StringBuilder();
        Rectangle2D bounds = graph.getClipBounds();
        out.append(String.format(Locale.ROOT, "Diagram bounds: x=%.0f y=%.0f width=%.0f height=%.0f%n", bounds.getX(),
                bounds.getY(), bounds.getWidth(), bounds.getHeight()));
        out.append("Elements (bounds on the graph):\n");
        for (INode node : graph.getAllNodes())
        {
            Rectangle2D b = getBoundsOnGraph(node);
            out.append(String.format(Locale.ROOT, "- %s x=%.0f y=%.0f w=%.0f h=%.0f", describe(node), b.getX(), b.getY(),
                    b.getWidth(), b.getHeight()));
            if (node.getParent() != null)
            {
                out.append(" in ").append(describe(node.getParent()));
            }
            out.append('\n');
        }
        out.append("Links:\n");
        for (IEdge edge : graph.getAllEdges())
        {
            out.append("- ").append(describe(edge)).append('\n');
        }
        return out.toString();
    }

    private void addEdgeProblems(IGraph graph, List<String> problems)
    {
        int count = 0;
        List<IEdge> edges = new ArrayList<IEdge>(graph.getAllEdges());
        for (int i = 0; i < edges.size(); i++)
        {
            IEdge edge = edges.get(i);
            String problem = null;
            if (edge.getStartNode() == null || edge.getEndNode() == null)
            {
                problem = "Link " + describe(edge) + " misses its start or end element.";
            }
            else if (!graph.isEdgeAllowed(edge, edge.getStartNode(), edge.getEndNode()) && !isAllowedWithoutItself(graph, i))
            {
                problem = "Link " + describe(edge) + " is not allowed by the rules of this diagram"
                        + " (see describe_diagram_type for the links allowed between two kinds of elements).";
            }
            if (problem != null && count++ < MAX_REPORTED)
            {
                problems.add(problem);
            }
        }
        if (count > MAX_REPORTED)
        {
            problems.add("... and " + (count - MAX_REPORTED) + " more links with a problem.");
        }
    }

    /**
     * The rules are written for a new link: one already in the diagram may break them by its mere presence (a sequence's
     * activation bar is called once, and this call is the one). So a link they refuse is asked again on a copy of the diagram
     * without it.
     *
     * @param index the link's place among the links of the diagram
     */
    private boolean isAllowedWithoutItself(IGraph graph, int index)
    {
        try
        {
            IGraph copy = getDiagramFiles().read(getDiagramFiles().toXml(graph));
            List<IEdge> edges = new ArrayList<IEdge>(copy.getAllEdges());
            IEdge edge = edges.get(index);
            INode start = edge.getStartNode();
            INode end = edge.getEndNode();
            copy.removeEdge(edge);
            // A copy: the diagram puts back a link removed from it whatever the rules (undo)
            return copy.isEdgeAllowed(edge.clone(), start, end);
        }
        catch (Exception e)
        {
            return false;
        }
    }

    private void addOverlaps(IGraph graph, List<String> problems)
    {
        List<INode> nodes = new ArrayList<INode>();
        for (INode node : graph.getAllNodes())
        {
            if (node.getParent() == null && isSolid(node))
            {
                nodes.add(node);
            }
        }
        int count = 0;
        for (int i = 0; i < nodes.size(); i++)
        {
            Rectangle2D a = nodes.get(i).getBounds();
            for (int j = i + 1; j < nodes.size(); j++)
            {
                Rectangle2D b = nodes.get(j).getBounds();
                if (!a.intersects(b))
                {
                    continue;
                }
                Rectangle2D common = a.createIntersection(b);
                if (common.getWidth() > OVERLAP_TOLERANCE && common.getHeight() > OVERLAP_TOLERANCE && count++ < MAX_REPORTED)
                {
                    problems.add("Elements " + describe(nodes.get(i)) + " and " + describe(nodes.get(j))
                            + " lie upon each other: move one of them.");
                }
            }
        }
        if (count > MAX_REPORTED)
        {
            problems.add("... and " + (count - MAX_REPORTED) + " more elements lying upon each other.");
        }
    }

    /**
     * @return false for the elements meant to lie upon or under others: grouping areas and background shapes, free texts,
     *         marker strokes and lines
     */
    private boolean isSolid(INode node)
    {
        return !(node instanceof IContainingNode) && !(node instanceof FreeTextNode) && !(node instanceof IStrokeNode);
    }

    private Rectangle2D getBoundsOnGraph(INode node)
    {
        Rectangle2D bounds = node.getBounds();
        if (node.getParent() == null)
        {
            return bounds;
        }
        java.awt.geom.Point2D location = node.getLocationOnGraph();
        return new Rectangle2D.Double(location.getX(), location.getY(), bounds.getWidth(), bounds.getHeight());
    }

    private DiagramFiles getDiagramFiles()
    {
        return this.diagramFiles;
    }

    private String describe(IEdge edge)
    {
        return getTag(edge) + textOf(edge) + " from " + (edge.getStartNode() == null ? "nothing" : describe(edge.getStartNode()))
                + " to " + (edge.getEndNode() == null ? "nothing" : describe(edge.getEndNode()));
    }

    /**
     * @return the element's kind (its XML element) and its first text, such as {@code classNode "Order"}
     */
    public String describe(INode node)
    {
        return getTag(node) + textOf(node);
    }

    private String getTag(Object element)
    {
        String name = element.getClass().getSimpleName();
        return Character.toLowerCase(name.charAt(0)) + name.substring(1);
    }

    /**
     * @return the first text of the element that isn't blank, quoted and shortened, preceded by a space, or nothing
     */
    private String textOf(Object element)
    {
        for (Class<?> type = element.getClass(); type != null && type != Object.class; type = type.getSuperclass())
        {
            for (Field field : type.getDeclaredFields())
            {
                if (Modifier.isStatic(field.getModifiers()) || !MultiLineString.class.isAssignableFrom(field.getType()))
                {
                    continue;
                }
                try
                {
                    field.setAccessible(true);
                    MultiLineString text = (MultiLineString) field.get(element);
                    if (text != null && !text.isBlank())
                    {
                        String plain = text.getPlainText().replaceAll("\\s+", " ").trim();
                        if (plain.length() > 40)
                        {
                            plain = plain.substring(0, 39) + "…";
                        }
                        return " \"" + plain + "\"";
                    }
                }
                catch (ReflectiveOperationException | RuntimeException e)
                {
                    // A text that can't be read is left out of the description
                }
            }
        }
        return "";
    }
}
