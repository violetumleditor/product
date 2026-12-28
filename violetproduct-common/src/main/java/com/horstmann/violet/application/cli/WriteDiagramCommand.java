/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.application.cli;

import java.io.IOException;
import java.io.PrintStream;
import java.nio.file.Path;

import com.horstmann.violet.framework.injection.bean.ManiocFramework.BeanFactory;
import com.horstmann.violet.framework.userpreferences.LaunchingPreferences;
import com.horstmann.violet.framework.file.persistence.DiagramFiles;
import com.horstmann.violet.product.diagram.abstracts.IGraph;

/**
 * {@code java -jar violetumleditor.jar -writeDiagram <diagram> <file.violet.html>}: writes a diagram as Violet saves it, its light
 * and dark pictures included, without any window. The skill violet, which embeds Violet's jar, runs it so that the files
 * it writes show their diagram wherever they are opened (the preview of an assistant included), with the version of that jar.
 */
public class WriteDiagramCommand
{
    /** The option, first argument of the command line */
    public static final String OPTION = "-writeDiagram";

    /**
     * @param args the diagram to read (its XML content or a whole {@code .violet.html} file), then the file to write
     * @param err where the problems are told
     * @return the exit code: 0 written, 1 the diagram couldn't be read or written, 2 wrong arguments
     */
    public int run(String[] args, PrintStream err)
    {
        if (args.length != 2)
        {
            err.println("Usage: java -jar violetumleditor.jar " + OPTION + " <diagram .xml or .violet.html> <file .violet.html>");
            return 2;
        }
        try
        {
            // Without the application: the beans read while loading a diagram find the launching options
            if (!BeanFactory.getFactory().contains(LaunchingPreferences.class))
            {
                BeanFactory.getFactory().register(LaunchingPreferences.class, new LaunchingPreferences(new String[0]));
            }
            DiagramFiles files = new DiagramFiles();
            IGraph graph = files.read(Path.of(args[0]));
            files.writeHtml(graph, Path.of(args[1]));
            return 0;
        }
        catch (IOException | RuntimeException | LinkageError e)
        {
            String message = e.getMessage();
            err.println("Diagram not written: " + (message != null && !message.isBlank() ? message : e.getClass().getName()));
            return 1;
        }
    }
}
