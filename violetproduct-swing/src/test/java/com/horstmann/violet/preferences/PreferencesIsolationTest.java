/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.preferences;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;

import java.util.prefs.Preferences;

import org.junit.jupiter.api.Test;

import com.horstmann.violet.framework.userpreferences.DefaultUserPreferencesDao;
import com.horstmann.violet.framework.userpreferences.PreferencesConstant;

/**
 * The tests never touch the real preferences of the user
 */
class PreferencesIsolationTest
{
    @Test
    void shouldKeepPreferencesInMemory()
    {
        assertInstanceOf(InMemoryPreferences.class, Preferences.userNodeForPackage(DefaultUserPreferencesDao.class));
        DefaultUserPreferencesDao dao = new DefaultUserPreferencesDao();
        String former = dao.get(PreferencesConstant.LOOK_AND_FEEL, "");
        dao.put(PreferencesConstant.LOOK_AND_FEEL, "test");
        assertEquals("test", new DefaultUserPreferencesDao().get(PreferencesConstant.LOOK_AND_FEEL, ""));
        dao.put(PreferencesConstant.LOOK_AND_FEEL, former);
    }
}
