package com.horstmann.violet.teavm.swing;

import java.io.IOException;

import org.teavm.interop.Async;
import org.teavm.interop.AsyncCallback;
import org.teavm.jso.JSBody;
import org.teavm.jso.JSByRef;
import org.teavm.jso.JSFunctor;
import org.teavm.jso.JSObject;
import org.teavm.jso.JSProperty;
import org.teavm.jso.core.JSArrayReader;

/**
 * A folder kept by the browser between two visits, in a database (IndexedDB). It has the name and the content CheerpJ gave to its
 * folder /files, so an application which used to run with CheerpJ finds the files of its users where they are: one record per file or
 * folder, whose key is its path within the folder.
 */
final class FileStore
{
    FileStore(String folder)
    {
        this.database = "cjFS_" + folder + "/";
    }

    /** A file or a folder of the store */
    interface Entry extends JSObject
    {
        @JSProperty
        String getPath();

        @JSProperty
        boolean isDirectory();

        /** In seconds */
        @JSProperty
        double getLastModified();

        @JSProperty("contents")
        JSObject getContents();
    }

    @JSFunctor
    private interface Loaded extends JSObject
    {
        void onEntries(JSArrayReader<Entry> entries, String error);
    }

    @JSFunctor
    private interface Done extends JSObject
    {
        void onDone(String error);
    }

    /** @return everything the folder holds, the parents first */
    JSArrayReader<Entry> load() throws IOException
    {
        return load(this.database);
    }

    /** Writes a file, its parents included */
    void write(String path, byte[] content, long lastModified) throws IOException
    {
        write(this.database, path, content, lastModified / 1000.0);
    }

    /** Adds an empty folder, its parents included */
    void writeFolder(String path) throws IOException
    {
        write(this.database, path, null, 0);
    }

    void delete(String path) throws IOException
    {
        remove(this.database, path);
    }

    @Async
    private static native JSArrayReader<Entry> load(String database) throws IOException;

    private static void load(String database, AsyncCallback<JSArrayReader<Entry>> callback)
    {
        loadEntries(database, (entries, error) ->
        {
            if (error != null)
            {
                callback.error(new IOException(error));
                return;
            }
            callback.complete(entries);
        });
    }

    @Async
    private static native void write(String database, String path, byte[] content, double lastModified) throws IOException;

    private static void write(String database, String path, byte[] content, double lastModified, AsyncCallback<Void> callback)
    {
        writeEntry(database, path, content == null, content == null ? NOTHING : content, lastModified, error -> end(error, callback));
    }

    @Async
    private static native void remove(String database, String path) throws IOException;

    private static void remove(String database, String path, AsyncCallback<Void> callback)
    {
        removeEntry(database, path, error -> end(error, callback));
    }

    private static void end(String error, AsyncCallback<Void> callback)
    {
        if (error != null)
        {
            callback.error(new IOException(error));
            return;
        }
        callback.complete(null);
    }

    @JSBody(params = { "entry" }, script = "return new Int8Array(entry.contents.buffer, entry.contents.byteOffset, entry.contents.length).slice();")
    @JSByRef
    static native byte[] getContent(Entry entry);

    /** Opens the database, made if there is none yet, then gives it to "use" */
    private static final String OPEN = "function text(failure) { return String(failure && (failure.message || failure.name) || 'The browser gives no access to its storage'); }"
            + "function open(use, failed) { var request; try { request = indexedDB.open(database, 1); } catch (failure) { failed(text(failure)); return; }"
            + " request.onupgradeneeded = function() { var store = request.result.createObjectStore('files');"
            + " store.put({ type: 'dir', contents: [], uid: 0, gid: 0, lastModified: Math.floor(Date.now() / 1000), inodeId: 1, nextInode: 2 }, ''); };"
            + " request.onerror = function() { failed(text(request.error)); }; request.onblocked = function() { failed('The storage of the browser is in use'); };"
            + " request.onsuccess = function() { request.result.onversionchange = function() { request.result.close(); }; use(request.result); }; }";

