/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.framework.swingextension;

import java.awt.Cursor;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Rectangle;

import javax.swing.AbstractButton;
import javax.swing.ButtonModel;
import javax.swing.plaf.basic.BasicButtonUI;

public class LinkButtonUI extends BasicButtonUI
{

    public LinkButtonUI()
    {
        super();
    }

    protected void installDefaults(AbstractButton b)
    {
        super.installDefaults(b);
        b.setOpaque(false);
        b.setBorderPainted(false);
        b.setRolloverEnabled(true);
        b.setFont(b.getFont().deriveFont(Font.PLAIN));
    }

    protected void paintText(Graphics g, AbstractButton b, Rectangle textRect, String text)
    {
        super.paintText(g, b, textRect, text);
        ButtonModel model = b.getModel();
        if (model.isRollover())
        {
            g.drawLine((int) (textRect.getX() + 1), (int) (textRect.getY() + textRect.getHeight() - 1), (int) (textRect.getX()
                    + textRect.getWidth() - 1), (int) (textRect.getY() + textRect.getHeight() - 1));
            b.setCursor(new Cursor(Cursor.HAND_CURSOR));
        }
    }

}
