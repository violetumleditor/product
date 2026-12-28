/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.framework.propertyeditor;

import java.awt.Color;
import java.awt.FlowLayout;

import javax.swing.AbstractButton;
import javax.swing.ButtonGroup;
import javax.swing.JToggleButton;
import javax.swing.UIManager;

import com.horstmann.violet.framework.theme.laf.VioletStyle;

/**
 * A row of small toggle buttons showing each value of a choice as an icon, so that the current value and the other ones are seen
 * without opening a list. It takes the height of a text field.
 */
public class ChoiceButtonGroup extends RoundedFieldPanel
{
    /**
     * @param editor the editor of the property, which gives the values, their icons and their names
     */
    public ChoiceButtonGroup(final CustomPropertyEditorSupport editor)
    {
        super(new FlowLayout(FlowLayout.LEFT, 0, 0), 1);
        ButtonGroup group = new ButtonGroup();
        int selectedIndex = editor.getSelectedIndex();
        for (int i = 0; i < editor.getChoiceCount(); i++)
        {
            final int index = i;
            JToggleButton button = new JToggleButton(editor.getIcon(i));
            styleAsToolButton(button);
            button.setToolTipText(editor.getDisplayName(i));
            button.getAccessibleContext().setAccessibleName(editor.getDisplayName(i));
            button.setSelected(i == selectedIndex);
            button.addActionListener(e -> editor.select(index));
            group.add(button);
            add(button);
        }
    }

    /**
     * Makes a button small and flat, selected with a light tint of the accent color, as in the rows of choices of the property
     * editor.
     *
     * @param button to style
     */
    public static void styleAsToolButton(AbstractButton button)
    {
        button.putClientProperty(VioletStyle.BUTTON_TYPE, VioletStyle.BUTTON_TYPE_TOOLBAR_BUTTON);
        button.putClientProperty(VioletStyle.STYLE,
                "arc: 6; toolbar.margin: 2,3,2,3; toolbar.spacingInsets: 0,0,0,0; toolbar.selectedBackground: " + toHex(getSelectedBackground()));
    }

    /**
     * @return a light tint of the accent color over the field background, read from the current theme
     */
    private static Color getSelectedBackground()
    {
        Color accent = UIManager.getColor("Component.focusColor");
        Color background = UIManager.getColor("TextField.background");
        if (accent == null || background == null)
        {
            Color selected = UIManager.getColor("Button.toolbar.selectedBackground");
            return selected != null ? selected : Color.LIGHT_GRAY;
        }
        float ratio = 0.22f;
        return new Color(mix(accent.getRed(), background.getRed(), ratio), mix(accent.getGreen(), background.getGreen(), ratio),
                mix(accent.getBlue(), background.getBlue(), ratio));
    }

    private static int mix(int a, int b, float ratio)
    {
        return Math.round(a * ratio + b * (1 - ratio));
    }

    private static String toHex(Color color)
    {
        return String.format("#%06x", color.getRGB() & 0xFFFFFF);
    }
}
