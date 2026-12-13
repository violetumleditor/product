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
 * The skill {@value #SKILL_NAME} packaged with Violet (resources folder {@code ai/}: {@code ai/violet/SKILL.md}, its
 * references, scripts and assets), handed out as a zip archive by File &gt; Artificial intelligence, by the command line
 * ({@code -writeSkill}) and by the page get-skill.html of the website. Read once from the jar (or the classes folder) and kept: a
 * few hundred kilobytes of text. Read with {@link ZipFile}, not a zip file system, which the browser's Java may not have.
 */
public class SkillResources
{
    /** Name of the skill and of its folder */
    public static final String SKILL_NAME = "violet";

    /**
     * Start of the name offered for the archive of the skill, followed by the version of Violet and {@code .zip}
     * ({@link #getArchiveName()}): telling where it comes from among the user's downloads. Only the file's name: the folder inside
     * it, and the name in SKILL.md, stay {@value #SKILL_NAME}, which is what the assistants call it (/violet)
     */
    private static final String ARCHIVE_PREFIX = "violet-uml-editor-skill-";

    /** Folder of the resources holding the skill's folder */
    private static final String FOLDER = "ai";

    private static final String MAIN_FILE = SKILL_NAME + "/SKILL.md";

    /**
     * Written in the skill's files (catalog.json, SKILL.md) where the version of Violet goes, replaced when they are read by the
     * version of the running Violet: the files the skill writes then name the true version (2.8.0-SNAPSHOT included)
     */
    public static final String VERSION_TOKEN = "@VIOLET_VERSION@";

    /** Where Violet's jar goes in the archive of the skill, as its script looks for it */
    public static final String JAR_ENTRY = SKILL_NAME + "/assets/violetumleditor.jar";

    /** Version of a development build, whose number isn't known (the page then says "development build") */
    private static final String UNKNOWN_VERSION = "0.0.0";

    /** The files of the skill: path under {@value #FOLDER} (e.g. {@code violet/SKILL.md}) to text, SKILL.md first */
    private Map<String, String> files;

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
        return ARCHIVE_PREFIX + getVioletVersion() + ".zip";
    }

    /**
     * Writes the skill as a zip archive holding its folder, the form assistants install a skill from, with Violet's jar: its
     * script runs it, where Java is, to write the files with their pictures and the version of that jar. The archive's comment is
     * its {@link #getArchiveName() name}, which get-skill.html reads to offer it under that name.
     *
     * @param out where to write it, left open
     * @param violetJar Violet's jar, put in the skill as {@link #JAR_ENTRY}, or null for a skill without it (files written without
     *            pictures)
     */
    public void writeArchive(OutputStream out, Path violetJar) throws IOException
    {
        ZipOutputStream zip = new ZipOutputStream(out);
        zip.setComment(getArchiveName());
        if (violetJar != null)
        {
            zip.putNextEntry(new ZipEntry(JAR_ENTRY));
            Files.copy(violetJar, zip);
            zip.closeEntry();
        }
        for (Map.Entry<String, String> aFile : getFiles().entrySet())
        {
            zip.putNextEntry(new ZipEntry(aFile.getKey()));
            zip.write(aFile.getValue().getBytes(StandardCharsets.UTF_8));
            zip.closeEntry();
        }
        zip.finish();
    }

    /**
     * @return the files of the skill, path (e.g. {@code violet/SKILL.md}) to text, the version of Violet written in; SKILL.md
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
        URL main = SkillResources.class.getClassLoader().getResource(FOLDER + "/" + MAIN_FILE);
        if (main == null)
        {
            throw new IllegalStateException("The skill isn't packaged: " + FOLDER + "/" + MAIN_FILE + " not found");
        }
        try
        {
            Map<String, byte[]> found;
            if ("jar".equals(main.getProtocol()))
            {
                // jar:file:/.../violetumleditor.jar!/ai/violet/SKILL.md
                String path = main.toString();
                URI jar = new URI(path.substring("jar:".length(), path.indexOf("!/")));
                found = readFromJar(new File(jar));
            }
            else
            {
                found = readFromFolder(Path.of(main.toURI()).getParent().getParent());
            }
            String version = getVioletVersion();
            Map<String, String> sorted = new LinkedHashMap<String, String>();
            sorted.put(MAIN_FILE, null);
            for (Map.Entry<String, byte[]> aFile : new TreeMap<String, byte[]>(found).entrySet())
            {
                sorted.put(aFile.getKey(), new String(aFile.getValue(), StandardCharsets.UTF_8).replace(VERSION_TOKEN, version));
            }
            return sorted;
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

    private Map<String, byte[]> readFromJar(File jar) throws IOException
    {
        Map<String, byte[]> found = new TreeMap<String, byte[]>();
        String prefix = FOLDER + "/" + SKILL_NAME + "/";
        try (ZipFile zip = new ZipFile(jar))
        {
            Enumeration<? extends ZipEntry> entries = zip.entries();
            while (entries.hasMoreElements())
            {
                ZipEntry anEntry = entries.nextElement();
                if (!anEntry.isDirectory() && anEntry.getName().startsWith(prefix))
                {
                    try (InputStream in = zip.getInputStream(anEntry))
                    {
                        found.put(anEntry.getName().substring(FOLDER.length() + 1), in.readAllBytes());
                    }
                }
            }
        }
        return found;
    }

    private Map<String, byte[]> readFromFolder(Path folder) throws IOException
    {
        Map<String, byte[]> found = new TreeMap<String, byte[]>();
        Path skill = folder.resolve(SKILL_NAME);
        try (Stream<Path> walk = Files.walk(skill))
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
