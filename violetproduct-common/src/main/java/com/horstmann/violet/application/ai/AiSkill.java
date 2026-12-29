/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.application.ai;

import java.awt.Graphics2D;
import java.awt.geom.Rectangle2D;
import java.util.List;
import java.util.ResourceBundle;

/**
 * The skill an application gives to AI assistants, handed out by File &gt; Artificial intelligence, by the command line and by the
 * website
 *
 * @param name its name and folder, what the user types after "/" in the prompt; its own files are in the resources folder
 *            {@code ai/<name>}
 * @param archivePrefix start of the name of its zip archive, followed by the version
 * @param sharedFiles the files it takes from {@code ai/violet-uml-editor} (script, template, style guide), relative to that folder, so that
 *            they exist once
 * @param texts what the dialog says about it (header.title, header.text, skill.text, skill.point.1...)
 * @param sketch the small diagram of the dialog's picture
 */
public record AiSkill(String name, String archivePrefix, List<String> sharedFiles, ResourceBundle texts, Sketch sketch)
{
    /** Draws a small diagram within a rectangle */
    public interface Sketch
    {
        void paint(Graphics2D g2, AiPalette palette, Rectangle2D area);
    }
}
