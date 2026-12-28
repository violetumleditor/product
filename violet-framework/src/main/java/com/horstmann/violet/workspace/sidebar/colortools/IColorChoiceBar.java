/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.workspace.sidebar.colortools;

import com.horstmann.violet.workspace.sidebar.ISideBarElement;

public interface IColorChoiceBar extends ISideBarElement
{

    public void addColorChoiceChangeListener(IColorChoiceChangeListener listener);

    /**
     * Shows a color choice as the current one, without applying it to anything: the one of the selected element
     *
     * @param colorChoice
     */
    public void setShownColorChoice(ColorChoice colorChoice);

    /**
     * @return the color choice shown as the current one: the one chosen last, or the one of the selected element
     */
    public ColorChoice getShownColorChoice();

    /**
     * @param listener run each time the color choice shown as the current one changes
     */
    public void addShownColorChoiceListener(Runnable listener);

}
