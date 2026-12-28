/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.framework.util;

import java.util.Locale;
import java.util.ResourceBundle;


import com.horstmann.violet.framework.injection.bean.ManiocFramework.ManagedBean;
import com.horstmann.violet.framework.injection.resources.ResourceBundleConstant;

/**
 * The version of Violet and its date
 */
@ManagedBean
public class VersionChecker
{
    /**
     * @return Violet's version number
     */
    public String getAppVersionNumber()
    {
        return getText("app.version.number");
    }

    /**
     * @return Violet's release date
     */
    public String getAppReleaseDate()
    {
        return getText("app.release.date");
    }

    private static String getText(String key)
    {
        return ResourceBundle.getBundle(ResourceBundleConstant.OTHER_STRINGS, Locale.getDefault()).getString(key);
    }
}
