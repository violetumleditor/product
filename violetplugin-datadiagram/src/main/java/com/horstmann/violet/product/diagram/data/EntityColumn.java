/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.product.diagram.data;

/**
 * A column of a table
 *
 * @param id identifies the column whatever its name or its place, so that the links attached to it follow it
 * @param name its name ("customer_id")
 * @param type its SQL type ("INTEGER", "VARCHAR(80)")
 * @param primaryKey part of the primary key
 * @param foreignKey refers to a column of another table (also shown when a link from a primary key ends on it)
 * @param notNull a value is required
 * @param unique two rows never have the same value
 */
public record EntityColumn(String id, String name, String type, boolean primaryKey, boolean foreignKey, boolean notNull,
        boolean unique)
{
}
