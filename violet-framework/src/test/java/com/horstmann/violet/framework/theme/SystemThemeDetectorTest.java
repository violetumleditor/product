/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.framework.theme;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.horstmann.violet.framework.userpreferences.LaunchingPreferences;

class SystemThemeDetectorTest
{

    @Test
    void readsTheWindowsRegistryOutput()
    {
        assertTrue(SystemThemeDetector.isWindowsOutputDark("    AppsUseLightTheme    REG_DWORD    0x0\r\n"));
        assertFalse(SystemThemeDetector.isWindowsOutputDark("    AppsUseLightTheme    REG_DWORD    0x1\r\n"));
        assertFalse(SystemThemeDetector.isWindowsOutputDark(""));
    }

    @Test
    void readsTheMacOutput()
    {
        assertTrue(SystemThemeDetector.isMacOutputDark("Dark\n"));
        assertFalse(SystemThemeDetector.isMacOutputDark(""));
    }

    @Test
    void readsTheLinuxOutput()
    {
        assertTrue(SystemThemeDetector.isLinuxOutputDark("'prefer-dark'\n"));
        assertTrue(SystemThemeDetector.isLinuxOutputDark("'Adwaita-dark'\n"));
        assertFalse(SystemThemeDetector.isLinuxOutputDark("'default'\n"));
    }

    @Test
    void launchArgumentsGiveTheThemes()
    {
        LaunchingPreferences preferences = new LaunchingPreferences(new String[] { "-theme=dark", "-systemTheme=light" });
        assertEquals(LaunchingPreferences.DARK_THEME, preferences.getForcedTheme());
        assertEquals(LaunchingPreferences.LIGHT_THEME, preferences.getSystemTheme());
    }

    @Test
    void unknownThemesAreIgnored()
    {
        LaunchingPreferences preferences = new LaunchingPreferences(new String[] { "-theme=blue" });
        assertNull(preferences.getForcedTheme());
        assertNull(preferences.getSystemTheme());
    }

}
