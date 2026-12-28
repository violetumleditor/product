/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.application.uml;

import java.awt.Component;
import java.awt.Cursor;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.text.MessageFormat;
import java.util.concurrent.ExecutionException;

import javax.swing.JFileChooser;
import javax.swing.JOptionPane;
import javax.swing.SwingWorker;

import com.horstmann.violet.framework.dialog.DialogFactory;
import com.horstmann.violet.framework.userpreferences.LaunchingPreferences;
import com.horstmann.violet.application.browser.BrowserInterfaceService;
import com.horstmann.violet.framework.file.naming.ExtensionFilter;
import com.horstmann.violet.framework.injection.bean.ManiocFramework.BeanInjector;
import com.horstmann.violet.framework.injection.bean.ManiocFramework.InjectedBean;
import com.horstmann.violet.framework.injection.resources.ResourceBundleInjector;
import com.horstmann.violet.framework.injection.resources.annotation.ResourceBundleBean;
import com.horstmann.violet.framework.shape.library.visio.VisioLibraryImporter;
import com.horstmann.violet.framework.shape.library.common.UserLibraries;
import com.horstmann.violet.workspace.IWorkspace;
import com.horstmann.violet.workspace.sidebar.ISideBar;
import com.horstmann.violet.workspace.sidebar.SideBar;
import com.horstmann.violet.workspace.sidebar.graphtools.GraphToolsBar;
import com.horstmann.violet.application.gui.MainFrame;
import com.horstmann.violet.application.menu.MenuFactory;

/**
 * Library &gt; Import from &gt; This device &gt; Visio library: picks Visio stencils on the computer (or the phone, in the browser), several at once,
 * also whole folders of them on the desktop, turns their masters
 * into shapes ({@link VisioLibraryImporter}) and keeps them as an imported library ({@link UserLibraries}), offered from
 * then on in a section of the side bar of every diagram. The conversion runs out of the event thread (a stencil may hold hundreds
 * of masters), then a message tells what was imported.
 */
@ResourceBundleBean(resourceReference = MenuFactory.class)
public class ImportShapeLibraryCommand
{
    /** The stencils of Visio, whatever their variant, in one filter */
    static final class VisioStencilFilter extends ExtensionFilter
    {
        VisioStencilFilter(String description)
        {
            super(description, String.join(",", VisioLibraryImporter.EXTENSIONS));
        }

        @Override
        public boolean accept(File f)
        {
            return f.isDirectory() || VisioLibraryImporter.isStencilFileName(f.getName());
        }
    }

    /**
     * @param mainFrame whose cursor waits during the conversion, and whose diagrams show the library imported
     */
    public ImportShapeLibraryCommand(MainFrame mainFrame)
    {
        ResourceBundleInjector.getInjector().inject(this);
        BeanInjector.getInjector().inject(this);
        this.mainFrame = mainFrame;
    }

    /** A stencil picked by the user, read in the background */
    record PickedFile(String name, File file)
    {
    }

    /** What became of a stencil: its library, or why it couldn't be imported */
    record Outcome(PickedFile file, VisioLibraryImporter.Result result, Throwable failure)
    {
    }

    /** Folders below the one picked that are still searched for stencils */
    private static final int MAX_FOLDER_DEPTH = 6;

    /**
     * Asks the stencils (several at once, or folders holding them on the desktop), then imports them
     */
    public void execute()
    {
        List<PickedFile> files;
        try
        {
            files = this.launchingPreferences != null && this.launchingPreferences.isBrowserMode() ? pickInBrowser() : pickOnDesktop();
        }
        catch (Exception e)
        {
            // Cancelled in the browser, or no answer from the page
            return;
        }
        if (files == null || files.isEmpty())
        {
            return;
        }
        importStencils(files);
    }

    /**
     * @return the stencils picked in a file chooser allowing several files and folders, those of the folders included
     */
    private List<PickedFile> pickOnDesktop()
    {
        JFileChooser chooser = new JFileChooser(lastDirectory);
        chooser.setMultiSelectionEnabled(true);
        chooser.setFileSelectionMode(JFileChooser.FILES_AND_DIRECTORIES);
        chooser.setAcceptAllFileFilterUsed(false);
        chooser.setFileFilter(new VisioStencilFilter(this.filterDescription));
        chooser.setDialogTitle(this.dialogTitle);
        if (chooser.showOpenDialog(this.mainFrame) != JFileChooser.APPROVE_OPTION)
        {
            lastDirectory = chooser.getCurrentDirectory();
            return null;
        }
        lastDirectory = chooser.getCurrentDirectory();
        File[] selected = chooser.getSelectedFiles();
        if (selected == null || selected.length == 0)
        {
            selected = chooser.getSelectedFile() == null ? new File[0] : new File[] { chooser.getSelectedFile() };
        }
        List<PickedFile> files = new ArrayList<PickedFile>();
        for (File aFile : selected)
        {
            collect(aFile, 0, files);
        }
        return files;
    }

