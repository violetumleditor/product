package com.horstmann.violet.mcpserver;

import java.awt.Dimension;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import javax.imageio.ImageIO;

import com.horstmann.violet.framework.file.export.FileExportService;
import com.horstmann.violet.product.diagram.abstracts.IGraph;

/**
 * The tools the server offers: their descriptions for the assistant ({@link #listTools()}) and their work
 * ({@link #call(String, Map)}). A tool that fails returns its reason as an error result, which the assistant reads and acts upon.
 */
public class DiagramTools
{
    /** Longest side of an image rendered without a given scale: assistants reduce larger ones anyway */
    private static final double DEFAULT_IMAGE_SIDE = 1600;

    /** Largest image rendered, in pixels */
    private static final double MAX_IMAGE_PIXELS = 16_000_000;

    private static final double MIN_SCALE = 0.1;

    private static final double MAX_SCALE = 4;

    /** Folder of the relative paths */
    private final Path folder;

    /** The Violet window showing diagrams, null when the server runs alone */
    private final IDiagramViewer viewer;

    private DiagramFiles diagramFiles;

    private DiagramCatalog diagramCatalog;

    private DiagramCheck diagramCheck;

    private Json json;

    /**
     * @param folder folder of the relative paths given to the tools
     * @param viewer the Violet window that shows diagrams ({@code show_diagram}), null if none
     */
    public DiagramTools(Path folder, IDiagramViewer viewer)
    {
        this.folder = folder;
        this.viewer = viewer;
    }

    /**
     * @return the description of every tool, as {@code tools/list} returns them
     */
    public List<Map<String, Object>> listTools()
    {
        List<Map<String, Object>> tools = new ArrayList<Map<String, Object>>();
        tools.add(tool("list_diagram_types", "List diagram types",
                "Lists the kinds of diagrams Violet draws (UML class, sequence, activity, state, object, use case; BPMN; database "
                        + "ERD; flowchart; org chart; IT architecture; interface mockup; floor plan; electrical and electronic "
                        + "schematics; blank diagram). The 'type' of each is the root element of its XML.",
                schema(), true));
        tools.add(tool("describe_diagram_type", "Describe a diagram type",
                "Gives what is needed to write a diagram of one type: its elements and links with their XML element names, the "
                        + "links its rules allow between two kinds of elements, and the XML of a small sample made by Violet "
                        + "itself. Call it before writing a diagram of a type you haven't written yet, and copy the sample's "
                        + "syntax. For shape diagrams (flowchart, IT architecture...), name the shapes you need in 'elements': the "
                        + "sample then holds them, with the definition each shape node must carry.",
                schema(property("type", "string", "Root element of the diagram's XML (such as classDiagramGraph), or its name"),
                        property("elements", "array",
                                "Optional: names (as listed) or XML elements of the elements the sample must hold"),
                        "type"),
                true));
        tools.add(tool("render_diagram", "Render a diagram",
                "Draws a diagram exactly as Violet does and returns its image, with the problems found (links the rules refuse, "
                        + "elements lying upon each other). Look at the image and fix the XML until it is right, then save it. "
                        + "Give either the XML content ('xml') or a file ('path').",
                schema(property("xml", "string",
                        "XML content of the diagram (root element = its type), or a whole .violet.html file"),
                        property("path", "string", "A .violet.html file to render instead"),
                        property("theme", "string", "light (default) or dark"),
                        property("scale", "number",
                                "Pixels per diagram unit; by default the image is at most 1600 px on its longest side")),
                true));
        tools.add(tool("check_diagram", "Check a diagram",
                "Reads a diagram without drawing an image: problems found, then the bounds of every element and the links. Cheap; "
                        + "use it to find where elements lie before moving them.",
                schema(property("xml", "string", "XML content of the diagram, or a whole .violet.html file"),
                        property("path", "string", "A .violet.html file to check instead")),
                true));
        tools.add(tool("save_diagram", "Save a diagram",
                "Saves a diagram as a .violet.html file: Violet opens it (desktop or online), and any web browser shows it with "
                        + "zoom and a light or dark theme. The extension is added if missing; relative paths are in "
                        + this.folder + ".",
                schema(property("xml", "string", "XML content of the diagram"),
                        property("path", "string", "File to write"),
                        property("overwrite", "boolean", "Replace an existing file (default false)"), "xml", "path"),
                false));
        tools.add(tool("read_diagram", "Read a diagram file",
                "Returns the XML content of a .violet.html file, to change an existing diagram, then render and save it again.",
                schema(property("path", "string", "The .violet.html file"), "path"), true));
        if (this.viewer != null)
        {
            tools.add(tool("show_diagram", "Show a diagram in Violet",
                    "Opens a diagram in the Violet window of the user, who sees it as you made it and can change it there "
                            + "(their changes are saved to the file: read_diagram gets them). Give 'path', a .violet.html file; "
                            + "with 'xml', the diagram is first written there, replacing the file. Showing the same file again "
                            + "replaces the diagram open from it: call it after each change for a live preview.",
                    schema(property("path", "string", "The .violet.html file (extension added if missing)"),
                            property("xml", "string", "Optional: XML content of the diagram, written to the file first"), "path"),
                    false));
        }
        tools.add(tool("open_diagram", "Open a diagram in the browser",
                "Opens a saved .violet.html file with the system's default program (a web browser shows the diagram), on the "
                        + "computer running this server.",
                schema(property("path", "string", "The .violet.html file"), "path"), false));
        return tools;
    }

