/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.product.diagram.abstracts;

/**
 * Indicates that this object can be identified over an unique id and a revision number
 * 
 * 
 * @author Alexandre de Pellegrin
 * 
 */
public interface IIdentifiable
{

    /**
     * Returns a unique id of this node to make it easier to identify
     * 
     * @return a unique id
     */
    Id getId();

    /**
     * Sets unique id to this node to make it easier to identify
     * 
     * @param id new unique id
     */
    void setId(Id id);

    /**
     * Returns current node revision
     */
    Integer getRevision();

    /**
     * Updates current node revision number
     * 
     * @param newRevisionNumber n
     */
    void setRevision(Integer newRevisionNumber);
    
    /**
     * Increments revision number
     */
    void incrementRevision();

}
