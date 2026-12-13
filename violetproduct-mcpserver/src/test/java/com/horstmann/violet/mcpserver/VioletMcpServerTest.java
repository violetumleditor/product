package com.horstmann.violet.mcpserver;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import javax.imageio.ImageIO;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * The MCP server as an assistant uses it: JSON-RPC messages in, answers out, every diagram type described then rendered from its
 * own sample, saved and read back.
 */
class VioletMcpServerTest
{
    private static final String CLASS_DIAGRAM = "<classDiagramGraph><nodes>"
            + "<classNode><location x=\"40\" y=\"40\"/><id value=\"a\"/><name><text>Order</text></name></classNode>"
            + "<classNode><location x=\"300\" y=\"40\"/><id value=\"b\"/><name><text>Customer</text></name></classNode>"
            + "</nodes><edges>"
            + "<associationEdge><startNode id=\"a\"/><endNode id=\"b\"/></associationEdge>"
            + "</edges></classDiagramGraph>";

    @TempDir
    Path folder;

    private final Json json = new Json();

    @Test
    void shouldInitializeAndListItsTools()
    {
        VioletMcpServer server = new VioletMcpServer(this.folder, null, false);
        Map<String, Object> init = result(server.handle(
                "{\"jsonrpc\":\"2.0\",\"id\":1,\"method\":\"initialize\",\"params\":{\"protocolVersion\":\"2025-06-18\"}}"));
        assertEquals("2025-06-18", init.get("protocolVersion"));
        assertTrue(((Map<?, ?>) init.get("capabilities")).containsKey("tools"));
        assertEquals(null, server.handle("{\"jsonrpc\":\"2.0\",\"method\":\"notifications/initialized\"}"));
        List<?> tools = (List<?>) result(server.handle("{\"jsonrpc\":\"2.0\",\"id\":2,\"method\":\"tools/list\"}")).get("tools");
        assertEquals(7, tools.size());
        Map<?, ?> unknown = (Map<?, ?>) this.json.parse(server.handle("{\"jsonrpc\":\"2.0\",\"id\":3,\"method\":\"nothing\"}"));
        assertEquals(-32601L, ((Map<?, ?>) unknown.get("error")).get("code"));
        Map<?, ?> bad = (Map<?, ?>) this.json.parse(server.handle("{oops"));
        assertEquals(-32700L, ((Map<?, ?>) bad.get("error")).get("code"));
    }

    @Test
    void shouldDescribeEveryDiagramTypeWithASampleThatRenders() throws Exception
    {
        VioletMcpServer server = new VioletMcpServer(this.folder, null, false);
        List<?> types = (List<?>) this.json.parse(textOf(callTool(server, "list_diagram_types", Map.of())));
        assertTrue(types.size() >= 16, "every plugin is found: " + types.size());
        for (Object item : types)
        {
            String type = (String) ((Map<?, ?>) item).get("type");
            Map<String, Object> described = callTool(server, "describe_diagram_type", Map.of("type", type));
            assertFalse(isError(described), type + ": " + textOf(described));
            String text = textOf(described);
            String sample = text.substring(text.indexOf('<', text.indexOf("Sample made by Violet")));
            assertTrue(sample.startsWith("<" + type), type + " sample: " + sample);
            Map<String, Object> rendered = callTool(server, "render_diagram", Map.of("xml", sample));
            assertFalse(isError(rendered), type + ": " + textOf(rendered));
            assertTrue(textOf(rendered).contains("No problem found"), type + ": " + textOf(rendered));
            BufferedImage image = imageOf(rendered);
            assertTrue(image.getWidth() > 10 && image.getHeight() > 10, type);
        }
    }

    @Test
    void shouldRenderAndReportTheProblems() throws Exception
    {
        VioletMcpServer server = new VioletMcpServer(this.folder, null, false);
        Map<String, Object> rendered = callTool(server, "render_diagram", Map.of("xml", CLASS_DIAGRAM, "theme", "dark"));
        assertFalse(isError(rendered), textOf(rendered));
        assertTrue(textOf(rendered).contains("2 elements, 1 links"), textOf(rendered));
        assertTrue(textOf(rendered).contains("No problem found"), textOf(rendered));
        assertTrue(imageOf(rendered).getWidth() > 100);

        String overlapping = CLASS_DIAGRAM.replace("x=\"300\"", "x=\"60\"");
        Map<String, Object> checked = callTool(server, "check_diagram", Map.of("xml", overlapping));
        assertTrue(textOf(checked).contains("lie upon each other"), textOf(checked));
        assertTrue(textOf(checked).contains("classNode \"Customer\""), textOf(checked));

        Map<String, Object> broken = callTool(server, "render_diagram", Map.of("xml", "<classDiagramGraph><nodes>"));
        assertTrue(isError(broken));
    }

