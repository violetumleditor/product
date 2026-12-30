/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.application.ai;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.UncheckedIOException;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Enumeration;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.MissingResourceException;
import java.util.ResourceBundle;
import java.util.TreeMap;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipOutputStream;

import com.horstmann.violet.framework.injection.resources.ResourceBundleConstant;

/**
 * The files of the skill of the running application ({@link AiSkill}), packaged with Violet (resources folder {@code ai/}),
 * handed out as a zip archive by File &gt; Artificial intelligence, by the command line ({@code -writeSkill}) and by the page
 * get-skill.html of the website. Read once from the jar (or the classes folder) and kept: a few hundred kilobytes of text. Read
 * with {@link ZipFile}, not a zip file system, which the browser's Java may not have.
 */
public class SkillResources
{
    /** Folder of the skill whose files the others share */
    private static final String SHARED_SKILL = "violet-uml-editor";

    /** Folder of the resources holding the skill's folder */
    private static final String FOLDER = "ai";

    private static final String MAIN_FILE = "SKILL.md";

    /**
     * Written in the skill's files (catalog.json, SKILL.md) where the version of Violet goes, replaced when they are read by the
     * version of the running Violet: the files the skill writes then name the true version (2.8.0-SNAPSHOT included)
     */
    public static final String VERSION_TOKEN = "@VIOLET_VERSION@";

    /** Where Violet's jar goes in the archive of the skill, as its script looks for it */
    private static final String JAR_FILE = "assets/violetumleditor.jar";

    /** Version of a development build, whose number isn't known (the page then says "development build") */
    private static final String UNKNOWN_VERSION = "0.0.0";

    /** The files of the skill: path under {@value #FOLDER} (e.g. {@code violet-uml-editor/SKILL.md}) to text, SKILL.md first */
    private Map<String, String> files;

    private final AiSkill skill;

    public SkillResources(AiSkill skill)
    {
        this.skill = skill;
    }

    /**
     * @return where Violet's jar goes in the archive
     */
    public String getJarEntry()
    {
        return "skills/" + this.skill.name() + "/" + JAR_FILE;
    }

    /**
     * @return the number of files of the skill
     */
    public int getSkillFileCount()
    {
        return getFiles().size();
    }

    /**
     * @return the name offered for the archive of the skill, suffixed with the version of the running Violet:
     *         {@code violet-uml-editor-skill-2.4.0-SNAPSHOT.zip}
     */
    public String getArchiveName()
    {
        return this.skill.archivePrefix() + getVioletVersion() + ".zip";
    }

    /**
     * Writes the skill as a zip archive holding its folder, the form assistants install a skill from, with Violet's jar: its
     * script runs it, where Java is, to write the files with their pictures and the version of that jar. The archive's comment is
     * its {@link #getArchiveName() name}, which get-skill.html reads to offer it under that name.
     *
     * @param out where to write it, left open
     * @param violetJar Violet's jar, put in the skill as {@link #getJarEntry()}, or null for a skill without it (files written without
     *            pictures)
     */
    public void writeArchive(OutputStream out, Path violetJar) throws IOException
    {
        ZipOutputStream zip = new ZipOutputStream(out);
        zip.setComment(getArchiveName());
        if (violetJar != null)
        {
            zip.putNextEntry(new ZipEntry(getJarEntry()));
            Files.copy(violetJar, zip);
            zip.closeEntry();
        }
        for (Map.Entry<String, String> aFile : getFiles().entrySet())
        {
            zip.putNextEntry(new ZipEntry("skills/" + aFile.getKey()));
            zip.write(aFile.getValue().getBytes(StandardCharsets.UTF_8));
            zip.closeEntry();
        }
        // Keep binary artwork outside the UTF-8 skill folder. Only the running product supplies metadata.
        for (String entry : new String[] { ".codex-plugin/plugin.json", ".claude-plugin/plugin.json", "assets/icon.png" })
        {
            String resource = "/plugins/" + this.skill.name() + "/" + entry;
            try (InputStream in = SkillResources.class.getResourceAsStream(resource))
            {
                if (in == null)
                {
                    throw new IOException("Missing plugin resource: " + resource);
                }
                zip.putNextEntry(new ZipEntry(entry));
                if (entry.endsWith(".json"))
                {
                    String manifest = new String(in.readAllBytes(), StandardCharsets.UTF_8);
                    zip.write(manifest.replace(VERSION_TOKEN, getVioletVersion()).getBytes(StandardCharsets.UTF_8));
                }
                else
                {
                    in.transferTo(zip);
                }
                zip.closeEntry();
            }
        }
        zip.finish();
    }

