/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.application.help;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.List;

import javax.imageio.ImageIO;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import com.horstmann.violet.application.product.IVioletProduct;
import com.horstmann.violet.application.uml.UmlProduct;
import com.horstmann.violet.framework.theme.FlatLightTheme;
import com.horstmann.violet.framework.theme.ThemeManager;

/**
 * The guide of the application: every page has its texts and draws without error all along its demonstration
 */
class GettingStartedScenesTest
{
    @BeforeAll
    static void useTheTheme()
    {
        new ThemeManager()
        {
            {
                switchToTheme(new FlatLightTheme());
            }
        };
    }

    static List<IVioletProduct> products()
    {
        return List.of(new UmlProduct());
    }

    @ParameterizedTest
    @MethodSource("products")
    void shouldDrawEveryPage(IVioletProduct product) throws Exception
    {
        GettingStartedScenes scenes = product.createGettingStartedScenes();
        String directory = System.getProperty("violet.bench.images");
        for (int page = 0; page < scenes.getPageCount(); page++)
        {
            assertTrue(scenes.hasString("page" + page + ".title"), "page " + page);
            assertTrue(scenes.hasString("page" + page + ".text"), "page " + page);
            scenes.showPage(page);
            for (double t : scenes.isAnimated(page) ? new double[] { 0.5, 1.4, 2.5, 3.4, 4.6, 5.7, 7 } : new double[] { 0 })
            {
                BufferedImage image = new BufferedImage(960, 435, BufferedImage.TYPE_INT_RGB);
                Graphics2D g2 = image.createGraphics();
                scenes.drawPage(g2, 960, 435, t);
                g2.dispose();
                if (directory != null)
                {
                    String name = product.getClass().getSimpleName() + "-" + page + "-" + (int) (t * 10) + ".png";
                    ImageIO.write(image, "png", new File(directory, name));
                }
            }
        }
    }
}
