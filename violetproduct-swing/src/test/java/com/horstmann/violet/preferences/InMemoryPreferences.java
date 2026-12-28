/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.preferences;

import java.util.Map;
import java.util.TreeMap;
import java.util.prefs.AbstractPreferences;

/**
 * Preferences lost when the tests end
 */
class InMemoryPreferences extends AbstractPreferences
{
    InMemoryPreferences(AbstractPreferences parent, String name)
    {
        super(parent, name);
    }

    @Override
    protected void putSpi(String key, String value)
    {
        this.values.put(key, value);
    }

    @Override
    protected String getSpi(String key)
    {
        return this.values.get(key);
    }

    @Override
    protected void removeSpi(String key)
    {
        this.values.remove(key);
    }

    @Override
    protected void removeNodeSpi()
    {
        this.values.clear();
    }

    @Override
    protected String[] keysSpi()
    {
        return this.values.keySet().toArray(new String[0]);
    }

    @Override
    protected String[] childrenNamesSpi()
    {
        return new String[0]; // the children are all in the cache of AbstractPreferences
    }

    @Override
    protected AbstractPreferences childSpi(String name)
    {
        return new InMemoryPreferences(this, name);
    }

    @Override
    protected void syncSpi()
    {
    }

    @Override
    protected void flushSpi()
    {
    }

    private final Map<String, String> values = new TreeMap<>();
}
