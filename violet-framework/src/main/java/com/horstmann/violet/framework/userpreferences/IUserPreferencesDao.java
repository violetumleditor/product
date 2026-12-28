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
     * Gets a previously stored string from the service.
     * 
     * @param key the key of the string
     * @param defval the value to return if no matching value was found
     * @return the value stored with the given key, or defval if none was found
     */
    public abstract String get(PreferencesConstant key, String defval);

    /**
     * Saves a key/value pair for later retrieval.
     * 
     * @param key the key of the string to be stored
     * @param value the value to to be stored
     */
    public abstract void put(PreferencesConstant key, String value);

    /**
     * Resets all preferences
     */
    public abstract void reset();

}
