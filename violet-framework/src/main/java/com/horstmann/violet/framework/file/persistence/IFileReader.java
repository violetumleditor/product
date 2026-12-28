/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.framework.file.persistence;

import java.io.IOException;
import java.io.InputStream;

import com.horstmann.violet.framework.file.IFile;

/**
 * An FileOpenHandler object handles the stream and name of the file that the user selected for reading.
 */
public interface IFileReader
{

    
    /**
     * Gets the input stream corresponding to the user selection.
     * 
     * @return the input stream
     */
    public InputStream getInputStream() throws IOException;

    /**
     * Gets file definition
     * 
     * @return the file name
     */
    public IFile getFileDefinition() throws IOException;
    
    
    
    


}