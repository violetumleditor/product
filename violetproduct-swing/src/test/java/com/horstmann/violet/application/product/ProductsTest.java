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
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.ServiceLoader;
import java.util.stream.Collectors;

import javax.imageio.ImageIO;
import javax.swing.Icon;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import com.horstmann.violet.application.browser.StoredDiagrams;
import com.horstmann.violet.application.uml.UmlProduct;
import com.horstmann.violet.framework.plugin.IDiagramPlugin;
import com.horstmann.violet.framework.plugin.PluginRegistry;

/**
 * Violet UML Editor offers every kind of diagram it is packaged with, has its pictures and skill, and tells which application opens
 * the plan of a house
 */
class ProductsTest
{
    @TempDir
    Path folder;

    static List<IVioletProduct> products()
    {
        return List.of(new UmlProduct());
    }

    @Test
    void shouldOfferEveryKindOfDiagramItIsPackagedWith()
    {
        List<IDiagramPlugin> plugins = ServiceLoader.load(IDiagramPlugin.class).stream().map(ServiceLoader.Provider::get)
                .collect(Collectors.toList());
        assertEquals(15, plugins.size());
        assertTrue(plugins.stream().allMatch(new UmlProduct()::isOffering));
    }

    @Test
    void shouldTellWhichApplicationOpensAHousePlan() throws IOException
    {
        PluginRegistry registry = new PluginRegistry();
        new UmlProduct().getPluginsOfOtherProducts().forEach(registry::registerLeftOut);
        IDiagramPlugin plugin = registry.findLeftOutPlugin("floorPlanDiagramGraph");
        assertNotNull(plugin);
        assertFalse(new UmlProduct().isOffering(plugin));
        assertEquals(ProductFamily.HOME_EDITOR, ProductFamily.getProductOffering(plugin));
        assertFalse(plugin.getName().isBlank());
    }

    @Test
    void shouldLeadToItsOwnWebsite()
    {
        assertTrue(new UmlProduct().getHomePage().startsWith("https://violetumleditor.github.io/"));
    }

    @Test
    void shouldLeaveTheDiagramsOfTheOtherApplicationOutOfTheStorage() throws IOException
    {
        PluginRegistry registry = new PluginRegistry();
        for (IDiagramPlugin aPlugin : ServiceLoader.load(IDiagramPlugin.class))
        {
            registry.register(aPlugin);
        }
        new UmlProduct().getPluginsOfOtherProducts().forEach(registry::registerLeftOut);
        write("house", "floorPlanDiagramGraph");
        write("orders", "classDiagramGraph");
        write("unknown", "somethingElse");
        List<StoredDiagrams.StoredDiagram> stored = new StoredDiagrams(this.folder.toFile(), registry).list();
        assertEquals(List.of("orders.violet.html", "unknown.violet.html"),
                stored.stream().map(d -> d.file().getName()).sorted().collect(Collectors.toList()));
        for (StoredDiagrams.StoredDiagram aDiagram : stored)
        {
            assertEquals(aDiagram.file().getName().startsWith("unknown"), aDiagram.type().isEmpty());
        }
    }

    private void write(String name, String rootElement) throws IOException
    {
        Files.write(this.folder.resolve(name + ".violet.html"), ("<html><script id=\"content\" type=\"text/xml\"><![CDATA["
                + "<?xml version=\"1.0\"?>\n<" + rootElement + "/>]]></script></html>").getBytes(StandardCharsets.UTF_8));
    }

    @ParameterizedTest
    @MethodSource("products")
    void shouldHaveItsPicturesAndItsSkill(IVioletProduct product) throws IOException
    {
        assertNotNull(product.getName());
        assertFalse(product.getLogo().getBounds().isEmpty());
        save(paint(product.getSplashPicture(), 2), product, "splash");
        save(paint(product.getBanner(), 2), product, "banner");
        assertNotNull(product.getSkill().texts().getString("skill.text"));
    }

    private BufferedImage paint(Icon icon, int scale)
    {
        BufferedImage image = new BufferedImage(icon.getIconWidth() * scale, icon.getIconHeight() * scale, BufferedImage.TYPE_INT_RGB);
        Graphics2D g2 = image.createGraphics();
        g2.scale(scale, scale);
        icon.paintIcon(null, g2, 0, 0);
        g2.dispose();
        return image;
    }

    private void save(BufferedImage image, IVioletProduct product, String name) throws IOException
    {
        String directory = System.getProperty("violet.bench.images");
        if (directory != null)
        {
            new File(directory).mkdirs();
            ImageIO.write(image, "png", new File(directory, product.getPreferencesNode() + "-" + name + ".png"));
        }
    }
}
