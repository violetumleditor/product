package com.horstmann.violet.teavm.swing;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;

import org.teavm.jso.core.JSArrayReader;
import org.teavm.runtime.fs.VirtualFile;
import org.teavm.runtime.fs.VirtualFileAccessor;
import org.teavm.runtime.fs.VirtualFileSystem;
import org.teavm.runtime.fs.VirtualFileSystemProvider;

/**
 * The files of the application: in memory, but for one folder that the browser keeps between two visits. The files of this folder are
 * all read at first; each change is written before the application goes on, so a file which can't be kept is told as an IOException.
 */
public final class StoredFileSystem implements VirtualFileSystem
{
    /**
     * Makes a folder last, with what it holds since the former visits. Before anything uses a file.
     *
     * @param folder its path, "/files" for example
     * @throws IOException if the browser gives no access to its storage: the folder is then in memory, as the others
     */
    public static void start(String folder) throws IOException
    {
        VirtualFileSystem memory = VirtualFileSystemProvider.getInstance();
        new File(folder).mkdirs();
        FileStore store = new FileStore(folder);
        JSArrayReader<FileStore.Entry> entries = store.load();
        for (int i = 0; i < entries.getLength(); i++)
        {
            FileStore.Entry entry = entries.get(i);
            File file = new File(folder + entry.getPath());
            if (entry.isDirectory())
            {
                file.mkdirs();
                continue;
            }
            file.getParentFile().mkdirs();
            try (OutputStream output = new FileOutputStream(file))
            {
                output.write(FileStore.getContent(entry));
            }
            file.setLastModified((long) (entry.getLastModified() * 1000));
        }
        VirtualFileSystemProvider.setInstance(new StoredFileSystem(memory, folder, store));
    }

    private StoredFileSystem(VirtualFileSystem memory, String folder, FileStore store)
    {
        this.memory = memory;
        this.folder = folder;
        this.store = store;
    }

    @Override
    public String getUserDir()
    {
        return this.memory.getUserDir();
    }

    @Override
    public VirtualFile getFile(String path)
    {
        return new StoredFile(this.memory.getFile(path), path);
    }

    @Override
    public boolean isWindows()
    {
        return this.memory.isWindows();
    }

    @Override
    public String canonicalize(String path)
    {
        return this.memory.canonicalize(path);
    }

    @Override
    public String[] getRoots()
    {
        return this.memory.getRoots();
    }

    /** The path of a file within the folder kept, or null if it lies elsewhere */
    private String getStoredPath(String path)
    {
        String canonical = this.memory.canonicalize(path);
        return canonical.startsWith(this.folder + "/") ? canonical.substring(this.folder.length()) : null;
    }

    private final class StoredFile implements VirtualFile
    {
        StoredFile(VirtualFile file, String path)
        {
            this.file = file;
            this.path = path;
        }

        @Override
        public String getName()
        {
            return this.file.getName();
        }

        @Override
        public boolean isDirectory()
        {
            return this.file.isDirectory();
        }

        @Override
        public boolean isFile()
        {
            return this.file.isFile();
        }

        @Override
        public String[] listFiles()
        {
            return this.file.listFiles();
        }

        @Override
        public VirtualFileAccessor createAccessor(boolean readable, boolean writable, boolean append)
        {
            VirtualFileAccessor accessor = this.file.createAccessor(readable, writable, append);
            return accessor == null || !writable || getStoredPath(this.path) == null ? accessor : new StoringAccessor(accessor, this);
        }

        @Override
        public boolean createFile(String fileName) throws IOException
        {
            // Written once its content is
            return this.file.createFile(fileName);
        }

        @Override
        public boolean createDirectory(String fileName)
        {
            if (!this.file.createDirectory(fileName))
            {
                return false;
            }
            String stored = getStoredPath(this.path + "/" + fileName);
            return stored == null || isDone(() -> StoredFileSystem.this.store.writeFolder(stored));
        }

        @Override
        public boolean delete()
        {
            String stored = getStoredPath(this.path);
            return this.file.delete() && (stored == null || isDone(() -> StoredFileSystem.this.store.delete(stored)));
        }

        @Override
        public boolean adopt(VirtualFile child, String fileName)
        {
            StoredFile moved = (StoredFile) child;
            String from = getStoredPath(moved.path);
            StoredFile target = (StoredFile) getFile(this.path + "/" + fileName);
            if (!this.file.adopt(moved.file, fileName))
            {
                return false;
            }
            return isDone(() ->
            {
                // Written first: a file is rather there twice than lost
                if (getStoredPath(target.path) != null && target.isFile())
                {
                    target.store();
                }
                if (from != null)
                {
                    StoredFileSystem.this.store.delete(from);
                }
            });
        }

        @Override
        public boolean canRead()
        {
            return this.file.canRead();
        }

        @Override
        public boolean canWrite()
        {
            return this.file.canWrite();
        }

        @Override
        public long lastModified()
        {
            return this.file.lastModified();
        }

        @Override
        public boolean setLastModified(long lastModified)
        {
            return this.file.setLastModified(lastModified);
        }

        @Override
        public boolean setReadOnly(boolean readOnly)
        {
            return this.file.setReadOnly(readOnly);
        }

        @Override
        public int length()
        {
            return this.file.length();
        }

        /** Gives the content of this file to the browser */
        void store() throws IOException
        {
            VirtualFileAccessor reader = this.file.createAccessor(true, false, false);
            byte[] content = new byte[reader.size()];
            int count = 0;
            while (count < content.length)
            {
                int read = reader.read(content, count, content.length - count);
                if (read <= 0)
                {
                    break;
                }
                count += read;
            }
            reader.close();
            StoredFileSystem.this.store.write(getStoredPath(this.path), content, this.file.lastModified());
        }

        private final VirtualFile file;
        private final String path;
    }

    private interface Change
    {
        void run() throws IOException;
    }

    private static boolean isDone(Change change)
    {
        try
        {
            change.run();
            return true;
        }
        catch (IOException e)
        {
            System.err.println("File not kept: " + e.getMessage());
            return false;
        }
    }

    /** Has the file kept once it is closed */
    private static final class StoringAccessor implements VirtualFileAccessor
    {
        StoringAccessor(VirtualFileAccessor accessor, StoredFile file)
        {
            this.accessor = accessor;
            this.file = file;
        }

        @Override
        public int read(byte[] buffer, int offset, int limit) throws IOException
        {
            return this.accessor.read(buffer, offset, limit);
        }

        @Override
        public void write(byte[] buffer, int offset, int limit) throws IOException
        {
            this.accessor.write(buffer, offset, limit);
        }

        @Override
        public int tell() throws IOException
        {
            return this.accessor.tell();
        }

        @Override
        public void seek(int target) throws IOException
        {
            this.accessor.seek(target);
        }

        @Override
        public void skip(int amount) throws IOException
        {
            this.accessor.skip(amount);
        }

        @Override
        public int size() throws IOException
        {
            return this.accessor.size();
        }

        @Override
        public void resize(int size) throws IOException
        {
            this.accessor.resize(size);
        }

        @Override
        public void close() throws IOException
        {
            this.accessor.close();
            if (!this.isClosed)
            {
                this.isClosed = true;
                this.file.store();
            }
        }

        @Override
        public void flush() throws IOException
        {
            this.accessor.flush();
        }

        private final VirtualFileAccessor accessor;
        private final StoredFile file;
        private boolean isClosed;
    }

    private final VirtualFileSystem memory;
    private final String folder;
    private final FileStore store;
}
