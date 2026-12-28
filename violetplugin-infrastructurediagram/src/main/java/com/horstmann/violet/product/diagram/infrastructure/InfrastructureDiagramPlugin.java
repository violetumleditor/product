/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.product.diagram.infrastructure;

import java.util.List;
import java.util.Locale;
import java.util.ResourceBundle;

import com.horstmann.violet.framework.plugin.IDiagramPlugin;
import com.horstmann.violet.product.diagram.abstracts.IGraph;

/**
 * Describes the IT &amp; network architecture diagram: servers, workstations, network equipment, racks, cloud services and application components, drawn in ASCII in the libraries of this plugin
 */
public class InfrastructureDiagramPlugin implements IDiagramPlugin
{

    @Override
    public String getDescription()
    {
        return "IT & network architecture: servers, network, datacenter racks, cloud and applications";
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
        return getResourceBundle().getString("menu.infrastructure_diagram.name");
    }

    @Override
    public List<String> getPath()
    {
        return List.of(getResourceBundle().getString("menu.infrastructure_diagram.category"));
    }

    /**
     * New kind of diagram: shown as a preview in File &gt; New
     */
    @Override
    public boolean isPreview()
    {
        return true;
    }

    @Override
    public Class<? extends IGraph> getGraphClass()
    {
        return InfrastructureDiagramGraph.class;
    }

    private ResourceBundle getResourceBundle()
    {
        if (this.resourceBundle == null)
        {
            this.resourceBundle = ResourceBundle.getBundle("properties.InfrastructureDiagramGraphStrings", Locale.getDefault());
        }
        return this.resourceBundle;
    }

    private ResourceBundle resourceBundle;

}
