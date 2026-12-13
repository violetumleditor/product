package com.horstmann.violet.application.mcp;

import java.io.IOException;
import java.nio.file.Path;

import com.horstmann.violet.framework.injection.bean.ManiocFramework.ManagedBean;
import com.horstmann.violet.mcpserver.McpHttpServer;
import com.horstmann.violet.mcpserver.VioletMcpServer;

/**
 * The MCP server of the Violet window on the desktop: listens to a port of this computer only (see {@link McpHttpServer}) and
 * shows the diagrams in this window ({@link WindowDiagramViewer}).
 */
@ManagedBean(registeredManually = true)
public class DesktopMcpServerControl implements IMcpServerControl
{
    private final int port;

    private final Path folder;

    private McpHttpServer httpServer;

    /**
     * @param port local port to listen to, 0 for {@link McpHttpServer#DEFAULT_PORT}
     * @param folder folder of the relative paths given to the tools
     */
    public DesktopMcpServerControl(int port, Path folder)
    {
        this.port = port > 0 ? port : McpHttpServer.DEFAULT_PORT;
        this.folder = folder;
    }

    @Override
    public boolean isAvailable()
    {
        return true;
    }

    @Override
    public boolean isRunning()
    {
        return getHttpServer().isRunning();
    }

    @Override
    public void start() throws IOException
    {
        getHttpServer().start();
    }

    @Override
    public void stop()
    {
        getHttpServer().stop();
    }

    @Override
    public String getAddress()
    {
        return getHttpServer().getAddress();
    }

    private McpHttpServer getHttpServer()
    {
        if (this.httpServer == null)
        {
            VioletMcpServer server = new VioletMcpServer(this.folder, new WindowDiagramViewer(), false);
            this.httpServer = new McpHttpServer(server, this.port);
        }
        return this.httpServer;
    }
}
