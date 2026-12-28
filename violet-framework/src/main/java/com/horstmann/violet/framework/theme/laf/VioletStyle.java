/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.framework.theme.laf;

import java.awt.Color;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.KeyEventDispatcher;
import java.awt.KeyboardFocusManager;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.Window;
import java.awt.event.KeyEvent;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.util.HashMap;
import java.util.Map;

import javax.swing.JComponent;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;

/**
 * Client properties understood by the look and feel, the parsing of their style strings, and the painting shared by its
 * components.
 */
public final class VioletStyle
{

    private VioletStyle()
    {
    }

    /** Style of a component, as "key: value; key: value" (arc, margin, background, borderColor, toolbar.margin...) */
    public static final String STYLE = "Violet.style";
    /** Button type: {@link #BUTTON_TYPE_TOOLBAR_BUTTON} draws no border, only a background on hover, press or selection */
    public static final String BUTTON_TYPE = "JButton.buttonType";
    public static final String BUTTON_TYPE_TOOLBAR_BUTTON = "toolBarButton";
    /** Text shown in an empty text field */
    public static final String PLACEHOLDER_TEXT = "JTextField.placeholderText";
    /** Boolean: a button clearing a text field that isn't empty */
    public static final String SHOW_CLEAR_BUTTON = "JTextField.showClearButton";
    /** Boolean: false hides the line under the tabs */
    public static final String TABBED_PANE_SHOW_CONTENT_SEPARATOR = "JTabbedPane.showContentSeparator";
    /** Integer: height of the tabs */
    public static final String TABBED_PANE_TAB_HEIGHT = "JTabbedPane.tabHeight";
    /** Integer, SwingConstants.LEADING or TRAILING: where the icon of a tab goes */
    public static final String TABBED_PANE_TAB_ICON_PLACEMENT = "JTabbedPane.tabIconPlacement";
    /** Boolean, on a root pane: false hides the title in the window title bar */
    public static final String TITLE_BAR_SHOW_TITLE = "JRootPane.titleBarShowTitle";

    // ------------------------------------------------------------------ scale

    /**
     * @return the size scaled for the user's font size (Java2D already scales for the screen)
     */
    public static int scale(int size)
    {
        float factor = getScaleFactor();
        return factor == 1 ? size : Math.round(size * factor);
    }

    public static float scale(float size)
    {
        return size * getScaleFactor();
    }

    public static float getScaleFactor()
    {
        Object font = UIManager.get("defaultFont");
        if (font instanceof java.awt.Font)
        {
            // The usual size of the system font is the reference: only a larger one scales the components along
            String os = System.getProperty("os.name", "").toLowerCase(java.util.Locale.ENGLISH);
            float reference = os.startsWith("mac") ? 13 : os.startsWith("windows") ? 12 : 15;
            float factor = ((java.awt.Font) font).getSize() / reference;
            if (factor > 1)
            {
                return Math.round(factor * 4) / 4f;
            }
        }
        return 1;
    }

    // ------------------------------------------------------------------ styles

    /**
     * @return the style of the component as a map, empty when it has none
     */
    public static Map<String, String> getStyle(JComponent c)
    {
        Object style = c.getClientProperty(STYLE);
        if (!(style instanceof String))
        {
            return java.util.Collections.emptyMap();
        }
        Map<String, String> cached = PARSED.get(style);
        if (cached != null)
        {
            return cached;
        }
        Map<String, String> map = new HashMap<String, String>();
        for (String part : ((String) style).split(";"))
        {
            int colon = part.indexOf(':');
            if (colon > 0)
            {
                map.put(part.substring(0, colon).trim(), part.substring(colon + 1).trim());
            }
        }
        if (PARSED.size() > 500)
        {
            PARSED.clear();
        }
        PARSED.put((String) style, map);
        return map;
    }

    private static final Map<String, Map<String, String>> PARSED = new HashMap<String, Map<String, String>>();

    public static Color getStyleColor(JComponent c, String key, Color defaultColor)
    {
        Color color = VioletColors.parse(getStyle(c).get(key));
        return color != null ? color : defaultColor;
    }

    public static int getStyleInt(JComponent c, String key, int defaultValue)
    {
        String value = getStyle(c).get(key);
        if (value != null)
        {
            try
            {
                return Integer.parseInt(value);
            }
            catch (NumberFormatException e)
            {
                // ignored
            }
        }
        return defaultValue;
    }

    public static Insets getStyleInsets(JComponent c, String key, Insets defaultValue)
    {
        String value = getStyle(c).get(key);
        if (value != null)
        {
            String[] parts = value.split(",");
            if (parts.length == 4)
            {
                try
                {
                    return new Insets(Integer.parseInt(parts[0].trim()), Integer.parseInt(parts[1].trim()), Integer.parseInt(parts[2].trim()),
                            Integer.parseInt(parts[3].trim()));
                }
                catch (NumberFormatException e)
                {
                    // ignored
                }
            }
        }
        return defaultValue;
    }

