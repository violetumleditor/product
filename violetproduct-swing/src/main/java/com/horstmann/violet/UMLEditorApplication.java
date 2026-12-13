/*
 Violet - A program for editing UML diagrams.

 Copyright (C) 2002 Cay S. Horstmann (http://horstmann.com)

 This program is free software; you can redistribute it and/or modify
 it under the terms of the GNU General Public License as published by
 the Free Software Foundation; either version 2 of the License, or
 (at your option) any later version.

 This program is distributed in the hope that it will be useful,
 but WITHOUT ANY WARRANTY; without even the implied warranty of
 MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 GNU General Public License for more details.

 You should have received a copy of the GNU General Public License
 along with this program; if not, write to the Free Software
 Foundation, Inc., 59 Temple Place, Suite 330, Boston, MA  02111-1307  USA
 */

package com.horstmann.violet;

import java.awt.Toolkit;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

import javax.swing.JFrame;

import com.horstmann.violet.framework.util.ErrorRecovery;
import com.horstmann.violet.application.cli.WriteDiagramCommand;
import com.horstmann.violet.application.cli.WriteSkillCommand;
import com.horstmann.violet.application.cheerpj.CheerpJFileChooserService;
import com.horstmann.violet.application.cheerpj.CheerpJInterfaceService;
import com.horstmann.violet.framework.shape.library.common.UserLibraries;
import com.horstmann.violet.application.gui.MainFrame;
import com.horstmann.violet.application.help.GettingStartedDialog;
import com.horstmann.violet.application.gui.SplashScreen;
import com.horstmann.violet.framework.file.GraphFile;
import com.horstmann.violet.framework.file.IFile;
import com.horstmann.violet.framework.file.IGraphFile;
import com.horstmann.violet.framework.file.LocalFile;
import com.horstmann.violet.framework.file.chooser.IFileChooserService;
import com.horstmann.violet.framework.file.chooser.JFileChooserService;
import com.horstmann.violet.framework.file.persistence.IFilePersistenceService;
import com.horstmann.violet.framework.file.persistence.XHTMLPersistenceService;
import com.horstmann.violet.framework.injection.bean.ManiocFramework.BeanFactory;
import com.horstmann.violet.framework.injection.bean.ManiocFramework.BeanInjector;
import com.horstmann.violet.framework.injection.bean.ManiocFramework.InjectedBean;
import com.horstmann.violet.framework.plugin.PluginLoader;
import com.horstmann.violet.framework.userpreferences.DefaultUserPreferencesDao;
import com.horstmann.violet.framework.userpreferences.IUserPreferencesDao;
import com.horstmann.violet.framework.userpreferences.LaunchingPreferences;
import com.horstmann.violet.framework.userpreferences.UserPreferencesService;
import com.horstmann.violet.framework.util.VersionChecker;
import com.horstmann.violet.workspace.IWorkspace;
import com.horstmann.violet.workspace.Workspace;

/**
 * A program for editing UML diagrams.
 */
public class UMLEditorApplication
{


    /**
     * Standalone application entry point
     * 
     * @param args (could contains file to open)
     */
    public static void main(String[] args)
    {
        if (args.length > 0 && WriteDiagramCommand.OPTION.equals(args[0]))
        {
            // A command, not the application: no window, nothing else started (the skill violet-diagram runs it)
            System.setProperty("java.awt.headless", "true");
            System.exit(new WriteDiagramCommand().run(Arrays.copyOfRange(args, 1, args.length), System.err));
        }
        if (args.length > 0 && WriteSkillCommand.OPTION.equals(args[0]))
        {
            // A command too: the page get-skill.html of the website runs it to hand the skill out
            System.setProperty("java.awt.headless", "true");
            System.exit(new WriteSkillCommand().run(Arrays.copyOfRange(args, 1, args.length), System.err));
        }
        new UMLEditorApplication(args);
    }

    /**
     * Default constructor
     * 
        * @param args
     */
    private UMLEditorApplication(String[] args)
    {
        // First: an exception nothing catches is reported and the diagrams put back to rest, instead of leaving one in the
        // middle of a gesture (frozen until the web page is reloaded)
        ErrorRecovery.installDefaultHandler();
        BeanFactory.getFactory().register(LaunchingPreferences.class, new LaunchingPreferences(args));
        // In the browser, the files saved go to its storage, read back by Violet only: no images there, the download
        // ("Export to > Diagram file") adds them
        boolean isCheerpjMode = BeanFactory.getFactory().getBean(LaunchingPreferences.class).isCheerpjMode();
        BeanFactory.getFactory().register(IFilePersistenceService.class, new XHTMLPersistenceService(!isCheerpjMode));
        BeanFactory.getFactory().register(IUserPreferencesDao.class, new DefaultUserPreferencesDao());
        BeanFactory.getFactory().register(IFileChooserService.class, BeanFactory.getFactory().getBean(LaunchingPreferences.class).isCheerpjMode()
                ? new CheerpJFileChooserService()
                : new JFileChooserService());
        BeanFactory.getFactory().register(CheerpJInterfaceService.class, new CheerpJInterfaceService());
        // The libraries imported by the user (Library > Import from > This device > Visio library): in the browser storage, beside the diagrams
        // (which only list their own files), else in a folder of the user
        UserLibraries.getInstance().setStorageDirectory(isCheerpjMode ? new File("/files")
                : new File(new File(System.getProperty("user.home"), ".violet"), "libraries"));
        // Before the main frame is injected: its menus (File > New) and side bars list the plugins
        BeanFactory.getFactory().getBean(PluginLoader.class).installPlugins();
        // The look and feel first: it decides whether it draws the title bars of the windows created after it
        BeanFactory.getFactory().getBean(com.horstmann.violet.framework.theme.ThemeManager.class);
        BeanInjector.getInjector().inject(this);
        
        if (this.launchingPreferences.isResetUserPreferences())
        {
            this.userPreferencesService.reset();
            System.out.println("User preferences reset done.");
        }
        // Before the first side bar: whether it shows the imported libraries (Library > Show in tools)
        UserLibraries.getInstance().setShownInTools(this.userPreferencesService.isCustomLibrariesShownInTools());
        if (this.launchingPreferences.isEnglishLanguageForced())
        {
            Locale.setDefault(Locale.ENGLISH);
            System.out.println("Language forced to english.");
        }
        if (this.launchingPreferences.isHelpRequested())
        {
                System.out.println("Violet UML Editor command line help. Options are :");
                System.out.println("-reset to reset user preferences,");
                System.out.println("-english to force language to english.");
                System.out.println("-theme=light or -theme=dark to impose a theme for this launch,");
                System.out.println("-systemTheme=light or -systemTheme=dark to give the system theme when it can't be detected,");
                System.out.println("-kioskMode to start violet in kiosk mode (no menu, no toolbar, no status bar).");
                System.out.println("-autoSave to save modified diagrams after 10 seconds of inactivity.");
                System.out.println("-cheeprjMode to enable special configuration for CheerpJ when app is exposed in a web browser.");
                System.out.println(WriteDiagramCommand.OPTION + " <diagram> <file.violet.html>, alone, to write a diagram (its XML or a"
                        + " .violet.html file) as Violet saves it, pictures included, without window,");
                System.out.println(WriteSkillCommand.OPTION + " <file.zip>, alone, to write the skill violet-diagram for AI assistants,"
                        + " Violet's jar included, without window.");
                System.exit(0);
        }
        createDefaultWorkspace();
    }

