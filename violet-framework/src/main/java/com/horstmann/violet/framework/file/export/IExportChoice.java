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
 * A graph made of several drawings, of which it shows one at a time: the user chooses the one to print or export
 * ({@link ExportedGraphChooser})
 */
public interface IExportChoice
{
    /**
     * @return what can be printed or exported, the drawing shown first
     */
    List<ExportedView> getExportedViews();

    /**
     * @param name what the user reads
     * @param graph what is then printed or exported
     */
    record ExportedView(String name, IGraph graph)
    {
    }
}
