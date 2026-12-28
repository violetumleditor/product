/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.application.swingextension;

import java.awt.Cursor;
import java.awt.Graphics;
import java.awt.Rectangle;

import javax.swing.AbstractButton;
import javax.swing.ButtonModel;
import javax.swing.border.EmptyBorder;
import javax.swing.plaf.basic.BasicButtonUI;

import com.horstmann.violet.framework.theme.ThemeManager;

public class WelcomeButtonUI extends BasicButtonUI
{

    public WelcomeButtonUI()
    {
        super();
    }

    protected void installDefaults(AbstractButton b)
    {
        super.installDefaults(b);
        b.setOpaque(false);
        b.setBorderPainted(false);
        b.setRolloverEnabled(true);
        b.setFont(ThemeManager.getInstance().getTheme().getWelcomeBigFont());
        b.setBorder(new EmptyBorder(0, 0, 0, 0));
        b.setCursor(new Cursor(Cursor.HAND_CURSOR));
    }


    
    protected void paintText(Graphics g, AbstractButton b, Rectangle textRect, String text)
    {

        ButtonModel model = b.getModel();
        if (model.isRollover())
        {
            b.setForeground(ThemeManager.getInstance().getTheme().getWelcomeBigRolloverForegroundColor());
        }
        else
        {
            b.setForeground(ThemeManager.getInstance().getTheme().getWelcomeBigForegroundColor());
        }
        super.paintText(g, b, textRect, text);
    }

}
