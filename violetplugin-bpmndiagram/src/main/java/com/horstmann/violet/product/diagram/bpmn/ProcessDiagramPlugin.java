/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.product.diagram.bpmn;

import java.util.List;
import java.util.Locale;
import java.util.ResourceBundle;

import com.horstmann.violet.framework.plugin.IDiagramPlugin;
import com.horstmann.violet.product.diagram.abstracts.IGraph;

/**
 * Describes the BPMN (Business Process Model and Notation) diagram type
 */
public class ProcessDiagramPlugin implements IDiagramPlugin
{

    @Override
    public String getDescription()
    {
        return "BPMN business process diagram";
    }

    @Override
    public String getProvider()
    {
        return "Alexandre de Pellegrin";
    }

    @Override
    public String getVersion()
    {
        return "1.0.0";
    }

    @Override
    public String getName()
    {
        return getResourceBundle().getString("menu.bpmn_diagram.name");
    }

    /**
     * File &gt; New &gt; BPMN &gt; Process diagram (user's choice), beside the UML menu
     */
    @Override
    public List<String> getPath()
    {
        return List.of(getResourceBundle().getString("menu.bpmn_diagram.category"));
    }

    @Override
    public Class<? extends IGraph> getGraphClass()
    {
        return ProcessDiagramGraph.class;
    }

    private ResourceBundle getResourceBundle()
    {
        if (this.resourceBundle == null)
        {
            this.resourceBundle = ResourceBundle.getBundle(ProcessDiagramConstant.PROCESS_DIAGRAM_STRINGS, Locale.getDefault());
        }
        return this.resourceBundle;
    }

    private ResourceBundle resourceBundle;

}
