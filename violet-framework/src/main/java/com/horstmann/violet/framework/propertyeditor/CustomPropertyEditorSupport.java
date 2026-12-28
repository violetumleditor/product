/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.framework.propertyeditor;

import java.beans.PropertyEditorSupport;
import java.util.Arrays;
import java.util.Locale;
import java.util.MissingResourceException;
import java.util.ResourceBundle;

import javax.swing.Icon;

import com.horstmann.violet.framework.injection.resources.ResourceBundleConstant;

/**
 * Edits a property that takes one of a few values, each one with a name: the base of the editors of the styles and of the types
 */
public class CustomPropertyEditorSupport extends PropertyEditorSupport
{
    /**
     * @param choiceNames the names of the values, in the order they are offered
     * @param choiceValues the values, in the same order
     */
    public CustomPropertyEditorSupport(String[] choiceNames, Object[] choiceValues)
    {
        this.names = choiceNames;
        this.values = choiceValues;
    }

    @Override
    public String[] getTags()
    {
        return this.names;
    }

    /**
     * @return the name of the current value, null if it isn't one of those offered
     */
    @Override
    public String getAsText()
    {
        int selected = getSelectedIndex();
        return selected < 0 ? null : this.names[selected];
    }

    @Override
    public void setAsText(String choiceName)
    {
        int chosen = Arrays.asList(this.names).indexOf(choiceName);
        if (chosen >= 0)
        {
            select(chosen);
        }
    }

    /**
     * @return the number of values to choose from
     */
    public int getChoiceCount()
    {
        return values.length;
    }

    /**
     * @return the index of the current value, or -1 if it is not one of the values
     */
    public int getSelectedIndex()
    {
        return Arrays.asList(this.values).indexOf(getValue());
    }

    /**
     * Sets the value at the given index
     * 
     * @param index of the value
     */
    public void select(int index)
    {
        setValue(values[index]);
    }

    /**
     * @param index of a value
     * @return an icon showing the value, or null to choose it in a combo box
     */
    public Icon getIcon(int index)
    {
        return null;
    }

    /**
     * @return true to show the values with icons as chips, each with its name beside its icon (see {@link ChoiceChipGroup}), for
     *         choices whose icons alone don't tell their meaning; false for a compact row of icons, named by their tool tips
     */
    public boolean isShownAsChips()
    {
        return false;
    }

    /**
     * @param index of a value
     * @return the name of the value in the user's language (key {@code <prefix>.<name>} of the node and edge strings), else its
     *         technical name
     */
    public String getDisplayName(int index)
    {
        String prefix = getResourceKeyPrefix();
        if (prefix != null)
        {
            String key = prefix + "." + names[index].toLowerCase(Locale.ROOT).replace(' ', '_');
            try
            {
                return ResourceBundle.getBundle(ResourceBundleConstant.NODE_AND_EDGE_STRINGS, Locale.getDefault()).getString(key);
            }
            catch (MissingResourceException e)
            {
                // Falls back to the technical name
            }
        }
        return names[index];
    }

    /**
     * @return the prefix of the keys holding the translated names of the values, or null if there is none
     */
    protected String getResourceKeyPrefix()
    {
        return null;
    }

    /**
     * @return the name of the edited property, or null if unknown
     */
    public String getPropertyName()
    {
        return propertyName;
    }

    /**
     * @param propertyName the name of the edited property, for editors whose presentation depends on it
     */
    public void setPropertyName(String propertyName)
    {
        this.propertyName = propertyName;
    }

    private String[] names;
    private Object[] values;
    private String propertyName;
}
