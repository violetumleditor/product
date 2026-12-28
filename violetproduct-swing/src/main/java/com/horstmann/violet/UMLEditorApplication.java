/*
 Violet - A program for editing UML diagrams.

 Copyright (C) 2002 Cay S. Horstmann (http://horstmann.com)

 This program is free software; you can redistribute it and/or modify
 it under the terms of the GNU General Public License as published by
 the Free Software Foundation; either version 2 of the License, or
 (at your option) any later version.

 This program is distributed in the hope that it will be useful,
 but WITHOUT ANY WARRANTY; without even the implied warranty of
 MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 GNU General Public License for more details.

 You should have received a copy of the GNU General Public License
 along with this program; if not, write to the Free Software
 Foundation, Inc., 59 Temple Place, Suite 330, Boston, MA  02111-1307  USA
 */

package com.horstmann.violet;

import com.horstmann.violet.application.uml.UmlProduct;
import com.horstmann.violet.application.product.VioletLauncher;

/**
 * Violet UML Editor: every kind of diagram but the plans of houses, which have an application of their own
 * ({@link HomeEditorApplication}). What is proper to it is in the package {@code application.uml}.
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
