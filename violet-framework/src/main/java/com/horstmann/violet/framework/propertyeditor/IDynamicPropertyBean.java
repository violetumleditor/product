/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.framework.propertyeditor;

/**
 * An object whose properties dialog depends on the object itself, not only on its class: a shape (ShapeNode) shows only the
 * text zones its shape has, each titled with its name.
 */
public interface IDynamicPropertyBean
{
    /**
     * @param propertyName name of a property of the class
     * @return false to leave this property out of the dialog of this object
     */
    boolean isPropertyShown(String propertyName);

    /**
     * @param propertyName name of a property shown
     * @return its title for this object, already translated, or null for the usual one
     */
    default String getPropertyTitle(String propertyName)
    {
        return null;
    }
}
