/*
 Violet UML Editor
 Copyright (C) 2002-2008 Cay S. Horstmann
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.framework.userpreferences;

/**
 * A service for storing and loading user preferences. This service uses either the standard Java preferences API or the WebStart
 * persistence service ("muffins").
 */
public abstract class PreferencesServiceFactory
{
    /**
     * Gets an instance of the service, suitable for the package of the given class.
     * 
     * @return an instance of the service
     */
    public static IUserPreferencesDao getInstance()
    {
        if (service != null) return service;
        try
        {
            service = new DefaultUserPreferencesDao();
            return service;
        }
        catch (SecurityException exception)
        {
            // that happens when we run under Web Start
        }
        try
        {
            // we load this lazily so that the JAR can load without WebStart
            Class<?> daoClass = Class.forName("com.horstmann.violet.framework.JNLPPreferencesService");
            service = (IUserPreferencesDao) daoClass.getDeclaredConstructor().newInstance();
            return service;
        }
        catch (ReflectiveOperationException exception)
        {
            // that happens when we are an applet
            // ClassNotFoundException is a subclass of ReflectiveOperationException
        }

        return new AppletUserPreferencesDao();
    }

    private static IUserPreferencesDao service;
}
