package com.horstmann.violet.mcpserver;

import java.io.IOException;
import java.io.OutputStream;
import java.io.UncheckedIOException;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileSystem;
import java.nio.file.FileSystemAlreadyExistsException;
import java.nio.file.FileSystems;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.MissingResourceException;
import java.util.ResourceBundle;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import com.horstmann.violet.framework.injection.resources.ResourceBundleConstant;

/**
 * The skills packaged with the server (resources folder {@code skill/}: {@code skill/violet-diagram/SKILL.md}, its references,
 * scripts and assets, and the files of a sub-folder meant for one assistant), offered as MCP resources {@code skill://<path>} and
 * the skill {@code violet-diagram} as an MCP prompt. They are read once from the jar (or the classes folder) and kept: a few
 * hundred kilobytes of text.
 */
public class SkillResources
{
    /** Name of the skill, its folder and its prompt */
    public static final String SKILL_NAME = "violet-diagram";

    private static final String FOLDER = "skill";

    private static final String SCHEME = "skill://";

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

    /**
     * A file of the skills
     *
     * @param uri {@code skill://} + its path under the skills folder
     * @param mimeType type of its text
     * @param title first title of a Markdown file, else its name
     * @param text its content
     */
    public record SkillFile(String uri, String mimeType, String title, String text)
    {
    }

    private Map<String, SkillFile> files;

    /**
     * @return the answer of resources/list
     */
    public Map<String, Object> listResources()
    {
        List<Object> resources = new ArrayList<Object>();
        for (SkillFile aFile : getFiles().values())
        {
            Map<String, Object> resource = new LinkedHashMap<String, Object>();
            resource.put("uri", aFile.uri());
            resource.put("name", aFile.uri().substring(SCHEME.length()));
            resource.put("title", aFile.title());
            resource.put("description", describe(aFile));
            resource.put("mimeType", aFile.mimeType());
            resource.put("size", aFile.text().getBytes(StandardCharsets.UTF_8).length);
            resources.add(resource);
        }
        Map<String, Object> result = new LinkedHashMap<String, Object>();
        result.put("resources", resources);
        return result;
    }

    /**
     * @param uri the resource asked
     * @return the answer of resources/read, null if no file has this uri
     */
    public Map<String, Object> readResource(String uri)
    {
        SkillFile file = getFiles().get(uri);
        if (file == null)
        {
            return null;
        }
        Map<String, Object> content = new LinkedHashMap<String, Object>();
        content.put("uri", file.uri());
        content.put("mimeType", file.mimeType());
        content.put("text", file.text());
        Map<String, Object> result = new LinkedHashMap<String, Object>();
        result.put("contents", List.of(content));
        return result;
    }

    /**
     * @return the answer of prompts/list: the skill, to start a diagram with it
     */
    public Map<String, Object> listPrompts()
    {
        Map<String, Object> argument = new LinkedHashMap<String, Object>();
        argument.put("name", "request");
        argument.put("description", "The diagram wanted, e.g. \"the class diagram of an online shop\"");
        argument.put("required", false);
        Map<String, Object> prompt = new LinkedHashMap<String, Object>();
        prompt.put("name", SKILL_NAME);
        prompt.put("title", "Draw a Violet diagram");
        prompt.put("description", getSkillDescription());
        prompt.put("arguments", List.of(argument));
        Map<String, Object> result = new LinkedHashMap<String, Object>();
        result.put("prompts", List.of(prompt));
        return result;
    }

    /**
     * @param name the prompt asked
     * @param arguments its arguments, may be null
     * @return the answer of prompts/get, null if there is no such prompt
     */
    public Map<String, Object> getPrompt(String name, Map<String, Object> arguments)
    {
        if (!SKILL_NAME.equals(name))
        {
            return null;
        }
        StringBuilder text = new StringBuilder();
        text.append("Follow this skill to make the diagram. Its other files (references/<key>.md, references/common.md, "
                + "references/style.md, scripts/, assets/) are the resources " + SCHEME + SKILL_NAME + "/<path> of this server: "
                + "read the ones the skill points to. With this server you don't need to run scripts/violet.py: check and look "
                + "at the diagram with the tools check_diagram and render_diagram, then write the file with save_diagram.\n\n");
        text.append(getFiles().get(SCHEME + MAIN_FILE).text());
        Object request = arguments == null ? null : arguments.get("request");
        if (request instanceof String && !((String) request).isBlank())
        {
            text.append("\n\n---\n\nDiagram wanted: ").append(((String) request).strip());
        }
        Map<String, Object> content = new LinkedHashMap<String, Object>();
        content.put("type", "text");
        content.put("text", text.toString());
        Map<String, Object> message = new LinkedHashMap<String, Object>();
        message.put("role", "user");
        message.put("content", content);
        Map<String, Object> result = new LinkedHashMap<String, Object>();
        result.put("description", getSkillDescription());
        result.put("messages", List.of(message));
        return result;
    }

    /**
     * @return the number of files of the skill {@link #SKILL_NAME}
     */
    public int getSkillFileCount()
    {
        return (int) getFiles().keySet().stream().filter(uri -> uri.startsWith(SCHEME + SKILL_NAME + "/")).count();
    }

    /**
     * Writes the skill {@link #SKILL_NAME} as a zip archive holding its folder, the form assistants install a skill from
     *
     * @param out where to write it, left open
     */
    public void writeArchive(OutputStream out) throws IOException
    {
        writeArchive(out, null);
    }