    /**
     * Adds a stencil, or the stencils of a folder and of its folders
     */
    static void collect(File file, int depth, List<PickedFile> files)
    {
        if (file.isDirectory())
        {
            File[] children = depth < MAX_FOLDER_DEPTH ? file.listFiles() : null;
            if (children != null)
            {
                Arrays.sort(children, Comparator.comparing(File::getName, String.CASE_INSENSITIVE_ORDER));
                for (File aChild : children)
                {
                    collect(aChild, depth + 1, files);
                }
            }
        }
        else if (file.isFile() && (depth == 0 || VisioLibraryImporter.isStencilFileName(file.getName())))
        {
            files.add(new PickedFile(file.getName(), file));
        }
    }

    /**
     * @return the stencils picked in the browser's file picker (several at once), staged by the page in /str
     */
    private List<PickedFile> pickInBrowser() throws IOException
    {
        List<String> names = BrowserInterfaceService.pickFiles(String.join(",", VisioLibraryImporter.EXTENSIONS), true);
        if (names.isEmpty())
        {
            return null;
        }
        List<PickedFile> files = new ArrayList<PickedFile>();
        for (String aName : names)
        {
            files.add(new PickedFile(aName, new File(STAGING_DIRECTORY, aName)));
        }
        return files;
    }

