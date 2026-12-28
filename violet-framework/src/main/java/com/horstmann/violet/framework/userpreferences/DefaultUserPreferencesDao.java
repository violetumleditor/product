/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.framework.userpreferences;

import java.util.prefs.BackingStoreException;
import java.util.prefs.Preferences;

import com.horstmann.violet.framework.injection.bean.ManiocFramework.ManagedBean;

/**
 * Keeps the preferences where Java keeps those of the applications: registry or hidden folder of the user, storage of the
 * browser
 */
@ManagedBean
public class DefaultUserPreferencesDao implements IUserPreferencesDao
{

    /**
     * Gets an instance of the service.
     * 
     * @return an instance of the service
     */
    public DefaultUserPreferencesDao()
    {
        prefs = Preferences.userNodeForPackage(DefaultUserPreferencesDao.class);
    }

    /**
     * @param productNode keeps the preferences of an application of the family apart from those of the others (its opened and
     *            recent files...); null for those of Violet UML Editor, where they have always been
     */
    public DefaultUserPreferencesDao(String productNode)
    {
        this();
        if (productNode != null)
        {
            prefs = prefs.node(productNode);
        }
    }

    public String get(PreferencesConstant key, String defval)
    {
        return prefs.get(key.toString(), defval);
    }

    public void put(PreferencesConstant key, String defval)
    {
        if (defval.equals(prefs.get(key.toString(), null)))
        {
            return;
        }
        prefs.put(key.toString(), defval);
        try
        {
            // Otherwise java.util.prefs writes about every 30 seconds, and a reloaded web page loses what is more recent
            prefs.flush();
        }
        catch (BackingStoreException e)
        {
            // Nothing to do: java.util.prefs tries again by itself
        }
    }

    public void reset()
    {
        for (int i = 0; i < PreferencesConstant.LIST.length; i++)
        {
            prefs.remove(PreferencesConstant.LIST[i].toString());
        }
    }

    private Preferences prefs;

}