    /**
     * Creates workspace when application works as a standalone one. It contains :<br>
     * + plugins loading + GUI theme management + a spash screen<br>
     * + jvm checking<br>
     * + command line args<br>
     * + last workspace restore<br>
     */
    private void createDefaultWorkspace()
    {
        this.versionChecker.checkJavaVersion();
        this.mainFrame.setSize(Toolkit.getDefaultToolkit().getScreenSize());
        this.mainFrame.setExtendedState(JFrame.MAXIMIZED_BOTH);
        if (this.launchingPreferences.isKioskMode())
        {
            // Neither the system's decorations nor those of the look and feel
            this.mainFrame.setUndecorated(true);
            this.mainFrame.getRootPane().setWindowDecorationStyle(javax.swing.JRootPane.NONE);
        }
        SplashScreen.displayOverEditor(mainFrame, this.launchingPreferences.isKioskMode() ? 0 : 1000);
        List<IFile> fullList = new ArrayList<IFile>();
        List<IFile> lastSessionFiles = this.userPreferencesService.getOpenedFilesDuringLastSession();
        fullList.addAll(lastSessionFiles);
        String fileToOpen = this.launchingPreferences.getFileToOpen();
        if (fileToOpen != null && !fileToOpen.trim().isEmpty())
        {
            try
            {
                IFile requestedFile = new LocalFile(new File(fileToOpen));
                fullList.add(requestedFile);
                this.userPreferencesService.setActiveDiagramFile(requestedFile);
            }
            catch (IOException e)
            {
                // There's nothing to do. We're starting the program
                // Some logs should be nive
                e.printStackTrace();
            }
        }
        // Read before opening files, as each opened diagram becomes the active one
        IFile activeFile = this.userPreferencesService.getActiveDiagramFile();
        // Only the diagram displayed is read and built now: the others, listed in the Document menu, are read once chosen
        // (in a web browser, reading and building them all made the application slower to start)
        for (IFile aFile : fullList)
        {
            this.mainFrame.addWorkspaceWithoutDisplay(new Workspace(GraphFile.openLater(aFile)));
        }
        // The active diagram, else the most recently saved one, which comes first (a diagram left empty has never been
        // written). One that can't be read any more is closed and forgotten, and the next one is displayed instead.
        IWorkspace toDisplay = findWorkspace(activeFile);
        while (this.mainFrame.getActiveWorkspace() == null && !this.mainFrame.getWorkspaceList().isEmpty())
        {
            if (toDisplay == null || !this.mainFrame.getWorkspaceList().contains(toDisplay))
            {
                toDisplay = this.mainFrame.getWorkspaceList().get(0);
            }
            this.mainFrame.setActiveWorkspace(toDisplay);
        }
        this.mainFrame.setVisible(true);
        // The getting started guide, after the splash screen (none in kiosk mode, as in the browser)
        GettingStartedDialog.showAtStartupIfWanted(this.mainFrame, this.launchingPreferences.isKioskMode() ? 300 : 1300);
    }

    

    /**
     * @param file
     * @return the opened diagram of this file name, or null
     */
    private IWorkspace findWorkspace(IFile file)
    {
        if (file == null)
        {
            return null;
        }
        for (IWorkspace aWorkspace : this.mainFrame.getWorkspaceList())
        {
            if (file.getFilename().equals(aWorkspace.getGraphFile().getFilename()))
            {
                return aWorkspace;
            }
        }
        return null;
    }

    public void onApplicationExit()
    {
        System.out.println("Application exit requested");
    }


    @InjectedBean
    private VersionChecker versionChecker;


    @InjectedBean
    private UserPreferencesService userPreferencesService;

    @InjectedBean
    private LaunchingPreferences launchingPreferences;

    @InjectedBean
    private IUserPreferencesDao userPreferencesDao;

    @InjectedBean
    private MainFrame mainFrame;

    @InjectedBean
    private IFilePersistenceService filePersistenceService;



}