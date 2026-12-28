/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.product.diagram.data;

import java.util.List;

/**
 * The columns of a table, in their order: a value that never changes (the dialog gives a new one at each edit, so that an edit
 * can be undone)
 *
 * @param list the columns
 */
public record EntityColumns(List<EntityColumn> list)
{
    public EntityColumns
    {
        list = List.copyOf(list);
    }

    /**
     * @return the index of the column with this identifier, or -1
     */
    public int indexOf(String id)
    {
        for (int i = 0; i < this.list.size(); i++)
        {
            if (this.list.get(i).id().equals(id))
            {
                return i;
            }
        }
        return -1;
    }
}
