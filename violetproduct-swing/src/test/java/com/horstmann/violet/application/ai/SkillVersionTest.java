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
        String catalog = resources.getFiles().get("violet/scripts/catalog.json");
        assertTrue(catalog.contains("\"version\": \"" + version + "\""), "catalog.json must name " + version);
        String skill = resources.getFiles().get("violet/SKILL.md");
        assertTrue(skill.contains("`${version}` by `" + version + "`"), "SKILL.md must name " + version);
    }

    private SkillResources createResources()
    {
        return new SkillResources(new UmlProduct().getSkill());
    }
}
