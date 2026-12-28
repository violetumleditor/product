/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.product.diagram.abstracts;

import java.util.Collection;
import java.util.HashMap;
import java.util.Map;

import com.horstmann.violet.framework.plugin.IDiagramPlugin;

/**
 * Graph type registry. Each graph should be registered here to be accessible. 
 * 
 * @author Alexandre de Pellegrin
 *
 */
public class GraphRegistry
{
    
    /**
     * Singleton instance
     */
    private static GraphRegistry instance;
    
    /**
     * Resgistry map
     */
    private Map<Class<? extends IGraph>, IDiagramPlugin> registry = new HashMap<Class<? extends IGraph>, IDiagramPlugin>();
    
    /**
     * Singleton constructor
     */
    private GraphRegistry() {
        // Singleton
    }
    
    /**
     * @return registry instance
     */
    public static GraphRegistry getInstance() {
        if (instance == null) {
            instance = new GraphRegistry();
        }
        return instance;
    }
    
    /**
     * Registers a new graph type
     * @param newGraphType t
     */
    public void registerGraphType(IDiagramPlugin newGraphType) {
            this.registry.put(newGraphType.getGraphClass(), newGraphType);
    }
    
    /**
     * @return already registered graph types
     */
    public Collection<IDiagramPlugin> getRegisteredGraphTypes() {
        Collection<IDiagramPlugin> values = this.registry.values();
        return values;
    }
    
}
