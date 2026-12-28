/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.product.diagram.abstracts.property;

/**
 * Represents a static list for user choices.
 * 
 * @author Alexandre de Pellegrin
 * 
 */
public class ChoiceList
{
    /**
     * Default constructor
     * 
     * @param list items to select
     */
    public ChoiceList(String[] list)
    {
        this.list = list;
        this.selectedPos = DEFAULT_SELECT;
    }

    /**
     * @return the item list
     */
    public String[] getList()
    {
        return list;
    }

    /**
     * Selects an item in the list
     * 
     * @param selected
     */
    public void setSelectedItem(String selected)
    {
        for (int i = 0; i < list.length; i++)
        {
            if (list[i].equals(selected))
            {
                selectedPos = i;
                return;
            }
        }
    }

    /**
     * @return current selected item
     */
    public String getSelectedItem()
    {
        return list[selectedPos];
    }

    /**
     * Item list for selection
     */
    private String[] list;

    /**
     * Index for current selected item
     */
    private int selectedPos;

    /**
     * Default selected item index
     */
    private static final int DEFAULT_SELECT = 0;

}
