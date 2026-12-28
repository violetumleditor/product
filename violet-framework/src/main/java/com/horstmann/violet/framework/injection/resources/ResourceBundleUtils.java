/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.framework.injection.resources;

import java.util.Locale;
import java.util.ResourceBundle;

public class ResourceBundleUtils
{

    /**
     * @param obj that we need to look for resource
     * @return the corresponding resource bundle. Ex : ClassDiagramGraph.class -> ClassDiagramGraphStrings.properties
     */
    public static ResourceBundle getStringsResourceBundleForObject(Object obj)
    {
        String fullClassName = obj.getClass().getName();
        String packageClassName = obj.getClass().getPackage().getName();
        String shortClassName = fullClassName.substring(packageClassName.length() + 1);
        return ResourceBundle.getBundle(ResourceBundleConstant.GENERIC_STRINGS.replaceFirst("%", shortClassName), Locale
                .getDefault());
    }

}