    @Test
    void shouldSaveReadAndRefuseToOverwrite() throws Exception
    {
        VioletMcpServer server = new VioletMcpServer(this.folder, null, false);
        Map<String, Object> saved = callTool(server, "save_diagram", Map.of("xml", CLASS_DIAGRAM, "path", "orders"));
        assertFalse(isError(saved), textOf(saved));
        Path file = this.folder.resolve("orders.violet.html");
        assertTrue(Files.isRegularFile(file));
        String page = Files.readString(file, StandardCharsets.UTF_8);
        assertTrue(page.contains("data:image/png;base64,"), "the page holds its images");

        Map<String, Object> again = callTool(server, "save_diagram", Map.of("xml", CLASS_DIAGRAM, "path", "orders"));
        assertTrue(isError(again));

        String xml = textOf(callTool(server, "read_diagram", Map.of("path", file.toString())));
        assertTrue(xml.startsWith("<classDiagramGraph>"), xml);
        assertTrue(xml.contains("Customer"));
        Map<String, Object> fromFile = callTool(server, "render_diagram", Map.of("path", "orders.violet.html"));
        assertFalse(isError(fromFile), textOf(fromFile));
    }

    @Test
    void shouldWriteOnlyTheProtocolOnItsOutput() throws Exception
    {
        String input = "{\"jsonrpc\":\"2.0\",\"id\":1,\"method\":\"ping\"}\n\n"
                + "{\"jsonrpc\":\"2.0\",\"method\":\"notifications/initialized\"}\n"
                + "{\"jsonrpc\":\"2.0\",\"id\":\"two\",\"method\":\"tools/list\"}\n";
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        new McpStdioServer(new VioletMcpServer(this.folder, null, false), null)
                .serve(new ByteArrayInputStream(input.getBytes(StandardCharsets.UTF_8)), output);
        String[] lines = output.toString(StandardCharsets.UTF_8).split("\n");
        assertEquals(2, lines.length);
        assertEquals(1L, ((Map<?, ?>) this.json.parse(lines[0])).get("id"));
        assertEquals("two", ((Map<?, ?>) this.json.parse(lines[1])).get("id"));
    }

    @Test
    void shouldAnswerOverHttpOnThisComputerOnly() throws Exception
    {
        McpHttpServer http = new McpHttpServer(new VioletMcpServer(this.folder, null, false), 0);
        http.start();
        try
        {
            String answer = post(http.getAddress(), "{\"jsonrpc\":\"2.0\",\"id\":1,\"method\":\"tools/list\"}", null);
            assertTrue(answer.contains("render_diagram"), answer);
            assertEquals("", post(http.getAddress(), "{\"jsonrpc\":\"2.0\",\"method\":\"notifications/initialized\"}", null));
            assertEquals("403", post(http.getAddress(), "{\"jsonrpc\":\"2.0\",\"id\":1,\"method\":\"ping\"}",
                    "https://evil.example.com"));
        }
        finally
        {
            http.stop();
        }
        assertFalse(http.isRunning());
    }

    @Test
    void shouldRelayToTheVioletWindowAndShowTheDiagramThere() throws Exception
    {
        List<Path> shown = new java.util.ArrayList<Path>();
        McpHttpServer window = new McpHttpServer(new VioletMcpServer(this.folder, shown::add, false), 0);
        window.start();
        McpStdioServer stdio = new McpStdioServer(new VioletMcpServer(this.folder, null, true),
                java.net.URI.create(window.getAddress()));
        try
        {
            Map<?, ?> init = (Map<?, ?>) this.json.parse(stdio.handle(
                    "{\"jsonrpc\":\"2.0\",\"id\":1,\"method\":\"initialize\",\"params\":{\"protocolVersion\":\"2025-06-18\"}}").get(0));
            assertEquals(true, ((Map<?, ?>) ((Map<?, ?>) ((Map<?, ?>) init.get("result")).get("capabilities")).get("tools"))
                    .get("listChanged"));
            stdio.handle("{\"jsonrpc\":\"2.0\",\"method\":\"notifications/initialized\"}");
            String tools = stdio.handle("{\"jsonrpc\":\"2.0\",\"id\":2,\"method\":\"tools/list\"}").get(0);
            assertTrue(tools.contains("show_diagram"), "the window's tools");

            Map<String, Object> arguments = new LinkedHashMap<String, Object>();
            arguments.put("path", "live");
            arguments.put("xml", CLASS_DIAGRAM);
            List<String> answers = stdio.handle(this.json.write(Map.of("jsonrpc", "2.0", "id", 3, "method", "tools/call",
                    "params", Map.of("name", "show_diagram", "arguments", arguments))));
            assertTrue(answers.get(0).contains("Shown in Violet"), answers.get(0));
            assertEquals(List.of(this.folder.resolve("live.violet.html")), shown);
            assertTrue(Files.isRegularFile(this.folder.resolve("live.violet.html")));
        }
        finally
        {
            window.stop();
        }
        // The window closed: this process answers, and tells the client its tools changed
        List<String> answers = stdio.handle("{\"jsonrpc\":\"2.0\",\"id\":4,\"method\":\"tools/list\"}");
        assertFalse(answers.get(0).contains("show_diagram"), answers.get(0));
        assertEquals(2, answers.size());
        assertTrue(answers.get(1).contains("notifications/tools/list_changed"));
    }

