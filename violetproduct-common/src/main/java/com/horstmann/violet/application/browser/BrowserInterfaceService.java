/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.application.browser;

import java.awt.Component;
import java.awt.Dialog;
import java.awt.Frame;
import java.awt.Point;
import java.awt.Window;
import java.io.IOException;
import java.util.List;

import javax.swing.SwingUtilities;

import com.horstmann.violet.framework.injection.bean.ManiocFramework.ManagedBean;
import com.horstmann.violet.workspace.editorpart.EditorPart;
import com.horstmann.violet.workspace.editorpart.behavior.ZoomByPinchBehavior;

/**
 * Link between the application and the web page when it runs in a browser. The page is given by {@link #setPage(IBrowserPage)} before
 * the application starts.<br>
 * On the desktop, there is no page: this service does nothing.
 */
@ManagedBean
public class BrowserInterfaceService
{

    /**
     * When there is a page, zooms the diagram under two fingers
     */
    public BrowserInterfaceService()
    {
        if (page != null)
        {
            page.setPinchListener(this::onPinch);
        }
    }

    /**
     * @param browserPage the page the application runs in
     */
    public static void setPage(IBrowserPage browserPage)
    {
        page = browserPage;
    }

    private static IBrowserPage getPage() throws IOException
    {
        if (page == null)
        {
            throw new IOException("The application doesn't run in a web page");
        }
        return page;
    }

    // ------------------------------------------------------------------------------------------
    // Files

    /**
     * Has the browser download a file
     *
     * @param filename name proposed to the user
     * @param mimeType type of the content
     * @param content file content
     * @throws IOException without page
     */
    public static void downloadFile(String filename, String mimeType, byte[] content) throws IOException
    {
        getPage().downloadFile(filename, mimeType, content);
    }

    /**
     * Shows the file picker of the browser. Each picked file is then in {@link #STAGING_DIRECTORY}.
     *
     * @param acceptedExtensions extensions offered, separated by commas
     * @param isMultiple true to pick several files at once
     * @return the names of the picked files, none when the user gave up
     * @throws IOException if a file can't be read, or without page
     */
    public static List<String> pickFiles(String acceptedExtensions, boolean isMultiple) throws IOException
    {
        return getPage().pickFiles(acceptedExtensions, isMultiple);
    }

    /**
     * Reads a file published on the website beside the application
     *
     * @param name of the file
     * @return its content
     * @throws IOException if it can't be read, or without page
     */
    public static byte[] readPublishedFile(String name) throws IOException
    {
        return getPage().readPublishedFile(name);
    }

    // ------------------------------------------------------------------------------------------
    // Browser tabs

    /**
     * Shows a PDF in a new browser tab, from which the user prints it (replaces printing in the browser)
     *
     * @param content PDF content
     * @throws IOException without page
     */
    public static void openPdfPrintTab(byte[] content) throws IOException
    {
        getPage().printPdf(content);
    }

    /**
     * Opens a web address in a new browser tab
     *
     * @param url address to open
     * @throws IOException without page
     */
    public static void openUrl(String url) throws IOException
    {
        getPage().openUrl(url);
    }

    // ------------------------------------------------------------------------------------------
    // Page state

    /**
     * Remembers the user's theme in the browser, which gives it back on the next launch
     *
     * @param theme LaunchingPreferences.LIGHT_THEME or LaunchingPreferences.DARK_THEME
     */
    public static void storeTheme(String theme)
    {
        if (page != null)
        {
            page.storeTheme(theme);
        }
    }

    /**
     * Tells the page whether a diagram still waits for its save, so it asks before being left or reloaded
     *
     * @param isUnsaved true while a diagram isn't saved
     */
    public static void setUnsavedChanges(boolean isUnsaved)
    {
        if (page != null)
        {
            page.setUnsavedChanges(isUnsaved);
        }
    }

    /**
     * Shows the name of the active diagram in the title of the page
     *
     * @param filename the file name of the active diagram, empty when there is none
     */
    public static void setActiveFilename(String filename)
    {
        if (page != null)
        {
            page.setActiveFilename(filename);
        }
    }

    // ------------------------------------------------------------------------------------------
    // Full screen

    /**
     * Asks the page to enter or leave the browser full screen. Called during the click on the button, as browsers only
     * allow full screen right after a user gesture.
     */
    public static void toggleFullScreen()
    {
        if (page != null)
        {
            page.toggleFullScreen();
        }
    }

    /**
     * @return true if the page is shown in full screen
     */
    public static boolean isFullScreen()
    {
        return page != null && page.isFullScreen();
    }

    /**
     * @return false if the browser can't show the page in full screen (iPhone for example)
     */
    public static boolean isFullScreenSupported()
    {
        return page != null && page.isFullScreenSupported();
    }

    // ------------------------------------------------------------------------------------------
    // Two finger zoom

    /**
     * @param newPinchId changes at each pinch
     * @param center the middle of both fingers, on screen
     * @param distance between both fingers
     */
    private void onPinch(int newPinchId, Point center, double distance)
    {
        if (newPinchId != this.pinchId)
        {
            this.pinchId = newPinchId;
            this.pinchedEditor = findEditor(center);
            if (this.pinchedEditor != null)
            {
                Point point = getPointOnEditor(center);
                getPinchBehaviors().forEach(b -> b.startPinch(point, distance));
            }
            return;
        }
        if (this.pinchedEditor != null && !this.pinchedEditor.isShowing())
        {
            // Closed or hidden meanwhile: not kept in memory until the next pinch
            this.pinchedEditor = null;
        }
        if (this.pinchedEditor != null)
        {
            Point point = getPointOnEditor(center);
            getPinchBehaviors().forEach(b -> b.movePinch(point, distance));
        }
    }

    private List<ZoomByPinchBehavior> getPinchBehaviors()
    {
        return this.pinchedEditor.getBehaviorManager().getBehaviors(ZoomByPinchBehavior.class);
    }

    private Point getPointOnEditor(Point pointOnScreen)
    {
        Point point = new Point(pointOnScreen);
        SwingUtilities.convertPointFromScreen(point, this.pinchedEditor);
        return point;
    }

    /**
     * @return the diagram shown at this point of the screen, or null if there is none, or if a dialog blocks it
     */
    private EditorPart findEditor(Point pointOnScreen)
    {
        for (Window window : Window.getWindows())
        {
            if (window.isShowing() && window instanceof Dialog && ((Dialog) window).isModal())
            {
                return null;
            }
        }
        for (Frame frame : Frame.getFrames())
        {
            if (!frame.isShowing())
            {
                continue;
            }
            Point point = new Point(pointOnScreen);
            SwingUtilities.convertPointFromScreen(point, frame);
            Component component = SwingUtilities.getDeepestComponentAt(frame, point.x, point.y);
            if (component instanceof EditorPart)
            {
                return (EditorPart) component;
            }
            EditorPart editor = (EditorPart) SwingUtilities.getAncestorOfClass(EditorPart.class, component);
            if (editor != null)
            {
                return editor;
            }
        }
        return null;
    }

    /** Where the picked files are put, kept in memory only */
    public static final String STAGING_DIRECTORY = "/str";

    /** Where the files of the user are kept by the browser */
    public static final String STORAGE_DIRECTORY = "/files";

    /** The page the application runs in, null on the desktop */
    private static IBrowserPage page;

    /** The last pinch, 0 before the first one */
    private int pinchId;

    /** The diagram zoomed by the last pinch, or null if it started elsewhere */
    private EditorPart pinchedEditor;

}
