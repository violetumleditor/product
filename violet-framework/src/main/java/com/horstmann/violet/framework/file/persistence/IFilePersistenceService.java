/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.framework.file.persistence;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;

import com.horstmann.violet.product.diagram.abstracts.IGraph;

/**
 * Services dedicated to read/save a graph content from/to an input/outputstream
 * @author Alexandre de Pellegrin
 *
 */
public interface IFilePersistenceService
{

    /**
     * Saves a graph
     *
     * @param out where it goes
     */
    public void write(IGraph graph, OutputStream out);
    
    
    /**
     * Loads a graph saved by {@link #write(IGraph, OutputStream)}
     *
     * @param in what was saved
     */
    public IGraph read(InputStream in) throws IOException;
    
    
}