    /**
     * @return the files of the skill, path (e.g. {@code violet-uml-editor/SKILL.md}) to text, the version of Violet written in; SKILL.md
     *         first, then by path
     */
    public Map<String, String> getFiles()
    {
        if (this.files == null)
        {
            this.files = readFiles();
        }
        return this.files;
    }

    private Map<String, String> readFiles()
    {
        String version = getVioletVersion();
        Map<String, byte[]> found = new TreeMap<String, byte[]>(readFolder(this.skill.name()));
        if (!this.skill.sharedFiles().isEmpty())
        {
            Map<String, byte[]> shared = readFolder(SHARED_SKILL);
            for (String aFile : this.skill.sharedFiles())
            {
                if (!shared.containsKey(aFile))
                {
                    throw new IllegalStateException("The skill isn't packaged: " + aFile + " not found");
                }
                found.putIfAbsent(aFile, shared.get(aFile));
            }
        }
        Map<String, String> sorted = new LinkedHashMap<String, String>();
        sorted.put(this.skill.name() + "/" + MAIN_FILE, null);
        for (Map.Entry<String, byte[]> aFile : found.entrySet())
        {
            sorted.put(this.skill.name() + "/" + aFile.getKey(),
                    new String(aFile.getValue(), StandardCharsets.UTF_8).replace(VERSION_TOKEN, version));
        }
        return sorted;
    }

    /**
     * @return the files of a skill's folder, by path within it
     */
    private Map<String, byte[]> readFolder(String name)
    {
        String folder = FOLDER + "/" + name + "/";
        URL main = SkillResources.class.getClassLoader().getResource(folder + MAIN_FILE);
        if (main == null)
        {
            throw new IllegalStateException("The skill isn't packaged: " + folder + MAIN_FILE + " not found");
        }
        try
        {
            if ("jar".equals(main.getProtocol()))
            {
                // jar:file:/.../violetumleditor.jar!/ai/violet-uml-editor/SKILL.md
                String path = main.toString();
                return readFromJar(new File(new URI(path.substring("jar:".length(), path.indexOf("!/")))), folder);
            }
            return readFromFolder(Path.of(main.toURI()).getParent());
        }
        catch (URISyntaxException | IllegalArgumentException e)
        {
            throw new IllegalStateException(e);
        }
        catch (IOException e)
        {
            throw new UncheckedIOException(e);
        }
    }

    private Map<String, byte[]> readFromJar(File jar, String folder) throws IOException
    {
        Map<String, byte[]> found = new TreeMap<String, byte[]>();
        try (ZipFile zip = new ZipFile(jar))
        {
            Enumeration<? extends ZipEntry> entries = zip.entries();
            while (entries.hasMoreElements())
            {
                ZipEntry anEntry = entries.nextElement();
                if (!anEntry.isDirectory() && anEntry.getName().startsWith(folder))
                {
                    try (InputStream in = zip.getInputStream(anEntry))
                    {
                        found.put(anEntry.getName().substring(folder.length()), in.readAllBytes());
                    }
                }
            }
        }
        return found;
    }

    private Map<String, byte[]> readFromFolder(Path folder) throws IOException
    {
        Map<String, byte[]> found = new TreeMap<String, byte[]>();
        try (Stream<Path> walk = Files.walk(folder))
        {
            for (Path aPath : (Iterable<Path>) walk.filter(Files::isRegularFile)::iterator)
            {
                found.put(folder.relativize(aPath).toString().replace('\\', '/'), Files.readAllBytes(aPath));
            }
        }
        return found;
    }

    /**
     * @return the version of the running Violet, as its saved files write it (written in by the Maven build)
     */
    private String getVioletVersion()
    {
        try
        {
            String version = ResourceBundle.getBundle(ResourceBundleConstant.OTHER_STRINGS, Locale.ROOT).getString("app.version.number");
            return version == null || version.isBlank() || version.startsWith("$") ? UNKNOWN_VERSION : version.strip();
        }
        catch (MissingResourceException e)
        {
            return UNKNOWN_VERSION;
        }
    }
}
