package com.horstmann.violet.mcpserver;

import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.ServiceLoader;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.horstmann.violet.framework.plugin.IDiagramPlugin;
import com.horstmann.violet.product.diagram.abstracts.AbstractGraph;
import com.horstmann.violet.product.diagram.abstracts.IGraph;
import com.horstmann.violet.product.diagram.abstracts.ToolCategory;
import com.horstmann.violet.product.diagram.abstracts.edge.IEdge;
import com.horstmann.violet.product.diagram.abstracts.node.INode;
import com.horstmann.violet.product.diagram.abstracts.property.MultiLineString;
import com.horstmann.violet.product.diagram.common.GenericEdge;
import com.horstmann.violet.product.diagram.common.NoteNode;
import com.horstmann.violet.product.diagram.sequence.LifelineNode;

/**
 * What an assistant must know to write a diagram: the kinds of diagrams, the elements and links of each with their XML element
 * names, the links the rules allow between two kinds of elements, the properties telling apart the links of one XML element, and
 * the XML of a small diagram made by Violet itself, whose syntax it can copy.
 */
public class DiagramCatalog
{
    /** Kinds of elements of a sample chosen automatically */
    private static final int SAMPLE_KINDS = 6;

    /** Elements of a sample chosen automatically, a kind taken twice when the diagram has few */
    private static final int SAMPLE_MIN_NODES = 4;

    /** Columns of a sample, and the room given to each element */
    private static final int SAMPLE_COLUMNS = 3;

    private static final int CELL_WIDTH = 280;

    private static final int CELL_HEIGHT = 220;

    /** Elements of a sample closer than this are neighbors, a diagonal of the grid included */
    private static final double NEIGHBOR_DISTANCE = 400;

    /** Above this number of kinds of elements, the rules between each pair are not listed */
    private static final int MAX_KINDS_FOR_RULES = 30;

    /** An edge of the {@code <edges>} block of a diagram's XML */
    private static final Pattern EDGE_BLOCK = Pattern.compile("(?s)\\n    <(\\w+)>\\n(.*?)\\n    </\\1>");

    /** A property written as a name: line style, arrow head, bent style, cardinality... */
    private static final Pattern NAMED_PROPERTY = Pattern.compile("<(\\w+) name=\"([^\"]*)\"/>");

    private static final Pattern ORDER_PREFIX = Pattern.compile("^\\d+\\.");

    private final DiagramFiles diagramFiles;

    private List<IDiagramPlugin> plugins;

    /**
     * @param diagramFiles writes the samples
     */
    public DiagramCatalog(DiagramFiles diagramFiles)
    {
        this.diagramFiles = diagramFiles;
    }

    /**
     * @return one entry per kind of diagram: type (root element of its XML), name, menu path, preview
     */
    public List<Map<String, Object>> listTypes()
    {
        List<Map<String, Object>> types = new ArrayList<Map<String, Object>>();
        for (IDiagramPlugin plugin : getPlugins())
        {
            Map<String, Object> type = new LinkedHashMap<String, Object>();
            type.put("type", getTag(plugin.getGraphClass()));
            type.put("name", withoutOrder(plugin.getName()));
            List<String> menus = new ArrayList<String>();
            for (String menu : plugin.getPath())
            {
                menus.add(withoutOrder(menu));
            }
            type.put("menu", String.join(" > ", menus));
            type.put("preview", plugin.isPreview());
            types.add(type);
        }
        return types;
    }

    /**
     * @param type root element of the diagram's XML (such as classDiagramGraph), or the diagram's name
     * @return its plugin
     * @throws IllegalArgumentException naming the known types, if none matches
     */
    public IDiagramPlugin findPlugin(String type)
    {
        if (type != null)
        {
            String wanted = type.trim();
            for (IDiagramPlugin plugin : getPlugins())
            {
                Class<? extends IGraph> graphClass = plugin.getGraphClass();
                if (wanted.equalsIgnoreCase(getTag(graphClass)) || wanted.equalsIgnoreCase(graphClass.getName())
                        || wanted.equalsIgnoreCase(plugin.getName()) || wanted.equalsIgnoreCase(withoutOrder(plugin.getName())))
                {
                    return plugin;
                }
            }
        }
        List<String> known = new ArrayList<String>();
        for (IDiagramPlugin plugin : getPlugins())
        {
            known.add(getTag(plugin.getGraphClass()));
        }
        throw new IllegalArgumentException("Unknown diagram type '" + type + "'. Known types: " + String.join(", ", known));
    }

