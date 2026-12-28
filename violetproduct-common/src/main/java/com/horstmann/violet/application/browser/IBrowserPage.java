/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.application.browser;

import java.awt.Point;
import java.io.IOException;
import java.util.List;

/**
 * What the web page does for the application when it runs in a browser. The version compiled for the browser gives it to
 * {@link BrowserInterfaceService} before it starts the application; on the desktop there is none.
 */
public interface IBrowserPage
{
    /**
     * Has the browser download a file
     *
     * @param filename name proposed to the user
     * @param mimeType type of the content
     * @param content file content
     */
    void downloadFile(String filename, String mimeType, byte[] content);

    /**
     * Shows the file picker of the browser and waits until the user has chosen. The content of each picked file is put in a file of
     * the same name in {@link BrowserInterfaceService#STAGING_DIRECTORY}, kept in memory only.
     *
     * @param acceptedExtensions extensions offered, separated by commas
     * @param isMultiple true to pick several files at once
     * @return the names of the picked files, none when the user gave up
     * @throws IOException if a file can't be read
     */
    List<String> pickFiles(String acceptedExtensions, boolean isMultiple) throws IOException;

    /**
     * Reads a file published beside the page
     *
     * @param name of the file
     * @return its content
     * @throws IOException if it can't be read
     */
    byte[] readPublishedFile(String name) throws IOException;

    /**
     * Shows a PDF in a new tab of the browser and prints it
     *
     * @param content PDF content
     */
    void printPdf(byte[] content);

    /**
     * Opens a web address in a new tab
     *
     * @param url address to open
     */
    void openUrl(String url);

    /**
     * Remembers the theme of the user in the browser, which gives it back at the next launch
     *
     * @param theme LaunchingPreferences.LIGHT_THEME or LaunchingPreferences.DARK_THEME
     */
    void storeTheme(String theme);

    /**
     * @param isUnsaved true while a diagram isn't saved: the page then asks before being left or reloaded
     */
    void setUnsavedChanges(boolean isUnsaved);

    /**
     * @param filename the file name of the active diagram, shown in the title of the page, empty when there is none
     */
    void setActiveFilename(String filename);

    /**
     * Enters or leaves the full screen of the browser. Called during a click, as browsers only allow it then.
     */
    void toggleFullScreen();

    /**
     * @return true if the page is shown in full screen
     */
    boolean isFullScreen();

    /**
     * @return false if the browser can't show the page in full screen (iPhone for example)
     */
    boolean isFullScreenSupported();

    /**
     * @param listener told about the gestures of two fingers, on the event dispatch thread
     */
    void setPinchListener(IPinchListener listener);

    /**
     * Follows two fingers put on the screen
     */
    interface IPinchListener
    {
        /**
         * @param pinchId changes at each gesture
         * @param center the middle of both fingers, on screen
         * @param distance between both fingers
         */
        void onPinch(int pinchId, Point center, double distance);
    }
}
