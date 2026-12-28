/*
 Violet UML Editor
 Copyright (C) 2002-2008 Cay S. Horstmann
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.framework.propertyeditor.customeditor;

import java.awt.Component;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.beans.PropertyEditorSupport;

import javax.swing.JComboBox;

import com.horstmann.violet.product.diagram.abstracts.property.ChoiceList;

/**
 * A property editor for the ChoiceList type.
 * 
 * @author Alexandre de Pellegrin
 */
public class ChoiceListEditor extends PropertyEditorSupport
{

    public boolean supportsCustomEditor()
    {
        return true;
    }

    /*
     * (non-Javadoc)
     * 
     * @see java.beans.PropertyEditorSupport#getCustomEditor()
     */
    public Component getCustomEditor()
    {
        ChoiceList list = (ChoiceList) getValue();
        final JComboBox<String> comboBox = new JComboBox<String>(list.getList());
        comboBox.setSelectedItem(list.getSelectedItem());
        comboBox.addActionListener(new ActionListener()
        {

            public void actionPerformed(ActionEvent e)
            {
                String selected = (String) comboBox.getSelectedItem();
                ChoiceList list = (ChoiceList) getValue();
                list.setSelectedItem(selected);
            }

        });
        return comboBox;
    }

}