    /**
     * @param type see {@link #findPlugin(String)}
     * @param wantedElements names (as listed) or XML elements of the elements the sample must hold, empty to let it choose
     * @return the elements, links, rules and a sample of this kind of diagram, as text
     */
    public String describe(String type, List<String> wantedElements) throws ReflectiveOperationException
    {
        IDiagramPlugin plugin = findPlugin(type);
        IGraph graph = plugin.getGraphClass().getDeclaredConstructor().newInstance();
        StringBuilder out = new StringBuilder();
        out.append("Diagram: ").append(withoutOrder(plugin.getName())).append(" (root element <")
                .append(getTag(plugin.getGraphClass())).append(">)\n\n");
        appendElements(graph, out);
        appendRules(graph, out);
        appendLinkVariants(plugin, graph, out);
        out.append("\nWriting the XML:\n");
        out.append("- Each element has a unique <id value=\"...\"/> (any text) and a <location x=\"...\" y=\"...\"/> in pixels, y "
                + "going down, relative to its parent for an element inside another one (<children>). Leave 60 px or more "
                + "between elements; the grid is 10 px.\n");
        out.append("- A link names its ends: <startNode id=\"...\"/> <endNode id=\"...\"/>. startLocation, endLocation, colors, "
                + "borderWidth and the link's id may be left out: Violet places the ends and routes the path itself.\n");
        out.append("- A text is <text>plain text</text> or HTML (escaped); <br> starts a new line. Elements and links sizes "
                + "follow their texts.\n");
        out.append("\nSample made by Violet (copy its syntax):\n");
        out.append(createSample(plugin, chooseSampleNodes(graph, wantedElements), false).xml());
        return out.toString();
    }

    private void appendElements(IGraph graph, StringBuilder out)
    {
        List<ToolCategory> categories = new ArrayList<ToolCategory>(graph.getToolCategories());
        Set<Object> listed = new LinkedHashSet<Object>();
        for (ToolCategory category : categories)
        {
            listed.addAll(category.prototypes());
        }
        List<Object> ownElements = new ArrayList<Object>();
        List<Object> commonElements = new ArrayList<Object>();
        List<Object> ownLinks = new ArrayList<Object>();
        List<Object> commonLinks = new ArrayList<Object>();
        for (INode node : graph.getNodePrototypes())
        {
            if (!listed.contains(node))
            {
                (isCommon(node) ? commonElements : ownElements).add(node);
            }
        }
        for (IEdge edge : graph.getEdgePrototypes())
        {
            if (!listed.contains(edge))
            {
                (edge instanceof GenericEdge ? commonLinks : ownLinks).add(edge);
            }
        }
        out.append("Elements and links (XML element: name):\n");
        appendGroup("Elements of the diagram", ownElements, out);
        for (ToolCategory category : categories)
        {
            appendGroup(category.name(), category.prototypes(), out);
        }
        appendGroup("Links of the diagram", ownLinks, out);
        appendGroup("Common elements (any diagram)", commonElements, out);
        appendGroup("Common links (any diagram, join any elements)", commonLinks, out);
    }

    private void appendGroup(String title, List<Object> prototypes, StringBuilder out)
    {
        if (prototypes.isEmpty())
        {
            return;
        }
        out.append("* ").append(title).append('\n');
        for (Object prototype : prototypes)
        {
            out.append("  - ").append(getTag(prototype.getClass())).append(": ").append(nameOf(prototype)).append('\n');
        }
    }

