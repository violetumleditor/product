package com.horstmann.violet.teavm.swing;

import java.io.File;
import java.io.IOException;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.FileSystem;
import java.nio.file.FileSystems;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import org.teavm.diagnostics.DefaultProblemTextConsumer;
import org.teavm.diagnostics.Problem;
import org.teavm.model.CallLocation;
import org.teavm.tooling.TeaVMTargetType;
import org.teavm.tooling.TeaVMTool;
import org.teavm.tooling.TeaVMToolException;
import org.teavm.vm.TeaVMOptimizationLevel;

/**
 * Compiles a Swing application for the web: <code>name.js</code>, its classes with those of Swing taken from the JDK running this
 * build, and <code>name.data</code>, the files that go with them. From the command line:
 *
 * <pre>
 * java -cp &lt;class path&gt; com.horstmann.violet.teavm.swing.WebApplicationBuilder option=value...
 *   main=        the class started by the page
 *   classPath=   the application, this extension and TeaVM
 *   resources=   the parts of the class path whose files go into the archive
 *   leaveOut=    regular expression of the paths which are of no use in the page
 *   work=        folder for the classes of the JDK
 *   output=      path of the result, without extension
 *   readable=    true for a script one can debug: names kept, nothing optimized (four times larger)
 * </pre>
 */
public final class WebApplicationBuilder
{
    /** The patches replace classes of this version of the JDK */
    private static final int JDK_VERSION = 21;

    /** Formats of numbers, dates and texts kept in the page: those of the languages of Violet */
    private static final String LOCALES = "en, en_US, en_GB, fr, fr_FR, de, de_DE, pl, pl_PL";

    public static void main(String[] args) throws IOException, URISyntaxException, TeaVMToolException
    {
        Map<String, String> options = new LinkedHashMap<String, String>();
        for (String arg : args)
        {
            int separator = arg.indexOf('=');
            options.put(arg.substring(0, separator), arg.substring(separator + 1));
        }
        boolean isBuilt = new WebApplicationBuilder(options).build();
        System.exit(isBuilt ? 0 : 1);
    }

    private WebApplicationBuilder(Map<String, String> options)
    {
        this.options = options;
    }

    private boolean build() throws IOException, URISyntaxException, TeaVMToolException
    {
        if (Runtime.version().feature() != JDK_VERSION)
        {
            System.err.println("The web version is built with the classes of the JDK " + JDK_VERSION + ", not " + Runtime.version());
            return false;
        }
        long start = System.currentTimeMillis();
        Path output = Path.of(this.options.get("output")).toAbsolutePath();
        Files.createDirectories(output.getParent());

        Pattern leftOut = Pattern.compile(this.options.getOrDefault("leaveOut", ""));
        ResourcePacker.pack(split(this.options.get("resources")), path -> !leftOut.matcher(path).matches(),
                Path.of(output + ".data"));

        List<Path> classPath = new ArrayList<Path>(prepareJdk(Path.of(this.options.get("work"))));
        classPath.addAll(split(this.options.get("classPath")));
        TeaVMTool tool = createTool(classPath, output);
        tool.generate();
        List<Problem> problems = tool.getProblemProvider().getProblems();
        problems.stream().map(problem -> describe(problem)).distinct().forEach(System.err::println);
        if (!problems.isEmpty() || tool.wasCancelled())
        {
            return false;
        }
        System.out.println(output.getFileName() + ".js: " + Files.size(Path.of(output + ".js")) / 1024 + " KB, "
                + output.getFileName() + ".data: " + Files.size(Path.of(output + ".data")) / 1024 + " KB, "
                + (System.currentTimeMillis() - start) / 1000 + " s");
        return true;
    }

    /**
     * @return the folders of the classes of the JDK, to be read before those of TeaVM
     */
    private static List<Path> prepareJdk(Path work) throws IOException, URISyntaxException
    {
        Path base = work.resolve("java.base");
        Path desktop = work.resolve("java.desktop");
        URI place = WebApplicationBuilder.class.getProtectionDomain().getCodeSource().getLocation().toURI();
        if (Files.isDirectory(Path.of(place)))
        {
            copyPatches(Path.of(place), work, base, desktop);
        }
        else
        {
            try (FileSystem archive = FileSystems.newFileSystem(Path.of(place)))
            {
                copyPatches(archive.getPath("/"), work, base, desktop);
            }
        }
        return List.of(base, desktop);
    }

    private static void copyPatches(Path extension, Path work, Path base, Path desktop) throws IOException
    {
        copy(extension.resolve("patches/java.base"), base);
        Path patches = work.resolve("patches");
        copy(extension.resolve("patches/java.desktop"), patches);
        JdkAssembler.assemble(patches, desktop);
    }

    private static void copy(Path from, Path to) throws IOException
    {
        try (Stream<Path> paths = Files.walk(from))
        {
            for (Path file : (Iterable<Path>) paths.filter(Files::isRegularFile)::iterator)
            {
                Path target = to.resolve(from.relativize(file).toString());
                Files.createDirectories(target.getParent());
                Files.write(target, Files.readAllBytes(file));
            }
        }
    }

    private TeaVMTool createTool(List<Path> classPath, Path output) throws IOException
    {
        boolean isReadable = Boolean.parseBoolean(this.options.get("readable"));
        TeaVMTool tool = new TeaVMTool();
        tool.setTargetType(TeaVMTargetType.JAVASCRIPT);
        tool.setMainClass(this.options.get("main"));
        tool.setTargetDirectory(output.getParent().toFile());
        tool.setTargetFileName(output.getFileName() + ".js");
        tool.setClassPath(classPath.stream().map(Path::toFile).toList());
        List<URL> urls = new ArrayList<URL>();
        for (Path path : classPath)
        {
            urls.add(path.toUri().toURL());
        }
        tool.setClassLoader(new URLClassLoader(urls.toArray(new URL[0]), WebApplicationBuilder.class.getClassLoader()));
        // The threads of Java and what waits (dialogs, files) are turned into callbacks
        tool.setAsyncEnabled(true);
        tool.setStrict(false);
        tool.setObfuscated(!isReadable);
        tool.setOptimizationLevel(isReadable ? TeaVMOptimizationLevel.SIMPLE : TeaVMOptimizationLevel.ADVANCED);
        // More classes than what TeaVM accepts by default
        tool.setMaxTopLevelNames(80000);
        tool.getProperties().setProperty("java.util.locale.available", LOCALES);
        return tool;
    }

    private static String describe(Problem problem)
    {
        DefaultProblemTextConsumer text = new DefaultProblemTextConsumer();
        problem.render(text);
        CallLocation location = problem.getLocation();
        return problem.getSeverity() + " " + text.getText() + (location == null ? "" : "\n    in " + location.getMethod()
                + (location.getSourceLocation() == null ? "" : ", line " + location.getSourceLocation().getLine()));
    }

    private static List<Path> split(String classPath)
    {
        return Stream.of(classPath.split(Pattern.quote(File.pathSeparator))).map(Path::of).filter(Files::exists).toList();
    }

    private final Map<String, String> options;
}
