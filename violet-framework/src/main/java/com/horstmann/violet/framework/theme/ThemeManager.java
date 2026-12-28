/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.framework.theme;

import java.util.ArrayList;
import java.util.List;

import com.horstmann.violet.framework.injection.bean.ManiocFramework.InjectedBean;
import com.horstmann.violet.framework.injection.bean.ManiocFramework.ManagedBean;
import com.horstmann.violet.framework.injection.bean.ManiocFramework.PostConstruct;
import com.horstmann.violet.framework.userpreferences.LaunchingPreferences;
import com.horstmann.violet.framework.userpreferences.UserPreferencesService;

/**
 * Manages GUI themes
 * 
 * @author Alexandre de Pellegrin
 * 
 */
@ManagedBean
public class ThemeManager
{

    /**
     * Private constructor for singleton pattern
     */
    public ThemeManager()
    {
        ThemeManager.setInstance(this);
    }
    
    
    @PostConstruct
    public void initialize() {
        ITheme theme1 = new ClassicMetalTheme();
        ITheme theme4 = new DarkBlueTheme();
        ITheme theme5 = new FlatLightTheme();
        List<ITheme> themeList = new ArrayList<ITheme>();
        themeList.add(theme1);
        themeList.add(theme4);
        themeList.add(theme5);
        this.installedThemes = themeList;
        applyPreferedTheme();
    }   


    /**
     * Sets unique instance
     * 
     * @param t
     */
    private static void setInstance(ThemeManager t)
    {
        ThemeManager.instance = t;
    }

    /**
     * @return a single ptivate instance
     */
    public static ThemeManager getInstance()
    {
        return ThemeManager.instance;
    }

    /**
     * @return installed look and feels infos
     */
    public ThemeInfo[] getInstalledThemeInfos()
    {
        List<ThemeInfo> infos = new ArrayList<ThemeInfo>();
        for (ITheme aTheme : this.installedThemes)
        {
            infos.add(aTheme.getThemeInfo());
        }
        return infos.toArray(new ThemeInfo[infos.size()]);
    }

    /**
     * Applies the theme forced by the user, or else the theme matching the operating system. Only for standalone mode (not Eclipse
     * plugin mode for example)
     *
     */
    public void applyPreferedTheme()
    {
        String forcedTheme = this.launchingPreferences.getForcedTheme();
        if (forcedTheme != null)
        {
            switchToTheme(getThemeClassName(LaunchingPreferences.DARK_THEME.equals(forcedTheme)));
            return;
        }
        String className = getPreferedLookAndFeel();
        switchToTheme(className.isEmpty() ? getThemeClassName(isSystemThemeDark()) : className);
    }

    private boolean isSystemThemeDark()
    {
        String systemTheme = this.launchingPreferences.getSystemTheme();
        if (systemTheme != null)
        {
            return LaunchingPreferences.DARK_THEME.equals(systemTheme);
        }
        return SystemThemeDetector.isSystemThemeDark();
    }

    private String getThemeClassName(boolean isDark)
    {
        return (isDark ? DarkBlueTheme.class : FlatLightTheme.class).getName();
    }

    /**
     * Switches between the light and the dark theme, and remembers this choice as the user prefered theme
     */
    public void toggleDarkTheme()
    {
        String className = getThemeClassName(!this.currentTheme.isDark());
        setPreferedLookAndFeel(className);
        switchToTheme(className);
    }

    public void setPreferedLookAndFeel(String className)
    {
        this.userPreferencesServices.setPreferedLookAndFeel(className);
    }

    public String getPreferedLookAndFeel()
    {
        return this.userPreferencesServices.getPreferedLookAndFeel();
    }

    private void switchToTheme(String themeClassName)
    {
        // The former "Dark Ambiance" theme (removed with its look and feel library) gives way to the dark one
        if (themeClassName.endsWith(".DarkAmbianceTheme"))
        {
            themeClassName = getThemeClassName(true);
        }
        for (ITheme aTheme : this.installedThemes)
        {
            if (themeClassName.equals(aTheme.getClass().getName()))
            {
                switchToTheme(aTheme);
                return;
            }
        }
        // Default case
        switchToTheme(this.installedThemes.get(this.installedThemes.size() -1));
    }

    /**
     * Switch to a specific theme
     * 
     * @param aTheme t
     */
    public void switchToTheme(ITheme aTheme)
    {
        currentTheme = aTheme;
        currentTheme.activate();
    }

    /**
     * @return current theme
     */
    public ITheme getTheme()
    {
        return currentTheme;
    }

    /**
     * @return installed themes
     */
    public List<ITheme> getInstalledThemes()
    {
        return installedThemes;
    }


    
    /**
     * Single instance
     */
    private static ThemeManager instance;

    /**
     * Current graphical theme
     */
    private ITheme currentTheme;

    /**
     * Installed Themes
     */
    private List<ITheme> installedThemes = new ArrayList<ITheme>();
    
    @InjectedBean
    private UserPreferencesService userPreferencesServices;

    @InjectedBean
    private LaunchingPreferences launchingPreferences;

}