    /**
     * Lists, for each ordered pair of kinds of elements of the diagram (common elements left out, which take the generic links
     * only), the links its rules allow
     */
    private void appendRules(IGraph graph, StringBuilder out)
    {
        List<INode> kinds = new ArrayList<INode>();
        Set<Class<?>> classes = new LinkedHashSet<Class<?>>();
        for (INode node : graph.getNodePrototypes())
        {
            if (!isCommon(node) && classes.add(node.getClass()))
            {
                kinds.add(node);
            }
        }
        out.append("\nLinks the rules allow (start -> end: links; generic links aside):\n");
        if (kinds.size() > MAX_KINDS_FOR_RULES)
        {
            out.append("(too many kinds of elements to list them)\n");
            return;
        }
        boolean isAnyRule = false;
        for (INode start : kinds)
        {
            for (INode end : kinds)
            {
                Set<String> names = new LinkedHashSet<String>();
                try
                {
                    for (IEdge edge : graph.getEdgePrototypes(start, end))
                    {
                        if (!(edge instanceof GenericEdge))
                        {
                            names.add(getTag(edge.getClass()) + " (" + nameOf(edge) + ")");
                        }
                    }
                }
                catch (RuntimeException e)
                {
                    continue;
                }
                if (!names.isEmpty())
                {
                    isAnyRule = true;
                    out.append("- ").append(getTag(start.getClass())).append(" -> ").append(getTag(end.getClass())).append(": ")
                            .append(String.join(", ", names)).append('\n');
                }
            }
        }
        if (!isAnyRule)
        {
            out.append("(none: this diagram only uses generic links)\n");
        }
    }

    /**
     * Lists the properties written as names (line style, arrow heads, bent style, cardinalities...) of each link of the diagram,
     * which tell apart the links of one XML element
     */
    private void appendLinkVariants(IDiagramPlugin plugin, IGraph graph, StringBuilder out) throws ReflectiveOperationException
    {
        Sample sample = createSample(plugin, chooseSampleNodes(graph, null), true);
        Matcher matcher = EDGE_BLOCK.matcher(sample.xml().substring(Math.max(0, sample.xml().indexOf("<edges>"))));
        List<String> lines = new ArrayList<String>();
        int index = 0;
        while (matcher.find() && index < sample.edgeNames().size())
        {
            StringBuilder line = new StringBuilder("- ").append(matcher.group(1)).append(" \"")
                    .append(sample.edgeNames().get(index++)).append("\":");
            Matcher property = NAMED_PROPERTY.matcher(matcher.group(2));
            while (property.find())
            {
                line.append(' ').append(property.group(1)).append('=').append(property.group(2));
            }
            lines.add(line.toString());
        }
        if (lines.isEmpty())
        {
            return;
        }
        out.append("\nLinks and their properties (write each as <property name=\"VALUE\"/>):\n");
        for (String line : lines)
        {
            out.append(line).append('\n');
        }
    }

    private List<INode> chooseSampleNodes(IGraph graph, List<String> wantedElements)
    {
        List<INode> chosen = new ArrayList<INode>();
        if (wantedElements != null && !wantedElements.isEmpty())
        {
            for (String wanted : wantedElements)
            {
                chosen.add(findPrototype(graph, wanted));
            }
            return chosen;
        }
        List<INode> kinds = new ArrayList<INode>();
        Set<Class<?>> classes = new LinkedHashSet<Class<?>>();
        for (INode node : graph.getNodePrototypes())
        {
            if (!isCommon(node) && classes.add(node.getClass()) && kinds.size() < SAMPLE_KINDS)
            {
                kinds.add(node);
            }
        }
        // Shape diagrams: a single class, many shapes
        for (INode node : graph.getNodePrototypes())
        {
            if (!isCommon(node) && !kinds.contains(node) && kinds.size() < SAMPLE_MIN_NODES)
            {
                kinds.add(node);
            }
        }
        chosen.addAll(kinds);
        for (int i = 0; chosen.size() < SAMPLE_MIN_NODES && i < kinds.size(); i++)
        {
            chosen.add(kinds.get(i));
        }
        return chosen;
    }

