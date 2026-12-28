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
import java.awt.Insets;
import java.awt.LayoutManager;
import java.util.IdentityHashMap;
import java.util.Map;

import javax.swing.JPanel;

/**
 * Its components one below the other, each on the whole width, as high as it needs at that width ({@link HeightForWidth}).
 * The room left, when it is given more height than it needs, goes above the component chosen by {@link #pushDownFrom(int)}, so
 * that the buttons of two cards side by side stay at the same height.
 */
class ColumnPanel extends JPanel implements HeightForWidth
{
    private final int gap;

    private final Insets padding;

    private final int nominalWidth;

    private final Map<Component, Integer> gapsAbove = new IdentityHashMap<>();

    private int pushedDownFrom = -1;

    /**
     * @param gap the space between two components, unless given by {@link #addWithGap(Component, int)}
     * @param padding the space around the components
     * @param nominalWidth the width it prefers, before it is given one
     */
    ColumnPanel(int gap, Insets padding, int nominalWidth)
    {
        this.gap = gap;
        this.padding = padding;
        this.nominalWidth = nominalWidth;
        setOpaque(false);
        setLayout(new ColumnLayout());
    }

    /**
     * Adds this component with this space above it
     */
    void addWithGap(Component component, int gapAbove)
    {
        this.gapsAbove.put(component, gapAbove);
        add(component);
    }

    /**
     * The room left goes above the component of this index
     */
    void pushDownFrom(int index)
    {
        this.pushedDownFrom = index;
    }

    @Override
    public int getHeightForWidth(int width)
    {
        int innerWidth = width - this.padding.left - this.padding.right;
        int height = this.padding.top + this.padding.bottom;
        boolean isFirst = true;
        for (Component component : getComponents())
        {
            if (!component.isVisible())
            {
                continue;
            }
            if (!isFirst)
            {
                height += getGapAbove(component);
            }
            height += HeightForWidth.of(component, innerWidth);
            isFirst = false;
        }
        return height;
    }

    @Override
    public Dimension getPreferredSize()
    {
        int width = getWidth() > 0 ? getWidth() : this.nominalWidth;
        return new Dimension(this.nominalWidth, getHeightForWidth(width));
    }

    @Override
    public Dimension getMinimumSize()
    {
        return new Dimension(0, 0);
    }

    private int getGapAbove(Component component)
    {
        Integer gapAbove = this.gapsAbove.get(component);
        return gapAbove == null ? this.gap : gapAbove;
    }

    private class ColumnLayout implements LayoutManager
    {
        @Override
        public void addLayoutComponent(String name, Component component)
        {
            // Nothing to remember
        }

        @Override
        public void removeLayoutComponent(Component component)
        {
            gapsAbove.remove(component);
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
            int innerWidth = width - padding.left - padding.right;
            int extra = Math.max(0, getHeight() - getHeightForWidth(width));
            int y = padding.top;
            boolean isFirst = true;
            Component[] components = getComponents();
            for (int i = 0; i < components.length; i++)
            {
                Component component = components[i];
                if (!component.isVisible())
                {
                    continue;
                }
                if (!isFirst)
                {
                    y += getGapAbove(component);
                }
                if (i == pushedDownFrom)
                {
                    y += extra;
                }
                int height = HeightForWidth.of(component, innerWidth);
                component.setBounds(padding.left, y, innerWidth, height);
                y += height;
                isFirst = false;
            }
        }
    }
}
