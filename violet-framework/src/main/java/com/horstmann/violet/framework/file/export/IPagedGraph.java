/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.framework.file.export;

import java.awt.Graphics2D;
import java.util.List;

/**
 * A graph whose PDF is a document of several pages, composed by itself; any other one is exported on a single page of its size
 */
public interface IPagedGraph
{
    /**
     * @return the pages in their order, none when there is nothing to show yet (the graph is then exported as any other)
     */
    List<Page> getPages();

    /**
     * A page, in points (1/72 inch)
     */
    interface Page
    {
        double getWidth();

        double getHeight();

        /**
         * @param g2 its origin at the top left of the page, y downwards
         */
        void draw(Graphics2D g2);
    }
}
