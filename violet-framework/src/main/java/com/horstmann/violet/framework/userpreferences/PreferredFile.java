/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.framework.userpreferences;

import java.io.IOException;
import java.util.Objects;

import com.horstmann.violet.framework.file.IFile;

/**
 * This class allows to wrap a file definition (composed by <br/>
 * a filename and its location which is called directory) <br/>
 * into a string to be stored into user local preferences.
 * 
 * 
 * @author Alexandre de Pellegrin
 * 
 */
public class PreferredFile implements IFile
{

    /**
     * Creates a wrapper from a filename and its directory
     * 
     * @param filename
     * @param directory
     */
    public PreferredFile(String directory, String filename)
    {
        this.filename = filename;
        this.directory = directory;
    }

    /**
     * Constructs an instance from a generic IFile. Allows to wrap an IFile into a PreferredFile instance
     * 
     * @param aFile
     */
    public PreferredFile(IFile aFile)
    {
        this.filename = aFile.getFilename();
        this.directory = aFile.getDirectory();
        this.isTemporaryFilename = aFile.isTemporaryFilename();
    }

    /**
     * Creates a wrapper from a string from user preferences
     * 
     * @param userPreferenceString
     * @throws IOException if unable to parse input String
     */
    public PreferredFile(String userPreferenceString) throws IOException
    {
        String[] strings = userPreferenceString.split(PreferencesConstant.PATH_SEPARATOR.toString());
        if (strings.length < 2)
        {
            throw new IOException("Unable to parse file path from user preferences");
        }
        this.directory = strings[0];
        this.filename = strings[1];
        // 3rd token added in a later version — default to false for older entries
        this.isTemporaryFilename = strings.length >= 3 && Boolean.parseBoolean(strings[2]);
    }

    /*
     * (non-Javadoc)
     * 
     * @see com.horstmann.violet.framework.preference.IFile#getFilename()
     */
    public String getFilename()
    {
        return filename;
    }

    /*
     * (non-Javadoc)
     * 
     * @see com.horstmann.violet.framework.preference.IFile#getDirectory()
     */
    public String getDirectory()
    {
        return directory;
    }

    public boolean isTemporaryFilename()
    {
        return this.isTemporaryFilename;
    }

    @Override
    public String toString()
    {
        return this.directory + PreferencesConstant.PATH_SEPARATOR.toString() + this.filename
                + PreferencesConstant.PATH_SEPARATOR.toString() + this.isTemporaryFilename;
    }

    @Override
    public int hashCode()
    {
        final int prime = 31;
        int result = 1;
        result = prime * result + ((filename == null) ? 0 : filename.hashCode());
        result = prime * result + ((directory == null) ? 0 : directory.hashCode());
        return result;
    }

    /**
     * Two entries are the same file only if both filename and directory match
     * (same-named files in different directories are distinct entries).
     */
    @Override
    public boolean equals(Object obj)
    {
        if (this == obj) return true;
        if (obj == null) return false;
        if (getClass() != obj.getClass()) return false;
        PreferredFile other = (PreferredFile) obj;
        return Objects.equals(filename, other.filename) && Objects.equals(directory, other.directory);
    }

    /**
     * The file name
     */
    private String filename;

    /**
     * Its location
     */
    private String directory;

    /**
     * Whether the filename was auto-generated (not yet explicitly named by the user)
     */
    private boolean isTemporaryFilename;

}
