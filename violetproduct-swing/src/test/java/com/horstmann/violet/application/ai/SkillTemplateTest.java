/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.application.ai;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.Test;

/**
 * The skill writes its files with a copy of the page Violet writes around a diagram: both must stay the same
 * shown in place of a missing picture included)
 */
class SkillTemplateTest
{
    @Test
    void shouldKeepTheSkillTemplateTheSameAsViolets() throws IOException
    {
        String violet = read("/com/horstmann/violet/framework/file/persistence/XHTMLFileTemplate.violet.html");
        String skill = read("/ai/violet-uml-editor/assets/template.violet.html");
        assertEquals(violet, skill, "Copy XHTMLFileTemplate.violet.html to the skill's assets/template.violet.html");
    }

    private String read(String path) throws IOException
    {
        try (InputStream in = getClass().getResourceAsStream(path))
        {
            assertNotNull(in, path);
            // Line ends may differ with the checkout
            return new String(in.readAllBytes(), StandardCharsets.UTF_8).replace("\r\n", "\n");
        }
    }
}
