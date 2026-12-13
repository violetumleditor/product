package com.horstmann.violet.application.mcp;

import java.io.IOException;

import com.horstmann.violet.framework.injection.bean.ManiocFramework.ManagedBean;

/**
 * Where no MCP server can run (the web version: a page can't listen to a port): the menu is left out
 */
@ManagedBean(registeredManually = true)
public class UnavailableMcpServerControl implements IMcpServerControl
{
    @Override
    public boolean isAvailable()
    {
        return false;
    }

    @Override
    public boolean isRunning()
    {
        return false;
    }

    @Override
    public void start() throws IOException
    {
        throw new IOException("No MCP server here");
    }

    @Override
    public void stop()
    {
        // Never running
    }

    @Override
    public String getAddress()
    {
        return "";
    }

}
