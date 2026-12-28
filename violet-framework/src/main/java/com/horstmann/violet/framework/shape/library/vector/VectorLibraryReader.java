/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.framework.shape.library.vector;

import java.util.ArrayList;
import java.util.List;

import com.horstmann.violet.framework.shape.IShape;
import com.horstmann.violet.framework.shape.library.common.LibraryTextFile;
import com.horstmann.violet.framework.shape.library.ShapeLibrary;

/**
 * Reads a library of vector shapes ({@code *.vector-shapes.txt}): the user libraries, made by the import of a Visio stencil or
 * filled from a diagram. A block that isn't a vector shape is left aside, with an error.
 */
public class VectorLibraryReader
{
    /** End of the name of the files of the vector libraries */
    public static final String FILE_SUFFIX = ".vector-shapes.txt";

    /**
     * @param text the library file
     * @param fileName its name, which names the library when it gives no name
     * @return the library read; its errors tell what was left aside
     */
    public ShapeLibrary read(String text, String fileName)
    {
        LibraryTextFile file = LibraryTextFile.parse(text, fileName);
        List<IShape> shapes = new ArrayList<IShape>();
        List<String> errors = new ArrayList<String>();
        for (LibraryTextFile.Block aBlock : file.getBlocks())
        {
            if (!aBlock.isVector())
            {
                errors.add(aBlock.name() + ": not a vector shape");
                continue;
            }
            VectorShape shape = VectorShapeReader.read(aBlock, errors);
            if (shape != null)
            {
                shapes.add(shape);
            }
        }
        return new ShapeLibrary(file.getName(), file.getLocalizedName(), shapes, errors);
    }
}
