/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.framework.propertyeditor;

import java.beans.PropertyChangeListener;

import javax.swing.JComponent;

public interface ICustomPropertyEditor
{

    public abstract JComponent getAWTComponent();

    /**
     * Adds a property change listener to the list of listeners.
     * 
     * @param listener the listener to add
     */
    public abstract void addPropertyChangeListener(PropertyChangeListener listener);

    /**
     * Adds a property change listener to the list of listeners.
     * 
     * @param listener the listener to add
     */
    public abstract void removePropertyChangeListener(PropertyChangeListener listener);

    /**
     * @return true if the bean has a minimum of one editable property
     */
    public abstract boolean isEditable();

}