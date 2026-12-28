/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.product.diagram.data;

import java.util.ArrayList;
import java.util.List;

/**
 * Writes the columns of a table as one text, saved with the table, and reads them back: a column per item, separated by
 * {@code ;}, its fields separated by {@code |} (identifier, name, type, flags: P primary key, F foreign key, N not null, U
 * unique), the characters {@code % ; |} of the names and types escaped as {@code %25 %3B %7C}.
 * Example: {@code c1|id|INTEGER|PN;c2|customer_id|INTEGER|FN}
 */
class ColumnsFormat
{
    String format(EntityColumns columns)
    {
        StringBuilder text = new StringBuilder();
        for (EntityColumn aColumn : columns.list())
        {
            if (text.length() > 0)
            {
                text.append(';');
            }
            text.append(escape(aColumn.id())).append('|').append(escape(aColumn.name())).append('|').append(escape(aColumn.type()))
                    .append('|');
            text.append(aColumn.primaryKey() ? "P" : "").append(aColumn.foreignKey() ? "F" : "").append(aColumn.notNull() ? "N" : "")
                    .append(aColumn.unique() ? "U" : "");
        }
        return text.toString();
    }

    EntityColumns parse(String text)
    {
        List<EntityColumn> columns = new ArrayList<EntityColumn>();
        if (text == null || text.isEmpty())
        {
            return new EntityColumns(columns);
        }
        for (String anItem : text.split(";", -1))
        {
            String[] fields = anItem.split("\\|", -1);
            if (fields.length < 4)
            {
                continue;
            }
            String flags = fields[3];
            columns.add(new EntityColumn(unescape(fields[0]), unescape(fields[1]), unescape(fields[2]), flags.contains("P"),
                    flags.contains("F"), flags.contains("N"), flags.contains("U")));
        }
        return new EntityColumns(columns);
    }

    private String escape(String value)
    {
        String text = value == null ? "" : value;
        return text.replace("%", "%25").replace(";", "%3B").replace("|", "%7C");
    }

    private String unescape(String value)
    {
        return value.replace("%7C", "|").replace("%3B", ";").replace("%25", "%");
    }
}
