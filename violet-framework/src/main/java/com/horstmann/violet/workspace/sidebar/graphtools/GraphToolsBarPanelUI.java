/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.workspace.sidebar.graphtools;

import javax.swing.JComponent;
import javax.swing.plaf.PanelUI;

import com.horstmann.violet.framework.theme.ThemeManager;

public class GraphToolsBarPanelUI extends PanelUI
{

    @Override
    public void installUI(JComponent c)
    {
        c.setOpaque(true);
        c.setBackground(ThemeManager.getInstance().getTheme().getSidebarElementBackgroundColor());
    }

}
