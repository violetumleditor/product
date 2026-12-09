package com.horstmann.violet.framework.platform;

import java.io.IOException;

/** Host-specific operations implemented independently by desktop and browser products. */
public interface IHostPlatformService
{
    HostPlatformType getType();
    boolean isBrowser();
    boolean openUrl(String url);
    void downloadFile(String filename, String mimeType, byte[] content) throws IOException;
    void setActiveFilename(String filename);
    void storeTheme(String theme);
    void setUnsavedChanges(boolean unsaved);
    boolean isFullScreenSupported();
    boolean isFullScreen();
    void toggleFullScreen();
}
