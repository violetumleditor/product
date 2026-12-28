/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.product.diagram.common;

import java.io.File;
import java.io.IOException;
import java.net.URI;
import java.net.URL;

import com.horstmann.violet.framework.file.IFile;
import com.horstmann.violet.framework.file.LocalFile;

/**
 * This class is a link to a physical file. It is used to perform links between diagrams. Tested successfully in applet mode
 * 
 * @author Alexandre de Pellegrin
 * 
 */
public class DiagramLink
{

    /**
     * The file
     */
    private IFile file;
    
    /**
     * Flag to indicate if file needs to be opened
     */
    private Boolean openFlag = Boolean.valueOf(false);

    public DiagramLink()
    {
        super();
    }

    /**
     * Get linked file
     * 
     * @return
     */
    public IFile getFile()
    {
        return this.file;
    }

    /**
     * Set file a link
     * 
     * @param path
     */
    public void setFile(IFile file)
    {
        this.file = file;
    }

    /**
     * Return true if file needs to be opened
     * 
     * @return
     */
    public Boolean getOpenFlag()
    {
        return this.openFlag;
    }

    /**
     * Set flag to indicate if file needs to be opened
     * 
     * @param openFlag
     */
    public void setOpenFlag(Boolean flag)
    {
        this.openFlag = flag;
    }

    /**
     * @deprecated kept for compatibility
     */
    @Deprecated
    public URL getURL()
    {
        if (this.file == null) {
            return null;
        }
        try {
            LocalFile localFile = new LocalFile(this.file);
            File fileImpl = localFile.toFile();
            if (fileImpl.exists()) {
                return fileImpl.toURI().toURL();
            }
            return null;
        } catch (IOException e) { // MalformedURLException is subclass of IOException
            throw new RuntimeException (e);
        }
    }

    /**
     * @deprecated kept for compatibility
     */
    @Deprecated
    public void setURL(URL url)
    {
        try {
            URI uri = url.toURI();
            File fileImpl = new File(uri);
            if (fileImpl.exists()) {
                this.file = new LocalFile(fileImpl);
            }
        } catch (Exception e) {
            throw new RuntimeException (e);
        }
    }
    
}
