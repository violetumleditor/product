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
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.Rectangle;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

import javax.swing.BorderFactory;
import javax.swing.ComboBoxEditor;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JList;
import javax.swing.ListCellRenderer;
import javax.swing.LookAndFeel;
import javax.swing.SwingConstants;
import javax.swing.UIManager;
import javax.swing.plaf.ComponentUI;
import javax.swing.plaf.UIResource;
import javax.swing.plaf.basic.BasicComboBoxEditor;
import javax.swing.plaf.basic.BasicComboBoxRenderer;
import javax.swing.plaf.basic.BasicComboBoxUI;
import javax.swing.plaf.basic.BasicComboPopup;
import javax.swing.plaf.basic.ComboPopup;

/**
 * Combo boxes: a rounded field with a chevron; the editable ones show their button on a slightly darker background behind a line
 */
public class VioletComboBoxUI extends BasicComboBoxUI
{

    public static ComponentUI createUI(JComponent c)
    {
        return new VioletComboBoxUI();
    }

    private final MouseAdapter hoverListener = new MouseAdapter()
    {
        @Override
        public void mouseEntered(MouseEvent e)
        {
            setHover(true);
        }

        @Override
        public void mouseExited(MouseEvent e)
        {
            setHover(false);
        }
    };

    private boolean hover;

    private void setHover(boolean hover)
    {
        if (this.hover != hover)
        {
            this.hover = hover;
            this.comboBox.repaint();
        }
    }

    @Override
    protected void installDefaults()
    {
        super.installDefaults();
        LookAndFeel.installProperty(this.comboBox, "opaque", Boolean.FALSE);
        // The renderer brings its own padding
        this.padding = null;
    }

    @Override
    protected void installListeners()
    {
        super.installListeners();
        this.comboBox.addMouseListener(this.hoverListener);
    }

    @Override
    protected void uninstallListeners()
    {
        this.comboBox.removeMouseListener(this.hoverListener);
        super.uninstallListeners();
    }

    @Override
    protected ListCellRenderer<Object> createRenderer()
    {
        BasicComboBoxRenderer.UIResource renderer = new BasicComboBoxRenderer.UIResource();
        renderer.setBorder(BorderFactory.createEmptyBorder(VioletStyle.scale(2), VioletStyle.scale(6), VioletStyle.scale(2), VioletStyle.scale(6)));
        return renderer;
    }

    @Override
    protected ComboBoxEditor createEditor()
    {
        BasicComboBoxEditor.UIResource editor = new BasicComboBoxEditor.UIResource();
        JComponent field = (JComponent) editor.getEditorComponent();
        if (field instanceof javax.swing.JTextField)
        {
            // As wide as the items, not as nine columns
            ((javax.swing.JTextField) field).setColumns(0);
        }
        field.setBorder(BorderFactory.createEmptyBorder(VioletStyle.scale(2), VioletStyle.scale(6), VioletStyle.scale(2), VioletStyle.scale(6)));
        field.setOpaque(false);
        return editor;
    }

    @Override
    protected ComboPopup createPopup()
    {
        BasicComboPopup popup = new BasicComboPopup(this.comboBox)
        {
            @Override
            protected void configurePopup()
            {
                super.configurePopup();
                setBorder(BorderFactory.createLineBorder(UIManager.getColor("PopupMenu.borderColor")));
            }

            @Override
            public void updateUI()
            {
                super.updateUI();
                setBorder(BorderFactory.createLineBorder(UIManager.getColor("PopupMenu.borderColor")));
            }
        };
        return popup;
    }

    @Override
    protected JButton createArrowButton()
    {
        JButton button = new ArrowButton();
        button.addMouseListener(this.hoverListener);
        return button;
    }

