/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.framework.propertyeditor.customeditor;

import java.awt.Component;
import java.awt.FlowLayout;
import java.beans.PropertyEditorSupport;

import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSpinner;
import javax.swing.SpinnerNumberModel;

/**
 * Edits a whole number (height of a piece of equipment in units, number of ports, sides of a polygon) with a spinner between
 * bounds
 */
public abstract class CountEditor extends PropertyEditorSupport
{
    /**
     * @param minimum lowest value
     * @param maximum highest value
     * @param suffix shown after the spinner (" U"), or empty
     */
    protected CountEditor(int minimum, int maximum, String suffix)
    {
        this.minimum = minimum;
        this.maximum = maximum;
        this.suffix = suffix;
    }

    @Override
    public boolean supportsCustomEditor()
    {
        return true;
    }

    @Override
    public Component getCustomEditor()
    {
        Object value = getValue();
        int count = value instanceof Number ? ((Number) value).intValue() : this.minimum;
        count = Math.max(this.minimum, Math.min(this.maximum, count));
        JSpinner spinner = new JSpinner(new SpinnerNumberModel(count, this.minimum, this.maximum, 1));
        ((JSpinner.DefaultEditor) spinner.getEditor()).getTextField().setColumns(4);
        spinner.addChangeListener(e -> setValue(Integer.valueOf(((Number) spinner.getValue()).intValue())));
        JPanel panel = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        panel.setOpaque(false);
        panel.add(spinner);
        if (!this.suffix.isEmpty())
        {
            panel.add(new JLabel(this.suffix));
        }
        return panel;
    }

    private final int minimum;

    private final int maximum;

    private final String suffix;

}
