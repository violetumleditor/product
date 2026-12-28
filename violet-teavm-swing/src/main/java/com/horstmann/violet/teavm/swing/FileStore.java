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
    private static final String OPEN = "function text(e) { return String(e && (e.message || e.name) || 'The browser gives no access to its storage'); }"
            + "function open(use, failed) { var q; try { q = indexedDB.open(database, 1); } catch (e) { failed(text(e)); return; }"
            + " q.onupgradeneeded = function() { var s = q.result.createObjectStore('files');"
            + " s.put({ type: 'dir', contents: [], uid: 0, gid: 0, lastModified: Math.floor(Date.now() / 1000), inodeId: 1, nextInode: 2 }, ''); };"
            + " q.onerror = function() { failed(text(q.error)); }; q.onblocked = function() { failed('The storage of the browser is in use'); };"
            + " q.onsuccess = function() { q.result.onversionchange = function() { q.result.close(); }; use(q.result); }; }";

    @JSBody(params = { "database", "done" }, script = OPEN
            + "open(function(db) { var t = db.transaction('files'), s = t.objectStore('files'), k = s.getAllKeys(), v = s.getAll();"
            + " t.oncomplete = function() { db.close(); var r = []; for (var i = 0; i < k.result.length; i++) { var e = v.result[i]; if (k.result[i] === '') { continue; }"
            + " r.push({ path: k.result[i], directory: e.type === 'dir', lastModified: e.lastModified || 0, contents: e.type === 'dir' ? null : e.contents }); }"
            + " r.sort(function(a, b) { return a.path < b.path ? -1 : a.path > b.path ? 1 : 0; }); done(r, null); };"
            + " t.onabort = function() { db.close(); done(null, text(t.error)); }; }, function(e) { done(null, e); });")
    private static native void loadEntries(String database, Loaded done);

    /** Changes the folders holding the file too, which list what they hold */
    @JSBody(params = { "database", "path", "isDirectory", "content", "lastModified", "done" }, script = OPEN
            + "var bytes = new Uint8Array(content.buffer, content.byteOffset, content.length).slice();"
            + "open(function(db) { var t = db.transaction('files', 'readwrite'), s = t.objectStore('files'), now = Math.floor(Date.now() / 1000);"
            + " t.oncomplete = function() { db.close(); done(null); }; t.onabort = function() { db.close(); done(text(t.error)); };"
            + " function add(path, isDirectory, root) { s.get(path).onsuccess = function(q) { var e = q.target.result;"
            + "  if (e) { if (!isDirectory) { e.type = 'file'; e.contents = bytes; e.lastModified = Math.floor(lastModified); s.put(e, path); } return; }"
            + "  var inode = root.nextInode || 2; root.nextInode = inode + 1;"
            + "  e = { type: isDirectory ? 'dir' : 'file', contents: isDirectory ? [] : bytes, inodeId: inode, permType: isDirectory ? 16895 : 33206, uid: 0, gid: 0, lastModified: isDirectory ? now : Math.floor(lastModified) };"
            + "  s.put(e, path); var i = path.lastIndexOf('/'), parent = path.substring(0, i), name = path.substring(i);"
            + "  if (parent === '') { if (root.contents.indexOf(name) < 0) { root.contents.push(name); } s.put(root, ''); return; }"
            + "  s.put(root, ''); add(parent, true, root); s.get(parent).onsuccess = function(q) { var p = q.target.result; if (p && p.contents.indexOf(name) < 0) { p.contents.push(name); s.put(p, parent); } }; }; }"
            + " s.get('').onsuccess = function(q) { add(path, isDirectory, q.target.result || { type: 'dir', contents: [], uid: 0, gid: 0, lastModified: now, inodeId: 1, nextInode: 2 }); }; }, done);")
    private static native void writeEntry(String database, String path, boolean isDirectory, @JSByRef byte[] content, double lastModified, Done done);

    @JSBody(params = { "database", "path", "done" }, script = OPEN
            + "open(function(db) { var t = db.transaction('files', 'readwrite'), s = t.objectStore('files');"
            + " t.oncomplete = function() { db.close(); done(null); }; t.onabort = function() { db.close(); done(text(t.error)); };"
            + " s['delete'](path); var i = path.lastIndexOf('/'), parent = path.substring(0, i), name = path.substring(i);"
            + " s.get(parent).onsuccess = function(q) { var p = q.target.result; if (p) { p.contents = p.contents.filter(function(n) { return n !== name; }); s.put(p, parent); } }; }, done);")
    private static native void removeEntry(String database, String path, Done done);

    private static final byte[] NOTHING = new byte[0];

    private final String database;
}
