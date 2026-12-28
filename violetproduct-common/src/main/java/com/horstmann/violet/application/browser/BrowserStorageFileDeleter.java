/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.application.browser;

import java.io.File;

import com.horstmann.violet.framework.file.persistence.IFileDeleter;

/**
 * Deletes a file of the storage of the browser, /files.
 */
public class BrowserStorageFileDeleter implements IFileDeleter
{
    private static final String STORAGE_DIRECTORY = BrowserInterfaceService.STORAGE_DIRECTORY;

    public BrowserStorageFileDeleter(String filename)
    {
        this.filename = filename;
    }

    @Override
    public void delete()
    {
        new File(STORAGE_DIRECTORY, this.filename).delete();
    }

    private final String filename;
}
