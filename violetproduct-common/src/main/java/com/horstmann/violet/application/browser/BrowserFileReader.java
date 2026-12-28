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
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;

import com.horstmann.violet.framework.file.IFile;
import com.horstmann.violet.framework.file.persistence.IFileReader;

/**
 * File reader that reads diagram files from the storage of the browser.
 * For freshly-opened files (JS→Java transfer) use directory "/str".
 * For re-reading previously saved files use directory "/files".
 */
public class BrowserFileReader implements IFileReader {

    private final String directory;
    private final String filename;

    public BrowserFileReader(String directory, String filename) {
        this.directory = directory;
        this.filename = filename;
    }

    @Override
    public InputStream getInputStream() throws IOException {
        return new FileInputStream(new File(directory, filename));
    }

    @Override
    public IFile getFileDefinition() {
        return new IFile() {
            @Override
            public String getDirectory() {
                return directory;
            }

            @Override
            public String getFilename() {
                return filename;
            }
        };
    }
}