    /**
     * The chevron, on the button background of an editable combo box
     */
    private class ArrowButton extends JButton implements UIResource
    {
        ArrowButton()
        {
            setName("ComboBox.arrowButton");
            setOpaque(false);
            setBorder(BorderFactory.createEmptyBorder());
            setFocusable(false);
            setRequestFocusEnabled(false);
            setContentAreaFilled(false);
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
            String key;
            if (!comboBox.isEnabled())
            {
                key = "ComboBox.buttonDisabledArrowColor";
            }
            else if (getModel().isPressed())
            {
                key = "ComboBox.buttonPressedArrowColor";
            }
            else if (hover)
            {
                key = "ComboBox.buttonHoverArrowColor";
            }
            else
            {
                key = "ComboBox.buttonArrowColor";
            }
            g2.setColor(UIManager.getColor(key));
            float factor = VioletStyle.getScaleFactor();
            g2.scale(factor, factor);
            VioletIcons.paintChevron(g2, SwingConstants.SOUTH, getWidth() / factor / 2f, getHeight() / factor / 2f, 8);
            g2.dispose();
        }

        @Override
        public Dimension getPreferredSize()
        {
            return new Dimension(VioletStyle.scale(22), VioletStyle.scale(22));
        }
    }

    @Override
    public void update(Graphics g, JComponent c)
    {
        Graphics2D g2 = VioletStyle.createGraphics(g);
        float bw = VioletStyle.scale(1f);
        float arc = VioletStyle.scale(5f);
        Color background = this.comboBox.getBackground();
        if (!this.comboBox.isEnabled() && (background == null || background instanceof UIResource))
        {
            background = UIManager.getColor("ComboBox.disabledBackground");
        }
        g2.setColor(background);
        g2.fill(VioletStyle.roundRect(bw / 2, bw / 2, c.getWidth() - bw, c.getHeight() - bw, arc - bw / 2));
        if (this.comboBox.isEditable() && this.arrowButton != null)
        {
            Rectangle b = this.arrowButton.getBounds();
            Graphics2D clip = (Graphics2D) g2.create();
            clip.clip(VioletStyle.roundRect(bw, bw, c.getWidth() - bw * 2, c.getHeight() - bw * 2, arc - bw));
            clip.setColor(UIManager.getColor("ComboBox.buttonEditableBackground"));
            clip.fillRect(b.x, 0, c.getWidth() - b.x, c.getHeight());
            clip.setColor(UIManager.getColor(this.comboBox.isEnabled() ? "ComboBox.buttonSeparatorColor" : "ComboBox.buttonDisabledSeparatorColor"));
            clip.fill(new java.awt.geom.Rectangle2D.Float(b.x, 0, bw, c.getHeight()));
            clip.dispose();
        }
        g2.dispose();
        paint(g, c);
    }

    @Override
    public void paintCurrentValueBackground(Graphics g, Rectangle bounds, boolean hasFocus)
    {
        // update painted it
    }

    @Override
    public void paintCurrentValue(Graphics g, Rectangle bounds, boolean hasFocus)
    {
        @SuppressWarnings("unchecked")
        ListCellRenderer<Object> renderer = (ListCellRenderer<Object>) this.comboBox.getRenderer();
        @SuppressWarnings("unchecked")
        JList<Object> list = (JList<Object>) this.listBox;
        Component c = renderer.getListCellRendererComponent(list, this.comboBox.getSelectedItem(), -1, false, false);
        c.setFont(this.comboBox.getFont());
        c.setForeground(this.comboBox.isEnabled() ? this.comboBox.getForeground() : UIManager.getColor("ComboBox.disabledForeground"));
        c.setBackground(this.comboBox.getBackground());
        boolean opaque = c.isOpaque();
        if (c instanceof JComponent)
        {
            ((JComponent) c).setOpaque(false);
        }
        this.currentValuePane.paintComponent(g, c, this.comboBox, bounds.x, bounds.y, bounds.width, bounds.height, false);
        if (c instanceof JComponent)
        {
            ((JComponent) c).setOpaque(opaque);
        }
    }

    @Override
    protected Rectangle rectangleForCurrentValue()
    {
        Rectangle r = super.rectangleForCurrentValue();
        return r;
    }

    @Override
    public Dimension getMinimumSize(JComponent c)
    {
        Dimension size = super.getMinimumSize(c);
        size.width = Math.max(size.width, VioletStyle.scale(VioletStyle.getInt("ComboBox.minimumWidth", 72)));
        return size;
    }

    @Override
    protected Insets getInsets()
    {
        return this.comboBox.getInsets();
    }
}
