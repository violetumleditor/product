/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.workspace.sidebar.colortools;

import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.GridLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Line2D;
import java.awt.geom.RoundRectangle2D;
import java.util.ArrayList;
import java.util.List;

import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.border.EmptyBorder;
import javax.swing.plaf.PanelUI;

import com.horstmann.violet.framework.theme.ITheme;
import com.horstmann.violet.framework.theme.ThemeManager;

public class ColorToolsBarPanelUI extends PanelUI
{

    /**
     * Default constructor
     * 
     * @param colorToolsPanel
     */
    public ColorToolsBarPanelUI(ColorToolsBarPanel colorToolsPanel)
    {
        this.colorToolsPanel = colorToolsPanel;
    }

    @Override
    public void installUI(JComponent c)
    {
        ITheme theme = ThemeManager.getInstance().getTheme();
        c.removeAll();
        c.setLayout(new BorderLayout());
        this.colorToolsPanel.setBackground(theme.getSidebarElementBackgroundColor());
        JLabel titleLabel = new JLabel(this.colorToolsPanel.getTitle());
        titleLabel.setBorder(new EmptyBorder(TITLE_TOP_GAP, TITLE_SIDE_GAP, 0, TITLE_SIDE_GAP));
        titleLabel.setForeground(theme.getContrastColor(TITLE_ALPHA));
        Font font = theme.getToggleButtonFont();
        if (font != null)
        {
            titleLabel.setFont(font.deriveFont(Font.PLAIN, font.getSize2D() - 1f));
        }
        this.colorToolsPanel.add(titleLabel, BorderLayout.NORTH);
        this.colorToolsPanel.add(getPanel(), BorderLayout.CENTER);
    }

    private static final int TITLE_TOP_GAP = 4;
    private static final int TITLE_SIDE_GAP = 10;
    private static final int TITLE_ALPHA = 170;
    private static final int SWATCH_GAP = 2;
    private static final int ROWS = 2;

    /**
     * @return the main panel
     */
    private JPanel getPanel()
    {
        if (this.panel == null)
        {
            this.panel = new JPanel();
            this.panel.setOpaque(false);
            // Always two lines, whatever the width of the side bar, the first choice aligned on the title
            int columns = (getColorToolList().size() + ROWS - 1) / ROWS;
            this.panel.setBorder(new EmptyBorder(SWATCH_GAP, TITLE_SIDE_GAP - 4, SWATCH_GAP + 2, TITLE_SIDE_GAP - 4));
            this.panel.setLayout(new GridLayout(ROWS, columns, SWATCH_GAP, SWATCH_GAP));
            for (ColorTool aColorButton : getColorToolList())
            {
                this.panel.add(aColorButton);
            }
        }
        return this.panel;
    }

    private List<ColorTool> getColorToolList()
    {
        if (this.colorToolList == null)
        {
            this.colorToolList = new ArrayList<ColorTool>();
            for (ColorChoice aChoice : ColorChoice.PALETTE)
            {
                ColorTool aColorTool = getColorTool(aChoice);
                this.colorToolList.add(aColorTool);
            }
        }
        return this.colorToolList;
    }

    private ColorTool getColorTool(final ColorChoice colorChoice)
    {
        final ColorTool aColorTool = new ColorTool(colorChoice);
        aColorTool.addMouseListener(new MouseAdapter()
        {
            @Override
            public void mouseEntered(MouseEvent e)
            {
                aColorTool.setBorderPaintable(true);
                aColorTool.repaint();
            }

            @Override
            public void mouseExited(MouseEvent e)
            {
            	aColorTool.setBorderPaintable(false);
            	aColorTool.repaint();
            }

            @Override
            public void mouseClicked(MouseEvent e)
            {
                colorToolsPanel.toggleColorChoice(colorChoice);
            }
        });
        return aColorTool;
    }

    private class ColorTool extends JLabel
    {

        public ColorTool(ColorChoice colorChoice)
        {
            this.colorChoice = colorChoice;
            setPreferredSize(new Dimension(SIZE, SIZE));
            if (ColorChoice.DEFAULT.equals(colorChoice))
            {
                setToolTipText(colorToolsPanel.getDefaultColorToolTip());
            }
        }

