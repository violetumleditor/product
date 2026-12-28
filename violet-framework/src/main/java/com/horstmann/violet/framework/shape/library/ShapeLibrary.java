/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.framework.shape.library;

import java.util.List;

import com.horstmann.violet.framework.shape.IShape;

/**
 * A library of shapes, as its reader made it
 */
public class ShapeLibrary
{
    /**
     * @param name the English name of the library
     * @param localizedName its name in the language of the user interface (its section of the side bar)
     * @param shapes the shapes that can be drawn, in the order of the file
     * @param errors what prevented reading some shapes, or looks wrong in them
     */
    public ShapeLibrary(String name, String localizedName, List<IShape> shapes, List<String> errors)
    {
        this.name = name;
        this.localizedName = localizedName;
        this.shapes = List.copyOf(shapes);
        this.errors = List.copyOf(errors);
    }

    /**
     * @return the English name of the library
     */
    public String getName()
    {
        return this.name;
    }

    /**
     * @return the name of the library in the language of the user interface
     */
    public String getLocalizedName()
    {
        return this.localizedName;
    }

    /**
     * @return the shapes that can be drawn, in the order of the file
     */
    public List<IShape> getShapes()
    {
        return this.shapes;
    }

    /**
     * @return the shape of this name (the one of its "=== name ===" line), or null
     */
    public IShape getShape(String shapeName)
    {
        for (IShape aShape : this.shapes)
        {
            if (aShape.getName().equals(shapeName))
            {
                return aShape;
            }
        }
        return null;
    }

    /**
     * @return what prevented reading some shapes, or looks wrong in them
     */
    public List<String> getErrors()
    {
        return this.errors;
    }

    private final String name;
    private final String localizedName;
    private final List<IShape> shapes;
    private final List<String> errors;
}
