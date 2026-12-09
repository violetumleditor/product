package com.horstmann.violet.framework.shape;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * A shape read from its ASCII drawing in a library file: contour, inner lines, text zones, fixed labels, pins and handles, in
 * character cells. {@link ShapeGeometry} places them at a given size.
 * <p>
 * The drawing: {@code - | / \} lines, {@code +} sharp corner, {@code . '} rounded corner, {@code ( )} curve through the point
 * (with "smoothing: yes", a closed line whose corners are all soft is a smooth curve: circles, ellipses), {@code *} pin;
 * {@code [ name ]} a text zone ({@code [<name]} left, {@code [name>]} right, empty brackets below continue a zone); a zone outside
 * the drawing (above, below, beside) is drawn outside the node at the size of its text; {@code "text"} a fixed label. Fills:
 * {@code @} fills the area around it with the line color, {@code %} with a medium tint, {@code :} with a light tint; {@code #}
 * fills its own cell (bars, plates), {@code o} is a dot; {@code > < ^ v} end a line with an arrow head; an {@code O} inside a
 * closed line makes it the ellipse within its bounds (circles of any size), an {@code N} the cloud of circle arcs within its bounds; {@code ,} draws nothing but widens the drawing (to put
 * the pins on the grid of the diagram). An optional ruler line {@code ~ ...} above the drawing gives each column
 * a mode ({@code .} stretches, between two {@code =} keeps its size, a letter follows a handle), the first column of each line
 * then being the ruler of the rows.
 * </p>
 * <p>
 * Properties, before the drawing: {@code size: 120 x 60}, {@code step}, {@code background: yes}, {@code texts: upright},
 * {@code smoothing: yes}, {@code radius}, {@code handle a: 5%..45%}, {@code links: pins|contour}, {@code color: links}. The name
 * of the shape is given in each language, {@code name_en: Rounded rectangle}, {@code name_fr: Rectangle arrondi},
 * {@code name_de: Abgerundetes Rechteck}, a fixed label likewise ({@code label_fr "Cancel": Annuler}); the one of the language
 * of the user interface is shown, else the English one. The libraries are written in English; the copies of the shapes that
 * older diagrams keep were written in French ("taille", "fond: oui", zone "nom"), still read.
 * </p>
 */
public class ShapeDefinition
{
    /** Kind of a vertex of the contour or of an inner line */
    public enum VertexKind
    {
        SHARP, ROUND, SMOOTH
    }

    /** A turning point of a line, in cells */
    public record Vertex(int column, int row, VertexKind kind)
    {
    }

    /** An inner line, from one vertex to the next */
    public record Chain(List<Vertex> vertices, boolean closed)
    {
    }

    /**
     * A text zone, from its opening to its closing bracket
     *
     * @param side INSIDE, or where it lies outside the drawing: ABOVE, BELOW, LEFT_SIDE, RIGHT_SIDE
     */
    public record Zone(String name, int justification, int firstColumn, int lastColumn, int firstRow, int lastRow, int side)
    {
        public boolean isOutside()
        {
            return this.side != INSIDE;
        }
    }

    /** How an area is filled */
    public enum FillKind
    {
        /** with the line color ( @ ) */
        SOLID,
        /** with a medium tint of the line color ( % ) */
        MEDIUM,
        /** with a light tint of the line color ( : ) */
        LIGHT
    }

    /**
     * An area filled: the line around a fill character, without the closed lines lying inside it
     */
    public record Fill(List<Vertex> polygon, List<List<Vertex>> holes, FillKind kind)
    {
    }

    /** An arrow head at the end of a line, pointing toward (dx, dy) */
    public record Arrow(int column, int row, int dx, int dy)
    {
    }

    /** A cell of the drawing: a filled cell ( # ) or a dot ( o ) */
    public record Spot(int column, int row)
    {
    }

    /** A fixed label */
    public record Label(String text, int firstColumn, int lastColumn, int row)
    {
    }

    /**
     * A pin: where links are attached
     *
     * @param dx direction outwards, -1, 0 or 1
     * @param dy direction outwards, -1, 0 or 1
     * @param name the label touching it, or null
     * @param role the label touching the other end of its leg, or null
     */
    public record Pin(int column, int row, int dx, int dy, String name, String role)
    {
    }

    /**
     * A handle: a column (axis x) or row (axis y) of the drawing that follows it
     *
     * @param indexes one, or two that move as mirrors
     * @param defaultValue position at creation, as a fraction of the size
     * @param min lowest fraction allowed
     * @param max highest fraction allowed
     * @param at row (axis x) or column (axis y) where the handle is drawn
     */
    public record Guide(char letter, boolean horizontal, List<Integer> indexes, double defaultValue, double min, double max,
            int at)
    {
        public boolean isMirrored()
        {
            return this.indexes.size() > 1;
        }
    }

    /** Justifications, as in MultiLineString */
    public static final int LEFT = 0;
    public static final int CENTER = 1;
    public static final int RIGHT = 2;

    /** Sides of a text zone */
    public static final int INSIDE = 0;
    public static final int ABOVE = 1;
    public static final int BELOW = 2;
    public static final int LEFT_SIDE = 3;
    public static final int RIGHT_SIDE = 4;

    private static final String FILL_CHARACTERS = "@%:";

    private static final String VERTEX_CHARACTERS = "+.'()*";
    private static final String CONTOUR_CHARACTERS = "-|/\\+.'()*<>^v";
    /** The keys of the properties as the libraries were first written, in French */
    private static final Map<String, String> FRENCH_KEYS = Map.of("taille", "size", "pas", "step", "fond", "background", "textes",
            "texts", "lissage", "smoothing", "arrondi", "radius", "liens", "links", "couleur", "color", "bibliotheque", "library");
    private static final int[][] DIRECTIONS = { { 0, -1 }, { 1, -1 }, { 1, 0 }, { 1, 1 }, { 0, 1 }, { -1, 1 }, { -1, 0 }, { -1, -1 } };
    private static final Pattern ZONE_OR_LABEL = Pattern.compile("\\[([<>]?)([^\\]\\[]*?)([<>]?)\\]|\"([^\"]*)\"");
    /** A property line: a key of words, maybe ending with a quoted label (the translation of a label: label_fr "Cancel": Annuler) */
    private static final Pattern PROPERTY = Pattern.compile("^([A-Za-zÀ-ÿ][A-Za-zÀ-ÿ0-9 '_]*?(?:\\s*\"[^\"]*\")?)\\s*:\\s*(.*)$");
    private static final Pattern SIZE = Pattern.compile("(\\d+(?:[.,]\\d+)?)\\s*[x×]\\s*(\\d+(?:[.,]\\d+)?)", Pattern.CASE_INSENSITIVE);
    private static final Pattern NUMBER = Pattern.compile("(\\d+(?:[.,]\\d+)?)");
    private static final Pattern LIMITS = Pattern.compile("(\\d+)\\s*%?\\s*\\.\\.\\s*(\\d+)");

    /**
     * Reads a shape
     *
     * @param name of the shape, from its "=== name ===" line
     * @param lines the lines of its block, properties then drawing
     * @param defaults properties of the head of the library file, keys normalized
     * @param source the shape as a library of one shape, which the diagram copies
     */
    public ShapeDefinition(String name, List<String> lines, Map<String, String> defaults, String source)
    {
        this.name = name;
        this.source = source;
        this.properties.putAll(defaults);
        int i = 0;
        while (i < lines.size())
        {
            String line = lines.get(i);
            if (line.trim().isEmpty() || line.trim().startsWith("#"))
            {
                i++;
                continue;
            }
            Matcher m = PROPERTY.matcher(line);
            if (!m.matches() || line.trim().startsWith(VectorDrawing.FIGURE_KEYWORD + " "))
            {
                break;
            }
            this.properties.put(toPropertyKey(m.group(1)), m.group(2).trim());
            i++;
        }
        List<String> art = new ArrayList<String>(lines.subList(i, lines.size()));
        while (!art.isEmpty() && art.get(art.size() - 1).trim().isEmpty())
        {
            art.remove(art.size() - 1);
        }
        if (isYes("vector"))
        {
            parseVectorDrawing(art);
            return;
        }
        parseDrawing(art);
    }

    /**
     * Reads a drawing of vector paths ("vector: yes", see {@link VectorDrawing}): its only text zone is below the shape, inside
     * it with "text: inside", none with "text: none"
     */
    private void parseVectorDrawing(List<String> art)
    {
        this.vector = VectorDrawing.parse(art, this.errors);
        String text = normalizeKey(this.properties.getOrDefault("text", "below"));
        if (!text.startsWith("none"))
        {
            this.zones.add(new Zone("text", CENTER, 0, 0, 0, 0, text.startsWith("inside") ? INSIDE : BELOW));
        }
        readSize();
    }

    /**
     * @return true for a shape drawn by vector paths ("vector: yes") instead of an ASCII drawing
     */
    public boolean isVector()
    {
        return this.vector != null;
    }

    /**
     * @return the vector paths of the shape, null for a shape drawn in ASCII
     */
    public VectorDrawing getVectorDrawing()
    {
        return this.vector;
    }

    /**
     * @return the key in lower case, without accents nor extra spaces ("Poignée a" gives "poignee a")
     */
    public static String normalizeKey(String key)
    {
        return Normalizer.normalize(key, Normalizer.Form.NFD).replaceAll("\\p{M}", "").toLowerCase().replaceAll("\\s+", " ").trim();
    }

    /**
     * @return the key of a property, normalized, in English: the copies of the shapes older diagrams keep were written with
     *         French keys ("taille" gives "size", "Poignée a" gives "handle a")
     */
    public static String toPropertyKey(String key)
    {
        String normalized = normalizeKey(key);
        if (normalized.startsWith("poignee "))
        {
            return "handle " + normalized.substring("poignee ".length());
        }
        return FRENCH_KEYS.getOrDefault(normalized, normalized);
    }

    private void parseDrawing(List<String> art)
    {
        if (!art.isEmpty() && art.get(0).startsWith("~"))
        {
            this.columnRuler = art.get(0).length() > 2 ? art.get(0).substring(2) : "";
            StringBuilder rowRuler = new StringBuilder();
            for (String line : art.subList(1, art.size()))
            {
                rowRuler.append(line.isEmpty() ? ' ' : line.charAt(0));
                this.rows.add(line.length() > 2 ? line.substring(2) : "");
            }
            this.rowRuler = rowRuler.toString();
        }
        else
        {
            this.rows.addAll(art);
            this.rowRuler = " ".repeat(art.size());
        }
        Set<Long> masked = readZonesAndLabels();
        buildGraph(masked);
        if (this.cells.isEmpty())
        {
            for (Cell aCell : this.allCells.values())
            {
                if (aCell.character == '*')
                {
                    // A shape reduced to a pin: a junction point
                    this.point = true;
                    this.firstColumn = this.lastColumn = aCell.column;
                    this.firstRow = this.lastRow = aCell.row;
                    this.pins.add(new Pin(aCell.column, aCell.row, 0, 0, null, null));
                    readSize();
                    return;
                }
            }
            this.errors.add("no contour");
            readSize();
            return;
        }
        traceContour();
        traceInnerLines();
        computeExtents();
        placeZones();
        readFills();
        readEllipses();
        readArrows();
        readPins();
        readGuides();
        readSize();
    }

    private Set<Long> readZonesAndLabels()
    {
        Set<Long> masked = new HashSet<Long>();
        for (int r = 0; r < this.rows.size(); r++)
        {
            Matcher m = ZONE_OR_LABEL.matcher(this.rows.get(r));
            while (m.find())
            {
                int c1 = m.start();
                int c2 = m.end() - 1;
                for (int c = c1; c <= c2; c++)
                {
                    masked.add(key(r, c));
                }
                if (m.group(4) != null)
                {
                    this.labels.add(new Label(m.group(4), c1, c2, r));
                    continue;
                }
                String zoneName = m.group(2).trim();
                int justification = "<".equals(m.group(1)) ? LEFT : (">".equals(m.group(3)) ? RIGHT : CENTER);
                if (zoneName.isEmpty() && extendZoneAbove(r, c1, c2))
                {
                    continue;
                }
                this.zones.add(new Zone(zoneName, justification, c1, c2, r, r, INSIDE));
            }
        }
        // The zone "name" is the main text, typed on the node; else the first one
        for (int i = 1; i < this.zones.size(); i++)
        {
            if (isMainZoneName(this.zones.get(i).name()))
            {
                this.zones.add(0, this.zones.remove(i));
                break;
            }
        }
        nameUnnamedZones();
        return masked;
    }

    /**
     * @return true for the name of the main zone: "name", or "nom" in the copies of the shapes older diagrams keep
     */
    private boolean isMainZoneName(String zoneName)
    {
        String key = normalizeKey(zoneName);
        return key.equals("name") || key.equals("nom");
    }

    /**
     * Empty brackets (no room for a name) are the main text "name" when first and no zone has that name, else "text2", "text3"...
     */
    private void nameUnnamedZones()
    {
        boolean mainNamed = this.zones.stream().anyMatch(z -> isMainZoneName(z.name()));
        for (int i = 0; i < this.zones.size(); i++)
        {
            Zone z = this.zones.get(i);
            if (z.name().isEmpty())
            {
                String zoneName = i == 0 && !mainNamed ? "name" : "text" + (i + 1);
                this.zones.set(i, new Zone(zoneName, z.justification(), z.firstColumn(), z.lastColumn(), z.firstRow(), z.lastRow(),
                        z.side()));
            }
        }
    }

    private boolean extendZoneAbove(int row, int c1, int c2)
    {
        for (int i = 0; i < this.zones.size(); i++)
        {
            Zone z = this.zones.get(i);
            if (z.lastRow() == row - 1 && z.firstColumn() == c1 && z.lastColumn() == c2)
            {
                this.zones.set(i, new Zone(z.name(), z.justification(), c1, c2, z.firstRow(), row, INSIDE));
                return true;
            }
        }
        return false;
    }

    private void buildGraph(Set<Long> masked)
    {
        for (int r = 0; r < this.rows.size(); r++)
        {
            String row = this.rows.get(r);
            for (int c = 0; c < row.length(); c++)
            {
                char ch = row.charAt(c);
                if (masked.contains(key(r, c)))
                {
                    continue;
                }
                if (CONTOUR_CHARACTERS.indexOf(ch) >= 0)
                {
                    this.allCells.put(key(r, c), new Cell(c, r, ch));
                }
                else if (ch == '#')
                {
                    this.blocks.add(new Spot(c, r));
                }
                else if (ch == 'o')
                {
                    this.dots.add(new Spot(c, r));
                }
                else if (FILL_CHARACTERS.indexOf(ch) >= 0)
                {
                    this.fillMarkers.add(new Cell(c, r, ch));
                }
                else if (ch == 'O')
                {
                    this.ellipseMarkers.add(new Cell(c, r, ch));
                }
                else if (ch == 'N')
                {
                    this.cloudMarkers.add(new Cell(c, r, ch));
                }
                else if (ch == ',')
                {
                    this.paddings.add(new Spot(c, r));
                }
            }
        }
        for (Cell aCell : this.allCells.values())
        {
            for (int d = 0; d < DIRECTIONS.length; d++)
            {
                Cell neighbor = this.allCells.get(key(aCell.row + DIRECTIONS[d][1], aCell.column + DIRECTIONS[d][0]));
                if (neighbor != null && accepts(aCell.character, d) && accepts(neighbor.character, (d + 4) % 8))
                {
                    aCell.neighbors.add(neighbor);
                }
            }
        }
        for (Cell aCell : this.allCells.values())
        {
            if (!aCell.neighbors.isEmpty())
            {
                this.cells.add(aCell);
            }
        }
        this.cells.sort((a, b) -> a.row != b.row ? Integer.compare(a.row, b.row) : Integer.compare(a.column, b.column));
    }

    /**
     * @param direction index in DIRECTIONS: 0 = N, then clockwise
     */
    private boolean accepts(char ch, int direction)
    {
        if (VERTEX_CHARACTERS.indexOf(ch) >= 0)
        {
            return true;
        }
        switch (ch)
        {
        case '-':
            return direction == 2 || direction == 6;
        case '|':
            return direction == 0 || direction == 4;
        case '/':
            return direction == 1 || direction == 5;
        case '\\':
            return direction == 3 || direction == 7;
        case '>':
            return direction >= 5 && direction <= 7;
        case '<':
            return direction >= 1 && direction <= 3;
        case '^':
            return direction >= 3 && direction <= 5;
        case 'v':
            return direction == 7 || direction == 0 || direction == 1;
        default:
            return false;
        }
    }

    /**
     * The outer contour: around the largest closed figure of the drawing (antennas or waves above an icon are not its contour),
     * from its topmost, leftmost cell, always turning as much as possible to the left
     */
    private void traceContour()
    {
        List<Cell> bestPath = null;
        Set<String> bestEdges = null;
        boolean bestClosed = false;
        double bestArea = -1;
        Set<Cell> seen = new HashSet<Cell>();
        for (Cell start : this.cells)
        {
            if (seen.contains(start))
            {
                continue;
            }
            // The cells are sorted: the first one not seen is the topmost, leftmost of its figure
            List<Cell> pending = new ArrayList<Cell>();
            pending.add(start);
            seen.add(start);
            while (!pending.isEmpty())
            {
                for (Cell aNeighbor : pending.remove(pending.size() - 1).neighbors)
                {
                    if (seen.add(aNeighbor))
                    {
                        pending.add(aNeighbor);
                    }
                }
            }
            List<Cell> path = new ArrayList<Cell>();
            Set<String> edges = new HashSet<String>();
            boolean closed = walkContour(start, path, edges) && removeSpikes(path, edges);
            double pathArea = closed ? Math.abs(area(path)) : 0;
            if (bestPath == null || (closed && (!bestClosed || pathArea > bestArea)))
            {
                bestPath = path;
                bestEdges = edges;
                bestClosed = closed;
                bestArea = pathArea;
            }
        }
        if (!bestClosed)
        {
            // Only lines (a coil, a ground): no contour, every line is drawn as such
            return;
        }
        this.outerEdges.addAll(bestEdges);
        this.contour.addAll(toVertices(bestPath));
    }

    /**
     * Takes the lines going out of the figure and back (legs, antennas) out of its contour: they stay inner lines
     *
     * @param path the cells around the figure, changed
     * @param edges the edges of the contour, changed
     * @return true if a closed contour is left
     */
    private boolean removeSpikes(List<Cell> path, Set<String> edges)
    {
        boolean changed = true;
        while (changed && path.size() > 2)
        {
            changed = false;
            int n = path.size();
            for (int i = 0; i < n; i++)
            {
                Cell before = path.get((i - 1 + n) % n);
                Cell after = path.get((i + 1) % n);
                if (before == after)
                {
                    // ..., before, tip, before, ...: the tip and one of both visits go
                    int tip = i;
                    int again = (i + 1) % n;
                    path.remove(Math.max(tip, again));
                    path.remove(Math.min(tip, again));
                    changed = true;
                    break;
                }
            }
        }
        edges.clear();
        for (int i = 0; i < path.size(); i++)
        {
            edges.add(edgeKey(path.get(i), path.get((i + 1) % path.size())));
        }
        return path.size() > 2;
    }

    /**
     * @return true if the walk around the figure came back to its start
     */
    private boolean walkContour(Cell start, List<Cell> path, Set<String> edges)
    {
        path.add(start);
        Cell current = start;
        Cell previous = null;
        int hx = 1;
        int hy = 0;
        for (int guard = 0; guard < this.cells.size() * 4 + 8; guard++)
        {
            Cell best = null;
            double bestAngle = Double.MAX_VALUE;
            for (Cell aNeighbor : current.neighbors)
            {
                int vx = aNeighbor.column - current.column;
                int vy = aNeighbor.row - current.row;
                double angle = aNeighbor == previous ? 10 : Math.atan2(hx * vy - hy * vx, hx * vx + hy * vy);
                if (angle < bestAngle)
                {
                    bestAngle = angle;
                    best = aNeighbor;
                }
            }
            edges.add(edgeKey(current, best));
            hx = best.column - current.column;
            hy = best.row - current.row;
            previous = current;
            current = best;
            if (current == start)
            {
                return true;
            }
            path.add(current);
        }
        return false;
    }

    /**
     * @param loop the cells of a closed line, in order, the first not repeated at the end
     * @return its turning points
     */
    private List<Vertex> toVertices(List<Cell> loop)
    {
        List<Vertex> vertices = new ArrayList<Vertex>();
        int n = loop.size();
        for (int k = 0; k < n; k++)
        {
            Cell p = loop.get(k);
            Cell a = loop.get((k - 1 + n) % n);
            Cell b = loop.get((k + 1) % n);
            if (p.column - a.column == b.column - p.column && p.row - a.row == b.row - p.row)
            {
                continue;
            }
            vertices.add(new Vertex(p.column, p.row, kindOf(p.character)));
        }
        return vertices;
    }

    private VertexKind kindOf(char ch)
    {
        return ch == '.' || ch == '\'' ? VertexKind.ROUND : (ch == '(' || ch == ')' ? VertexKind.SMOOTH : VertexKind.SHARP);
    }

    /**
     * The lines that are not on the outer contour, chained from one end (or junction) to the next
     */
    private void traceInnerLines()
    {
        Map<Cell, List<Cell>> adjacency = new LinkedHashMap<Cell, List<Cell>>();
        for (Cell a : this.cells)
        {
            for (Cell b : a.neighbors)
            {
                if (!this.outerEdges.contains(edgeKey(a, b)))
                {
                    adjacency.computeIfAbsent(a, k -> new ArrayList<Cell>()).add(b);
                }
            }
        }
        Set<String> used = new HashSet<String>();
        List<List<Cell>> chains = new ArrayList<List<Cell>>();
        for (Map.Entry<Cell, List<Cell>> anEntry : adjacency.entrySet())
        {
            if (anEntry.getValue().size() != 2)
            {
                for (Cell b : anEntry.getValue())
                {
                    if (!used.contains(edgeKey(anEntry.getKey(), b)))
                    {
                        chains.add(walkChain(anEntry.getKey(), b, adjacency, used));
                    }
                }
            }
        }
        for (Map.Entry<Cell, List<Cell>> anEntry : adjacency.entrySet())
        {
            for (Cell b : anEntry.getValue())
            {
                if (!used.contains(edgeKey(anEntry.getKey(), b)))
                {
                    chains.add(walkChain(anEntry.getKey(), b, adjacency, used));
                }
            }
        }
        for (List<Cell> chain : chains)
        {
            if (chain.size() > 3 && chain.get(0) == chain.get(chain.size() - 1))
            {
                // A loop: its corners are found all around, the start being a cell like the others
                List<Cell> loop = chain.subList(0, chain.size() - 1);
                this.innerLines.add(new Chain(toVertices(loop), true));
                continue;
            }
            List<Vertex> vertices = new ArrayList<Vertex>();
            for (int k = 0; k < chain.size(); k++)
            {
                Cell p = chain.get(k);
                boolean isEnd = k == 0 || k == chain.size() - 1;
                if (!isEnd)
                {
                    Cell a = chain.get(k - 1);
                    Cell b = chain.get(k + 1);
                    if (p.column - a.column == b.column - p.column && p.row - a.row == b.row - p.row)
                    {
                        continue;
                    }
                }
                vertices.add(new Vertex(p.column, p.row, isEnd ? VertexKind.SHARP : kindOf(p.character)));
            }
            this.innerLines.add(new Chain(vertices, false));
        }
    }

    private List<Cell> walkChain(Cell from, Cell next, Map<Cell, List<Cell>> adjacency, Set<String> used)
    {
        List<Cell> chain = new ArrayList<Cell>();
        chain.add(from);
        Cell p = from;
        Cell q = next;
        while (true)
        {
            used.add(edgeKey(p, q));
            chain.add(q);
            List<Cell> around = adjacency.getOrDefault(q, Collections.<Cell> emptyList());
            Cell following = null;
            for (Cell x : around)
            {
                if (!used.contains(edgeKey(q, x)))
                {
                    following = x;
                    break;
                }
            }
            if (around.size() != 2 || following == null)
            {
                break;
            }
            p = q;
            q = following;
        }
        return chain;
    }

    private void computeExtents()
    {
        this.firstColumn = Integer.MAX_VALUE;
        this.firstRow = Integer.MAX_VALUE;
        this.lastColumn = Integer.MIN_VALUE;
        this.lastRow = Integer.MIN_VALUE;
        for (Cell aCell : this.cells)
        {
            extend(aCell.column, aCell.column, aCell.row, aCell.row);
        }
        for (Spot aSpot : this.blocks)
        {
            extend(aSpot.column(), aSpot.column(), aSpot.row(), aSpot.row());
        }
        for (Spot aSpot : this.dots)
        {
            extend(aSpot.column(), aSpot.column(), aSpot.row(), aSpot.row());
        }
        for (Spot aSpot : this.paddings)
        {
            extend(aSpot.column(), aSpot.column(), aSpot.row(), aSpot.row());
        }
        for (Label l : this.labels)
        {
            extend(l.firstColumn(), l.lastColumn(), l.row(), l.row());
        }
    }

    /**
     * The zones outside the drawing (above, below, beside) are drawn outside the node, at the size of their text
     */
    private void placeZones()
    {
        for (int i = 0; i < this.zones.size(); i++)
        {
            Zone z = this.zones.get(i);
            int side = INSIDE;
            if (z.lastRow() < this.firstRow)
            {
                side = ABOVE;
            }
            else if (z.firstRow() > this.lastRow)
            {
                side = BELOW;
            }
            else if (z.lastColumn() < this.firstColumn)
            {
                side = LEFT_SIDE;
            }
            else if (z.firstColumn() > this.lastColumn)
            {
                side = RIGHT_SIDE;
            }
            this.zones.set(i, new Zone(z.name(), z.justification(), z.firstColumn(), z.lastColumn(), z.firstRow(), z.lastRow(), side));
        }
    }

    /**
     * The closed lines marked with an O inside them, drawn as ellipses
     */
    private void readEllipses()
    {
        // The loops: the contour and the closed inner lines; lines may cross them inside (a globe and its meridians)
        List<List<Vertex>> loops = new ArrayList<List<Vertex>>();
        if (!this.contour.isEmpty())
        {
            loops.add(this.contour);
        }
        for (Chain aChain : this.innerLines)
        {
            if (aChain.closed())
            {
                loops.add(aChain.vertices());
            }
        }
        markLoops(loops, this.ellipseMarkers, this.ellipses);
        markLoops(loops, this.cloudMarkers, this.clouds);
    }

    /**
     * Adds to the marked loops the smallest loop around each marker
     */
    private void markLoops(List<List<Vertex>> loops, List<Cell> markers, List<Set<Vertex>> marked)
    {
        for (Cell aMarker : markers)
        {
            List<Vertex> best = null;
            double bestArea = Double.MAX_VALUE;
            for (List<Vertex> aLoop : loops)
            {
                java.awt.geom.Path2D path = toVertexPath(aLoop);
                double loopArea = path.getBounds2D().getWidth() * path.getBounds2D().getHeight();
                if (path.contains(aMarker.column, aMarker.row) && loopArea < bestArea)
                {
                    best = aLoop;
                    bestArea = loopArea;
                }
            }
            if (best != null)
            {
                marked.add(new HashSet<Vertex>(best));
            }
        }
    }

    private java.awt.geom.Path2D toVertexPath(List<Vertex> vertices)
    {
        java.awt.geom.Path2D.Double path = new java.awt.geom.Path2D.Double();
        for (int i = 0; i < vertices.size(); i++)
        {
            if (i == 0)
            {
                path.moveTo(vertices.get(i).column(), vertices.get(i).row());
            }
            else
            {
                path.lineTo(vertices.get(i).column(), vertices.get(i).row());
            }
        }
        path.closePath();
        return path;
    }

    /**
     * @return true if this closed line is drawn as the ellipse within its bounds (an O lies inside it)
     */
    public boolean isEllipse(List<Vertex> loop)
    {
        return !this.ellipses.isEmpty() && this.ellipses.contains(new HashSet<Vertex>(loop));
    }

    /**
     * @return true if this closed line is drawn as a cloud of circle arcs within its bounds (an N lies inside it)
     */
    public boolean isCloud(List<Vertex> loop)
    {
        return !this.clouds.isEmpty() && this.clouds.contains(new HashSet<Vertex>(loop));
    }

    /**
     * The arrow heads: {@code > < ^ v} at the end of a line
     */
    private void readArrows()
    {
        for (Cell aCell : this.cells)
        {
            if ("^>v<".indexOf(aCell.character) >= 0)
            {
                // Pointing on along its line: away from the cell it ends
                Cell from = aCell.neighbors.get(0);
                this.arrows.add(new Arrow(aCell.column, aCell.row, aCell.column - from.column, aCell.row - from.row));
            }
        }
    }

    /**
     * The areas around the fill characters: the smallest line around each one, without the closed lines lying inside it
     */
    private void readFills()
    {
        Set<String> done = new HashSet<String>();
        List<Fill> found = new ArrayList<Fill>();
        List<Double> areas = new ArrayList<Double>();
        for (Cell aMarker : this.fillMarkers)
        {
            List<Cell> face = findFace(aMarker.column, aMarker.row);
            if (face == null)
            {
                continue;
            }
            List<Vertex> polygon = toVertices(face);
            String faceKey = faceKey(face) + aMarker.character;
            if (!done.add(faceKey))
            {
                continue;
            }
            List<List<Vertex>> holes = new ArrayList<List<Vertex>>();
            java.awt.geom.Path2D outer = toPath(face);
            for (Chain aChain : this.innerLines)
            {
                if (aChain.closed() && !samePolygon(aChain.vertices(), polygon) && isInside(aChain.vertices(), outer))
                {
                    holes.add(aChain.vertices());
                }
            }
            FillKind kind = aMarker.character == '@' ? FillKind.SOLID : (aMarker.character == '%' ? FillKind.MEDIUM : FillKind.LIGHT);
            found.add(new Fill(polygon, holes, kind));
            areas.add(Math.abs(area(face)));
        }
        // The largest first, so that the smaller ones are filled upon them
        List<Integer> order = new ArrayList<Integer>();
        for (int i = 0; i < found.size(); i++)
        {
            order.add(i);
        }
        order.sort((a, b) -> Double.compare(areas.get(b), areas.get(a)));
        for (int i : order)
        {
            this.fills.add(found.get(i));
        }
    }

    /**
     * @return the cells of the smallest line going around the point, in order; null if none does
     */
    private List<Cell> findFace(int column, int row)
    {
        // Each line crossed by a ray going right from the point (a little below its middle, so it never runs along a line) may
        // bound its area: the smallest figure going round the point wins, the lines lying inside it (holes) being left aside
        double y0 = row + 0.1;
        List<Cell> best = null;
        double bestArea = Double.MAX_VALUE;
        for (Cell a : this.cells)
        {
            for (Cell b : a.neighbors)
            {
                if ((a.row - y0) * (b.row - y0) >= 0 || a.row > b.row)
                {
                    continue;
                }
                double x = a.column + (y0 - a.row) * (b.column - a.column) / (double) (b.row - a.row);
                if (x <= column)
                {
                    continue;
                }
                for (int orientation = 0; orientation < 2; orientation++)
                {
                    for (int sense = -1; sense <= 1; sense += 2)
                    {
                        List<Cell> face = orientation == 0 ? walkFace(a, b, sense) : walkFace(b, a, sense);
                        if (face == null)
                        {
                            continue;
                        }
                        double faceArea = Math.abs(area(face));
                        if (faceArea > 0 && faceArea < bestArea && toPath(face).contains(column, row))
                        {
                            best = face;
                            bestArea = faceArea;
                        }
                    }
                }
            }
        }
        return best;
    }

    /**
     * @param sense 1 to always turn as much as possible clockwise, -1 counterclockwise
     * @return the cells met going round from the edge (from, to), back to it; null if it never comes back
     */
    private List<Cell> walkFace(Cell from, Cell to, int sense)
    {
        List<Cell> face = new ArrayList<Cell>();
        Cell a = from;
        Cell b = to;
        int limit = this.cells.size() * 8 + 16;
        for (int step = 0; step < limit; step++)
        {
            face.add(a);
            Cell next = null;
            double bestAngle = Double.MAX_VALUE;
            double backX = a.column - b.column;
            double backY = a.row - b.row;
            for (Cell c : b.neighbors)
            {
                double vx = c.column - b.column;
                double vy = c.row - b.row;
                double angle = Math.atan2(backX * vy - backY * vx, backX * vx + backY * vy) * sense;
                if (angle <= 0)
                {
                    angle += 2 * Math.PI;
                }
                if (c == a)
                {
                    angle = 4 * Math.PI; // back only at a dead end
                }
                if (angle < bestAngle)
                {
                    bestAngle = angle;
                    next = c;
                }
            }
            if (next == null)
            {
                return null;
            }
            a = b;
            b = next;
            if (a == from && b == to)
            {
                return face;
            }
        }
        return null;
    }

    private String faceKey(List<Cell> face)
    {
        List<Long> keys = new ArrayList<Long>();
        for (Cell aCell : face)
        {
            keys.add(key(aCell.row, aCell.column));
        }
        Collections.sort(keys);
        return keys.toString();
    }

    private java.awt.geom.Path2D toPath(List<Cell> face)
    {
        java.awt.geom.Path2D.Double path = new java.awt.geom.Path2D.Double();
        for (int i = 0; i < face.size(); i++)
        {
            if (i == 0)
            {
                path.moveTo(face.get(i).column, face.get(i).row);
            }
            else
            {
                path.lineTo(face.get(i).column, face.get(i).row);
            }
        }
        path.closePath();
        return path;
    }

    private double area(List<Cell> face)
    {
        double sum = 0;
        for (int i = 0; i < face.size(); i++)
        {
            Cell p = face.get(i);
            Cell q = face.get((i + 1) % face.size());
            sum += p.column * q.row - q.column * p.row;
        }
        return sum / 2;
    }

    private boolean samePolygon(List<Vertex> a, List<Vertex> b)
    {
        return new HashSet<Vertex>(a).equals(new HashSet<Vertex>(b));
    }

    /**
     * @return true if every vertex lies strictly inside the path
     */
    private boolean isInside(List<Vertex> vertices, java.awt.geom.Path2D path)
    {
        for (Vertex v : vertices)
        {
            if (!path.contains(v.column(), v.row()) || isOnPath(v, path))
            {
                return false;
            }
        }
        return !vertices.isEmpty();
    }

    /**
     * @return true if the vertex lies on the path (a vertex shared with the outer line is not inside it)
     */
    private boolean isOnPath(Vertex v, java.awt.geom.Path2D path)
    {
        return !path.contains(v.column() - 0.3, v.row() - 0.3) || !path.contains(v.column() + 0.3, v.row() + 0.3)
                || !path.contains(v.column() - 0.3, v.row() + 0.3) || !path.contains(v.column() + 0.3, v.row() - 0.3);
    }

    private void extend(int c1, int c2, int r1, int r2)
    {
        this.firstColumn = Math.min(this.firstColumn, c1);
        this.lastColumn = Math.max(this.lastColumn, c2);
        this.firstRow = Math.min(this.firstRow, r1);
        this.lastRow = Math.max(this.lastRow, r2);
    }

    /**
     * Pins: the * of the drawing, numbered in reading order. Each one goes outwards from the shape (the end of a leg, or across
     * its side); a label touching it names it, a label touching the other end of its leg gives its role ("8", "VCC").
     */
    private void readPins()
    {
        // Outwards = away from the middle of the contour, else of the whole drawing
        double cx = 0;
        double cy = 0;
        for (Vertex v : this.contour)
        {
            cx += v.column();
            cy += v.row();
        }
        cx /= Math.max(1, this.contour.size());
        cy /= Math.max(1, this.contour.size());
        if (this.contour.isEmpty())
        {
            cx = (this.firstColumn + this.lastColumn) / 2.0;
            cy = (this.firstRow + this.lastRow) / 2.0;
        }
        for (Cell aCell : this.cells)
        {
            if (aCell.character != '*')
            {
                continue;
            }
            int dx = 0;
            int dy = 0;
            if (aCell.neighbors.size() == 1)
            {
                dx = aCell.column - aCell.neighbors.get(0).column;
                dy = aCell.row - aCell.neighbors.get(0).row;
            }
            else if (aCell.neighbors.size() == 2)
            {
                int tx = aCell.neighbors.get(1).column - aCell.neighbors.get(0).column;
                int ty = aCell.neighbors.get(1).row - aCell.neighbors.get(0).row;
                dx = -Integer.signum(ty);
                dy = Integer.signum(tx);
                if (dx * (aCell.column - cx) + dy * (aCell.row - cy) < 0)
                {
                    dx = -dx;
                    dy = -dy;
                }
            }
            Label nameLabel = findTouchingLabel(aCell.row, aCell.column, null);
            Label roleLabel = null;
            if (aCell.neighbors.size() == 1)
            {
                Cell leg = aCell.neighbors.get(0);
                Cell from = aCell;
                for (int i = 0; i < 40 && leg.neighbors.size() == 2; i++)
                {
                    Cell next = leg.neighbors.get(0) == from ? leg.neighbors.get(1) : leg.neighbors.get(0);
                    from = leg;
                    leg = next;
                }
                roleLabel = findTouchingLabel(leg.row, leg.column, nameLabel);
            }
            this.pins.add(new Pin(aCell.column, aCell.row, Integer.signum(dx), Integer.signum(dy),
                    nameLabel == null ? null : nameLabel.text(), roleLabel == null ? null : roleLabel.text()));
        }
    }

    /**
     * @return the label touching a cell, the closest one first, the upper one on a tie; null if none
     */
    private Label findTouchingLabel(int row, int column, Label except)
    {
        Label best = null;
        int bestDistance = Integer.MAX_VALUE;
        for (Label l : this.labels)
        {
            if (l == except || Math.abs(l.row() - row) > 1 || column < l.firstColumn() - 1 || column > l.lastColumn() + 1)
            {
                continue;
            }
            int distance = Math.abs(l.row() - row) + Math.max(0, Math.max(l.firstColumn() - column, column - l.lastColumn()));
            if (distance < bestDistance || (distance == bestDistance && best != null && l.row() < best.row()))
            {
                best = l;
                bestDistance = distance;
            }
        }
        return best;
    }

    private void readGuides()
    {
        Map<Character, List<Integer>> horizontal = new LinkedHashMap<Character, List<Integer>>();
        Map<Character, List<Integer>> vertical = new LinkedHashMap<Character, List<Integer>>();
        for (int c = 0; c < this.columnRuler.length(); c++)
        {
            char ch = this.columnRuler.charAt(c);
            if (Character.isLetter(ch))
            {
                horizontal.computeIfAbsent(ch, k -> new ArrayList<Integer>()).add(c);
            }
        }
        for (int r = 0; r < this.rowRuler.length(); r++)
        {
            char ch = this.rowRuler.charAt(r);
            if (Character.isLetter(ch))
            {
                vertical.computeIfAbsent(ch, k -> new ArrayList<Integer>()).add(r);
            }
        }
        for (Map.Entry<Character, List<Integer>> anEntry : horizontal.entrySet())
        {
            addGuide(anEntry.getKey(), true, anEntry.getValue());
        }
        for (Map.Entry<Character, List<Integer>> anEntry : vertical.entrySet())
        {
            if (horizontal.containsKey(anEntry.getKey()))
            {
                this.errors.add("handle " + anEntry.getKey() + " on both rulers");
                continue;
            }
            addGuide(anEntry.getKey(), false, anEntry.getValue());
        }
    }

    private void addGuide(char letter, boolean horizontal, List<Integer> indexes)
    {
        if (indexes.size() > 2)
        {
            this.errors.add("handle " + letter + " more than twice");
        }
        List<Integer> kept = indexes.subList(0, Math.min(2, indexes.size()));
        int min = horizontal ? this.firstColumn : this.firstRow;
        int max = horizontal ? this.lastColumn : this.lastRow;
        double defaultValue = (kept.get(0) - min) / (double) Math.max(1, max - min);
        boolean mirrored = kept.size() > 1;
        double low = 0.02;
        double high = mirrored ? 0.48 : 0.98;
        Matcher m = LIMITS.matcher(this.properties.getOrDefault("handle " + normalizeKey(String.valueOf(letter)), ""));
        if (m.find())
        {
            low = Integer.parseInt(m.group(1)) / 100.0;
            high = Integer.parseInt(m.group(2)) / 100.0;
        }
        // Drawn on the first corner of its line, else its first cell, else at the edge
        int at = Integer.MAX_VALUE;
        for (Vertex v : this.contour)
        {
            if ((horizontal ? v.column() : v.row()) == kept.get(0))
            {
                at = Math.min(at, horizontal ? v.row() : v.column());
            }
        }
        if (at == Integer.MAX_VALUE)
        {
            for (Cell aCell : this.cells)
            {
                if ((horizontal ? aCell.column : aCell.row) == kept.get(0))
                {
                    at = Math.min(at, horizontal ? aCell.row : aCell.column);
                }
            }
        }
        if (at == Integer.MAX_VALUE)
        {
            at = horizontal ? this.firstRow : this.firstColumn;
        }
        this.guides.add(new Guide(letter, horizontal, List.copyOf(kept), defaultValue, low, high, at));
    }

    private void readSize()
    {
        Matcher size = SIZE.matcher(this.properties.getOrDefault("size", ""));
        if (size.find())
        {
            this.width = Double.parseDouble(size.group(1).replace(',', '.'));
            this.height = Double.parseDouble(size.group(2).replace(',', '.'));
        }
        else
        {
            this.width = Math.max(16, (this.lastColumn - this.firstColumn) * 8);
            this.height = Math.max(16, (this.lastRow - this.firstRow) * 14);
        }
        Matcher unit = SIZE.matcher(this.properties.getOrDefault("step", ""));
        if (unit.find())
        {
            this.unitX = Double.parseDouble(unit.group(1).replace(',', '.'));
            this.unitY = Double.parseDouble(unit.group(2).replace(',', '.'));
        }
    }

    private long key(int row, int column)
    {
        return ((long) row << 32) | (column & 0xffffffffL);
    }

    private String edgeKey(Cell a, Cell b)
    {
        long ka = key(a.row, a.column);
        long kb = key(b.row, b.column);
        return Math.min(ka, kb) + "-" + Math.max(ka, kb);
    }

    private boolean isYes(String propertyKey)
    {
        String value = normalizeKey(this.properties.getOrDefault(propertyKey, ""));
        return value.equals("oui") || value.equals("yes") || value.equals("true") || value.equals("ja");
    }

    /**
     * @return the name of the shape, from its "=== name ===" line: the name a diagram knows it by
     */
    public String getName()
    {
        return this.name;
    }

    /**
     * @return the name of the shape in the language of the user interface (its tool)
     */
    public String getLocalizedName()
    {
        return localize(this.properties, "name", "", this.name);
    }

    /**
     * @param text a fixed label of the shape, as drawn in the library
     * @return the label in the language of the user interface (its property label_de "text")
     */
    public String getLocalizedLabel(String text)
    {
        return localize(this.properties, "label", " \"" + text + "\"", text);
    }

    /**
     * @param properties the properties holding the translations, keys normalized
     * @param prefix what precedes the language in the key of a translation ("name" for name_de)
     * @param suffix what follows the language in the key of a translation ("", or {@code  "label"} for a label)
     * @param text the text as written in the library
     * @return its translation in the language of the user interface, else in English, else the text itself
     */
    static String localize(Map<String, String> properties, String prefix, String suffix, String text)
    {
        String translation = properties.get(normalizeKey(prefix + "_" + Locale.getDefault().getLanguage() + suffix));
        if (translation == null || translation.isEmpty())
        {
            translation = properties.get(normalizeKey(prefix + "_en" + suffix));
        }
        return translation == null || translation.isEmpty() ? text : translation;
    }

    /**
     * @return the shape as a library of one shape, self-contained: what a diagram copies
     */
    public String getSource()
    {
        return this.source;
    }

    public List<String> getErrors()
    {
        return this.errors;
    }

    /**
     * @return true if the shape can be drawn
     */
    public boolean isValid()
    {
        if (this.vector != null)
        {
            return !this.vector.getFigures().isEmpty();
        }
        return this.point || !this.contour.isEmpty() || !this.innerLines.isEmpty();
    }

    /**
     * @return true for a junction point (a shape reduced to a pin)
     */
    public boolean isPoint()
    {
        return this.point;
    }

    /**
     * @return true if the shape lies in background and carries what it surrounds (property "background: yes")
     */
    public boolean isBackground()
    {
        return isYes("background");
    }

    /**
     * @return true if its texts stay upright when the shape turns (property "texts: upright")
     */
    public boolean isUprightText()
    {
        String value = normalizeKey(this.properties.getOrDefault("texts", ""));
        return value.startsWith("upright") || value.startsWith("droit");
    }

    /**
     * @return true if the lines of the shape take the color of the links when no color was chosen (property "color: links"):
     *         components and wires of a schematic then look alike
     */
    public boolean isLinkColored()
    {
        String value = normalizeKey(this.properties.getOrDefault("color", ""));
        return value.startsWith("link") || value.startsWith("lien");
    }

    /**
     * @return true if the contour is a smooth curve through the middle of each line (property "smoothing: yes")
     */
    public boolean isSmooth()
    {
        return isYes("smoothing");
    }

    /**
     * @return true if links attach anywhere on the contour: when the drawing has no pin, or with "links: contour"
     */
    public boolean isContourLinked()
    {
        return this.pins.isEmpty() || normalizeKey(this.properties.getOrDefault("links", "")).contains("contour");
    }

    /**
     * @return the radius of the rounded corners in pixels (property "radius"), or a negative value to take it from the size of
     *         a cell
     */
    public double getCornerRadius()
    {
        Matcher m = NUMBER.matcher(this.properties.getOrDefault("radius", ""));
        return m.find() ? Double.parseDouble(m.group(1).replace(',', '.')) : -1;
    }

    /**
     * @return the areas filled, the largest first
     */
    public List<Fill> getFills()
    {
        return this.fills;
    }

    /**
     * @return the filled cells ( # )
     */
    public List<Spot> getBlocks()
    {
        return this.blocks;
    }

    /**
     * @return the dots ( o )
     */
    public List<Spot> getDots()
    {
        return this.dots;
    }

    /**
     * @return the arrow heads ( &gt; &lt; ^ v )
     */
    public List<Arrow> getArrows()
    {
        return this.arrows;
    }

    public List<Vertex> getContour()
    {
        return this.contour;
    }

    public List<Chain> getInnerLines()
    {
        return this.innerLines;
    }

    public List<Zone> getZones()
    {
        return this.zones;
    }

    public List<Label> getLabels()
    {
        return this.labels;
    }

    public List<Pin> getPins()
    {
        return this.pins;
    }

    public List<Guide> getGuides()
    {
        return this.guides;
    }

    public String getColumnRuler()
    {
        return this.columnRuler;
    }

    public String getRowRuler()
    {
        return this.rowRuler;
    }

    public int getFirstColumn()
    {
        return this.firstColumn;
    }

    public int getLastColumn()
    {
        return this.lastColumn;
    }

    public int getFirstRow()
    {
        return this.firstRow;
    }

    public int getLastRow()
    {
        return this.lastRow;
    }

    /**
     * @return width at creation
     */
    public double getWidth()
    {
        return this.width;
    }

    /**
     * @return height at creation
     */
    public double getHeight()
    {
        return this.height;
    }

    /**
     * @return width of a column of the fixed parts, or 0 to take it from the size at creation
     */
    public double getUnitX()
    {
        return this.unitX;
    }

    /**
     * @return height of a row of the fixed parts, or 0 to take it from the size at creation
     */
    public double getUnitY()
    {
        return this.unitY;
    }

    /** A character of a line of the drawing */
    private static class Cell
    {
        final int column;
        final int row;
        final char character;
        final List<Cell> neighbors = new ArrayList<Cell>();

        Cell(int column, int row, char character)
        {
            this.column = column;
            this.row = row;
            this.character = character;
        }
    }

    private final String name;
    private final String source;
    /** The vector paths of a shape not drawn in ASCII ("vector: yes"), else null */
    private VectorDrawing vector;
    private final Map<String, String> properties = new HashMap<String, String>();
    private final List<String> rows = new ArrayList<String>();
    private String columnRuler = "";
    private String rowRuler = "";
    private final Map<Long, Cell> allCells = new LinkedHashMap<Long, Cell>();
    private final List<Cell> cells = new ArrayList<Cell>();
    private final Set<String> outerEdges = new HashSet<String>();
    private final List<Vertex> contour = new ArrayList<Vertex>();
    private final List<Chain> innerLines = new ArrayList<Chain>();
    private final List<Zone> zones = new ArrayList<Zone>();
    private final List<Label> labels = new ArrayList<Label>();
    private final List<Pin> pins = new ArrayList<Pin>();
    private final List<Guide> guides = new ArrayList<Guide>();
    private final List<Cell> fillMarkers = new ArrayList<Cell>();
    private final List<Fill> fills = new ArrayList<Fill>();
    private final List<Spot> blocks = new ArrayList<Spot>();
    private final List<Spot> dots = new ArrayList<Spot>();
    private final List<Arrow> arrows = new ArrayList<Arrow>();
    private final List<Cell> ellipseMarkers = new ArrayList<Cell>();
    private final List<Spot> paddings = new ArrayList<Spot>();
    private final List<Set<Vertex>> ellipses = new ArrayList<Set<Vertex>>();

    private final List<Cell> cloudMarkers = new ArrayList<Cell>();

    private final List<Set<Vertex>> clouds = new ArrayList<Set<Vertex>>();
    private final List<String> errors = new ArrayList<String>();
    private boolean point;
    private int firstColumn;
    private int lastColumn;
    private int firstRow;
    private int lastRow;
    private double width;
    private double height;
    private double unitX;
    private double unitY;
}
