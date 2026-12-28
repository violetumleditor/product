/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.product.diagram.abstracts;

import java.util.List;

/**
 * A named group of node and edge prototypes of a type of diagram, for the diagrams which have many of them: the side bar shows
 * one collapsible group per category, and one button per category once reduced. Declared by a diagram, see
 * {@link IGraph#getToolCategories()}.
 *
 * @param name shown to the user, already translated
 * @param prototypes the node and edge prototypes of the category, among those of the diagram, in display order
 * @param descriptions what each of them is for and how to use it, shown as the tool tip of its tool, named by its own tool tip;
 *            empty when the names are enough
 * @param isLarge true to draw the icons of its tools larger, for things to be recognized at a glance
 */
public record ToolCategory(String name, List<Object> prototypes, List<String> descriptions, boolean isLarge)
{

    /**
     * Category of tools told by their names alone
     */
    public ToolCategory(String name, List<Object> prototypes)
    {
        this(name, prototypes, List.of(), false);
    }

    /**
     * Category giving its prototypes one after the other
     */
    public ToolCategory(String name, Object... prototypes)
    {
        this(name, List.of(prototypes));
    }

    /**
     * @return what one of its prototypes is for, null if nothing is told
     */
    public String getDescription(Object prototype)
    {
        for (int i = 0; i < this.descriptions.size(); i++)
        {
            if (this.prototypes.get(i) == prototype)
            {
                return this.descriptions.get(i);
            }
        }
        return null;
    }

}
