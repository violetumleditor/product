/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.application.ai;

import java.io.IOException;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.CodeSource;
import java.util.Comparator;
import java.util.Optional;
import java.util.stream.Stream;

/**
 * Finds the jar of the running Violet, which the skill embeds to write its files with their pictures
 */
public class RunningJar
{
    private static final String JAR_PREFIX = "violetumleditor-";

    /** The module of this class */
    private static final String MODULE = "violetproduct-common";

    /** The module which builds the jar of the application, beside this one */
    private static final String APPLICATION_MODULE = "violetproduct-swing";

    /**
     * @return the jar Violet runs from; when it runs from its classes (development, from an IDE), the jar the build made beside
     *         them ({@code violetproduct-swing/target}), if any; else null
     */
    public Path find()
    {
        try
        {
            CodeSource source = RunningJar.class.getProtectionDomain().getCodeSource();
            URL location = source != null ? source.getLocation() : null;
            if (location == null)
            {
                return findFromClassResource();
            }
            Path path = Path.of(location.toURI());
            if (Files.isRegularFile(path) && path.getFileName().toString().endsWith(".jar"))
            {
                // The jar of this module alone runs nothing
                return path.getFileName().toString().startsWith(MODULE + "-") ? null : path;
            }
            // .../violetproduct-common/target/classes
            Path module = Files.isDirectory(path) && path.getParent() != null ? path.getParent().getParent() : null;
            Path application = module != null ? module.resolveSibling(APPLICATION_MODULE).resolve("target") : null;
            if (application != null && Files.isDirectory(application))
            {
                return findBuiltJar(application);
            }
        }
        catch (URISyntaxException | RuntimeException | IOException e)
        {
            // Not found: the skill goes without it
        }
        return null;
    }

    /**
     * @return the jar holding the class of the application, read from its resource URL ({@code jar:file:/...!/...}), when the
     *         Java running Violet gives no code source; else null
     */
    private Path findFromClassResource() throws URISyntaxException
    {
        URL resource = RunningJar.class.getResource(RunningJar.class.getSimpleName() + ".class");
        if (resource == null || !"jar".equals(resource.getProtocol()))
        {
            return null;
        }
        String url = resource.toString();
        int separator = url.indexOf("!/");
        if (separator < 0)
        {
            return null;
        }
        Path path = Path.of(new URI(url.substring("jar:".length(), separator)));
        return Files.isRegularFile(path) ? path : null;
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
