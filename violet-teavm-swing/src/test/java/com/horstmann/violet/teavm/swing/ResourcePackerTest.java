package com.horstmann.violet.teavm.swing;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.zip.GZIPInputStream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

public class ResourcePackerTest
{
    @Test
    public void shouldPackTheResourcesOfTheApplicationAndThoseOfSwing(@TempDir Path folder) throws IOException
    {
        Path application = Files.createDirectories(folder.resolve("application/texts"));
        Files.writeString(application.resolve("Menu.properties"), "file=File");
        Files.writeString(application.resolve("Menu.java"), "class Menu");
        Path output = folder.resolve("application.data");

        ResourcePacker.pack(List.of(folder.resolve("application")), path -> !path.endsWith(".java"), output);

        String content;
        try (InputStream input = new GZIPInputStream(Files.newInputStream(output)))
        {
            content = new String(input.readAllBytes(), StandardCharsets.ISO_8859_1);
        }
        assertTrue(content.contains("texts/Menu.properties"));
        assertTrue(content.contains("file=File"));
        assertFalse(content.contains("texts/Menu.java"));
        // The texts of Swing in each language
        assertTrue(content.contains("com/sun/swing/internal/plaf/basic/resources/basic_de.properties"));
    }
}
