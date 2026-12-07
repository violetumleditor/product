package com.horstmann.violet.framework.shape;

import java.io.File;
import java.io.IOException;
import java.lang.ref.WeakReference;
import java.nio.charset.StandardCharsets;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import com.horstmann.violet.product.diagram.common.ShapeNode;

/**
 * The libraries of shapes the user imported (from Visio stencils), offered in every diagram beside its own tools. Each one is
 * a library file (see {@link ShapeLibrary}) kept in a folder of the user: {@code ~/.violet/libraries} on the desktop, the storage
 * of the browser in the web version, set at startup by {@link #setStorageDirectory(File)}; without folder (tests), they live in
 * memory only. A diagram keeps a copy of each shape it uses, so it opens the same once the library is removed.
 */
public final class ImportedShapeLibraries
{
    /** End of the name of the files of the libraries */
    public static final String FILE_SUFFIX = ".shapes.txt";

    /** Shapes remembered as used last, per library */
    private static final int RECENT_COUNT = 12;

    /** One imported library */
    public static final class ImportedLibrary
    {
        private ImportedLibrary(String fileName, String text)
        {
            this.fileName = fileName;
            this.text = text;
            this.library = new ShapeLibrary(text, fileName);
            this.prototypes = new ShapeNode[library.getShapes().size()];
        }

        /**
         * @return its name, as shown
         */
        public String getName()
        {
            return this.library.getLocalizedName();
        }

        /**
         * @return its shapes, in the order of the stencil
         */
        public List<ShapeDefinition> getShapes()
        {
            return this.library.getShapes();
        }

        /**
         * @return the prototype of the tool of a shape, made on first use (a library may hold hundreds of shapes)
         */
        public synchronized ShapeNode getPrototype(ShapeDefinition shape)
        {
            int index = this.library.getShapes().indexOf(shape);
            if (index < 0)
            {
                return ShapeNode.createPrototype(shape);
            }
            if (this.prototypes[index] == null)
            {
                this.prototypes[index] = ShapeNode.createPrototype(shape);
            }
            return this.prototypes[index];
        }

        /**
         * @return the shapes used last, the most recent first
         */
        public List<ShapeDefinition> getRecentShapes()
        {
            return Collections.unmodifiableList(this.recentShapes);
        }

        /**
         * Remembers a shape as used last
         */
        public void markUsed(ShapeDefinition shape)
        {
            this.recentShapes.remove(shape);
            this.recentShapes.add(0, shape);
            while (this.recentShapes.size() > RECENT_COUNT)
            {
                this.recentShapes.remove(this.recentShapes.size() - 1);
            }
        }

        /**
         * @return the name of its file in the folder of the libraries
         */
        public String getFileName()
        {
            return this.fileName;
        }

        @Override
        public String toString()
        {
            return getName();
        }

        /**
         * @return the library file
         */
        public String getText()
        {
            return this.text;
        }

        private final String fileName;
        private final String text;
        private final ShapeLibrary library;
        private final ShapeNode[] prototypes;
        private final List<ShapeDefinition> recentShapes = new ArrayList<ShapeDefinition>();
    }

    private ImportedShapeLibraries()
    {
    }

    /**
     * @return the libraries of this application
     */
    public static ImportedShapeLibraries getInstance()
    {
        return INSTANCE;
    }

    /**
     * @param directory where the libraries are kept (created when the first one is imported), null to keep them in memory only
     */
    public synchronized void setStorageDirectory(File directory)
    {
        this.directory = directory;
        this.libraries = null;
        fireChange();
    }

    /**
     * @return the libraries, sorted by name; read from their folder on first call
     */
    public synchronized List<ImportedLibrary> getLibraries()
    {
        if (this.libraries == null)
        {
            this.libraries = new ArrayList<ImportedLibrary>();
            File[] files = this.directory == null ? null : this.directory.listFiles();
            if (files != null)
            {
                Arrays.sort(files, Comparator.comparing(File::getName));
                for (File aFile : files)
                {
                    if (!aFile.isFile() || !aFile.getName().endsWith(FILE_SUFFIX))
                    {
                        continue;
                    }
                    try
                    {
                        String text;
                        try (InputStream in = new FileInputStream(aFile))
                        {
                            text = new String(in.readAllBytes(), StandardCharsets.UTF_8);
                        }
                        ImportedLibrary library = new ImportedLibrary(aFile.getName(), text);
                        if (!library.getShapes().isEmpty())
                        {
                            this.libraries.add(library);
                        }
                    }
                    catch (IOException | RuntimeException e)
                    {
                        // An unreadable file is left aside, the others still offered
                    }
                }
            }
            sort();
        }
        return Collections.unmodifiableList(new ArrayList<ImportedLibrary>(this.libraries));
    }

