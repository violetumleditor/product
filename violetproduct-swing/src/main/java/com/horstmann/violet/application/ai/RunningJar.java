package com.horstmann.violet.application.ai;

import java.io.IOException;
import java.net.URISyntaxException;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.CodeSource;
import java.util.Comparator;
import java.util.Optional;
import java.util.stream.Stream;

import com.horstmann.violet.UMLEditorApplication;

/**
 * Finds the jar of the running Violet, which the skill embeds to write its files with their pictures
 */
public class RunningJar
{
    private static final String JAR_PREFIX = "violetumleditor-";

    /**
     * @return the jar Violet runs from; when it runs from its classes (development, from an IDE), the jar the build made beside
     *         them ({@code violetproduct-swing/target}), if any; else null
     */
    public Path find()
    {
        try
        {
            CodeSource source = UMLEditorApplication.class.getProtectionDomain().getCodeSource();
            URL location = source != null ? source.getLocation() : null;
            if (location == null)
            {
                return null;
            }
            Path path = Path.of(location.toURI());
            if (Files.isRegularFile(path) && path.getFileName().toString().endsWith(".jar"))
            {
                return path;
            }
            if (Files.isDirectory(path) && path.getParent() != null)
            {
                return findBuiltJar(path.getParent());
            }
        }
        catch (URISyntaxException | RuntimeException | IOException e)
        {
            // Not found: the skill goes without it
        }
        return null;
    }

    /**
     * @return the newest jar of the application in the build folder (not the "original-" one, without its libraries), or null
     */
    private Path findBuiltJar(Path folder) throws IOException
    {
        try (Stream<Path> files = Files.list(folder))
        {
            Optional<Path> newest = files.filter(Files::isRegularFile)
                    .filter(p -> p.getFileName().toString().startsWith(JAR_PREFIX) && p.getFileName().toString().endsWith(".jar"))
                    .max(Comparator.comparingLong(p -> p.toFile().lastModified()));
            return newest.orElse(null);
        }
    }
}
