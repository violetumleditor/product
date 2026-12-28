/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.application.product;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.TimeUnit;

import javax.swing.SwingUtilities;

import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import com.horstmann.violet.application.gui.MainFrame;
import com.horstmann.violet.preferences.InMemoryPreferencesFactory;

/**
 * Each application starts as its main method does, up to its main window, which isn't shown. In a Java of its own, as the services are
 * registered once for all.
 */
class VioletLauncherTest
{
    @TempDir
    Path folder;

    @ParameterizedTest
    @ValueSource(strings = "com.horstmann.violet.application.uml.UmlProduct")
    void shouldStart(String product) throws Exception
    {
        // The tests themselves run without display
        Assumptions.assumeTrue(File.separatorChar == '\\' || System.getenv("DISPLAY") != null, "a window needs a display");
        Path output = this.folder.resolve("output.txt");
        ProcessBuilder builder = new ProcessBuilder(Path.of(System.getProperty("java.home"), "bin", "java").toString(),
                "-Djava.util.prefs.PreferencesFactory=" + InMemoryPreferencesFactory.class.getName(), "-Djava.io.tmpdir=" + this.folder,
                "-Duser.home=" + this.folder, "-Dviolet.rethrowErrors=true", Start.class.getName(), product);
        // Too long for the command line of Windows
        builder.environment().put("CLASSPATH", System.getProperty("surefire.test.class.path", System.getProperty("java.class.path")));
        Process process = builder.redirectErrorStream(true).redirectOutput(output.toFile()).start();
        boolean isOver = process.waitFor(60, TimeUnit.SECONDS);
        process.destroyForcibly();
        String text = Files.readString(output, StandardCharsets.UTF_8);
        assertTrue(isOver, text);
        assertEquals(0, process.exitValue(), text);
        assertTrue(text.contains(Start.STARTED), text);
    }

    static final class Start
    {
        static final String STARTED = "started with ";

        public static void main(String[] args) throws Exception
        {
            IVioletProduct product = (IVioletProduct) Class.forName(args[0]).getDeclaredConstructor().newInstance();
            SwingUtilities.invokeAndWait(() -> {
                VioletLauncher launcher = new VioletLauncher(product, new String[0]);
                launcher.openDiagrams();
                MainFrame mainFrame = launcher.getMainFrame();
                if (mainFrame.getJMenuBar() == null || mainFrame.getJMenuBar().getMenuCount() == 0)
                {
                    throw new IllegalStateException("no menu");
                }
                System.out.println(STARTED + mainFrame.getWorkspaceList().size() + " diagram(s)");
            });
            System.exit(0);
        }
    }
}
