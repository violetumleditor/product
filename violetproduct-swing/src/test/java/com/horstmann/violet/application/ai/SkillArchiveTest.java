/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.application.ai;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

import org.junit.jupiter.api.Test;

import com.horstmann.violet.application.uml.UmlProduct;
import org.junit.jupiter.api.io.TempDir;

/**
 * The skill handed out by Violet carries Violet's jar, which its script runs to write the files with their pictures
 */
class SkillArchiveTest
{
    @TempDir
    Path folder;

    @Test
    void shouldPutVioletsJarInTheSkill() throws IOException
    {
        Path jar = this.folder.resolve("violet.jar");
        byte[] content = "the jar".getBytes(StandardCharsets.UTF_8);
        Files.write(jar, content);

        Map<String, byte[]> entries = read(jar);
        assertArrayEquals(content, entries.get("skills/violet-uml-editor/assets/violetumleditor.jar"));
        for (String host : new String[] { "codex", "claude" })
        {
            String manifest = new String(entries.get("." + host + "-plugin/plugin.json"), StandardCharsets.UTF_8);
            assertTrue(manifest.contains("\"name\": \"violet-uml-editor\""));
            assertFalse(manifest.contains(SkillResources.VERSION_TOKEN));
        }
        assertEquals(512, javax.imageio.ImageIO.read(new ByteArrayInputStream(entries.get("assets/icon.png"))).getWidth());
        assertTrue(entries.containsKey("skills/violet-uml-editor/SKILL.md"));
        assertTrue(entries.containsKey("skills/violet-uml-editor/scripts/violet.py"));
    }

    @Test
    void shouldGoWithoutTheJarWhenThereIsNone() throws IOException
    {
        Map<String, byte[]> entries = read(null);
        assertFalse(entries.containsKey(createResources().getJarEntry()));
        assertTrue(entries.containsKey("skills/violet-uml-editor/SKILL.md"));
    }

    @Test
    void shouldNameTheArchiveAfterTheVersionOfVioletAndWriteThatNameAsItsComment() throws IOException
    {
        SkillResources resources = createResources();
        String name = resources.getArchiveName();
        assertTrue(name.matches("violet-uml-editor-skill-[A-Za-z0-9._-]+\\.zip"), name);
        assertFalse(name.contains("$"), name);

        Path archive = this.folder.resolve("skill.zip");
        try (java.io.OutputStream out = Files.newOutputStream(archive))
        {
            resources.writeArchive(out, null);
        }
        try (java.util.zip.ZipFile zip = new java.util.zip.ZipFile(archive.toFile()))
        {
            assertEquals(name, zip.getComment());
        }
    }

    private Map<String, byte[]> read(Path jar) throws IOException
    {
        return read(createResources(), jar);
    }

    private Map<String, byte[]> read(SkillResources resources, Path jar) throws IOException
    {
        ByteArrayOutputStream archive = new ByteArrayOutputStream();
        resources.writeArchive(archive, jar);
        Map<String, byte[]> entries = new HashMap<String, byte[]>();
        try (ZipInputStream zip = new ZipInputStream(new ByteArrayInputStream(archive.toByteArray())))
        {
            for (ZipEntry anEntry = zip.getNextEntry(); anEntry != null; anEntry = zip.getNextEntry())
            {
                entries.put(anEntry.getName(), zip.readAllBytes());
            }
        }
        return entries;
    }

    private SkillResources createResources()
    {
        return new SkillResources(new UmlProduct().getSkill());
    }
}
