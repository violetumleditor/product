/*
 Violet UML Editor
 Copyright (C) 2002-2008 Cay S. Horstmann
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.framework.file.persistence;

import java.beans.DefaultPersistenceDelegate;
import java.beans.Encoder;
import java.beans.Expression;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;

public class CustomPersistenceDelegate extends DefaultPersistenceDelegate
{

    protected Expression instantiate(Object oldInstance, Encoder out)
    {
        try
        {
            Class<?> cl = oldInstance.getClass();
            Field[] fields = cl.getFields();
            for (int i = 0; i < fields.length; i++)
            {
                if (Modifier.isStatic(fields[i].getModifiers()) && fields[i].get(null) == oldInstance)
                {
                    return new Expression(fields[i], "get", new Object[]
                    {
                        null
                    });
                }
            }
        }
        catch (IllegalAccessException ex)
        {
            ex.printStackTrace();
        }
        return null;
    }

    protected boolean mutatesTo(Object oldInstance, Object newInstance)
    {
        return oldInstance == newInstance;
    }

}