    private INode findPrototype(IGraph graph, String wanted)
    {
        for (INode node : graph.getNodePrototypes())
        {
            if (wanted.equalsIgnoreCase(nameOf(node)))
            {
                return node;
            }
        }
        for (INode node : graph.getNodePrototypes())
        {
            if (wanted.equalsIgnoreCase(getTag(node.getClass())))
            {
                return node;
            }
        }
        throw new IllegalArgumentException("No element named '" + wanted + "' in this diagram");
    }

    /**
     * @param isEveryLink true for a link of each kind (variants of one XML element included), false for one link per XML element
     *            of the diagram and a note tied by a generic link, which reads better
     * @return a diagram holding a copy of each node (inside another one when the diagram refuses it on its own, an activation bar
     *         in a lifeline), named after its kind, and links its rules allow between them
     */
    private Sample createSample(IDiagramPlugin plugin, List<INode> prototypes, boolean isEveryLink)
            throws ReflectiveOperationException
    {
        Sample sample = createSample(plugin, prototypes, isEveryLink, SAMPLE_COLUMNS);
        if (sample.isOverlapping())
        {
            // One row: tall elements (lifelines) leave nothing below them
            sample = createSample(plugin, prototypes, isEveryLink, Math.max(1, prototypes.size()));
        }
        return sample;
    }

    private Sample createSample(IDiagramPlugin plugin, List<INode> prototypes, boolean isEveryLink, int columns)
            throws ReflectiveOperationException
    {
        IGraph sample = plugin.getGraphClass().getDeclaredConstructor().newInstance();
        List<INode> placed = new ArrayList<INode>();
        int index = 0;
        for (INode prototype : prototypes)
        {
            INode node = prototype.clone();
            setFirstText(node, nameOf(prototype));
            Point2D location = new Point2D.Double(40 + (index % columns) * CELL_WIDTH, 40 + (index / columns) * CELL_HEIGHT);
            boolean isAdded = tryAdd(sample, node, location);
            if (isAdded)
            {
                index++;
            }
            for (int i = 0; !isAdded && i < placed.size(); i++)
            {
                isAdded = tryAddChild(placed.get(i), node);
            }
            if (isAdded)
            {
                placed.add(node);
            }
        }
        Set<String> usedPairs = new LinkedHashSet<String>();
        Set<Class<?>> linkedClasses = new LinkedHashSet<Class<?>>();
        List<String> edgeNames = new ArrayList<String>();
        for (IEdge prototype : sample.getEdgePrototypes())
        {
            if (!isEveryLink && (prototype instanceof GenericEdge || !linkedClasses.add(prototype.getClass())))
            {
                continue;
            }
            if (connectSomewhere(sample, prototype, placed, usedPairs, isEveryLink))
            {
                edgeNames.add(nameOf(prototype));
            }
        }
        if (!isEveryLink && !placed.isEmpty())
        {
            addNote(sample, placed);
        }
        getDiagramFiles().settle(sample);
        return new Sample(getDiagramFiles().toXml(sample), edgeNames, isOverlapping(placed));
    }