    /**
     * @return true if at least one library was imported
     */
    public boolean hasLibraries()
    {
        return !getLibraries().isEmpty();
    }

    /**
     * @return true if the side bars show the imported libraries (Library &gt; Show in tools), true by default
     */
    public boolean isShownInTools()
    {
        return this.shownInTools;
    }

    /**
     * @param isShown false to hide the section of the imported libraries in every side bar (and its button in the rail); the
     *            listeners are told
     */
    public void setShownInTools(boolean isShown)
    {
        if (this.shownInTools == isShown)
        {
            return;
        }
        this.shownInTools = isShown;
        fireChange();
    }

    /**
     * @param name of the library
     * @return the library of this name, or null
     */
    public ImportedLibrary findLibrary(String name)
    {
        for (ImportedLibrary aLibrary : getLibraries())
        {
            if (aLibrary.getName().equalsIgnoreCase(name))
            {
                return aLibrary;
            }
        }
        return null;
    }

    /**
     * Adds a library, or replaces the one of the same name, and keeps it in its folder
     *
     * @param name of the library
     * @param text the library file
     * @return the library added
     * @throws IOException if it can't be written
     */
    public ImportedLibrary add(String name, String text) throws IOException
    {
        ImportedLibrary library;
        synchronized (this)
        {
            getLibraries();
            ImportedLibrary former = findLibrary(name);
            String fileName = former != null ? former.getFileName() : createFileName(name);
            if (this.directory != null)
            {
                if (!this.directory.isDirectory() && !this.directory.mkdirs())
                {
                    throw new IOException("Unable to create " + this.directory);
                }
                // Plain streams: the only operations known to work on the storage of the browser
                try (OutputStream out = new FileOutputStream(new File(this.directory, fileName)))
                {
                    out.write(text.getBytes(StandardCharsets.UTF_8));
                }
            }
            library = new ImportedLibrary(fileName, text);
            if (former != null)
            {
                this.libraries.remove(former);
            }
            this.libraries.add(library);
            sort();
        }
        fireChange();
        return library;
    }

    /**
     * Gives a library another name; its file keeps its own name, the shapes used last are kept
     *
     * @param library to rename
     * @param name its new name, not empty
     * @return the library renamed (a new object, which replaces the former one)
     * @throws IllegalArgumentException if the name is empty or another library has it
     * @throws IOException if its file can't be written
     */
    public ImportedLibrary rename(ImportedLibrary library, String name) throws IOException
    {
        String newName = name == null ? "" : name.replaceAll("[\r\n]+", " ").trim();
        if (newName.isEmpty())
        {
            throw new IllegalArgumentException("empty name");
        }
        ImportedLibrary renamed;
        synchronized (this)
        {
            getLibraries();
            ImportedLibrary other = findLibrary(newName);
            if (other != null && other != library)
            {
                throw new IllegalArgumentException("name taken: " + newName);
            }
            String text = renameInText(library.getText(), newName);
            if (this.directory != null)
            {
                try (OutputStream out = new FileOutputStream(new File(this.directory, library.getFileName())))
                {
                    out.write(text.getBytes(StandardCharsets.UTF_8));
                }
            }
            renamed = new ImportedLibrary(library.getFileName(), text);
            List<ShapeDefinition> recent = new ArrayList<ShapeDefinition>(library.getRecentShapes());
            for (int i = recent.size() - 1; i >= 0; i--)
            {
                for (ShapeDefinition aShape : renamed.getShapes())
                {
                    if (aShape.getName().equals(recent.get(i).getName()))
                    {
                        renamed.markUsed(aShape);
                        break;
                    }
                }
            }
            this.libraries.remove(library);
            this.libraries.add(renamed);
            sort();
        }
        fireChange();
        return renamed;
    }

