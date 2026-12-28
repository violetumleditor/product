/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.framework.file.persistence;

import java.io.File;

/**
 * Standard Java filesystem implementation of {@link IFileDeleter}.
 */
public class JFileDeleter implements IFileDeleter
{
    public JFileDeleter(File file)
    {
        this.file = file;
    }

    @Override
    public void delete()
    {
        this.file.delete();
    }

    private final File file;
}