    /**
     * @param name a tool's name
     * @param arguments its arguments
     * @return its result: {@code content} and {@code isError}
     * @throws IllegalArgumentException if no tool has this name
     */
    public Map<String, Object> call(String name, Map<String, Object> arguments)
    {
        Map<String, Object> args = arguments == null ? new LinkedHashMap<String, Object>() : arguments;
        try
        {
            switch (name)
            {
            case "list_diagram_types":
                return result(text(getJson().write(getDiagramCatalog().listTypes())));
            case "describe_diagram_type":
                return result(text(getDiagramCatalog().describe(getString(args, "type", true), getStrings(args, "elements"))));
            case "render_diagram":
                return render(args);
            case "check_diagram":
                return check(args);
            case "save_diagram":
                return save(args);
            case "read_diagram":
                return result(text(getDiagramFiles().toXml(getDiagramFiles().read(getPath(args)))));
            case "open_diagram":
                return open(args);
            case "show_diagram":
                if (this.viewer == null)
                {
                    throw new UnknownToolException(name);
                }
                return show(args);
            default:
                throw new UnknownToolException(name);
            }
        }
        catch (UnknownToolException e)
        {
            throw new IllegalArgumentException("Unknown tool: " + name);
        }
        catch (Exception | LinkageError e)
        {
            return error(describeFailure(e));
        }
    }

    private Map<String, Object> render(Map<String, Object> args) throws IOException
    {
        IGraph graph = readDiagram(args);
        Dimension size = FileExportService.getImageSize(graph);
        double scale = getScale(args, size);
        boolean isDark = "dark".equalsIgnoreCase(getString(args, "theme", false));
        BufferedImage image = isDark ? FileExportService.getDarkImage(graph, scale) : FileExportService.getImage(graph, scale);
        List<String> problems = getDiagramCheck().findProblems(graph);
        StringBuilder summary = new StringBuilder();
        summary.append(String.format(Locale.ROOT, "%s: %d elements, %d links, %d x %d units, image %d x %d px (scale %.2f).%n",
                getTypeOf(graph), graph.getAllNodes().size(), graph.getAllEdges().size(), size.width, size.height,
                image.getWidth(), image.getHeight(), scale));
        appendProblems(problems, summary);
        List<Map<String, Object>> content = new ArrayList<Map<String, Object>>();
        content.add(image(image));
        content.add(text(summary.toString()));
        return result(content, false);
    }

    private Map<String, Object> check(Map<String, Object> args) throws IOException
    {
        IGraph graph = readDiagram(args);
        StringBuilder out = new StringBuilder(getTypeOf(graph)).append('\n');
        appendProblems(getDiagramCheck().findProblems(graph), out);
        out.append(getDiagramCheck().describeLayout(graph));
        return result(text(out.toString()));
    }

    private Map<String, Object> save(Map<String, Object> args) throws IOException
    {
        IGraph graph = getDiagramFiles().read(getString(args, "xml", true));
        Path path = getDiagramFiles().withExtension(getPath(args));
        if (Files.exists(path) && !Boolean.TRUE.equals(args.get("overwrite")))
        {
            return error("The file " + path + " already exists: give overwrite=true to replace it, or another path.");
        }
        getDiagramFiles().writeHtml(graph, path);
        StringBuilder out = new StringBuilder("Saved to ").append(path).append('\n');
        appendProblems(getDiagramCheck().findProblems(graph), out);
        return result(text(out.toString()));
    }

