/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.framework.plugin;

/**
 * This interfaces describes mandatory properties for all plugins
 * 
 * @author Alexandre de Pellegrin
 * 
 */
interface AbstractPlugin
{

    /**
     * @return very short plugin description (ex : Class diagram XMI extension)
     */
    public abstract String getDescription();

    /**
     * 
     * @return plugin's provider or authors
     */
    public abstract String getProvider();

    /**
     * @return plugin's version. Please, keep the pattern aa.bb.cc as major-version.minor-version.patch. (ex : 1.20.0)
     */
    public abstract String getVersion();

}
