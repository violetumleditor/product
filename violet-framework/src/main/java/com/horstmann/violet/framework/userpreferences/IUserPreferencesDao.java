/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.framework.userpreferences;

/**
 * Interface for services storing and loading user preferences.
 */
public interface IUserPreferencesDao
{

    /**
     * @param key which preference
     * @param defval what to answer when it was never set
     * @return the preference
     */
    public abstract String get(PreferencesConstant key, String defval);

    /**
     * Remembers a preference, in place of the former one
     *
     * @param key which one
     */
    public abstract void put(PreferencesConstant key, String value);

    /**
     * Resets all preferences
     */
    public abstract void reset();

}
