/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.workspace.sidebar.thicknesstools;

import com.horstmann.violet.workspace.sidebar.ISideBarElement;

public interface IThicknessChoiceBar extends ISideBarElement
{

    public void addThicknessChangeListener(IThicknessChangeListener listener);

    /**
     * Shows a thickness as the current one, without applying it to anything: the one of the selected element
     *
     * @param thickness
     */
    public void setShownThickness(int thickness);

    /**
     * @return the thickness shown as the current one: the one chosen last, or the one of the selected element
     */
    public int getShownThickness();

    /**
     * @param listener run each time the thickness shown as the current one changes
     */
    public void addShownThicknessListener(Runnable listener);

}
