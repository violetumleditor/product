/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.framework.shape.library.ascii;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import com.horstmann.violet.framework.shape.IShape;
import com.horstmann.violet.framework.shape.library.common.LibraryTextFile;
import com.horstmann.violet.framework.shape.library.ShapeLibrary;

/**
 * Imports the libraries of shapes drawn in ASCII ({@code .ascii-shapes.txt}, see {@link LibraryTextFile} for the file and
 * {@link AsciiShapeReader} for the drawings): those the diagrams of shapes list, each found by {@code getResource}. Every shape
 * of such a library is drawn in ASCII: a vector shape there is refused.
 */
public final class AsciiLibraryImporter
{
    /** End of the name of the files of the libraries drawn in ASCII */
    public static final String FILE_SUFFIX = ".ascii-shapes.txt";

    private AsciiLibraryImporter()
    {
    }

    /**
     * @param resources the library files (getResource gives null for a missing one, refused)
     * @return their libraries, in the same order
     * @throws IllegalArgumentException if a library holds a shape not drawn in ASCII
     */
    public static List<ShapeLibrary> load(URL... resources)
    {
        List<ShapeLibrary> libraries = new ArrayList<ShapeLibrary>();
        for (URL aResource : resources)
        {
            Objects.requireNonNull(aResource, "A library file of the shapes is missing");
            String path = aResource.getPath();
            libraries.add(read(readText(aResource), path.substring(path.lastIndexOf('/') + 1)));
        }
        return libraries;
    }

    /**
     * @param text content of the library file
     * @param fileName its name, the name of the library if the file gives none
     * @return the library: its shapes that can be drawn, in the order of the file, and what prevented reading the others
     * @throws IllegalArgumentException if the library holds a shape not drawn in ASCII
     */
    public static ShapeLibrary read(String text, String fileName)
    {
        LibraryTextFile file = LibraryTextFile.parse(text, fileName);
        List<IShape> shapes = new ArrayList<IShape>();
        List<String> errors = new ArrayList<String>();
        for (LibraryTextFile.Block aBlock : file.getBlocks())
        {
            if (aBlock.isVector())
            {
                throw new IllegalArgumentException(fileName + ": the shape " + aBlock.name() + " is not drawn in ASCII");
            }
            AsciiShape shape = AsciiShapeReader.read(aBlock, errors);
            if (shape != null)
            {
                shapes.add(shape);
            }
        }
        return new ShapeLibrary(file.getName(), file.getLocalizedName(), shapes, errors);
    }

    private static String readText(URL resource)
    {
        try (InputStream in = resource.openStream())
        {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
        catch (IOException e)
        {
            throw new UncheckedIOException(e);
        }
    }
}
