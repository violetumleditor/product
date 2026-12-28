/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.application.menu;

import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import javax.swing.JMenuBar;
import javax.swing.JMenuItem;
import javax.swing.MenuElement;

public class MenuUtils
{

    public static void alterMenuBar(JMenuBar menuBar)
    {

        MenuElement[] subMenuElements = menuBar.getSubElements();
        List<MenuElement> menuEntryStack = new ArrayList<MenuElement>();
        if (subMenuElements.length > 0)
        {
            menuEntryStack.addAll(Arrays.asList(subMenuElements));
        }
        while (!menuEntryStack.isEmpty())
        {
            MenuElement menuElement = menuEntryStack.get(0);
            if (menuElement instanceof JMenuItem)
            {
                final JMenuItem menuItem = (JMenuItem) menuElement;
                menuItem.addActionListener(new ActionListener()
                {

                    public void actionPerformed(ActionEvent e)
                    {
                        System.out.println(menuItem.getName());
                    }

                });
            }
            MenuElement[] subElements = menuElement.getSubElements();
            if (subElements.length > 0)
            {
                menuEntryStack.addAll(Arrays.asList(subElements));
            }
            menuEntryStack.remove(0);
        }
    }
}
