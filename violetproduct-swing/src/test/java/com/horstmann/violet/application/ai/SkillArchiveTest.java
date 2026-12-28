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

import com.horstmann.violet.application.home.HomeProduct;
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
        assertArrayEquals(content, entries.get(createResources().getJarEntry()));
        assertTrue(entries.containsKey("violet/SKILL.md"));
        assertTrue(entries.containsKey("violet/scripts/violet.py"));
    }

    @Test
    void shouldGoWithoutTheJarWhenThereIsNone() throws IOException
    {
        Map<String, byte[]> entries = read(null);
        assertFalse(entries.containsKey(createResources().getJarEntry()));
        assertTrue(entries.containsKey("violet/SKILL.md"));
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

    @Test
    void shouldGiveTheHomeEditorASkillOfItsOwnWithTheSharedScriptAndNothingAboutTheOtherDiagrams() throws IOException
    {
        SkillResources resources = new SkillResources(new HomeProduct().getSkill());
        assertTrue(resources.getArchiveName().startsWith("violet-home-editor-skill-"));
        Map<String, byte[]> entries = read(resources, null);
        assertEquals(java.util.Set.of("violet-home/SKILL.md", "violet-home/references/floorplan.md", "violet-home/scripts/catalog.json",
                "violet-home/scripts/violet.py", "violet-home/assets/template.violet.html"), entries.keySet());
        String catalog = new String(entries.get("violet-home/scripts/catalog.json"), StandardCharsets.UTF_8);
        assertTrue(catalog.contains("floorPlanDiagramGraph"));
        assertFalse(catalog.contains("classDiagramGraph"));

        String classic = new String(read(null).get("violet/scripts/catalog.json"), StandardCharsets.UTF_8);
        assertTrue(classic.contains("classDiagramGraph"));
        assertFalse(classic.contains("floorPlanDiagramGraph"));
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
