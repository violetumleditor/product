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

/**
 * A component whose height follows the width it is given (wrapped texts and what holds them), so that the artificial
 * intelligence dialog lays out the same on a desktop and on a phone, where it is a page.
 */
interface HeightForWidth
{
    /**
     * @return the height this component needs at this width
     */
    int getHeightForWidth(int width);

    /**
     * @return the height this component needs at this width: its own answer if it has one, else its preferred height; 0 when
     *         hidden
     */
    static int of(Component component, int width)
    {
        if (!component.isVisible())
        {
            return 0;
        }
        if (component instanceof HeightForWidth heightForWidth)
        {
            return heightForWidth.getHeightForWidth(width);
        }
        return component.getPreferredSize().height;
    }
}
