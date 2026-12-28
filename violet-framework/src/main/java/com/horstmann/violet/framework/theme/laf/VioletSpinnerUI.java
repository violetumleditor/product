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
import java.awt.Container;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.LayoutManager;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JSpinner;
import javax.swing.JTextField;
import javax.swing.LookAndFeel;
import javax.swing.SwingConstants;
import javax.swing.UIManager;
import javax.swing.plaf.ComponentUI;
import javax.swing.plaf.UIResource;
import javax.swing.plaf.basic.BasicSpinnerUI;

/**
 * Spinners: a rounded field, its two chevrons in a column on the right, behind a line
 */
public class VioletSpinnerUI extends BasicSpinnerUI
{

    public static ComponentUI createUI(JComponent c)
    {
        return new VioletSpinnerUI();
    }

    private static final int BUTTON_WIDTH = 21;

    @Override
    protected void installDefaults()
    {
        super.installDefaults();
        LookAndFeel.installProperty(this.spinner, "opaque", Boolean.FALSE);
    }

    @Override
    protected Component createNextButton()
    {
        JButton button = new ArrowButton(SwingConstants.NORTH);
        button.setName("Spinner.nextButton");
        installNextButtonListeners(button);
        return button;
    }

    @Override
    protected Component createPreviousButton()
    {
        JButton button = new ArrowButton(SwingConstants.SOUTH);
        button.setName("Spinner.previousButton");
        installPreviousButtonListeners(button);
        return button;
    }

    @Override
    protected JComponent createEditor()
    {
        JComponent editor = super.createEditor();
        configureEditor(editor);
        return editor;
    }

    @Override
    protected void replaceEditor(JComponent oldEditor, JComponent newEditor)
    {
        configureEditor(newEditor);
        super.replaceEditor(oldEditor, newEditor);
    }

    private static void configureEditor(JComponent editor)
    {
        editor.setOpaque(false);
        editor.setBorder(BorderFactory.createEmptyBorder());
        if (editor instanceof JSpinner.DefaultEditor)
        {
            JTextField field = ((JSpinner.DefaultEditor) editor).getTextField();
            field.setOpaque(false);
            field.setBorder(BorderFactory.createEmptyBorder(VioletStyle.scale(2), VioletStyle.scale(6), VioletStyle.scale(2), VioletStyle.scale(6)));
        }
    }

    @Override
    protected LayoutManager createLayout()
    {
        return new LayoutManager()
        {
            @Override
            public void addLayoutComponent(String name, Component comp)
            {
            }

            @Override
            public void removeLayoutComponent(Component comp)
            {
            }

            private Component find(Container parent, String name)
            {
                for (Component c : parent.getComponents())
                {
                    if (name.equals(c.getName()))
                    {
                        return c;
                    }
                }
                return null;
            }

            private Component editor(Container parent)
            {
                return ((JSpinner) parent).getEditor();
            }

            @Override
            public Dimension preferredLayoutSize(Container parent)
            {
                Insets insets = parent.getInsets();
                Component editor = editor(parent);
                Dimension size = editor != null ? editor.getPreferredSize() : new Dimension(0, 0);
                return new Dimension(insets.left + insets.right + size.width + VioletStyle.scale(BUTTON_WIDTH),
                        insets.top + insets.bottom + Math.max(size.height, VioletStyle.scale(16)));
            }

            @Override
            public Dimension minimumLayoutSize(Container parent)
            {
                return preferredLayoutSize(parent);
            }

            @Override
            public void layoutContainer(Container parent)
            {
                Insets insets = parent.getInsets();
                int w = parent.getWidth() - insets.left - insets.right;
                int h = parent.getHeight() - insets.top - insets.bottom;
                int bw = VioletStyle.scale(BUTTON_WIDTH);
                Component editor = editor(parent);
                if (editor != null)
                {
                    editor.setBounds(insets.left, insets.top, Math.max(0, w - bw), h);
                }
                Component next = find(parent, "Spinner.nextButton");
                Component previous = find(parent, "Spinner.previousButton");
                int x = insets.left + w - bw;
                if (next != null)
                {
                    next.setBounds(x, insets.top, bw, h / 2);
                }
                if (previous != null)
                {
                    previous.setBounds(x, insets.top + h / 2, bw, h - h / 2);
                }
            }
        };
    }

    @Override
    public void update(Graphics g, JComponent c)
    {
        Graphics2D g2 = VioletStyle.createGraphics(g);
        float bw = VioletStyle.scale(1f);
        float arc = VioletStyle.scale(5f);
        Color background = this.spinner.getBackground();
        if (!this.spinner.isEnabled() && (background == null || background instanceof UIResource))
        {
            background = UIManager.getColor("Spinner.disabledBackground");
        }
        g2.setColor(background);
        g2.fill(VioletStyle.roundRect(bw / 2, bw / 2, c.getWidth() - bw, c.getHeight() - bw, arc - bw / 2));
        int x = c.getWidth() - c.getInsets().right - VioletStyle.scale(BUTTON_WIDTH);
        Graphics2D clip = (Graphics2D) g2.create();
        clip.clip(VioletStyle.roundRect(bw, bw, c.getWidth() - bw * 2, c.getHeight() - bw * 2, arc - bw));
        clip.setColor(UIManager.getColor("Spinner.buttonBackground"));
        clip.fillRect(x, 0, c.getWidth() - x, c.getHeight());
        clip.setColor(UIManager.getColor(this.spinner.isEnabled() ? "Spinner.buttonSeparatorColor" : "Spinner.buttonDisabledSeparatorColor"));
        clip.fill(new java.awt.geom.Rectangle2D.Float(x, 0, bw, c.getHeight()));
        clip.dispose();
        g2.dispose();
        paint(g, c);
    }

    /**
     * A chevron, its color following the mouse
     */
    private class ArrowButton extends JButton implements UIResource
    {
        private final int direction;

        ArrowButton(int direction)
        {
            this.direction = direction;
            setOpaque(false);
            setBorder(BorderFactory.createEmptyBorder());
            setFocusable(false);
            setContentAreaFilled(false);
            setRolloverEnabled(true);
        }

        @Override
        public void updateUI()
        {
            // Only for the states of the mouse: paints itself
            setUI(new javax.swing.plaf.basic.BasicButtonUI());
        }

        @Override
        protected void paintComponent(Graphics g)
        {
            Graphics2D g2 = VioletStyle.createGraphics(g);
            String key = !spinner.isEnabled() ? "Spinner.buttonDisabledArrowColor"
                    : getModel().isPressed() ? "Spinner.buttonPressedArrowColor"
                            : getModel().isRollover() ? "Spinner.buttonHoverArrowColor" : "Spinner.buttonArrowColor";
            g2.setColor(UIManager.getColor(key));
            float factor = VioletStyle.getScaleFactor();
            g2.scale(factor, factor);
            float cy = getHeight() / factor / 2f + (this.direction == SwingConstants.NORTH ? 1 : -1);
            VioletIcons.paintChevron(g2, this.direction, getWidth() / factor / 2f, cy, 7);
            g2.dispose();
        }
    }
}
