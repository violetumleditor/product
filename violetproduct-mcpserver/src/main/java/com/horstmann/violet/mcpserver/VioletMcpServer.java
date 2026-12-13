package com.horstmann.violet.mcpserver;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.horstmann.violet.framework.injection.resources.ResourceBundleConstant;

/**
 * Model Context Protocol server of Violet: answers the JSON-RPC 2.0 messages of an assistant (Claude Desktop, Claude Code...),
 * whatever carries them ({@link McpStdioServer} on the standard input and output, {@link McpHttpServer} on a local port). Its tools
 * write, check, render, save and show Violet diagrams with Violet's own code, so that what the assistant sees is exactly what
 * Violet shows.
 */
public class VioletMcpServer
{
    /** Protocol versions this server speaks, newest first */
    private static final List<String> PROTOCOL_VERSIONS = List.of("2025-11-25", "2025-06-18", "2025-03-26", "2024-11-05");

    private static final int PARSE_ERROR = -32700;

    private static final int INVALID_REQUEST = -32600;

    private static final int METHOD_NOT_FOUND = -32601;

    private static final int INVALID_PARAMS = -32602;

    private static final int INTERNAL_ERROR = -32603;

    private static final int RESOURCE_NOT_FOUND = -32002;

    private static final String INSTRUCTIONS = "Violet draws diagrams: UML (class, sequence, activity, state, object, use case), "
            + "BPMN, database (ERD), flowchart, org chart, IT architecture, interface mockup, floor plan, electrical and electronic "
            + "schematics. A diagram is an XML text whose root element is its type. To make one: list_diagram_types, then "
            + "describe_diagram_type for its elements, rules and a sample to copy; write the XML; render_diagram and look at the "
            + "image, fix the problems it lists and what looks wrong (elements lying upon each other, texts cut, crossing links), "
            + "render again; then save_diagram to a .violet.html file, which Violet opens and any web browser shows. To change a "
            + "diagram: read_diagram, edit the XML, render, save with overwrite=true. For more on a notation, its layout, colors, texts and "
            + "fonts, read the skill " + SkillResources.SKILL_NAME + " (resources skill://" + SkillResources.SKILL_NAME
            + "/SKILL.md and the references it points to, also offered as the prompt " + SkillResources.SKILL_NAME + ").";

    private static final String VIEWER_INSTRUCTIONS = " The user has Violet open: show_diagram opens the diagram in their "
            + "window, call it again after each change for a live preview.";

    private final Path folder;

    private final IDiagramViewer viewer;

    private final boolean isToolListChanging;

    private DiagramTools diagramTools;

    private SkillResources skillResources;

    private Json json;

    /**
     * @param folder folder of the relative paths given to the tools
     * @param viewer the Violet window that shows diagrams, null when the server runs alone
     * @param isToolListChanging true if the tools offered may change while connected (a server relaying to the Violet window
     *            once it opens), told to the client
     */
    public VioletMcpServer(Path folder, IDiagramViewer viewer, boolean isToolListChanging)
    {
        this.folder = folder;
        this.viewer = viewer;
        this.isToolListChanging = isToolListChanging;
    }

    /**
     * @param line one JSON-RPC message, or a batch of them
     * @return the answer to send, null when nothing is to be answered (notifications, responses)
     */
    public String handle(String line)
    {
        Object message;
        try
        {
            message = getJson().parse(line);
        }
        catch (IllegalArgumentException e)
        {
            return getJson().write(errorResponse(null, PARSE_ERROR, "Parse error: " + e.getMessage()));
        }
        if (message instanceof List)
        {
            List<Object> answers = new ArrayList<Object>();
            for (Object item : (List<?>) message)
            {
                Map<String, Object> answer = handleMessage(item);
                if (answer != null)
                {
                    answers.add(answer);
                }
            }
            return answers.isEmpty() ? null : getJson().write(answers);
        }
        Map<String, Object> answer = handleMessage(message);
        return answer == null ? null : getJson().write(answer);
    }

    private Map<String, Object> handleMessage(Object message)
    {
        if (!(message instanceof Map))
        {
            return errorResponse(null, INVALID_REQUEST, "Invalid request");
        }
        @SuppressWarnings("unchecked")
        Map<String, Object> request = (Map<String, Object>) message;
        Object id = request.get("id");
        Object method = request.get("method");
        boolean isNotification = !request.containsKey("id");
        if (!(method instanceof String))
        {
            // A response to a request of ours (none is sent), or nonsense
            return isNotification || request.containsKey("result") || request.containsKey("error") ? null
                    : errorResponse(id, INVALID_REQUEST, "Missing method");
        }
        Object params = request.get("params");
        @SuppressWarnings("unchecked")
        Map<String, Object> parameters = params instanceof Map ? (Map<String, Object>) params : new LinkedHashMap<String, Object>();
        try
        {
            Object result = dispatch((String) method, parameters);
            if (isNotification)
            {
                return null;
            }
            if (result == null)
            {
                return errorResponse(id, METHOD_NOT_FOUND, "Method not found: " + method);
            }
            Map<String, Object> response = new LinkedHashMap<String, Object>();
            response.put("jsonrpc", "2.0");
            response.put("id", id);
            response.put("result", result);
            return response;
        }
        catch (ResourceNotFoundException e)
        {
            return isNotification ? null : errorResponse(id, RESOURCE_NOT_FOUND, e.getMessage());
        }
        catch (IllegalArgumentException e)
        {
            return isNotification ? null : errorResponse(id, INVALID_PARAMS, e.getMessage());
        }
        catch (RuntimeException | LinkageError e)
        {
            e.printStackTrace();
            return isNotification ? null : errorResponse(id, INTERNAL_ERROR, String.valueOf(e));
        }
    }

