/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.application.cli;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * {@code -writeDiagram}, run by the skill violet: the file written as Violet saves it, pictures included
 */
class WriteDiagramCommandTest
{
    @TempDir
    Path folder;

    private final ByteArrayOutputStream errors = new ByteArrayOutputStream();

    @Test
    void shouldWriteTheFileWithItsPictures() throws IOException
    {
        Path source = this.folder.resolve("diagram.violet.html");
        try (InputStream in = getClass().getResourceAsStream("/sample.class.violet.html"))
        {
            assertNotNull(in);
            Files.copy(in, source);
        }
        Path written = this.folder.resolve("written.violet.html");

        assertEquals(0, run(source.toString(), written.toString()), this.errors.toString(StandardCharsets.UTF_8));
        String page = Files.readString(written, StandardCharsets.UTF_8);
        assertTrue(page.contains("class=\"diagram-light\" alt=\"Diagram\" src=\"data:image/png;base64,"), "Light picture missing");
        assertTrue(page.contains("class=\"diagram-dark\" alt=\"Diagram\" src=\"data:image/png;base64,"), "Dark picture missing");
        assertTrue(page.contains("<classDiagramGraph"), "Content missing");
        assertFalse(page.contains("${version}"), "Version left out");
    }

    @Test
    void shouldTellWhyADiagramIsNotWritten() throws IOException
    {
        Path source = this.folder.resolve("broken.xml");
        Files.writeString(source, "not a diagram");
        Path written = this.folder.resolve("written.violet.html");

        assertEquals(1, run(source.toString(), written.toString()));
        assertTrue(this.errors.toString(StandardCharsets.UTF_8).startsWith("Diagram not written: "));
        assertFalse(Files.exists(written));
    }

    @Test
    void shouldTellHowToUseIt()
    {
        assertEquals(2, run("only-one-argument"));
        assertTrue(this.errors.toString(StandardCharsets.UTF_8).startsWith("Usage: "));
    }

    private int run(String... args)
    {
        return new WriteDiagramCommand().run(args, new PrintStream(this.errors, true, StandardCharsets.UTF_8));
    }
}