    /**
     * Converts the stencils out of the event thread, then keeps their libraries and tells the user what was done
     */
    void importStencils(List<PickedFile> files)
    {
        Component frame = this.mainFrame;
        if (frame != null)
        {
            frame.setCursor(Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR));
        }
        new SwingWorker<List<Outcome>, Void>()
        {
            @Override
            protected List<Outcome> doInBackground()
            {
                List<Outcome> outcomes = new ArrayList<Outcome>();
                for (PickedFile aFile : files)
                {
                    try
                    {
                        byte[] data;
                        try (InputStream in = new FileInputStream(aFile.file()))
                        {
                            data = in.readAllBytes();
                        }
                        outcomes.add(new Outcome(aFile, VisioLibraryImporter.convert(data, aFile.name()), null));
                    }
                    catch (Exception | LinkageError e)
                    {
                        outcomes.add(new Outcome(aFile, null, e));
                    }
                }
                return outcomes;
            }

            @Override
            protected void done()
            {
                if (frame != null)
                {
                    frame.setCursor(null);
                }
                try
                {
                    keep(get());
                }
                catch (ExecutionException e)
                {
                    showFailure(e.getCause());
                }
                catch (InterruptedException e)
                {
                    Thread.currentThread().interrupt();
                }
            }
        }.execute();
    }

    /**
     * Keeps the libraries made, then tells the user: the message of a single stencil, else a summary with the stencils left
     * out and why
     */
    private void keep(List<Outcome> outcomes)
    {
        if (outcomes.size() == 1)
        {
            Outcome outcome = outcomes.get(0);
            if (outcome.result() == null)
            {
                showFailure(outcome.failure());
                return;
            }
        }
        int libraryCount = 0;
        int shapeCount = 0;
        StringBuilder failures = new StringBuilder();
        String lastName = null;
        boolean isReplacing = false;
        for (Outcome anOutcome : outcomes)
        {
            if (anOutcome.result() == null)
            {
                failures.append("\n\u2022 ").append(anOutcome.file().name()).append(" : ").append(getReason(anOutcome.failure()));
                continue;
            }
            VisioLibraryImporter.Result result = anOutcome.result();
            try
            {
                isReplacing = UserLibraries.getInstance().findLibrary(result.name()) != null;
                showLibraryInSideBars(result.name());
                UserLibraries.getInstance().add(result.name(), result.text());
                libraryCount++;
                shapeCount += result.shapeCount();
                lastName = result.name();
            }
            catch (Exception e)
            {
                failures.append("\n\u2022 ").append(anOutcome.file().name()).append(" : ")
                        .append(MessageFormat.format(this.writeFailedMessage, e.getMessage()));
            }
        }
        if (outcomes.size() == 1)
        {
            VisioLibraryImporter.Result result = outcomes.get(0).result();
            if (failures.length() > 0)
            {
                showMessage(failures.substring(1), JOptionPane.ERROR_MESSAGE);
                return;
            }
            showMessage(MessageFormat.format(isReplacing ? this.replacedMessage : this.doneMessage, lastName, result.shapeCount(),
                    result.skippedCount()), JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        String message = MessageFormat.format(this.doneManyMessage, libraryCount, shapeCount);
        if (failures.length() > 0)
        {
            message += "\n\n" + this.failedManyMessage + failures;
        }
        showMessage(message, libraryCount == 0 ? JOptionPane.WARNING_MESSAGE : JOptionPane.INFORMATION_MESSAGE);
    }

    /**
     * @return why a stencil couldn't be imported, in a few words
     */
    private String getReason(Throwable failure)
    {
        if (failure instanceof VisioLibraryImporter.ImportException)
        {
            switch (((VisioLibraryImporter.ImportException) failure).getProblem())
            {
            case BINARY_VISIO:
                return this.binaryReason;
            case NO_SHAPE:
                return this.noShapeReason;
            case NOT_A_STENCIL:
                return this.notAStencilReason;
            default:
                return this.unreadableReason;
            }
        }
        return this.unreadableReason;
    }

    /**
     * Makes the side bars of the open diagrams show the library imported, once they read the libraries again
     */
    private void showLibraryInSideBars(String libraryName)
    {
        if (this.mainFrame == null)
        {
            return;
        }
        for (IWorkspace aWorkspace : this.mainFrame.getWorkspaceList())
        {
            ISideBar sideBar = aWorkspace.getSideBar();
            if (sideBar instanceof SideBar && ((SideBar) sideBar).getGraphToolsBar() instanceof GraphToolsBar)
            {
                GraphToolsBar toolsBar = (GraphToolsBar) ((SideBar) sideBar).getGraphToolsBar();
                if (toolsBar.getUserLibraryPanel() != null)
                {
                    toolsBar.getUserLibraryPanel().showLibraryOnNextRefresh(libraryName);
                }
            }
        }
    }

    private void showFailure(Throwable cause)
    {
        String message = this.unreadableMessage;
        if (cause instanceof VisioLibraryImporter.ImportException)
        {
            switch (((VisioLibraryImporter.ImportException) cause).getProblem())
            {
            case BINARY_VISIO:
                message = this.binaryMessage;
                break;
            case NO_SHAPE:
                message = this.noShapeMessage;
                break;
            case NOT_A_STENCIL:
                message = this.notAStencilMessage;
                break;
            default:
                message = this.unreadableMessage;
                break;
            }
        }
        showMessage(message, JOptionPane.WARNING_MESSAGE);
    }

    private void showMessage(String message, int messageType)
    {
        JOptionPane optionPane = new JOptionPane(message, messageType);
        this.dialogFactory.showDialog(optionPane, this.dialogTitle, true);
    }

    private final MainFrame mainFrame;

    @InjectedBean
    private LaunchingPreferences launchingPreferences;

    /** Folder of the last stencils picked on the desktop */
    private static File lastDirectory;

    /** Where the page of the browser stages the files picked */
    private static final String STAGING_DIRECTORY = BrowserInterfaceService.STAGING_DIRECTORY;

    @InjectedBean
    private DialogFactory dialogFactory;

    @ResourceBundleBean(key = "file.import_visio_library.filter")
    private String filterDescription;

    @ResourceBundleBean(key = "dialog.import_library.title")
    private String dialogTitle;

    @ResourceBundleBean(key = "dialog.import_library.done")
    private String doneMessage;

    @ResourceBundleBean(key = "dialog.import_library.replaced")
    private String replacedMessage;

    @ResourceBundleBean(key = "dialog.import_library.binary")
    private String binaryMessage;

    @ResourceBundleBean(key = "dialog.import_library.not_a_stencil")
    private String notAStencilMessage;

    @ResourceBundleBean(key = "dialog.import_library.unreadable")
    private String unreadableMessage;

    @ResourceBundleBean(key = "dialog.import_library.no_shape")
    private String noShapeMessage;

    @ResourceBundleBean(key = "dialog.import_library.write_failed")
    private String writeFailedMessage;

    @ResourceBundleBean(key = "dialog.import_library.done_many")
    private String doneManyMessage;

    @ResourceBundleBean(key = "dialog.import_library.failed_many")
    private String failedManyMessage;

    @ResourceBundleBean(key = "dialog.import_library.reason.binary")
    private String binaryReason;

    @ResourceBundleBean(key = "dialog.import_library.reason.not_a_stencil")
    private String notAStencilReason;

    @ResourceBundleBean(key = "dialog.import_library.reason.unreadable")
    private String unreadableReason;

    @ResourceBundleBean(key = "dialog.import_library.reason.no_shape")
    private String noShapeReason;
}
