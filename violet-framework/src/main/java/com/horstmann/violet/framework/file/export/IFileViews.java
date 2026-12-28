/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.framework.file.export;

import java.util.List;

import com.horstmann.violet.product.diagram.abstracts.IGraph;

/**
 * A graph made of several drawings, all shown by the page of its file, one at a time, each under its own tab; the page of any other
 * graph shows its only drawing
 */
public interface IFileViews
{
    /**
     * @return the drawings in the order of their tabs, none when there is nothing to show yet
     */
    List<FileView> getFileViews();

    /**
     * @param name of its tab
     * @param group tabs of a same group are put together
     * @param graph what is drawn
     * @param model the drawing as a solid the reader can turn, in the JSON format the page draws (see {@code drawModel} in the
     *            template of the page); null for a flat drawing, whose picture is shown
     * @param isAligned true when the coordinates of this drawing are those of the others of the same kind: going from one to the
     *            other, the page keeps the same place at the same scale, so that they are compared
     */
    record FileView(String name, String group, IGraph graph, String model, boolean isAligned)
    {
    }
}
