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
