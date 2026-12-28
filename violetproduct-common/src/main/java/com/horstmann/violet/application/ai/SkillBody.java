/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.application.ai;

import java.awt.Component;
import java.awt.Container;
import java.awt.Dimension;
import java.awt.LayoutManager;

import javax.swing.JPanel;

/**
 * The content of the skill's card in three parts: the picture, the explanation, the action (download). Wide (desktop), the
 * picture with the action below it on the left and the explanation on the right, so the dialog is wide and low; narrow (phone),
 * one below the other in reading order: picture, explanation, action.
 */
class SkillBody extends JPanel implements HeightForWidth
{
    /** Below this width, the parts go one below the other */
    private static final int MIN_SIDE_BY_SIDE_WIDTH = 600;

    private static final int COLUMN_GAP = 28;

    private static final int ROW_GAP = 16;

    private static final int MAX_LEFT_WIDTH = 340;

    private final Component picture;

    private final Component explanation;

    private final Component action;

    SkillBody(Component picture, Component explanation, Component action)
    {
        this.picture = picture;
        this.explanation = explanation;
        this.action = action;
        setOpaque(false);
        setLayout(new SkillBodyLayout());
        add(picture);
        add(explanation);
        add(action);
    }

    private boolean isSideBySide(int width)
    {
        return width >= MIN_SIDE_BY_SIDE_WIDTH;
    }

    private int getLeftWidth(int width)
    {
        return Math.min(MAX_LEFT_WIDTH, (width - COLUMN_GAP) / 2);
    }

    @Override
    public int getHeightForWidth(int width)
    {
        if (isSideBySide(width))
        {
            int left = getLeftWidth(width);
            int right = width - left - COLUMN_GAP;
            int leftHeight = HeightForWidth.of(this.picture, left) + ROW_GAP + HeightForWidth.of(this.action, left);
            return Math.max(leftHeight, HeightForWidth.of(this.explanation, right));
        }
        return HeightForWidth.of(this.picture, width) + ROW_GAP + HeightForWidth.of(this.explanation, width) + ROW_GAP
                + HeightForWidth.of(this.action, width);
    }

    @Override
    public Dimension getPreferredSize()
    {
        int width = getWidth() > 0 ? getWidth() : SkillCard.NOMINAL_WIDTH - 40;
        return new Dimension(width, getHeightForWidth(width));
    }

    @Override
    public Dimension getMinimumSize()
    {
        return new Dimension(0, 0);
    }

    private class SkillBodyLayout implements LayoutManager
    {
        @Override
        public void addLayoutComponent(String name, Component component)
        {
            // Nothing to remember
        }

        @Override
        public void removeLayoutComponent(Component component)
        {
            // Nothing to forget
        }

        @Override
        public Dimension preferredLayoutSize(Container parent)
        {
            return getPreferredSize();
        }

        @Override
        public Dimension minimumLayoutSize(Container parent)
        {
            return getMinimumSize();
        }

        @Override
        public void layoutContainer(Container parent)
        {
            int width = getWidth();
            if (isSideBySide(width))
            {
                int left = getLeftWidth(width);
                int right = width - left - COLUMN_GAP;
                int pictureHeight = HeightForWidth.of(picture, left);
                picture.setBounds(0, 0, left, pictureHeight);
                action.setBounds(0, pictureHeight + ROW_GAP, left, HeightForWidth.of(action, left));
                explanation.setBounds(left + COLUMN_GAP, 0, right, HeightForWidth.of(explanation, right));
                return;
            }
            int y = 0;
            for (Component aPart : new Component[] { picture, explanation, action })
            {
                int height = HeightForWidth.of(aPart, width);
                aPart.setBounds(0, y, width, height);
                y += height + ROW_GAP;
            }
        }
    }
}