    /**
     * @return the result of the method, null if it is unknown
     */
    private Object dispatch(String method, Map<String, Object> parameters)
    {
        switch (method)
        {
        case "initialize":
            return initialize(parameters);
        case "ping":
            return new LinkedHashMap<String, Object>();
        case "tools/list":
            Map<String, Object> tools = new LinkedHashMap<String, Object>();
            tools.put("tools", getDiagramTools().listTools());
            return tools;
        case "tools/call":
            Object name = parameters.get("name");
            if (!(name instanceof String))
            {
                throw new IllegalArgumentException("Missing tool name");
            }
            Object arguments = parameters.get("arguments");
            @SuppressWarnings("unchecked")
            Map<String, Object> toolArguments = arguments instanceof Map ? (Map<String, Object>) arguments : null;
            return getDiagramTools().call((String) name, toolArguments);
        case "resources/list":
            return getSkillResources().listResources();
        case "resources/templates/list":
            Map<String, Object> templates = new LinkedHashMap<String, Object>();
            templates.put("resourceTemplates", List.of());
            return templates;
        case "resources/read":
            Object uri = parameters.get("uri");
            if (!(uri instanceof String))
            {
                throw new IllegalArgumentException("Missing resource uri");
            }
            Map<String, Object> resource = getSkillResources().readResource((String) uri);
            if (resource == null)
            {
                throw new ResourceNotFoundException("Resource not found: " + uri);
            }
            return resource;
        case "prompts/list":
            return getSkillResources().listPrompts();
        case "prompts/get":
            Object promptName = parameters.get("name");
            Object promptArguments = parameters.get("arguments");
            @SuppressWarnings("unchecked")
            Map<String, Object> givenArguments = promptArguments instanceof Map ? (Map<String, Object>) promptArguments : null;
            Map<String, Object> prompt = promptName instanceof String ? getSkillResources().getPrompt((String) promptName, givenArguments)
                    : null;
            if (prompt == null)
            {
                throw new IllegalArgumentException("Unknown prompt: " + promptName);
            }
            return prompt;
        default:
            if (method.startsWith("notifications/"))
            {
                // initialized, cancelled...: nothing to do, the requests are answered one after the other
                return new LinkedHashMap<String, Object>();
            }
            return null;
        }
    }

    private Map<String, Object> initialize(Map<String, Object> parameters)
    {
        Object requested = parameters.get("protocolVersion");
        String version = PROTOCOL_VERSIONS.contains(requested) ? (String) requested : PROTOCOL_VERSIONS.get(0);
        Map<String, Object> result = new LinkedHashMap<String, Object>();
        result.put("protocolVersion", version);
        Map<String, Object> capabilities = new LinkedHashMap<String, Object>();
        Map<String, Object> tools = new LinkedHashMap<String, Object>();
        tools.put("listChanged", this.isToolListChanging);
        capabilities.put("tools", tools);
        // The skill: its files as resources, itself as a prompt; they never change while the server runs
        capabilities.put("resources", new LinkedHashMap<String, Object>());
        capabilities.put("prompts", new LinkedHashMap<String, Object>());
        result.put("capabilities", capabilities);
        Map<String, Object> serverInfo = new LinkedHashMap<String, Object>();
        serverInfo.put("name", "violet");
        serverInfo.put("title", "Violet UML Editor");
        serverInfo.put("version", getVersion());
        result.put("serverInfo", serverInfo);
        result.put("instructions", this.viewer == null ? INSTRUCTIONS : INSTRUCTIONS + VIEWER_INSTRUCTIONS);
        return result;
    }

    private String getVersion()
    {
        try
        {
            return java.util.ResourceBundle.getBundle(ResourceBundleConstant.OTHER_STRINGS).getString("app.version.number");
        }
        catch (java.util.MissingResourceException e)
        {
            return "dev";
        }
    }

    private Map<String, Object> errorResponse(Object id, int code, String message)
    {
        Map<String, Object> error = new LinkedHashMap<String, Object>();
        error.put("code", code);
        error.put("message", message);
        Map<String, Object> response = new LinkedHashMap<String, Object>();
        response.put("jsonrpc", "2.0");
        response.put("id", id);
        response.put("error", error);
        return response;
    }

    private DiagramTools getDiagramTools()
    {
        if (this.diagramTools == null)
        {
            this.diagramTools = new DiagramTools(this.folder, this.viewer);
        }
        return this.diagramTools;
    }

    private SkillResources getSkillResources()
    {
        if (this.skillResources == null)
        {
            this.skillResources = new SkillResources();
        }
        return this.skillResources;
    }

    /** A resources/read of a resource this server doesn't have: answered with the code the protocol gives it */
    private static class ResourceNotFoundException extends IllegalArgumentException
    {
        private static final long serialVersionUID = 1L;

        ResourceNotFoundException(String message)
        {
            super(message);
        }
    }

    private Json getJson()
    {
        if (this.json == null)
        {
            this.json = new Json();
        }
        return this.json;
    }
}
