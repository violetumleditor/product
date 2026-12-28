/*
 Violet UML Editor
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
 * Shows the files of one type in a file chooser, told by the end of their name, and the folders to go through
 */
public class ExtensionFilter extends FileFilter
{
    private final String label;
    private final String suffix;

    /**
     * @param description the type of files, for the user ("PNG images")
     * @param extension the end of their name, dot included (".png"), in any case
     */
    public ExtensionFilter(String description, String extension)
    {
        this.label = description;
        this.suffix = extension;
    }

    @Override
    public String getDescription()
    {
        return this.label;
    }

    public String getExtension()
    {
        return this.suffix;
    }

    @Override
    public boolean accept(File candidate)
    {
        return candidate.isDirectory() || FileNamingService.hasEnding(candidate.getName(), this.suffix);
    }
}
