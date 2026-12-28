/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.framework.util;

import java.awt.Image;
import java.awt.datatransfer.DataFlavor;
import java.awt.datatransfer.Transferable;
import java.awt.datatransfer.UnsupportedFlavorException;
import java.io.IOException;

/**
 * This class is used to hold an image or a text while on the clipboard.
 * 
 * @author Alexandre de Pellegrin
 */
public class ClipboardPipe implements Transferable
{
    private Image image;
    private String text;

    public ClipboardPipe(Image image)
    {
        this.image = image;
    }

    public ClipboardPipe(String text)
    {
        this.text = text;
    }

    // Returns supported flavors
    public DataFlavor[] getTransferDataFlavors()
    {
        if (this.image != null)
        {
            return new DataFlavor[]
            {
                DataFlavor.imageFlavor
            };
        }
        if (this.text != null)
        {
            return new DataFlavor[]
            {
                DataFlavor.stringFlavor
            };
        }
        return new DataFlavor[] {

        };
    }

    // Returns true if flavor is supported
    public boolean isDataFlavorSupported(DataFlavor flavor)
    {
        if (this.image != null)
        {
            return DataFlavor.imageFlavor.equals(flavor);
        }
        if (this.text != null)
        {
            return DataFlavor.stringFlavor.equals(flavor);
        }
        return false;
    }

    // Returns image or text
    public Object getTransferData(DataFlavor flavor) throws UnsupportedFlavorException, IOException
    {
        if (DataFlavor.imageFlavor.equals(flavor) && this.image != null)
        {
            return this.image;
        }
        else if (DataFlavor.stringFlavor.equals(flavor) && this.text != null)
        {
            return this.text;
        }
        else
        {
            throw new UnsupportedFlavorException(flavor);
        }
    }
}