    public static Insets scale(Insets insets)
    {
        return new Insets(scale(insets.top), scale(insets.left), scale(insets.bottom), scale(insets.right));
    }

    public static Color getColor(String key, Color defaultColor)
    {
        Color color = UIManager.getColor(key);
        return color != null ? color : defaultColor;
    }

    public static int getInt(String key, int defaultValue)
    {
        Object value = UIManager.get(key);
        return value instanceof Integer ? (Integer) value : defaultValue;
    }

    public static boolean isDark()
    {
        return UIManager.getLookAndFeel() instanceof VioletLookAndFeel && ((VioletLookAndFeel) UIManager.getLookAndFeel()).isDark();
    }

    // ------------------------------------------------------------------ painting

    public static Graphics2D createGraphics(Graphics g)
    {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_NORMALIZE);
        return g2;
    }

    public static Shape roundRect(float x, float y, float w, float h, float arc)
    {
        if (arc <= 0)
        {
            return new java.awt.geom.Rectangle2D.Float(x, y, w, h);
        }
        float a = Math.min(arc, Math.min(w, h));
        return new RoundRectangle2D.Float(x, y, w, h, a, a);
    }

    /**
     * Fills the outline of a rounded rectangle of the given line width, inside x, y, w, h
     */
    public static void paintOutline(Graphics2D g2, float x, float y, float w, float h, float lineWidth, float arc)
    {
        Path2D path = new Path2D.Float(Path2D.WIND_EVEN_ODD);
        path.append(roundRect(x, y, w, h, arc), false);
        path.append(roundRect(x + lineWidth, y + lineWidth, w - lineWidth * 2, h - lineWidth * 2, Math.max(0, arc - lineWidth * 2)), false);
        g2.fill(path);
    }

    /**
     * Paints the border of a field or button: its line, then, when focused, the thin focus line inside it
     */
    public static void paintComponentBorder(Graphics2D g2, int x, int y, int w, int h, float arc, Color borderColor, boolean focused,
            float borderWidth)
    {
        float bw = scale(borderWidth);
        g2.setColor(borderColor);
        paintOutline(g2, x, y, w, h, bw, scale(arc));
        if (focused)
        {
            Color focus = UIManager.getColor("Component.focusColor");
            float inner = scale(getFloat("Component.innerFocusWidth", 0.5f));
            if (focus != null && inner > 0)
            {
                g2.setColor(focus);
                paintOutline(g2, x + bw, y + bw, w - bw * 2, h - bw * 2, inner, Math.max(0, scale(arc) - bw * 2));
            }
        }
    }

    public static float getFloat(String key, float defaultValue)
    {
        Object value = UIManager.get(key);
        return value instanceof Number ? ((Number) value).floatValue() : defaultValue;
    }

    /**
     * @return true if the component or a child has the keyboard focus
     */
    public static boolean isFocused(Component c)
    {
        Component owner = KeyboardFocusManager.getCurrentKeyboardFocusManager().getFocusOwner();
        return owner != null && (owner == c || SwingUtilities.isDescendingFrom(owner, c));
    }

    // ------------------------------------------------------------------ mnemonics shown while Alt is held

    private static boolean mnemonicsShown;

    private static final KeyEventDispatcher ALT_WATCHER = new KeyEventDispatcher()
    {
        @Override
        public boolean dispatchKeyEvent(KeyEvent e)
        {
            if (e.getKeyCode() == KeyEvent.VK_ALT || e.getKeyCode() == KeyEvent.VK_ALT_GRAPH)
            {
                boolean shown = e.getID() == KeyEvent.KEY_PRESSED;
                if (shown != mnemonicsShown)
                {
                    mnemonicsShown = shown;
                    Window window = SwingUtilities.getWindowAncestor(e.getComponent());
                    if (window == null && e.getComponent() instanceof Window)
                    {
                        window = (Window) e.getComponent();
                    }
                    if (window != null)
                    {
                        window.repaint();
                    }
                }
            }
            return false;
        }
    };

    static void installMnemonicHandler()
    {
        KeyboardFocusManager.getCurrentKeyboardFocusManager().addKeyEventDispatcher(ALT_WATCHER);
    }

    static void uninstallMnemonicHandler()
    {
        KeyboardFocusManager.getCurrentKeyboardFocusManager().removeKeyEventDispatcher(ALT_WATCHER);
        mnemonicsShown = false;
    }

    /**
     * @return the index of the mnemonic to underline, -1 while Alt isn't held
     */
    public static int getShownMnemonicIndex(int index)
    {
        return mnemonicsShown ? index : -1;
    }
}
