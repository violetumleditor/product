/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.workspace.sidebar.thicknesstools;

public interface IThicknessChangeListener
{

    public void onThicknessChange(int newThickness);

    /**
     * Called once the thickness is settled: at the release of the slider after a drag, right after the change otherwise
     */
    public default void onThicknessChangeEnd()
    {
    }

}
