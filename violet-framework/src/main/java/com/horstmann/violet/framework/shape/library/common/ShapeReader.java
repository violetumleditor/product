/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.framework.shape.library.common;

import java.util.ArrayList;

import com.horstmann.violet.framework.shape.IShape;
import com.horstmann.violet.framework.shape.library.ascii.AsciiShapeReader;
import com.horstmann.violet.framework.shape.library.vector.VectorShapeReader;

/**
 * Reads the copy of a shape a diagram keeps (a library of one shape, see {@link LibraryTextFile}), whatever its kind: a vector
 * shape ("vector: yes", see {@link VectorShapeReader}), else a shape drawn in ASCII (see {@link AsciiShapeReader})
 */
public final class ShapeReader
{
    private ShapeReader()
    {
    }

    /**
     * @param source the shape as a library of one shape
     * @return the first shape it holds, a new instance; null if it has none that can be drawn
     */
    public static IShape read(String source)
    {
        LibraryTextFile file = LibraryTextFile.parse(source, "");
        if (file.getBlocks().isEmpty())
        {
            return null;
        }
        LibraryTextFile.Block block = file.getBlocks().get(0);
        return block.isVector() ? VectorShapeReader.read(block, new ArrayList<String>())
                : AsciiShapeReader.read(block, new ArrayList<String>());
    }
}
