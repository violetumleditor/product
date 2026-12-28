/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.application.uml;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

import org.junit.jupiter.api.Test;

/**
 * Several stencils are imported at once: those picked, and those of the folders picked, in their sub-folders too
 */
class ImportShapeLibraryCommandTest
{
    @Test
    void shouldTakeTheStencilsOfTheFoldersPicked() throws IOException
    {
        File root = Files.createTempDirectory("stencils").toFile();
        File cisco = new File(root, "Cisco");
        assertTrue(new File(cisco, "Old").mkdirs());
        Files.writeString(new File(root, "Azure.vssx").toPath(), "x");
        Files.writeString(new File(root, "notes.txt").toPath(), "x");
        Files.writeString(new File(cisco, "Routing.VSSX").toPath(), "x");
        Files.writeString(new File(cisco, "Old/Switches.vsx").toPath(), "x");
        Files.writeString(new File(cisco, "Old/Binary.vss").toPath(), "x");

        List<ImportShapeLibraryCommand.PickedFile> files = new ArrayList<ImportShapeLibraryCommand.PickedFile>();
        ImportShapeLibraryCommand.collect(root, 0, files);

        assertEquals(List.of("Azure.vssx", "Switches.vsx", "Routing.VSSX"),
                files.stream().map(ImportShapeLibraryCommand.PickedFile::name).collect(Collectors.toList()));
    }

    @Test
    void shouldKeepAFilePickedByItselfWhateverItsName() throws IOException
    {
        // Picked by itself, an old .vss is tried, so that the user is told why it can't be read
        File file = Files.createTempFile("library", ".vss").toFile();
        List<ImportShapeLibraryCommand.PickedFile> files = new ArrayList<ImportShapeLibraryCommand.PickedFile>();
        ImportShapeLibraryCommand.collect(file, 0, files);
        assertEquals(1, files.size());
    }

    @Test
    void shouldShowTheStencilsAndTheFoldersInTheFileChooser() throws IOException
    {
        ImportShapeLibraryCommand.VisioStencilFilter filter = new ImportShapeLibraryCommand.VisioStencilFilter("Visio");
        File folder = Files.createTempDirectory("stencils").toFile();
        assertTrue(filter.accept(folder));
        assertTrue(filter.accept(new File(folder, "a.vssx")));
        assertTrue(filter.accept(new File(folder, "b.vdx")));
        assertFalse(filter.accept(new File(folder, "c.png")));
        assertTrue(filter.getExtension().startsWith(".vssx,"));
    }
}
