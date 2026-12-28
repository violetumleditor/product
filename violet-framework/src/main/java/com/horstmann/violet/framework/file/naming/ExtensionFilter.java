/*
 Violet UML Editor
 Copyright (C) 2002-2008 Cay S. Horstmann
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.framework.file.naming;

import java.io.File;

import javax.swing.filechooser.FileFilter;

/**
 * A file filter that accepts all files with a given set of extensions.
 */
public class ExtensionFilter extends FileFilter
{


    /**
     * Constructs an extension file filter.
     * 
     * @param description the description (e.g. "Woozle files")
     * @param extensions the accepted extension(e.g.".woozle")
     */
    public ExtensionFilter(String description, String extension)
    {
        this.description = description;
        this.extension = extension;
    }

    public boolean accept(File f)
    {
        if (f.isDirectory()) return true;
        String fname = f.getName().toLowerCase();
        if (fname.endsWith(extension.toLowerCase())) return true;
        return false;
    }

    public String getDescription()
    {
        return description;
    }

    public String getExtension()
    {
        return extension;
    }

    private String description;
    private String extension;
}