    private Map<String, Object> open(Map<String, Object> args) throws IOException
    {
        Path path = getPath(args);
        if (!Files.isRegularFile(path))
        {
            return error("No such file: " + path);
        }
        String file = path.toString();
        String system = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
        List<String> command;
        if (system.contains("win"))
        {
            command = List.of("rundll32", "url.dll,FileProtocolHandler", file);
        }
        else if (system.contains("mac"))
        {
            command = List.of("open", file);
        }
        else
        {
            command = List.of("xdg-open", file);
        }
        // Never inherit the server's output: it carries the protocol
        new ProcessBuilder(command).redirectOutput(ProcessBuilder.Redirect.DISCARD)
                .redirectError(ProcessBuilder.Redirect.DISCARD).start();
        return result(text("Opened " + path));
    }

    private Map<String, Object> show(Map<String, Object> args) throws Exception
    {
        Path path = getDiagramFiles().withExtension(getPath(args));
        if (this.viewer.isBeingEdited(path))
        {
            return error("The user is changing this diagram in Violet (changes not saved yet, saved within seconds of their "
                    + "last action). Wait a few seconds, then read_diagram to get their changes before writing it again.");
        }
        StringBuilder out = new StringBuilder();
        String xml = getString(args, "xml", false);
        if (xml != null && !xml.isBlank())
        {
            IGraph graph = getDiagramFiles().read(xml);
            getDiagramFiles().writeHtml(graph, path);
            out.append("Saved to ").append(path).append('\n');
            appendProblems(getDiagramCheck().findProblems(graph), out);
        }
        else if (!Files.isRegularFile(path))
        {
            return error("No such file: " + path + " (give 'xml' to write it first)");
        }
        this.viewer.show(path);
        out.append("Shown in Violet: ").append(path).append('\n');
        return result(text(out.toString()));
    }

    private IGraph readDiagram(Map<String, Object> args) throws IOException
    {
        String xml = getString(args, "xml", false);
        if (xml != null && !xml.isBlank())
        {
            return getDiagramFiles().read(xml);
        }
        if (args.get("path") != null)
        {
            return getDiagramFiles().read(getPath(args));
        }
        throw new IllegalArgumentException("Give the diagram's XML ('xml') or a file ('path')");
    }

    private double getScale(Map<String, Object> args, Dimension size)
    {
        double longest = Math.max(1, Math.max(size.width, size.height));
        double scale;
        Object given = args.get("scale");
        if (given instanceof Number)
        {
            scale = ((Number) given).doubleValue();
        }
        else
        {
            scale = Math.min(1.5, DEFAULT_IMAGE_SIDE / longest);
        }
        scale = Math.max(MIN_SCALE, Math.min(MAX_SCALE, scale));
        double pixels = (double) size.width * size.height * scale * scale;
        if (pixels > MAX_IMAGE_PIXELS)
        {
            scale = Math.sqrt(MAX_IMAGE_PIXELS / ((double) size.width * size.height));
        }
        return scale;
    }

    private void appendProblems(List<String> problems, StringBuilder out)
    {
        if (problems.isEmpty())
        {
            out.append("No problem found.\n");
            return;
        }
        out.append("Problems:\n");
        for (String problem : problems)
        {
            out.append("- ").append(problem).append('\n');
        }
    }

    private String getTypeOf(IGraph graph)
    {
        String name = graph.getClass().getSimpleName();
        return "<" + Character.toLowerCase(name.charAt(0)) + name.substring(1) + ">";
    }

    private Path getPath(Map<String, Object> args)
    {
        Path path = Path.of(getString(args, "path", true).trim());
        if (!path.isAbsolute())
        {
            path = this.folder.resolve(path);
        }
        return path.normalize();
    }

    private String getString(Map<String, Object> args, String name, boolean isRequired)
    {
        Object value = args.get(name);
        if (value == null)
        {
            if (isRequired)
            {
                throw new IllegalArgumentException("Missing argument '" + name + "'");
            }
            return null;
        }
        return value.toString();
    }

    private List<String> getStrings(Map<String, Object> args, String name)
    {
        List<String> strings = new ArrayList<String>();
        Object value = args.get(name);
        if (value instanceof List)
        {
            for (Object item : (List<?>) value)
            {
                strings.add(String.valueOf(item));
            }
        }
        else if (value != null)
        {
            for (String item : value.toString().split(","))
            {
                if (!item.isBlank())
                {
                    strings.add(item.trim());
                }
            }
        }
        return strings;
    }

