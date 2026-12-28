/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.framework.shape.library.visio;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * What the converter needs of a Visio stencil, whatever its format (.vssx of Visio 2013 and later, .vsx of Visio 2003): its
 * masters, their shapes with their cells and geometry, and the style sheets their cells inherit from. Cells are kept as their
 * values (the "V" Visio computed), the formulas only where a value lies in them (NURBS, polylines).
 */
final class VisioModel
{
    private VisioModel()
    {
    }

    /** A master of the stencil: one shape the user can drop */
    static final class Master
    {
        String name;
        final List<Shape> shapes = new ArrayList<Shape>();
    }

    /** A shape of a master: cells, geometry sections, and the shapes it groups */
    static final class Shape
    {
        String type;
        String lineStyle;
        String fillStyle;
        final Map<String, String> cells = new HashMap<String, String>();
        final List<Geometry> geometries = new ArrayList<Geometry>();
        final List<Shape> children = new ArrayList<Shape>();
        /** Stops of its gradient fill: color, transparency and position, as written (cells of the FillGradient section) */
        final List<String[]> gradientStops = new ArrayList<String[]>();
        /** Bytes of the picture of a foreign shape (a bitmap), null for any other shape */
        byte[] picture;

        boolean isGroup()
        {
            return "Group".equalsIgnoreCase(this.type);
        }
    }

    /** A geometry section: rows drawing one or more paths */
    static final class Geometry
    {
        final Map<String, String> cells = new HashMap<String, String>();
        final List<Row> rows = new ArrayList<Row>();
    }

    /** A row of a geometry section: MoveTo, LineTo, ArcTo... */
    static final class Row
    {
        String type;
        final Map<String, String> cells = new HashMap<String, String>();
        /** Formulas of the cells, kept for those whose value lies in them (NURBS, POLYLINE) */
        final Map<String, String> formulas = new HashMap<String, String>();
    }

    /** A style sheet: cells inherited by the shapes, and its own parents */
    static final class StyleSheet
    {
        String lineStyle;
        String fillStyle;
        final Map<String, String> cells = new HashMap<String, String>();
    }

    /** A whole stencil */
    static final class Stencil
    {
        String title;
        final List<Master> masters = new ArrayList<Master>();
        final Map<String, StyleSheet> styleSheets = new HashMap<String, StyleSheet>();
        /** Colors by index, for the files that name them so (Visio 2003) */
        final Map<String, String> colors = new HashMap<String, String>();
    }
}
