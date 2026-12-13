package com.horstmann.violet.mcpserver;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.io.PrintStream;
import java.net.ConnectException;
import java.net.HttpURLConnection;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * The server an MCP client starts as a process ({@code java -jar violetumleditor.jar -mcpServer}): JSON-RPC messages, one per line,
 * on the standard input and output. Each request goes to the Violet window when one of this computer has its MCP server on (see
 * {@link McpHttpServer}), so that the diagrams show there; else the server of this process answers, without window. The window may
 * open or close while the client is connected: the client is then told that the tools changed ({@code show_diagram} only exists
 * with a window).
 */
public class McpStdioServer
{
    /** Time to reach the window's server: on this computer, a refused connection is immediate */
    private static final int CONNECT_TIMEOUT_MILLIS = 1000;

    /** Rendering a large diagram takes time */
    private static final int READ_TIMEOUT_MILLIS = 10 * 60 * 1000;

    private static final String TOOLS_CHANGED = "{\"jsonrpc\":\"2.0\",\"method\":\"notifications/tools/list_changed\"}";

    private final VioletMcpServer localServer;

    /** The MCP end point of the Violet window, null to never relay */
    private final URI windowAddress;

    private Json json;

    /** Whether the last request went to the window, null before the first one */
    private Boolean isRelaying;

    private boolean isInitialized;

    /**
     * @param localServer answers when no window does
     * @param windowAddress the MCP end point of the Violet window (see {@link McpHttpServer#getAddress()}), null to never relay
     */
    public McpStdioServer(VioletMcpServer localServer, URI windowAddress)
    {
        this.localServer = localServer;
        this.windowAddress = windowAddress;
    }

    /**
     * Answers the messages read until the input ends
     */
    public void serve(InputStream input, OutputStream output) throws IOException
    {
        PrintStream protocolOutput = output instanceof PrintStream ? (PrintStream) output
                : new PrintStream(output, true, StandardCharsets.UTF_8);
        BufferedReader reader = new BufferedReader(new InputStreamReader(input, StandardCharsets.UTF_8));
        String line;
        while ((line = reader.readLine()) != null)
        {
            if (line.isBlank())
            {
                continue;
            }
            for (String answer : handle(line))
            {
                protocolOutput.print(answer);
                protocolOutput.print('\n');
                protocolOutput.flush();
            }
        }
    }

    /**
     * @param line one message
     * @return the lines to send back: its answer if any, then the notice that the tools changed if they did
     */
    public List<String> handle(String line)
    {
        List<String> lines = new ArrayList<String>();
        String method = getMethod(line);
        if (this.windowAddress == null || method == null || "initialize".equals(method) || "ping".equals(method)
                || method.startsWith("notifications/"))
        {
            if ("notifications/initialized".equals(method))
            {
                this.isInitialized = true;
            }
            addIfAny(lines, this.localServer.handle(line));
            return lines;
        }
        boolean isRelayed;
        String answer;
        try
        {
            answer = relay(line);
            isRelayed = true;
        }
        catch (ConnectException noWindow)
        {
            answer = this.localServer.handle(line);
            isRelayed = false;
        }
        catch (IOException e)
        {
            // The window was reached but failed: answer here rather than leave the request unanswered
            System.err.println("Violet MCP: the window didn't answer (" + e + "), answering without it");
            answer = this.localServer.handle(line);
            isRelayed = false;
        }
        addIfAny(lines, answer);
        if (this.isInitialized && this.isRelaying != null && this.isRelaying != isRelayed)
        {
            lines.add(TOOLS_CHANGED);
        }
        this.isRelaying = isRelayed;
        return lines;
    }

    /**
     * @return the answer of the window's server, null for a notification
     * @throws ConnectException if no window listens
     */
    private String relay(String message) throws IOException
    {
        HttpURLConnection connection = (HttpURLConnection) this.windowAddress.toURL().openConnection();
        try
        {
            connection.setConnectTimeout(CONNECT_TIMEOUT_MILLIS);
            connection.setReadTimeout(READ_TIMEOUT_MILLIS);
            connection.setRequestMethod("POST");
            connection.setDoOutput(true);
            connection.setRequestProperty("Content-Type", "application/json");
            connection.setRequestProperty("Accept", "application/json, text/event-stream");
            byte[] body = message.getBytes(StandardCharsets.UTF_8);
            connection.setFixedLengthStreamingMode(body.length);
            try (OutputStream out = connection.getOutputStream())
            {
                out.write(body);
            }
            int status = connection.getResponseCode();
            if (status == 202)
            {
                return null;
            }
            if (status != 200)
            {
                throw new IOException("HTTP " + status);
            }
            try (InputStream in = connection.getInputStream())
            {
                String answer = new String(in.readAllBytes(), StandardCharsets.UTF_8).trim();
                return answer.isEmpty() ? null : answer;
            }
        }
        finally
        {
            connection.disconnect();
        }
    }

    /**
     * @return the method of a request or notification, null for anything else (a batch, a response, a broken message)
     */
    private String getMethod(String line)
    {
        try
        {
            Object message = getJson().parse(line);
            if (message instanceof Map && ((Map<?, ?>) message).get("method") instanceof String)
            {
                return (String) ((Map<?, ?>) message).get("method");
            }
        }
        catch (IllegalArgumentException e)
        {
            // Answered by the local server: a parse error
        }
        return null;
    }

    private void addIfAny(List<String> lines, String answer)
    {
        if (answer != null)
        {
            lines.add(answer);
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