    /**
     * Writes the skill as {@link #writeArchive(OutputStream)} does, with Violet's jar: its script runs it, where Java is, to write
     * the files with their pictures and the version of that jar (never offered as an MCP resource: the server draws them itself)
     *
     * @param out where to write it, left open
     * @param violetJar Violet's jar, put in the skill as {@link #JAR_ENTRY}, or null for a skill without it (files written without
     *            pictures)
     */
    public void writeArchive(OutputStream out, Path violetJar) throws IOException
    {
        ZipOutputStream zip = new ZipOutputStream(out);
        if (violetJar != null)
        {
            zip.putNextEntry(new ZipEntry(JAR_ENTRY));
            Files.copy(violetJar, zip);
            zip.closeEntry();
        }
        for (SkillFile aFile : getFiles().values())
        {
            String path = aFile.uri().substring(SCHEME.length());
            if (path.startsWith(SKILL_NAME + "/"))
            {
                zip.putNextEntry(new ZipEntry(path));
                zip.write(aFile.text().getBytes(StandardCharsets.UTF_8));
                zip.closeEntry();
            }
        }
        zip.finish();
    }

    /**
     * @return the files of the skills by uri, SKILL.md first, then by path
     */
    public Map<String, SkillFile> getFiles()
    {
        if (this.files == null)
        {
            this.files = readFiles();
        }
        return this.files;
    }

    private Map<String, SkillFile> readFiles()
    {
        URL main = SkillResources.class.getClassLoader().getResource(FOLDER + "/" + MAIN_FILE);
        if (main == null)
        {
            throw new IllegalStateException("The skill isn't packaged: " + FOLDER + "/" + MAIN_FILE + " not found");
        }
        try
        {
            URI uri = main.toURI();
            if (!"jar".equals(uri.getScheme()))
            {
                return readFiles(Path.of(uri).getParent().getParent());
            }
            try
            {
                try (FileSystem jar = FileSystems.newFileSystem(uri, Map.of()))
                {
                    return readFiles(jar.provider().getPath(uri).getParent().getParent());
                }
            }
            catch (FileSystemAlreadyExistsException e)
            {
                // Opened by someone else, who will close it
                return readFiles(FileSystems.getFileSystem(uri).provider().getPath(uri).getParent().getParent());
            }
        }
        catch (URISyntaxException e)
        {
            throw new IllegalStateException(e);
        }
        catch (IOException e)
        {
            throw new UncheckedIOException(e);
        }
    }

    private Map<String, SkillFile> readFiles(Path folder) throws IOException
    {
        List<Path> paths;
        try (Stream<Path> walk = Files.walk(folder))
        {
            paths = walk.filter(Files::isRegularFile).sorted((a, b) -> pathOf(folder, a).compareTo(pathOf(folder, b))).toList();
        }
        Map<String, SkillFile> found = new LinkedHashMap<String, SkillFile>();
        String version = getVioletVersion();
        for (Path aPath : paths)
        {
            String path = pathOf(folder, aPath);
            String text = new String(Files.readAllBytes(aPath), StandardCharsets.UTF_8).replace(VERSION_TOKEN, version);
            SkillFile file = new SkillFile(SCHEME + path, getMimeType(path), getTitle(path, text), text);
            if (path.equals(MAIN_FILE))
            {
                Map<String, SkillFile> first = new LinkedHashMap<String, SkillFile>();
                first.put(file.uri(), file);
                first.putAll(found);
                found = first;
            }
            else
            {
                found.put(file.uri(), file);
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

    private String pathOf(Path folder, Path file)
    {
        return folder.relativize(file).toString().replace('\\', '/');
    }

    private String getMimeType(String path)
    {
        if (path.endsWith(".md"))
        {
            return "text/markdown";
        }
        if (path.endsWith(".py"))
        {
            return "text/x-python";
        }
        if (path.endsWith(".json"))
        {
            return "application/json";
        }
        if (path.endsWith(".html"))
        {
            return "text/html";
        }
        return "text/plain";
    }

    private String getTitle(String path, String text)
    {
        if (path.endsWith(".md"))
        {
            for (String aLine : text.split("\n"))
            {
                if (aLine.startsWith("# "))
                {
                    return aLine.substring(2).strip();
                }
            }
        }
        return path.substring(path.lastIndexOf('/') + 1);
    }

    private String describe(SkillFile file)
    {
        String path = file.uri().substring(SCHEME.length());
        if (path.equals(MAIN_FILE))
        {
            return "Skill " + SKILL_NAME + ", to read first: " + getSkillDescription();
        }
        if (path.endsWith("/scripts/catalog.json"))
        {
            return "Catalog of every diagram type (elements, shapes with their drawings, links, rules), read by scripts/violet.py";
        }
        if (path.endsWith("/scripts/violet.py"))
        {
            return "Python 3 script of the skill: completes, checks and wraps a diagram's XML into a .violet.html file";
        }
        if (path.endsWith("/assets/template.violet.html"))
        {
            return "The page Violet writes around a diagram's XML";
        }
        return "Part of the skill " + SKILL_NAME + ": " + file.title();
    }

    /**
     * @return the description in the front matter of SKILL.md
     */
    private String getSkillDescription()
    {
        String text = getFiles().get(SCHEME + MAIN_FILE).text();
        for (String aLine : text.split("\n"))
        {
            if (aLine.startsWith("description:"))
            {
                return aLine.substring("description:".length()).strip();
            }
        }
        return "Writes Violet diagram files";
    }
}