    @JSBody(params = { "database", "done" }, script = OPEN
            + "open(function(db) { var transaction = db.transaction('files'), store = transaction.objectStore('files'), keys = store.getAllKeys(), values = store.getAll();"
            + " transaction.oncomplete = function() { db.close(); var result = []; for (var index = 0; index < keys.result.length; index++) { var entry = values.result[index]; if (keys.result[index] === '') { continue; }"
            + " result.push({ path: keys.result[index], directory: entry.type === 'dir', lastModified: entry.lastModified || 0, contents: entry.type === 'dir' ? null : entry.contents }); }"
            + " result.sort(function(first, second) { return first.path < second.path ? -1 : first.path > second.path ? 1 : 0; }); done(result, null); };"
            + " transaction.onabort = function() { db.close(); done(null, text(transaction.error)); }; }, function(message) { done(null, message); });")
    private static native void loadEntries(String database, Loaded done);

    /** Changes the folders holding the file too, which list what they hold */
    @JSBody(params = { "database", "path", "isDirectory", "content", "lastModified", "done" }, script = OPEN
            + "var bytes = new Uint8Array(content.buffer, content.byteOffset, content.length).slice();"
            + "open(function(db) { var transaction = db.transaction('files', 'readwrite'), store = transaction.objectStore('files'), now = Math.floor(Date.now() / 1000);"
            + " transaction.oncomplete = function() { db.close(); done(null); }; transaction.onabort = function() { db.close(); done(text(transaction.error)); };"
            + " function add(path, isDirectory, root) { store.get(path).onsuccess = function(request) { var value = request.target.result;"
            + "  if (value) { if (!isDirectory) { value.type = 'file'; value.contents = bytes; value.lastModified = Math.floor(lastModified); store.put(value, path); } return; }"
            + "  var inode = root.nextInode || 2; root.nextInode = inode + 1;"
            + "  value = { type: isDirectory ? 'dir' : 'file', contents: isDirectory ? [] : bytes, inodeId: inode, permType: isDirectory ? 16895 : 33206, uid: 0, gid: 0, lastModified: isDirectory ? now : Math.floor(lastModified) };"
            + "  store.put(value, path); var index = path.lastIndexOf('/'), parent = path.substring(0, index), name = path.substring(index);"
            + "  if (parent === '') { if (root.contents.indexOf(name) < 0) { root.contents.push(name); } store.put(root, ''); return; }"
            + "  store.put(root, ''); add(parent, true, root); store.get(parent).onsuccess = function(request) { var folder = request.target.result; if (folder && folder.contents.indexOf(name) < 0) { folder.contents.push(name); store.put(folder, parent); } }; }; }"
            + " store.get('').onsuccess = function(request) { add(path, isDirectory, request.target.result || { type: 'dir', contents: [], uid: 0, gid: 0, lastModified: now, inodeId: 1, nextInode: 2 }); }; }, done);")
    private static native void writeEntry(String database, String path, boolean isDirectory, @JSByRef byte[] content, double lastModified, Done done);

    @JSBody(params = { "database", "path", "done" }, script = OPEN
            + "open(function(db) { var transaction = db.transaction('files', 'readwrite'), store = transaction.objectStore('files');"
            + " transaction.oncomplete = function() { db.close(); done(null); }; transaction.onabort = function() { db.close(); done(text(transaction.error)); };"
            + " store['delete'](path); var index = path.lastIndexOf('/'), parent = path.substring(0, index), name = path.substring(index);"
            + " store.get(parent).onsuccess = function(request) { var folder = request.target.result; if (folder) { folder.contents = folder.contents.filter(function(parentEntry) { return parentEntry !== name; }); store.put(folder, parent); } }; }, done);")
    private static native void removeEntry(String database, String path, Done done);

    private static final byte[] NOTHING = new byte[0];

    private final String database;
}
