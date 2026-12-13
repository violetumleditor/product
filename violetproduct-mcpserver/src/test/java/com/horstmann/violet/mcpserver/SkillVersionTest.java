package com.horstmann.violet.mcpserver;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Locale;
import java.util.ResourceBundle;

import org.junit.jupiter.api.Test;

import com.horstmann.violet.framework.injection.resources.ResourceBundleConstant;

/**
 * The skill handed out by Violet (zip, MCP resources) names the version of the running Violet, which the files it writes show
 */
class SkillVersionTest
{
    @Test
    void shouldGiveTheSkillTheVersionOfTheRunningViolet()
    {
        String version = ResourceBundle.getBundle(ResourceBundleConstant.OTHER_STRINGS, Locale.ROOT).getString("app.version.number");
        SkillResources resources = new SkillResources();
        for (SkillResources.SkillFile aFile : resources.getFiles().values())
        {
            assertFalse(aFile.text().contains(SkillResources.VERSION_TOKEN), "Version mark left in " + aFile.uri());
        }
        String catalog = resources.getFiles().get("skill://violet-diagram/scripts/catalog.json").text();
        assertTrue(catalog.contains("\"version\": \"" + version + "\""), "catalog.json must name " + version);
        String skill = resources.getFiles().get("skill://violet-diagram/SKILL.md").text();
        assertTrue(skill.contains("`${version}` by `" + version + "`"), "SKILL.md must name " + version);
    }
}
