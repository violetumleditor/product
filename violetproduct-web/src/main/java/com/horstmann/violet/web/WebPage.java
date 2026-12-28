package com.horstmann.violet.web;

import java.awt.Point;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.List;

import javax.swing.SwingUtilities;

import org.teavm.interop.Async;
import org.teavm.interop.AsyncCallback;
import org.teavm.jso.JSBody;
import org.teavm.jso.JSByRef;
import org.teavm.jso.JSFunctor;
import org.teavm.jso.JSObject;
import org.teavm.jso.JSProperty;
import org.teavm.jso.core.JSArrayReader;

import com.horstmann.violet.application.browser.BrowserInterfaceService;
import com.horstmann.violet.application.browser.IBrowserPage;

/**
 * The page of the online editor (web/index.html), whose script offers its services as an object named violetPage
 */
final class WebPage implements IBrowserPage
{
    /** A file the page has read */
    private interface PageFile extends JSObject
    {
        @JSProperty
        String getName();
    }

    @JSFunctor
    private interface FilesListener extends JSObject
    {
        void onFiles(JSArrayReader<PageFile> files, String error);
    }

    @JSFunctor
    private interface PagePinchListener extends JSObject
    {
        void onPinch(int pinchId, double x, double y, double distance);
    }

    /**
     * Puts in the staging folder the files received by the page before the application started
     */
    void stageReceivedFiles() throws IOException
    {
        stage(getReceivedFiles());
    }

    @Override
    public void downloadFile(String filename, String mimeType, byte[] content)
    {
        download(filename, mimeType, content);
    }

    @Override
    public List<String> pickFiles(String acceptedExtensions, boolean isMultiple) throws IOException
    {
        return stage(pick(acceptedExtensions, isMultiple));
    }

    /** @return the names of the files */
    private static List<String> stage(JSArrayReader<PageFile> files) throws IOException
    {
        List<String> names = new ArrayList<String>();
        for (int i = 0; i < files.getLength(); i++)
        {
            PageFile file = files.get(i);
            String name = file.getName().replace('/', '-');
            try (OutputStream output = new FileOutputStream(new File(BrowserInterfaceService.STAGING_DIRECTORY, name)))
            {
                output.write(getContent(file));
            }
            names.add(name);
        }
        return names;
    }

    @Override
    public byte[] readPublishedFile(String name) throws IOException
    {
        return getContent(fetch(name).get(0));
    }

    @Override
    public void printPdf(byte[] content)
    {
        print(content);
    }

    @Override
    public void setPinchListener(IPinchListener listener)
    {
        listenToPinch((pinchId, x, y, distance) ->
        {
            // The latest position only: those the application has no time for are skipped
            boolean isWaiting = this.pinch != null && this.pinch.id == pinchId;
            this.pinch = new Pinch(pinchId, new Point((int) Math.round(x), (int) Math.round(y)), distance);
            if (!isWaiting)
            {
                SwingUtilities.invokeLater(() ->
                {
                    Pinch last = this.pinch;
                    this.pinch = null;
                    if (last != null)
                    {
                        listener.onPinch(last.id, last.center, last.distance);
                    }
                });
            }
        });
    }

    private record Pinch(int id, Point center, double distance)
    {
    }

    @Async
    private static native JSArrayReader<PageFile> pick(String acceptedExtensions, boolean isMultiple) throws IOException;

    private static void pick(String acceptedExtensions, boolean isMultiple, AsyncCallback<JSArrayReader<PageFile>> callback)
    {
        pickFiles(acceptedExtensions, isMultiple, (files, error) -> end(files, error, callback));
    }

    @Async
    private static native JSArrayReader<PageFile> fetch(String name) throws IOException;

    private static void fetch(String name, AsyncCallback<JSArrayReader<PageFile>> callback)
    {
        fetchFile(name, (files, error) -> end(files, error, callback));
    }

    private static void end(JSArrayReader<PageFile> files, String error, AsyncCallback<JSArrayReader<PageFile>> callback)
    {
        if (error != null)
        {
            callback.error(new IOException(error));
            return;
        }
        callback.complete(files);
    }

    @JSBody(params = { "file" }, script = "return new Int8Array(file.content);")
    @JSByRef
    private static native byte[] getContent(PageFile file);

    @JSBody(script = "return violetPage.receivedFiles;")
    private static native JSArrayReader<PageFile> getReceivedFiles();

    /** @return that of the page, such as fr */
    @JSBody(script = "return violetPage.language;")
    static native String getLanguage();

    @JSBody(params = { "filename", "mimeType", "content" }, script = "violetPage.download(filename, mimeType, content);")
    private static native void download(String filename, String mimeType, @JSByRef byte[] content);

    @JSBody(params = { "accepted", "isMultiple", "listener" }, script = "violetPage.pickFiles(accepted, isMultiple)"
            + ".then(function(files) { listener(files, null); }, function(error) { listener(null, String(error && error.message || error)); });")
    private static native void pickFiles(String accepted, boolean isMultiple, FilesListener listener);

    @JSBody(params = { "name", "listener" }, script = "violetPage.fetchFile(name)"
            + ".then(function(file) { listener([file], null); }, function(error) { listener(null, String(error && error.message || error)); });")
    private static native void fetchFile(String name, FilesListener listener);

    @JSBody(params = { "content" }, script = "violetPage.printPdf(content);")
    private static native void print(@JSByRef byte[] content);

    @JSBody(params = { "listener" }, script = "violetPage.pinchListener = listener;")
    private static native void listenToPinch(PagePinchListener listener);

    @JSBody(params = { "url" }, script = "violetPage.openUrl(url);")
    private static native void open(String url);

    @JSBody(params = { "theme" }, script = "violetPage.storeTheme(theme);")
    private static native void store(String theme);

    @JSBody(params = { "isUnsaved" }, script = "violetPage.hasUnsavedChanges = isUnsaved;")
    private static native void tellUnsavedChanges(boolean isUnsaved);

    @JSBody(params = { "filename" }, script = "violetPage.showFilename(filename);")
    private static native void show(String filename);

    @JSBody(script = "violetPage.toggleFullScreen();")
    private static native void changeFullScreen();

    @JSBody(script = "return violetPage.isFullScreen();")
    private static native boolean readFullScreen();

    @JSBody(script = "return violetPage.isFullScreenSupported();")
    private static native boolean readFullScreenSupported();

    @Override
    public void openUrl(String url)
    {
        open(url);
    }

    @Override
    public void storeTheme(String theme)
    {
        store(theme);
    }

    @Override
    public void setUnsavedChanges(boolean isUnsaved)
    {
        tellUnsavedChanges(isUnsaved);
    }

    @Override
    public void setActiveFilename(String filename)
    {
        show(filename == null ? "" : filename);
    }

    @Override
    public void toggleFullScreen()
    {
        changeFullScreen();
    }

    @Override
    public boolean isFullScreen()
    {
        return readFullScreen();
    }

    @Override
    public boolean isFullScreenSupported()
    {
        return readFullScreenSupported();
    }

    /** The last position of two fingers not yet told, else null */
    private Pinch pinch;
}
