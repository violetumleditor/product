package com.horstmann.violet.platform.desktop;

import java.awt.Desktop;
import java.io.IOException;
import java.net.URI;

import com.horstmann.violet.framework.platform.HostPlatformType;
import com.horstmann.violet.framework.platform.IHostPlatformService;

/**
 * Desktop implementation of the platform bridge contract.
 */
public class DesktopHostPlatformService implements IHostPlatformService
{

	@Override
	public HostPlatformType getType()
	{
		return HostPlatformType.DESKTOP_SWING;
	}

	@Override
	public boolean isBrowser()
	{
		return false;
	}

	@Override
	public boolean openUrl(String url)
	{
		if (!Desktop.isDesktopSupported())
		{
			return false;
		}
		try
		{
			Desktop.getDesktop().browse(URI.create(url));
			return true;
		}
		catch (IOException | RuntimeException e)
		{
			return false;
		}
	}

	@Override
	public void downloadFile(String filename, String mimeType, byte[] content) throws IOException
	{
		throw new IOException("Downloads are not exposed by the desktop implementation");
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
		return java.awt.GraphicsEnvironment.getLocalGraphicsEnvironment()
				.getDefaultScreenDevice().isFullScreenSupported();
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
