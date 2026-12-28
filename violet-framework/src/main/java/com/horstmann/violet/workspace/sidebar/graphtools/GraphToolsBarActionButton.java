/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.workspace.sidebar.graphtools;

import java.awt.AlphaComposite;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

import javax.swing.Icon;

import com.horstmann.violet.framework.swingextension.CustomToggleButton;
import com.horstmann.violet.framework.swingextension.CustomToggleButtonGraphToolUI;
import com.horstmann.violet.framework.theme.ThemeManager;

/**
 * A button of the side bar that looks like a tool button but runs an action on the selection instead of choosing a tool: it is
 * never shown selected, and is faded and does nothing while the action doesn't apply.
 */
public class GraphToolsBarActionButton extends CustomToggleButton
{

    /**
     * @param icon
     * @param action run by a click (or a tap), while the button is enabled
     */
    public GraphToolsBarActionButton(Icon icon, Runnable action)
    {
        super("", icon);
        installToolUI();
        setEnabled(false);
        addMouseListener(new MouseAdapter()
        {
            @Override
            public void mousePressed(MouseEvent event)
            {
                pressPoint = event.getLocationOnScreen();
            }

            @Override
            public void mouseReleased(MouseEvent event)
            {
                Point point = event.getLocationOnScreen();
                // Not after a scroll of the side bar by the finger, nor once the mouse left the button
                boolean isTap = pressPoint != null && pressPoint.distance(point) < TAP_DISTANCE && contains(event.getPoint());
                pressPoint = null;
                if (isTap && isEnabled())
                {
                    action.run();
                }
            }
        });
    }

    private void installToolUI()
    {
        setUI(new CustomToggleButtonGraphToolUI(ThemeManager.getInstance().getTheme().getToggleButtonSelectedColor(), ThemeManager
                .getInstance().getTheme().getToggleButtonUnselectedColor()));
    }

    /**
     * Keeps the custom UI, and takes the colors of the new theme, when the look and feel changes
     */
    @Override
    public void updateUI()
    {
        if (getUI() instanceof CustomToggleButtonGraphToolUI)
        {
            installToolUI();
            return;
        }
        super.updateUI();
    }

    /**
     * An action is never a chosen tool
     */
    @Override
    public boolean isSelected()
    {
        return false;
    }

    @Override
    public boolean isRollover()
    {
        return isEnabled() && super.isRollover();
    }

    @Override
    public void setEnabled(boolean isEnabled)
    {
        super.setEnabled(isEnabled);
        repaint();
    }

    /**
     * Icon and label faded while the action doesn't apply, upon the usual background; the labels stay enabled, else the look and
     * feel would draw them in its own way
     */
    @Override
    protected void paintChildren(Graphics g)
    {
        if (isEnabled())
        {
            super.paintChildren(g);
            return;
        }
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, DISABLED_ALPHA));
        super.paintChildren(g2);
        g2.dispose();
    }

    private static final float DISABLED_ALPHA = 0.35f;
    /** Beyond this distance on screen, a press and its release are a scroll, not a tap */
    private static final int TAP_DISTANCE = 8;

    private Point pressPoint;

}
