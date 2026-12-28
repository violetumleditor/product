/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.framework.injection.resources;

import java.awt.Font;
import java.awt.FontFormatException;
import java.awt.Image;
import java.io.IOException;
import java.io.InputStream;
import java.util.Locale;
import java.util.Optional;
import java.util.ResourceBundle;
import java.util.function.Consumer;

import javax.swing.AbstractButton;
import javax.swing.Icon;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JCheckBoxMenuItem;
import javax.swing.JMenu;
import javax.swing.JMenuItem;
import javax.swing.JRadioButtonMenuItem;
import javax.swing.KeyStroke;

import com.horstmann.violet.framework.swingextension.ShapeIcon;
import com.horstmann.violet.framework.swingextension.ToolShapes;
import com.horstmann.violet.framework.util.SmoothImageIcon;

/**
 * Makes texts, pictures, menus and buttons from what a properties file says of them: under the prefix of a component, its "text", and if
 * it has some, its "mnemonic", "accelerator", "tooltip" and "icon".
 */
public class ResourceFactory
{
    /** Start of the icons drawn by Violet ({@link ToolShapes}), not read from a file */
    private static final String SHAPE_PREFIX = "shape:";
    private static final int MENU_ICON_SIZE = 16;

    private final ResourceBundle texts;

    /** The paths of the pictures and fonts start from this class */
    private final Class<?> origin;

    public ResourceFactory(ResourceBundle bundle)
    {
        this(bundle, Object.class);
    }

    public ResourceFactory(ResourceBundle bundle, Class<?> referenceClass)
    {
        this.texts = bundle;
        this.origin = referenceClass;
    }

    public ResourceBundle getResourceBundle()
    {
        return this.texts;
    }

    public String createString(String key)
    {
        return this.texts.getString(key);
    }

    public JMenuItem createMenuItem(String prefix)
    {
        return fillItem(new JMenuItem(), prefix);
    }

    public JMenuItem createCheckBoxMenuItem(String prefix)
    {
        return fillItem(new JCheckBoxMenuItem(), prefix);
    }

    public JMenuItem createRadioButtonMenuItem(String prefix)
    {
        return fillItem(new JRadioButtonMenuItem(), prefix);
    }

    private JMenuItem fillItem(JMenuItem item, String prefix)
    {
        fillMenuEntry(item, prefix);
        ifPresent(prefix, "accelerator", keys -> {
            item.setAccelerator(KeyStroke.getKeyStroke(keys));
            // Listed in Help > Shortcuts
            ResourceShortcutProvider.getInstance().addShortcut(item.getText(), keys.replace(' ', '-').toUpperCase(Locale.ROOT));
        });
        return item;
    }

    public JMenu createMenu(String prefix)
    {
        JMenu menu = new JMenu();
        configureMenu(menu, prefix);
        return menu;
    }

    /**
     * Gives a menu its name, texts and icon
     *
     * @param prefix of its properties
     */
    public void configureMenu(JMenu menu, String prefix)
    {
        fillMenuEntry(menu, prefix);
    }

    private void fillMenuEntry(JMenuItem entry, String prefix)
    {
        entry.setName(prefix);
        entry.setText(createString(prefix + ".text"));
        fillHints(entry, prefix);
        ifPresent(prefix, "icon", path -> entry.setIcon(createMenuIcon(path)));
    }

    public JButton createButton(String prefix)
    {
        JButton button = new JButton();
        ifPresent(prefix, "text", button::setText);
        ifPresent(prefix, "icon", path -> button.setIcon(readPicture(path)));
        fillHints(button, prefix);
        return button;
    }

    private void fillHints(AbstractButton component, String prefix)
    {
        ifPresent(prefix, "mnemonic", letter -> component.setMnemonic(letter.charAt(0)));
        ifPresent(prefix, "tooltip", component::setToolTipText);
    }

    /**
     * Uses a property of a component if the file holds it
     */
    private void ifPresent(String prefix, String property, Consumer<String> use)
    {
        String key = prefix + '.' + property;
        Optional.of(key).filter(this.texts::containsKey).map(this.texts::getString).ifPresent(use);
    }

    /**
     * @param path of an image, or shape:name to get one of the {@link ToolShapes}, drawn in the color of the menu text
     */
    private Icon createMenuIcon(String path)
    {
        return path.startsWith(SHAPE_PREFIX) ? new ShapeIcon(ToolShapes.get(path.substring(SHAPE_PREFIX.length())), MENU_ICON_SIZE)
                : readPicture(path);
    }

    private ImageIcon readPicture(String path)
    {
        return new SmoothImageIcon(this.origin.getResource(path));
    }

    /**
     * @param key of the path of a TrueType file
     */
    public Font createFont(String key)
    {
        try (InputStream file = this.origin.getResourceAsStream(createString(key)))
        {
            return Font.createFont(Font.TRUETYPE_FONT, file);
        }
        catch (FontFormatException | IOException e)
        {
            throw new IllegalStateException("Font not read: " + key, e);
        }
    }

    /**
     * @param key of the path of an image file
     */
    public Image createImage(String key)
    {
        return createIcon(key).getImage();
    }

    /**
     * @param key of the path of an image file
     */
    public ImageIcon createIcon(String key)
    {
        return readPicture(createString(key));
    }
}
