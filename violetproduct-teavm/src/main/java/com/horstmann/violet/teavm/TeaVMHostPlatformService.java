package com.horstmann.violet.teavm;

import java.io.IOException;

import org.teavm.jso.browser.Window;

import com.horstmann.violet.framework.platform.HostPlatformType;
import com.horstmann.violet.framework.platform.IHostPlatformService;

/** TeaVM implementation of the framework host contract. */
public class TeaVMHostPlatformService implements IHostPlatformService
{
    @Override
    public HostPlatformType getType()
    {
        return HostPlatformType.TEAVM_BROWSER;
    }

    @Override
    public boolean isBrowser()
    {
        return true;
    }

    @Override
    public boolean openUrl(String url)
    {
        Window.current().open(url, "_blank");
        return true;
    }

    @Override
    public void downloadFile(String filename, String mimeType, byte[] content) throws IOException
    {
        throw new IOException("Not implemented in the TeaVM preview yet");
    }

    @Override
    public void setActiveFilename(String filename)
    {
    }

    @Override
    public void storeTheme(String theme)
    {
    }

    @Override
    public void setUnsavedChanges(boolean unsaved)
    {
    }

    @Override
    public boolean isFullScreenSupported()
    {
        return true;
    }

    @Override
    public boolean isFullScreen()
    {
        return false;
    }

    @Override
    public void toggleFullScreen()
    {
    }
}