    /**
     * @return the answer's body, its status if not 200
     */
    private String post(String address, String body, String origin) throws Exception
    {
        // The client of the JDK, as the older one refuses to send an Origin
        java.net.http.HttpRequest.Builder request = java.net.http.HttpRequest.newBuilder(java.net.URI.create(address))
                .header("Content-Type", "application/json").POST(java.net.http.HttpRequest.BodyPublishers.ofString(body));
        if (origin != null)
        {
            request.header("Origin", origin);
        }
        java.net.http.HttpResponse<String> response = java.net.http.HttpClient.newHttpClient().send(request.build(),
                java.net.http.HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() == 202)
        {
            return "";
        }
        if (response.statusCode() != 200)
        {
            return Integer.toString(response.statusCode());
        }
        return response.body();
    }

    @Test
    void shouldReadAndWriteJson()
    {
        String text = "{\"a\":[1,2.5,-3e2,true,false,null],\"b\":\"quote \\\" back \\\\ line\\n \\u00e9\"}";
        Object value = this.json.parse(text);
        String written = this.json.write(value);
        assertEquals(written, this.json.write(this.json.parse(written)));
        assertEquals(List.of(1L, 2.5, -300.0, true, false), ((List<?>) ((Map<?, ?>) value).get("a")).subList(0, 5));
        assertEquals("quote \" back \\ line\n é", ((Map<?, ?>) value).get("b"));
    }

