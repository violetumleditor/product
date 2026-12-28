/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.product.diagram.usecase;

import java.util.List;
import java.util.Locale;
import java.util.ResourceBundle;

import com.horstmann.violet.framework.plugin.IDiagramPlugin;
import com.horstmann.violet.product.diagram.abstracts.IGraph;

/**
 * Describes use case diagram graph type
 * 
 * @author Alexandre de Pellegrin
 * 
 */
public class UseCaseDiagramPlugin implements IDiagramPlugin
{

    @Override
    public String getDescription()
    {
        return "Use case UML diagram";
    }

    @Override
    public String getProvider()
    {
        return "Alexandre de Pellegrin / Cays S. Horstmann";
    }

    @Override
    public String getVersion()
    {
        return "1.0.0";
    }

    @Override
    public String getName()
    {
        return this.rs.getString("menu.usecase_diagram.name");
    }

    @Override
    public List<String> getPath()
    {
        return List.of(this.rs.getString("menu.usecase_diagram.category"), this.rs.getString("menu.usecase_diagram.subcategory"));
    }

    @Override
    public Class<? extends IGraph> getGraphClass()
    {
        return UseCaseDiagramGraph.class;
    }

    private ResourceBundle rs = ResourceBundle.getBundle(UseCaseDiagramConstant.USECASE_DIAGRAM_STRINGS, Locale.getDefault());
}
