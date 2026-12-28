/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.framework.userpreferences;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import com.horstmann.violet.framework.injection.bean.ManiocFramework.ManagedBean;

/**
 * Bean containing preferences parsed from command line arguments.
 */
@ManagedBean
public class LaunchingPreferences
{

    public static final String DARK_THEME = "dark";
    public static final String LIGHT_THEME = "light";

    public LaunchingPreferences()
    {
        this(new String[0]);
    }

    public LaunchingPreferences(String[] args)
    {
        List<String> argsList = new ArrayList<String>(Arrays.asList(args));
        List<String> optionArgList = new ArrayList<String>();
        for (String arg : argsList)
        {
            if ("-reset".equals(arg))
            {
                this.isResetUserPreferences = true;
                optionArgList.add(arg);
            }
            if ("-english".equals(arg))
            {
                this.isEnglishLanguageForced = true;
                optionArgList.add(arg);
            }
            if ("-help".equals(arg) || "-?".equals(arg))
            {
                this.isHelpRequested = true;
                optionArgList.add(arg);
            }
            if ("-kioskMode".equals(arg))
            {
                this.isKioskMode = true;
                optionArgList.add(arg);
            }
            if (arg.startsWith("-adminPassword="))
            {
                this.adminPassword = arg.substring("-adminPassword=".length());
                optionArgList.add(arg);
            }
            if ("-browserMode".equals(arg))
            {
                this.isBrowserMode = true;
                optionArgList.add(arg);
            }
            if ("-touchScreen".equals(arg))
            {
                this.isTouchScreen = true;
                optionArgList.add(arg);
            }
            if (arg.startsWith("-theme="))
            {
                this.forcedTheme = parseTheme(arg.substring("-theme=".length()));
                optionArgList.add(arg);
            }
            if (arg.startsWith("-systemTheme="))
            {
                this.systemTheme = parseTheme(arg.substring("-systemTheme=".length()));
                optionArgList.add(arg);
            }
            if (arg.startsWith("-file="))
            {
                this.fileToOpen = arg.substring("-file=".length());
                optionArgList.add(arg);
            }
        }
        
    }

    private static String parseTheme(String theme)
    {
        return DARK_THEME.equals(theme) || LIGHT_THEME.equals(theme) ? theme : null;
    }

    public boolean isResetUserPreferences()
    {
        return isResetUserPreferences;
    }

    public boolean isKioskMode()
    {
        return isKioskMode;
    }

    public boolean isEnglishLanguageForced()
    {
        return isEnglishLanguageForced;
    }

    public boolean isHelpRequested()
    {
        return isHelpRequested;
    }

    public String getFileToOpen()
    {
        return fileToOpen;
    }

    public String getAdminPassword()
    {
        return adminPassword;
    }

    public boolean isBrowserMode()
    {
        return isBrowserMode;
    }

    /**
     * @return true when the launcher runs on a touch screen without a mouse (the web page on a tablet or a phone): a drag on
     *         an empty spot of the diagram then moves the view instead of drawing a selection lasso
     */
    public boolean isTouchScreen()
    {
        return isTouchScreen;
    }

    /**
     * @return {@link #DARK_THEME} or {@link #LIGHT_THEME} if a theme is imposed for this launch, or null
     */
    public String getForcedTheme()
    {
        return forcedTheme;
    }

    /**
     * @return {@link #DARK_THEME} or {@link #LIGHT_THEME} if the launcher knows the theme of the system (as a web page does), or null
     */
    public String getSystemTheme()
    {
        return systemTheme;
    }

    private boolean isResetUserPreferences;
    private boolean isKioskMode;
    private String adminPassword = "admin";
    private boolean isEnglishLanguageForced;
    private boolean isHelpRequested;
    private boolean isBrowserMode;
    private boolean isTouchScreen;
    private String fileToOpen;
    private String forcedTheme;
    private String systemTheme;

}