    @Test
    void shouldOfferTheSkillAsResourcesAndAsAPrompt()
    {
        VioletMcpServer server = new VioletMcpServer(this.folder, null, false);
        Map<String, Object> init = result(server.handle(
                "{\"jsonrpc\":\"2.0\",\"id\":1,\"method\":\"initialize\",\"params\":{\"protocolVersion\":\"2025-06-18\"}}"));
        Map<?, ?> capabilities = (Map<?, ?>) init.get("capabilities");
        assertTrue(capabilities.containsKey("resources") && capabilities.containsKey("prompts"), capabilities.toString());
        assertTrue(((String) init.get("instructions")).contains("skill://violet-diagram/SKILL.md"));

        List<?> resources = (List<?>) result(server.handle("{\"jsonrpc\":\"2.0\",\"id\":2,\"method\":\"resources/list\"}"))
                .get("resources");
        Map<?, ?> first = (Map<?, ?>) resources.get(0);
        assertEquals("skill://violet-diagram/SKILL.md", first.get("uri"));
        assertEquals("text/markdown", first.get("mimeType"));
        List<Object> uris = resources.stream().map(r -> ((Map<?, ?>) r).get("uri")).map(Object.class::cast).toList();
        for (String aFile : List.of("references/class.md", "references/common.md", "references/style.md", "scripts/violet.py",
                "scripts/catalog.json", "assets/template.violet.html"))
        {
            assertTrue(uris.contains("skill://violet-diagram/" + aFile), aFile + " in " + uris);
        }
        for (Object aResource : resources)
        {
            String uri = (String) ((Map<?, ?>) aResource).get("uri");
            Map<String, Object> read = result(server.handle(this.json.write(Map.of("jsonrpc", "2.0", "id", 3, "method", "resources/read",
                    "params", Map.of("uri", uri)))));
            Map<?, ?> content = (Map<?, ?>) ((List<?>) read.get("contents")).get(0);
            assertEquals(uri, content.get("uri"));
            String text = (String) content.get("text");
            assertEquals(((Number) ((Map<?, ?>) aResource).get("size")).intValue(), text.getBytes(StandardCharsets.UTF_8).length, uri);
        }
        String skill = (String) ((Map<?, ?>) ((List<?>) result(server.handle(
                "{\"jsonrpc\":\"2.0\",\"id\":4,\"method\":\"resources/read\",\"params\":{\"uri\":\"skill://violet-diagram/SKILL.md\"}}"))
                .get("contents")).get(0)).get("text");
        assertTrue(skill.startsWith("---\nname: violet-diagram\n"), skill.substring(0, 40));
        Map<?, ?> missing = (Map<?, ?>) this.json.parse(server.handle(
                "{\"jsonrpc\":\"2.0\",\"id\":5,\"method\":\"resources/read\",\"params\":{\"uri\":\"skill://violet-diagram/nothing.md\"}}"));
        assertEquals(-32002L, ((Map<?, ?>) missing.get("error")).get("code"));

        List<?> prompts = (List<?>) result(server.handle("{\"jsonrpc\":\"2.0\",\"id\":6,\"method\":\"prompts/list\"}")).get("prompts");
        assertEquals("violet-diagram", ((Map<?, ?>) prompts.get(0)).get("name"));
        Map<String, Object> prompt = result(server.handle(this.json.write(Map.of("jsonrpc", "2.0", "id", 7, "method", "prompts/get",
                "params", Map.of("name", "violet-diagram", "arguments", Map.of("request", "the class diagram of a shop"))))));
        Map<?, ?> message = (Map<?, ?>) ((List<?>) prompt.get("messages")).get(0);
        assertEquals("user", message.get("role"));
        String text = (String) ((Map<?, ?>) message.get("content")).get("text");
        assertTrue(text.contains(skill) && text.endsWith("Diagram wanted: the class diagram of a shop"), text.substring(0, 200));
        Map<?, ?> unknown = (Map<?, ?>) this.json.parse(server.handle(
                "{\"jsonrpc\":\"2.0\",\"id\":8,\"method\":\"prompts/get\",\"params\":{\"name\":\"nothing\"}}"));
        assertEquals(-32602L, ((Map<?, ?>) unknown.get("error")).get("code"));
    }

    @Test
    void shouldWriteTheSkillAsAnArchiveOfItsFolder() throws Exception
    {
        SkillResources skill = new SkillResources();
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        skill.writeArchive(out);
        List<String> names = new java.util.ArrayList<String>();
        try (java.util.zip.ZipInputStream zip = new java.util.zip.ZipInputStream(new ByteArrayInputStream(out.toByteArray())))
        {
            for (java.util.zip.ZipEntry entry = zip.getNextEntry(); entry != null; entry = zip.getNextEntry())
            {
                names.add(entry.getName());
            }
        }
        assertEquals("violet-diagram/SKILL.md", names.get(0));
        assertTrue(names.contains("violet-diagram/scripts/violet.py"), names.toString());
        assertEquals(skill.getSkillFileCount(), names.size());
    }

    private Map<String, Object> callTool(VioletMcpServer server, String name, Map<String, Object> arguments)
    {
        Map<String, Object> params = new LinkedHashMap<String, Object>();
        params.put("name", name);
        params.put("arguments", arguments);
        Map<String, Object> request = new LinkedHashMap<String, Object>();
        request.put("jsonrpc", "2.0");
        request.put("id", 7);
        request.put("method", "tools/call");
        request.put("params", params);
        return result(server.handle(this.json.write(request)));
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> result(String answer)
    {
        Map<String, Object> response = (Map<String, Object>) this.json.parse(answer);
        assertTrue(response.containsKey("result"), answer);
        return (Map<String, Object>) response.get("result");
    }

    private boolean isError(Map<String, Object> result)
    {
        return Boolean.TRUE.equals(result.get("isError"));
    }

    private String textOf(Map<String, Object> result)
    {
        for (Object content : (List<?>) result.get("content"))
        {
            if ("text".equals(((Map<?, ?>) content).get("type")))
            {
                return (String) ((Map<?, ?>) content).get("text");
            }
        }
        return "";
    }

    private BufferedImage imageOf(Map<String, Object> result) throws Exception
    {
        for (Object content : (List<?>) result.get("content"))
        {
            Map<?, ?> part = (Map<?, ?>) content;
            if ("image".equals(part.get("type")))
            {
                assertEquals("image/png", part.get("mimeType"));
                byte[] png = Base64.getDecoder().decode((String) part.get("data"));
                return ImageIO.read(new ByteArrayInputStream(png));
            }
        }
        throw new AssertionError("no image");
    }
}
