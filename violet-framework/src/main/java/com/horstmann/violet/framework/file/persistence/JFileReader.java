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
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;

import com.horstmann.violet.framework.file.IFile;
import com.horstmann.violet.framework.file.LocalFile;

public class JFileReader implements IFileReader
{

    public JFileReader(File f) throws FileNotFoundException
    {
        this.f = f; 
        this.in = new FileInputStream(f);
    }

    @Override
    public InputStream getInputStream()
    {
        return in;
    }
    
    @Override
    public IFile getFileDefinition() throws IOException
    {
        return new LocalFile(this.f);
    }

    private InputStream in;

    private File f;


}