    /**
     * @return the text of a library whose names (library, library_en, library_fr...) are replaced by one name, in every language
     */
    private String renameInText(String text, String name)
    {
        String names = "library: " + name + "\nlibrary_en: " + name + "\n";
        StringBuilder result = new StringBuilder();
        boolean isInHead = true;
        boolean isWritten = false;
        for (String aLine : text.split("\n", -1))
        {
            String trimmed = aLine.trim();
            if (isInHead && trimmed.startsWith("==="))
            {
                isInHead = false;
                if (!isWritten)
                {
                    result.append(names).append('\n');
                    isWritten = true;
                }
            }
            if (isInHead && trimmed.matches("(?i)library(_[a-z]{2})?\s*:.*"))
            {
                if (!isWritten)
                {
                    result.append(names);
                    isWritten = true;
                }
                continue;
            }
            result.append(aLine).append('\n');
        }
        result.setLength(result.length() - 1);
        if (!isWritten)
        {
            result.insert(0, names);
        }
        return result.toString();
    }

    /**
     * Removes a library and its file; the diagrams using its shapes keep their copies
     *
     * @throws IOException if its file can't be deleted
     */
    public void remove(ImportedLibrary library) throws IOException
    {
        synchronized (this)
        {
            getLibraries();
            if (this.directory != null)
            {
                File file = new File(this.directory, library.getFileName());
                if (file.exists() && !file.delete())
                {
                    throw new IOException("Unable to delete " + file);
                }
            }
            this.libraries.remove(library);
        }
        fireChange();
    }

    /**
     * @return a name of file not taken yet, made of the name of the library
     */
    private String createFileName(String name)
    {
        String base = name.replaceAll("[^\\p{L}\\p{N} _.-]", "_").trim();
        if (base.isEmpty())
        {
            base = "library";
        }
        if (base.length() > 60)
        {
            base = base.substring(0, 60);
        }
        String fileName = base + FILE_SUFFIX;
        for (int i = 2; isTaken(fileName); i++)
        {
            fileName = base + " " + i + FILE_SUFFIX;
        }
        return fileName;
    }

    private boolean isTaken(String fileName)
    {
        for (ImportedLibrary aLibrary : this.libraries)
        {
            if (aLibrary.getFileName().equalsIgnoreCase(fileName))
            {
                return true;
            }
        }
        return this.directory != null && new File(this.directory, fileName).exists();
    }

    private void sort()
    {
        this.libraries.sort(Comparator.comparing(aLibrary -> aLibrary.getName().toLowerCase(Locale.ROOT)));
    }

    /**
     * @param listener told when a library is added or removed; kept only as long as its owner keeps it (weak reference), so a
     *            side bar that goes away needs no unregistering
     */
    public synchronized void addChangeListener(Runnable listener)
    {
        this.listeners.add(new WeakReference<Runnable>(listener));
    }

    private void fireChange()
    {
        List<Runnable> toTell = new ArrayList<Runnable>();
        synchronized (this)
        {
            for (Iterator<WeakReference<Runnable>> it = this.listeners.iterator(); it.hasNext();)
            {
                Runnable listener = it.next().get();
                if (listener == null)
                {
                    it.remove();
                }
                else
                {
                    toTell.add(listener);
                }
            }
        }
        for (Runnable aListener : toTell)
        {
            aListener.run();
        }
    }

    /**
     * @return for each library, its shapes whose name contains a text (accents and case ignored); empty text = none
     */
    public Map<ImportedLibrary, List<ShapeDefinition>> search(String text)
    {
        Map<ImportedLibrary, List<ShapeDefinition>> result = new LinkedHashMap<ImportedLibrary, List<ShapeDefinition>>();
        String filter = normalize(text);
        if (filter.isEmpty())
        {
            return result;
        }
        for (ImportedLibrary aLibrary : getLibraries())
        {
            List<ShapeDefinition> found = new ArrayList<ShapeDefinition>();
            for (ShapeDefinition aShape : aLibrary.getShapes())
            {
                if (normalize(aShape.getLocalizedName()).contains(filter))
                {
                    found.add(aShape);
                }
            }
            if (!found.isEmpty())
            {
                result.put(aLibrary, found);
            }
        }
        return result;
    }

    /**
     * @return the text in lower case, without accents nor spaces around
     */
    public static String normalize(String text)
    {
        return text == null ? "" : ShapeDefinition.normalizeKey(text);
    }

    private static final ImportedShapeLibraries INSTANCE = new ImportedShapeLibraries();

    private File directory;
    private List<ImportedLibrary> libraries;
    private volatile boolean shownInTools = true;
    private final List<WeakReference<Runnable>> listeners = new ArrayList<WeakReference<Runnable>>();
}
