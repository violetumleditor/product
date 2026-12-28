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
import java.io.OutputStream;
import java.io.PrintStream;
import java.nio.file.Files;
import java.nio.file.Path;

import com.horstmann.violet.application.ai.AiSkill;
import com.horstmann.violet.application.ai.RunningJar;
import com.horstmann.violet.application.ai.SkillResources;

/**
 * {@code java -jar violetumleditor.jar -writeSkill <file.zip>}: writes the skill of the application as the zip archive assistants
 * install, Violet's jar inside, without any window. The page get-skill.html of the website runs it in the browser to hand the
 * skill out without opening the editor, under the name the archive's comment gives (suffixed with the version of Violet).
 */
public class WriteSkillCommand
{
    /** The option, first argument of the command line */
    public static final String OPTION = "-writeSkill";

    private final AiSkill skill;

    public WriteSkillCommand(AiSkill skill)
    {
        this.skill = skill;
    }

    /**
     * @param args the archive to write
     * @param err where the problems are told
     * @return the exit code: 0 written, 1 the archive couldn't be written, 2 wrong arguments
     */
    public int run(String[] args, PrintStream err)
    {
        if (args.length != 1)
        {
            err.println("Usage: java -jar violetumleditor.jar " + OPTION + " <file .zip>");
            return 2;
        }
        try
        {
            Path archive = Path.of(args[0]);
            Path parent = archive.toAbsolutePath().getParent();
            if (parent != null && !Files.isDirectory(parent))
            {
                Files.createDirectories(parent);
            }
            Path violetJar = new RunningJar().find();
            try (OutputStream out = Files.newOutputStream(archive))
            {
                new SkillResources(this.skill).writeArchive(out, violetJar);
            }
            if (violetJar == null)
            {
                err.println("Skill written without Violet's jar (run from its classes): its files will have no picture");
            }
            return 0;
        }
        catch (IOException | RuntimeException e)
        {
            String message = e.getMessage();
            err.println("Skill not written: " + (message != null && !message.isBlank() ? message : e.getClass().getName()));
            return 1;
        }
    }
}
