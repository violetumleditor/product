package com.horstmann.violet.application.mcp;

import java.io.IOException;

/**
 * Turns on and off the MCP server of the Violet window (File &gt; Artificial intelligence), through which an AI assistant writes, renders and
 * shows diagrams in this window. Bound at startup to {@link DesktopMcpServerControl}, or to {@link UnavailableMcpServerControl}
 * where a program can't listen to a port of the computer (the web version).
 */
public interface IMcpServerControl
{
    /**
     * @return false where the server can't run: its menu isn't shown
     */
    boolean isAvailable();

    boolean isRunning();

    /**
     * Starts the server, if not running
     *
     * @throws IOException if it can't listen to its port (another program uses it)
     */
    void start() throws IOException;

    /**
     * Stops the server, if running
     */
    void stop();

    /**
     * @return the address MCP clients connect to, such as {@code http://127.0.0.1:7531/mcp}
     */
    String getAddress();

}