    /**
     * @return true if two elements placed on the graph lie upon each other
     */
    private boolean isOverlapping(List<INode> placed)
    {
        for (int i = 0; i < placed.size(); i++)
        {
            for (int j = i + 1; j < placed.size(); j++)
            {
                if (placed.get(i).getParent() == null && placed.get(j).getParent() == null
                        && placed.get(i).getBounds().intersects(placed.get(j).getBounds()))
                {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * Adds a note right of the sample, tied by the first generic link to the rightmost element of its first row
     */
    private void addNote(IGraph graph, List<INode> placed)
    {
        INode element = null;
        for (INode node : placed)
        {
            if (node.getParent() == null && node.getLocation().getY() < 40 + CELL_HEIGHT / 2
                    && (element == null || node.getLocation().getX() > element.getLocation().getX()))
            {
                element = node;
            }
        }
        if (element == null)
        {
            return;
        }
        NoteNode note = new NoteNode();
        setFirstText(note, "A note");
        Rectangle2D bounds = graph.getClipBounds();
        Point2D location = new Point2D.Double(Math.ceil((bounds.getMaxX() + 100) / 10) * 10, 40);
        if (!tryAdd(graph, note, location))
        {
            return;
        }
        for (IEdge prototype : graph.getEdgePrototypes())
        {
            if (prototype instanceof GenericEdge)
            {
                IEdge edge = prototype.clone();
                try
                {
                    if (graph.isEdgeAllowed(edge, note, element))
                    {
                        graph.connect(edge, note, getCenter(note), element, getCenter(element));
                    }
                }
                catch (RuntimeException e)
                {
                    // The sample goes without this link
                }
                return;
            }
        }
    }

    private boolean tryAdd(IGraph graph, INode node, Point2D location)
    {
        try
        {
            return graph.canAddNode(node, location) && graph.addNode(node, location);
        }
        catch (RuntimeException e)
        {
            return false;
        }
    }

    private boolean tryAddChild(INode parent, INode child)
    {
        try
        {
            return parent.canAddChild(child) && parent.addChild(child, new Point2D.Double(0, 60));
        }
        catch (RuntimeException e)
        {
            return false;
        }
    }

    /**
     * Adds a copy of the link between two elements its rules accept: if possible a pair not linked yet whose elements lie in
     * different elements of the graph (an activation bar calling another lifeline rather than its own), else a pair not linked
     * yet, else (if accepted) any pair. Nodes the link creates (a called activation bar) join the elements.
     *
     * @return true if the link was added
     */
    private boolean connectSomewhere(IGraph graph, IEdge prototype, List<INode> nodes, Set<String> usedPairs,
            boolean isAnyPairAccepted)
    {
        IEdge edge = prototype.clone();
        setEdgeText(edge, nameOf(prototype));
        List<INode[]> pairs = new ArrayList<INode[]>();
        for (INode start : nodes)
        {
            for (INode end : nodes)
            {
                if (start != end)
                {
                    pairs.add(new INode[] { start, end });
                }
            }
        }
        // Neighbors first: a link to a far element crosses those between them
        pairs.sort((a, b) -> Double.compare(getDistance(a[0], a[1]), getDistance(b[0], b[1])));
        for (int pass = 0; pass < (isAnyPairAccepted ? 4 : 2); pass++)
        {
            for (INode[] candidate : pairs)
            {
                INode start = candidate[0];
                INode end = candidate[1];
                String pair = getPairKey(start, end);
                boolean isNeighbor = getDistance(start, end) <= NEIGHBOR_DISTANCE;
                if ((pass < 3 && !isNeighbor) || (pass < 2 && usedPairs.contains(pair))
                        || (pass == 0 && getTopLevel(start) == getTopLevel(end)))
                {
                    continue;
                }
                try
                {
                    if (!graph.isEdgeAllowed(edge, start, end))
                    {
                        continue;
                    }
                    Set<INode> before = new LinkedHashSet<INode>(graph.getAllNodes());
                    if (!graph.connect(edge, start, getCenter(start), end, getEndPoint(end)))
                    {
                        continue;
                    }
                    usedPairs.add(pair);
                    for (INode node : graph.getAllNodes())
                    {
                        if (!before.contains(node))
                        {
                            nodes.add(node);
                        }
                    }
                    return true;
                }
                catch (RuntimeException e)
                {
                    // Not this pair
                }
            }
        }
        return false;
    }

    /**
     * @return the same key for both directions: two links between the same elements, either way, lie upon each other
     */
    private String getPairKey(INode a, INode b)
    {
        int first = System.identityHashCode(a);
        int second = System.identityHashCode(b);
        return Math.min(first, second) + "-" + Math.max(first, second);
    }

    /**
     * @return the distance between the places of the elements of the graph holding them
     */
    private double getDistance(INode a, INode b)
    {
        return getTopLevel(a).getLocation().distance(getTopLevel(b).getLocation());
    }

    private INode getTopLevel(INode node)
    {
        INode top = node;
        while (top.getParent() != null)
        {
            top = top.getParent();
        }
        return top;
    }

    /**
     * @return where a link reaches the node, relative to it: its center, but below the head of a lifeline, where a call starts an
     *         activation bar (its head would create the lifeline)
     */
    private Point2D getEndPoint(INode node)
    {
        if (node instanceof LifelineNode)
        {
            Rectangle2D bounds = node.getBounds();
            return new Point2D.Double(bounds.getWidth() / 2, bounds.getHeight() + 60);
        }
        return getCenter(node);
    }

    /**
     * @return the center of the node, relative to the node, as {@link IGraph#connect} takes it
     */
    private Point2D getCenter(INode node)
    {
        Rectangle2D bounds = node.getBounds();
        return new Point2D.Double(bounds.getWidth() / 2, bounds.getHeight() / 2);
    }

    /**
     * Writes the text in the first text of the element, the one typing on it replaces in the editor
     */
    private void setFirstText(Object element, String text)
    {
        for (Class<?> type = element.getClass(); type != null && type != Object.class; type = type.getSuperclass())
        {
            for (Field field : type.getDeclaredFields())
            {
                if (Modifier.isStatic(field.getModifiers()) || Modifier.isTransient(field.getModifiers())
                        || !MultiLineString.class.isAssignableFrom(field.getType()))
                {
                    continue;
                }
                try
                {
                    String name = field.getName();
                    Method getter = element.getClass().getMethod("get" + Character.toUpperCase(name.charAt(0)) + name.substring(1));
                    MultiLineString value = (MultiLineString) getter.invoke(element);
                    if (value != null)
                    {
                        value.setText(text);
                        return;
                    }
                }
                catch (ReflectiveOperationException | RuntimeException e)
                {
                    // Not a text with a getter: the next one
                }
            }
        }
    }

    /**
     * Writes the text in the middle text of a link (the label of a state transition)
     */
    private void setEdgeText(IEdge edge, String text)
    {
        for (String getter : List.of("getMiddleLabel", "getLabel"))
        {
            try
            {
                Object value = edge.getClass().getMethod(getter).invoke(edge);
                if (value instanceof MultiLineString)
                {
                    ((MultiLineString) value).setText(text);
                    return;
                }
            }
            catch (ReflectiveOperationException | RuntimeException e)
            {
                // Not this one
            }
        }
    }

    private boolean isCommon(INode node)
    {
        for (Class<?> common : AbstractGraph.COMMON_NODE_CLASSES)
        {
            if (common.isInstance(node))
            {
                return true;
            }
        }
        return false;
    }

    private String nameOf(Object prototype)
    {
        String name = null;
        if (prototype instanceof INode)
        {
            name = ((INode) prototype).getToolTip();
        }
        else if (prototype instanceof IEdge)
        {
            name = ((IEdge) prototype).getToolTip();
        }
        if (name == null || name.isBlank())
        {
            return prototype.getClass().getSimpleName();
        }
        return name.replaceAll("<[^>]*>", "").trim();
    }

    private String withoutOrder(String name)
    {
        return ORDER_PREFIX.matcher(name).replaceFirst("");
    }

    private String getTag(Class<?> type)
    {
        String name = type.getSimpleName();
        return Character.toLowerCase(name.charAt(0)) + name.substring(1);
    }

    private List<IDiagramPlugin> getPlugins()
    {
        if (this.plugins == null)
        {
            List<IDiagramPlugin> found = new ArrayList<IDiagramPlugin>();
            for (IDiagramPlugin plugin : ServiceLoader.load(IDiagramPlugin.class, DiagramCatalog.class.getClassLoader()))
            {
                found.add(plugin);
            }
            found.sort((a, b) -> sortKey(a).compareTo(sortKey(b)));
            this.plugins = found;
        }
        return this.plugins;
    }

    private String sortKey(IDiagramPlugin plugin)
    {
        return (String.join("/", plugin.getPath()) + "/" + plugin.getName()).toLowerCase(Locale.ROOT);
    }

    private DiagramFiles getDiagramFiles()
    {
        return this.diagramFiles;
    }

    /** The XML of a sample and the names of its links, in their order */
    private record Sample(String xml, List<String> edgeNames, boolean isOverlapping)
    {
    }
}
