/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.framework.util;

import java.lang.reflect.Method;

public class BrowserLauncher
{

    public static boolean openURL(String url)
    {
        String osName = System.getProperty("os.name");
        try
        {
            if (osName.startsWith("Mac OS"))
            {
                Class<?> fileMgr = Class.forName("com.apple.eio.FileManager");
                Method openURL = fileMgr.getDeclaredMethod("openURL", new Class<?>[]
                {
                    String.class
                });
                openURL.invoke(null, new Object[]
                {
                    url
                });
            }
            else if (osName.startsWith("Windows")) Runtime.getRuntime().exec(new String[] {"rundll32", "url.dll,FileProtocolHandler", url});
            else
            { // assume Unix or Linux
                String[] browsers =
                {
                        "firefox",
                        "opera",
                        "konqueror",
                        "epiphany",
                        "mozilla",
                        "netscape"
                };
                String browser = null;
                for (int count = 0; count < browsers.length && browser == null; count++)
                    if (Runtime.getRuntime().exec(new String[]
                    {
                            "which",
                            browsers[count]
                    }).waitFor() == 0) browser = browsers[count];
                if (browser == null) throw new Exception("Could not find web browser");
                else Runtime.getRuntime().exec(new String[]
                {
                        browser,
                        url
                });
            }
            return true;
        }
        catch (Exception e)
        {
            return false;
        }
    }

}