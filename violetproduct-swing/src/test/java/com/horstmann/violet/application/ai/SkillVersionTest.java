/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.application.ai;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Locale;
import java.util.ResourceBundle;

import org.junit.jupiter.api.Test;

import com.horstmann.violet.application.uml.UmlProduct;

import com.horstmann.violet.framework.injection.resources.ResourceBundleConstant;

/**
 * The skill handed out by Violet (zip) names the version of the running Violet, which the files it writes show
 */
class SkillVersionTest
{
    @Test
    void shouldGiveTheSkillTheVersionOfTheRunningViolet()
    {
        String version = ResourceBundle.getBundle(ResourceBundleConstant.OTHER_STRINGS, Locale.ROOT).getString("app.version.number");
        SkillResources resources = createResources();
        for (var aFile : resources.getFiles().entrySet())
        {
            assertFalse(aFile.getValue().contains(SkillResources.VERSION_TOKEN), "Version mark left in " + aFile.getKey());
        }
        String catalog = resources.getFiles().get("violet-uml-editor/scripts/catalog.json");
        assertTrue(catalog.contains("\"version\": \"" + version + "\""), "catalog.json must name " + version);
        String skill = resources.getFiles().get("violet-uml-editor/SKILL.md");
        assertTrue(skill.contains("`${version}` by `" + version + "`"), "SKILL.md must name " + version);
    }

    private SkillResources createResources()
    {
        return new SkillResources(new UmlProduct().getSkill());
    }
}