        /**
         * A small node in the colors it would get: background tint, border in the border color. The default choice is an empty
         * square crossed by a stripe, like the default color of the text palette; so is a choice shown without background.
         */
        @Override
        public void paint(Graphics g)
        {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            // A square, centered in the cell of the grid
            double side = Math.min(getWidth(), getHeight());
            g2.translate(Math.round((getWidth() - side) / 2), Math.round((getHeight() - side) / 2));
            ITheme theme = ThemeManager.getInstance().getTheme();
            ColorChoice shownColorChoice = colorToolsPanel.getShownColorChoice();
            boolean isDefault = ColorChoice.DEFAULT.equals(this.colorChoice);
            boolean isShown = this.colorChoice.equals(shownColorChoice);
            boolean isShownWithoutBackground = !isShown && !isDefault && this.colorChoice.withoutBackground().equals(shownColorChoice);
            boolean isShownFilled = !isShown && !isDefault && this.colorChoice.filled().equals(shownColorChoice);
            boolean isShownTransparent = !isShown && !isDefault
                    && this.colorChoice.withTransparentBackground().equals(shownColorChoice);
            RoundRectangle2D square = new RoundRectangle2D.Double(INSET, INSET, side - 2 * INSET, side - 2 * INSET,
                    CORNER_ARC, CORNER_ARC);
            RoundRectangle2D outline = new RoundRectangle2D.Double(INSET + BORDER_WIDTH / 2, INSET + BORDER_WIDTH / 2,
                    side - 2 * INSET - BORDER_WIDTH, side - 2 * INSET - BORDER_WIDTH, CORNER_ARC - 1, CORNER_ARC - 1);
            if (isDefault)
            {
                g2.setColor(theme.getContrastColor(DEFAULT_OUTLINE_ALPHA));
                g2.setStroke(new BasicStroke(1f));
                RoundRectangle2D thinOutline = new RoundRectangle2D.Double(INSET + 0.5, INSET + 0.5, side - 2 * INSET - 1,
                        side - 2 * INSET - 1, CORNER_ARC, CORNER_ARC);
                g2.draw(thinOutline);
                Graphics2D clipped = (Graphics2D) g2.create();
                clipped.clip(square);
                clipped.draw(new Line2D.Double(INSET, side - INSET, side - INSET, INSET));
                clipped.dispose();
            }
            else if (isShownTransparent)
            {
                // No background: an empty square in the border color crossed by a stripe, like the default choice
                g2.setColor(this.colorChoice.getBorderColor());
                g2.setStroke(new BasicStroke(BORDER_WIDTH));
                g2.draw(outline);
                Graphics2D clipped = (Graphics2D) g2.create();
                clipped.clip(square);
                clipped.draw(new Line2D.Double(INSET, side - INSET, side - INSET, INSET));
                clipped.dispose();
            }
            else
            {
                // Shown as applied: without background, or filled with the border color
                Color backgroundColor = isShownWithoutBackground || isShownFilled ? shownColorChoice.getBackgroundColor()
                        : this.colorChoice.getBackgroundColor();
                g2.setColor(backgroundColor);
                g2.fill(square);
                g2.setColor(this.colorChoice.getBorderColor());
                g2.setStroke(new BasicStroke(BORDER_WIDTH));
                g2.draw(outline);
            }
            RoundRectangle2D ring = new RoundRectangle2D.Double(1, 1, side - 2, side - 2, RING_ARC, RING_ARC);
            if (isShown || isShownWithoutBackground || isShownFilled || isShownTransparent)
            {
                // The color chosen last, or the one of the selected element
                g2.setColor(theme.getToggleButtonSelectedBorderColor());
                g2.setStroke(new BasicStroke(SELECTED_OUTLINE_WIDTH));
                g2.draw(ring);
            }
            else if (this.isBorderPaintable)
            {
                g2.setColor(theme.getContrastColor(HOVER_OUTLINE_ALPHA));
                g2.setStroke(new BasicStroke(1f));
                g2.draw(ring);
            }
            g2.dispose();
        }

        public void setBorderPaintable(boolean isBorderPaintable)
        {
            this.isBorderPaintable = isBorderPaintable;
        }

        private static final int SIZE = 24;
        /** Room left around the small node for the ring of the current choice */
        private static final double INSET = 4;
        private static final float BORDER_WIDTH = 1f;
        private static final double CORNER_ARC = 6;
        private static final double RING_ARC = 10;
        private static final int DEFAULT_OUTLINE_ALPHA = 130;
        private static final int HOVER_OUTLINE_ALPHA = 110;
        private static final float SELECTED_OUTLINE_WIDTH = 1.5f;

        private boolean isBorderPaintable = false;
        private ColorChoice colorChoice;
    }
    

    /**
     * Component(s panel
     */
    private JPanel panel;

    private ColorToolsBarPanel colorToolsPanel;

    private List<ColorTool> colorToolList;
    
}
