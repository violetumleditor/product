package com.horstmann.violet.framework.plugin;

import java.io.File;
import java.io.FileFilter;
import java.net.MalformedURLException;
import java.net.URL;
import java.net.URLClassLoader;
import java.util.ServiceLoader;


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
        if (!this.pluginRegistry.getDiagramPlugins().isEmpty())
        {
            return;
        }
        ServiceLoader<IDiagramPlugin> list = ServiceLoader.load(IDiagramPlugin.class, this.getClass().getClassLoader());
        for (IDiagramPlugin aPlugin : list)
        {
            this.pluginRegistry.register(aPlugin);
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
