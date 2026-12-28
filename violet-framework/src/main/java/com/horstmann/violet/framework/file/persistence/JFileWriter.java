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
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.OutputStream;

import com.horstmann.violet.framework.file.IFile;
/**
 * Standard Java FileSaver implementation
 * 
 * @author Alexandre de Pellegrin
 *
 */
public class JFileWriter implements IFileWriter
{

    public JFileWriter(File f) throws FileNotFoundException
    {
        this.f = f;
        this.out = new FileOutputStream(f);
    }

    
    @Override
    public OutputStream getOutputStream()
    {
        return out;
    }

    @Override
    public IFile getFileDefinition()
    {
        return new IFile()
        {
            @Override
            public String getDirectory() { return f.getParent(); }
            @Override
            public String getFilename()  { return f.getName(); }
        };
    }
    

    private File f;
    private OutputStream out;

}
