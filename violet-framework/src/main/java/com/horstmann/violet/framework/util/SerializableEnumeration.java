/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.framework.util;

import java.io.InvalidObjectException;
import java.io.ObjectStreamException;
import java.io.Serializable;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;

/**
 * A closed list of values, each one a public constant of its class, known by the name of that constant. A value read back from a
 * stream is the constant itself, so values are always compared with ==.
 */
public class SerializableEnumeration implements Serializable
{
    private static final long serialVersionUID = 2L;

    /**
     * @return the class and the name of the constant ("com.example.Side.LEFT"), as the files name it
     */
    @Override
    public String toString()
    {
        String constant = findConstantName();
        return constant == null ? super.toString() : getClass().getName() + '.' + constant;
    }

    /**
     * @return the name of the public constant holding this value, null if there is none
     */
    private String findConstantName()
    {
        if (this.constantName == null)
        {
            for (Field candidate : getClass().getFields())
            {
                if (Modifier.isStatic(candidate.getModifiers()) && readConstant(candidate) == this)
                {
                    this.constantName = candidate.getName();
                    break;
                }
            }
        }
        return this.constantName;
    }

    private static Object readConstant(Field constant)
    {
        try
        {
            return constant.get(null);
        }
        catch (IllegalAccessException e)
        {
            return null;
        }
    }

    /**
     * Only the name of the constant goes to the stream
     */
    protected Object writeReplace() throws ObjectStreamException
    {
        String constant = findConstantName();
        if (constant == null)
        {
            throw new InvalidObjectException(getClass().getName() + ": not one of its public constants");
        }
        return new Reference(getClass(), constant);
    }

    /** What a stream holds in place of a value */
    private static final class Reference implements Serializable
    {
        private static final long serialVersionUID = 1L;

        private final Class<?> owner;
        private final String constant;

        Reference(Class<?> owner, String constant)
        {
            this.owner = owner;
            this.constant = constant;
        }

        private Object readResolve() throws ObjectStreamException
        {
            try
            {
                return readConstant(this.owner.getField(this.constant));
            }
            catch (NoSuchFieldException e)
            {
                throw new InvalidObjectException(this.owner.getName() + " has no constant " + this.constant);
            }
        }
    }

    /** Found when first asked: the constants aren't set yet while the values are made */
    private transient String constantName;
}
