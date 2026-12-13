package com.horstmann.violet.mcpserver;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

/**
 * Carries the messages of {@link VioletMcpServer} over HTTP on this computer only (the "Streamable HTTP" transport of MCP, without
 * event streams: each POST of a message gets its answer as JSON), so that a server running in the Violet window can be reached
 * while the window is open: by an MCP client that speaks HTTP, or by Violet started with {@code -mcpServer} (see
 * {@link McpStdioServer}), which relays the messages of a client speaking stdio. Uses the HTTP server of the JDK: no library.
 * <p>
 * Only the loopback address is listened to, and a request from a web page of another site (its Origin) is refused, so that no
 * web page can drive it.
 */
public class McpHttpServer
{
    /** Port listened to unless another one is chosen */
    public static final int DEFAULT_PORT = 7531;

    /** Path of the MCP end point */
    public static final String PATH = "/mcp";

    private final VioletMcpServer server;

    private final int wantedPort;

    /** Null while stopped */
    private HttpServer httpServer;

    private ExecutorService executor;

    /**
     * @param server answers the messages
     * @param port port to listen to, 0 for any free port
     */
    public McpHttpServer(VioletMcpServer server, int port)
    {
        this.server = server;
        this.wantedPort = port;
    }

    /**
     * Starts listening, if not already
     *
     * @throws IOException if the port can't be listened to (another program uses it)
     */
    public synchronized void start() throws IOException
    {
        if (this.httpServer != null)
        {
            return;
        }
        HttpServer created = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), this.wantedPort), 0);
        created.createContext(PATH, this::handle);
        // One message at a time: the tools read and draw diagrams, never two at once
        ExecutorService messages = Executors.newSingleThreadExecutor(task -> {
            Thread thread = new Thread(task, "Violet MCP server");
            thread.setDaemon(true);
            return thread;
        });
        created.setExecutor(messages);
        created.start();
        this.httpServer = created;
        this.executor = messages;
    }

    /**
     * Stops listening, if listening
     */
    public synchronized void stop()
    {
        if (this.httpServer == null)
        {
            return;
        }
        this.httpServer.stop(0);
        this.executor.shutdownNow();
        this.httpServer = null;
        this.executor = null;
    }

    public synchronized boolean isRunning()
    {
        return this.httpServer != null;
    }

    /**
     * @return the port listened to, the one asked for while stopped
     */
    public synchronized int getPort()
    {
        return this.httpServer == null ? this.wantedPort : this.httpServer.getAddress().getPort();
    }

    /**
     * @return the address MCP clients connect to, such as {@code http://127.0.0.1:7531/mcp}
     */
    public String getAddress()
    {
        return getAddress(getPort());
    }

    /**
     * @return the address of the server listening to this port on this computer
     */
    public String getAddress(int port)
    {
        return "http://127.0.0.1:" + port + PATH;
    }

    private void handle(HttpExchange exchange) throws IOException
    {
        try
        {
            if (!isLocalOrigin(exchange.getRequestHeaders().getFirst("Origin")))
            {
                send(exchange, 403, "Forbidden origin");
                return;
            }
            if (!"POST".equalsIgnoreCase(exchange.getRequestMethod()))
            {
                // No event stream is offered (GET), no session to end (DELETE)
                exchange.getResponseHeaders().set("Allow", "POST");
                send(exchange, 405, "Method not allowed");
                return;
            }
            String message = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
            String answer = this.server.handle(message);
            if (answer == null)
            {
                exchange.sendResponseHeaders(202, -1);
                return;
            }
            exchange.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
            send(exchange, 200, answer);
        }
        finally
        {
            exchange.close();
        }
    }

    /**
     * @return true without origin (a program, not a web page) or for a page of this computer
     */
    private boolean isLocalOrigin(String origin)
    {
        if (origin == null || origin.isBlank() || "null".equals(origin))
        {
            return origin == null || origin.isBlank();
        }
        String rest = origin.replaceFirst("^[a-zA-Z]+://", "");
        String host = rest.startsWith("[") ? rest.substring(0, rest.indexOf(']') + 1) : rest.replaceFirst("[:/].*$", "");
        return host.equals("localhost") || host.equals("127.0.0.1") || host.equals("[::1]");
    }

    private void send(HttpExchange exchange, int status, String body) throws IOException
    {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        exchange.sendResponseHeaders(status, bytes.length);
        try (OutputStream out = exchange.getResponseBody())
        {
            out.write(bytes);
        }
    }
}