    /**
     * @return the reason of a failure and of its causes, which tell where the XML is wrong
     */
    private String describeFailure(Throwable failure)
    {
        StringBuilder out = new StringBuilder();
        for (Throwable cause = failure; cause != null; cause = cause.getCause())
        {
            String message = cause.getMessage();
            if (out.length() > 0)
            {
                out.append("\n  caused by: ");
            }
            out.append(cause.getClass().getSimpleName());
            if (message != null)
            {
                out.append(": ").append(message);
            }
            if (cause.getCause() == cause)
            {
                break;
            }
        }
        return out.toString();
    }

    private Map<String, Object> image(BufferedImage image) throws IOException
    {
        ByteArrayOutputStream png = new ByteArrayOutputStream();
        ImageIO.write(image, "png", png);
        Map<String, Object> content = new LinkedHashMap<String, Object>();
        content.put("type", "image");
        content.put("data", Base64.getEncoder().encodeToString(png.toByteArray()));
        content.put("mimeType", "image/png");
        return content;
    }

    private Map<String, Object> text(String text)
    {
        Map<String, Object> content = new LinkedHashMap<String, Object>();
        content.put("type", "text");
        content.put("text", text);
        return content;
    }

    private Map<String, Object> result(Map<String, Object> content)
    {
        List<Map<String, Object>> list = new ArrayList<Map<String, Object>>();
        list.add(content);
        return result(list, false);
    }

    private Map<String, Object> error(String message)
    {
        List<Map<String, Object>> list = new ArrayList<Map<String, Object>>();
        list.add(text(message));
        return result(list, true);
    }

    private Map<String, Object> result(List<Map<String, Object>> content, boolean isError)
    {
        Map<String, Object> result = new LinkedHashMap<String, Object>();
        result.put("content", content);
        result.put("isError", isError);
        return result;
    }

    private Map<String, Object> tool(String name, String title, String description, Map<String, Object> inputSchema,
            boolean isReadOnly)
    {
        Map<String, Object> tool = new LinkedHashMap<String, Object>();
        tool.put("name", name);
        tool.put("title", title);
        tool.put("description", description);
        tool.put("inputSchema", inputSchema);
        Map<String, Object> annotations = new LinkedHashMap<String, Object>();
        annotations.put("title", title);
        annotations.put("readOnlyHint", isReadOnly);
        annotations.put("destructiveHint", false);
        annotations.put("openWorldHint", false);
        tool.put("annotations", annotations);
        return tool;
    }

    /**
     * @param parts properties (maps made by {@link #property}) then the names of the required ones
     */
    private Map<String, Object> schema(Object... parts)
    {
        Map<String, Object> properties = new LinkedHashMap<String, Object>();
        List<String> required = new ArrayList<String>();
        for (Object part : parts)
        {
            if (part instanceof Map)
            {
                Map<?, ?> property = (Map<?, ?>) part;
                Map<String, Object> definition = new LinkedHashMap<String, Object>();
                definition.put("type", property.get("type"));
                definition.put("description", property.get("description"));
                if ("array".equals(property.get("type")))
                {
                    definition.put("items", Map.of("type", "string"));
                }
                properties.put((String) property.get("name"), definition);
            }
            else
            {
                required.add((String) part);
            }
        }
        Map<String, Object> schema = new LinkedHashMap<String, Object>();
        schema.put("type", "object");
        schema.put("properties", properties);
        if (!required.isEmpty())
        {
            schema.put("required", required);
        }
        return schema;
    }

    private Map<String, Object> property(String name, String type, String description)
    {
        Map<String, Object> property = new LinkedHashMap<String, Object>();
        property.put("name", name);
        property.put("type", type);
        property.put("description", description);
        return property;
    }

    private DiagramFiles getDiagramFiles()
    {
        if (this.diagramFiles == null)
        {
            this.diagramFiles = new DiagramFiles();
        }
        return this.diagramFiles;
    }

    private DiagramCatalog getDiagramCatalog()
    {
        if (this.diagramCatalog == null)
        {
            this.diagramCatalog = new DiagramCatalog(getDiagramFiles());
        }
        return this.diagramCatalog;
    }

    private DiagramCheck getDiagramCheck()
    {
        if (this.diagramCheck == null)
        {
            this.diagramCheck = new DiagramCheck(getDiagramFiles());
        }
        return this.diagramCheck;
    }

    private Json getJson()
    {
        if (this.json == null)
        {
            this.json = new Json();
        }
        return this.json;
    }

    /** Leaves the try of {@link DiagramTools#call} as a protocol error, not as a tool's failure */
    private static class UnknownToolException extends RuntimeException
    {
        private static final long serialVersionUID = 1L;

        UnknownToolException(String name)
        {
            super(name);
        }
    }
}
