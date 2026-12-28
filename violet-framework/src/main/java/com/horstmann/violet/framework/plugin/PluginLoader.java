/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.framework.plugin;

import java.io.File;
import java.io.FileFilter;
import java.net.MalformedURLException;
import java.net.URL;
import java.net.URLClassLoader;
import java.util.ServiceLoader;
import java.util.function.Predicate;


import com.horstmann.violet.framework.file.persistence.IFilePersistenceService;
import com.horstmann.violet.framework.injection.bean.ManiocFramework.InjectedBean;
import com.horstmann.violet.framework.injection.bean.ManiocFramework.ManagedBean;

@ManagedBean
public class PluginLoader extends ClassLoader
{

    


    /**
     * Registers the plugins listed by the jars, once: they may already be (see XMLPersistenceService)
     */
    public void installPlugins()
    {
        installPlugins(aPlugin -> true);
    }

    /**
     * Registers the plugins listed by the jars, once, for an application which offers some kinds of diagrams only
     *
     * @param offered tells whether the application offers a plugin; the others are only known, so that their files are told
     *            from unknown ones ({@link PluginRegistry#findLeftOutPlugin})
     */
    public void installPlugins(Predicate<IDiagramPlugin> offered)
    {
        if (!this.pluginRegistry.getDiagramPlugins().isEmpty())
        {
            return;
        }
        ServiceLoader<IDiagramPlugin> list = ServiceLoader.load(IDiagramPlugin.class, this.getClass().getClassLoader());
        for (IDiagramPlugin aPlugin : list)
        {
            if (offered.test(aPlugin))
            {
                this.pluginRegistry.register(aPlugin);
            }
            else
            {
                this.pluginRegistry.registerLeftOut(aPlugin);
            }
        }
    }

    @SuppressWarnings("unused")
    private ClassLoader getExternalClassLoader()
    {
        String pluginDirName = System.getProperty("violet.plugin.dir");
        if (pluginDirName == null) return new URLClassLoader(new URL[0]);
        File pluginDir = new File(pluginDirName);
        File[] pluginJars = pluginDir.listFiles(new FileFilter()
        {
            public boolean accept(File pathname)
            {
                return pathname.toString().endsWith(".jar");
            }
        });

        URL[] pluginJarUrls = new URL[pluginJars.length];
        for (int i = 0; i < pluginJars.length; i++)
            try
            {
                pluginJarUrls[i] = pluginJars[i].toURI().toURL();
            }
            catch (MalformedURLException ex)
            {
                ex.printStackTrace();
            }

        return new URLClassLoader(pluginJarUrls);
    }

    /** Registry where we register loaded plugins */
    @InjectedBean
    private PluginRegistry pluginRegistry;
    
    /** Service to convert IGraph to XML content (and XML to IGraph of course) */
    @InjectedBean
    private IFilePersistenceService filePersistenceService;

}
