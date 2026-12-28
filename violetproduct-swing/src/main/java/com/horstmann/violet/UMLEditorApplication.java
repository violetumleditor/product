/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet;

import com.horstmann.violet.application.uml.UmlProduct;
import com.horstmann.violet.application.product.VioletLauncher;

/**
 * Violet UML Editor: every kind of diagram but the plans of houses, which have an application of their own.
 * What is proper to it is in the package {@code application.uml}.
 */
public final class UMLEditorApplication
{
    private UMLEditorApplication()
    {
        // Entry point only
    }

    /**
     * @param args the options, or a file to open
     */
    public static void main(String[] args)
    {
        VioletLauncher.launch(new UmlProduct(), args);
    }
}
