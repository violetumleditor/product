/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.framework.shape.library.common;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Where the files of the user libraries are kept: a folder ({@code ~/.violet/libraries} on the desktop, the storage of the
 * browser in the web version), or nowhere (tests: the libraries live in memory only). Plain streams only: the only operations
 * known to work on the storage of the browser.
 */
public class UserLibraryStorage
{
    /**
     * @param directory the folder of the files, created when the first one is written; null to keep nothing
     * @param fileSuffix end of the names of the files of the libraries
     */
    public UserLibraryStorage(File directory, String fileSuffix)
    {
        this.directory = directory;
        this.fileSuffix = fileSuffix;
    }

    /**
     * @return the text of each file of a library, by file name, in the order of their names; the unreadable ones left aside
     */
    public Map<String, String> readAll()
    {
        Map<String, String> result = new LinkedHashMap<String, String>();
        File[] files = this.directory == null ? null : this.directory.listFiles();
        if (files == null)
        {
            return result;
        }
        Arrays.sort(files, Comparator.comparing(File::getName));
        for (File aFile : files)
        {
            if (!aFile.isFile() || !aFile.getName().endsWith(this.fileSuffix))
            {
                continue;
            }
            try (InputStream in = new FileInputStream(aFile))
            {
                result.put(aFile.getName(), new String(in.readAllBytes(), StandardCharsets.UTF_8));
            }
            catch (IOException | RuntimeException e)
            {
                // An unreadable file is left aside, the others still offered
            }
        }
        return result;
    }

    /**
     * Writes a file, creating the folder if needed; nothing without folder
     */
    public void write(String fileName, String text) throws IOException
    {
        if (this.directory == null)
        {
            return;
        }
        if (!this.directory.isDirectory() && !this.directory.mkdirs())
        {
            throw new IOException("Unable to create " + this.directory);
        }
        try (OutputStream out = new FileOutputStream(new File(this.directory, fileName)))
        {
            out.write(text.getBytes(StandardCharsets.UTF_8));
        }
    }

    /**
     * Deletes a file; nothing without folder or file
     */
    public void delete(String fileName) throws IOException
    {
        if (this.directory == null)
        {
            return;
        }
        File file = new File(this.directory, fileName);
        if (file.exists() && !file.delete())
        {
            throw new IOException("Unable to delete " + file);
        }
    }

    /**
     * @param libraryName the name of a library
     * @param isTakenElsewhere tells whether a file name is already given to a library not written yet
     * @return a name of file not taken yet, made of the name of the library
     */
    public String createFileName(String libraryName, java.util.function.Predicate<String> isTakenElsewhere)
    {
        String base = libraryName.replaceAll("[^\\p{L}\\p{N} _.-]", "_").trim();
        if (base.isEmpty())
        {
            base = "library";
        }
        if (base.length() > MAX_BASE_LENGTH)
        {
            base = base.substring(0, MAX_BASE_LENGTH);
        }
        String fileName = base + this.fileSuffix;
        for (int i = 2; isTakenElsewhere.test(fileName) || exists(fileName); i++)
        {
            fileName = base + " " + i + this.fileSuffix;
        }
        return fileName;
    }

    private boolean exists(String fileName)
    {
        return this.directory != null && new File(this.directory, fileName).exists();
    }

    /** Longest part of a file name taken from the name of its library */
    private static final int MAX_BASE_LENGTH = 60;

    private final File directory;
    private final String fileSuffix;
}
