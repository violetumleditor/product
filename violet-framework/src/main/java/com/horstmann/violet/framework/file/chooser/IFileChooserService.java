/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.framework.file.chooser;

import java.io.IOException;

import com.horstmann.violet.framework.file.IFile;
import com.horstmann.violet.framework.file.naming.ExtensionFilter;
import com.horstmann.violet.framework.file.persistence.IFileDeleter;
import com.horstmann.violet.framework.file.persistence.IFileReader;
import com.horstmann.violet.framework.file.persistence.IFileWriter;


/**
 * Services needed to choose a file on the filesystem when opening or saving a graph. This service 
 * could seem bizarre but, for example, the dialog box will be different when the program
 * is started from Eclipse than when it is started from JavaWebStart. M'kay!!!...
 * @author Alexandre de Pellegrin
 *
 */
public interface IFileChooserService
{

    /**
     * Tests whether the service is provided by WebStart
     * 
     * @return true if this service is provided by WebStart
     */
    public boolean isWebStart();

    /**
     * Pick up a file and return a file handler
     * 
     * @return the Open object for the selected file
     * @throws IOException
     */
    public IFileReader chooseAndGetFileReader(ExtensionFilter... extensions) throws IOException;
    
    /**
     * Returns a file handler to read the given file
     * 
     * @param file : existing file definition
     * @return the Open object for the selected file
     * @throws IOException
     */
    public IFileReader getFileReader(IFile file) throws IOException;

    /**
     * Choose a file and return a file handler to save content 
     * 
     * @param acceptable file filters
     * @return the Save object for the selected file
     * @throws IOException
     */
    public IFileWriter chooseAndGetFileWriter(ExtensionFilter... extensions) throws IOException;

    /**
     * Choose a file and return a file handler to save content, with an optional pre-filled filename.
     *
     * @param suggestedFilename filename to pre-populate in the dialog, or {@code null} for none
     * @param extensions acceptable extension filters
     * @return the Save object for the selected file, or {@code null} if the user cancelled
     * @throws IOException
     */
    public IFileWriter chooseAndGetFileWriter(String suggestedFilename, ExtensionFilter... extensions) throws IOException;
    
    /**
     * Returns a file handler to save the given file
     * 
     * @param extensions acceptable extension filters
     * @return the Save object for the selected file
     * @throws IOException
     */
    public IFileWriter getFileWriter(IFile file) throws IOException;

    /**
     * Returns a deleter for the given file, using the appropriate storage mechanism
     * for the current environment (standard filesystem, browser storage, etc.).
     * Analogous to {@link #getFileWriter(IFile)} for write operations.
     *
     * @param file the file to delete
     * @return an {@link IFileDeleter} bound to that file
     */
    public IFileDeleter getFileDeleter(IFile file);

    /**
     * Renames a stored file, without overwriting another one. Does nothing on the storage if the file hasn't been written yet.
     *
     * @param file the file to rename
     * @param newFilename its new name, in the same directory
     * @throws java.nio.file.FileAlreadyExistsException if another file already has this name
     * @throws IOException if the file can't be renamed
     */
    public void renameFile(IFile file, String newFilename) throws IOException;

    /**
     * Returns the directory used for temporary auto-saves in this environment.
     * For Swing: the OS temporary directory. In the browser: its storage (/files).
     *
     * @return absolute path of the temp directory
     */
    public String getTempDirectory();

}
