/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.framework.shape.library.common;

import java.io.File;
import java.io.IOException;
import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import com.horstmann.violet.framework.shape.IShape;
import com.horstmann.violet.framework.shape.library.ShapeLibrary;
import com.horstmann.violet.framework.shape.library.vector.VectorLibraryReader;
import com.horstmann.violet.framework.shape.library.vector.VectorLibraryWriter;
import com.horstmann.violet.product.diagram.common.ShapeNode;

/**
 * The libraries of the user (imported from Visio stencils, or filled from diagrams), offered in every diagram beside its own
 * tools. Each one is a file of vector shapes (see {@link VectorLibraryReader}) kept by a {@link UserLibraryStorage}, set at
 * startup by {@link #setStorageDirectory(File)}; without folder (tests), they live in memory only. A diagram keeps a copy of each
 * shape it uses, so it opens the same once the library is removed.
 */
public final class UserLibraries
{
    /** End of the name of the files of the libraries */
    public static final String FILE_SUFFIX = VectorLibraryReader.FILE_SUFFIX;

    /** Shapes remembered as used last, per library */
    private static final int RECENT_COUNT = 12;

    /** One library of the user */
    public static final class UserLibrary
    {
        private UserLibrary(String fileName, String text)
        {
            this.fileName = fileName;
            this.text = text;
            this.library = new VectorLibraryReader().read(text, fileName);
            this.prototypes = new ShapeNode[this.library.getShapes().size()];
        }

        /**
         * @return its name, as shown
         */
        public String getName()
        {
            return this.library.getLocalizedName();
        }

        /**
         * @return its shapes, in the order of the file; never resized (each node draws its own copy)
         */
        public List<IShape> getShapes()
        {
            return this.library.getShapes();
        }

        /**
         * @return the prototype of the tool of a shape, made on first use (a library may hold hundreds of shapes)
         */
        public synchronized ShapeNode getPrototype(IShape shape)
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
         * @return its shape of this name (the one of its "=== name ===" line), or null
         */
        public IShape findShape(String name)
        {
            return this.library.getShape(name);
        }

        /**
         * @return the shapes used last, the most recent first
         */
        public List<IShape> getRecentShapes()
        {
            return Collections.unmodifiableList(this.recentShapes);
        }

        /**
         * Remembers a shape as used last
         */
        public void markUsed(IShape shape)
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

        /**
         * @return the library file
         */
        public String getText()
        {
            return this.text;
        }

        @Override
        public String toString()
        {
            return getName();
        }

        private final String fileName;
        private final String text;
        private final ShapeLibrary library;
        private final ShapeNode[] prototypes;
        private final List<IShape> recentShapes = new ArrayList<IShape>();
    }

    private UserLibraries()
    {
    }

    /**
     * @return the libraries of this application
     */
    public static UserLibraries getInstance()
    {
        return INSTANCE;
    }

    /**
     * @param directory where the libraries are kept (created when the first one is written), null to keep them in memory only
     */
    public synchronized void setStorageDirectory(File directory)
    {
        this.storage = new UserLibraryStorage(directory, FILE_SUFFIX);
        this.libraries = null;
        fireChange();
    }

    /**
     * @return the libraries, sorted by name; read from their storage on first call
     */
    public synchronized List<UserLibrary> getLibraries()
    {
        if (this.libraries == null)
        {
            this.libraries = new ArrayList<UserLibrary>();
            for (Map.Entry<String, String> aFile : getStorage().readAll().entrySet())
            {
                try
                {
                    // An empty library is kept: one the user made, waiting for shapes
                    this.libraries.add(new UserLibrary(aFile.getKey(), aFile.getValue()));
                }
                catch (RuntimeException e)
                {
                    // An unreadable file is left aside, the others still offered
                }
            }
            sort();
        }
        return Collections.unmodifiableList(new ArrayList<UserLibrary>(this.libraries));
    }

    private UserLibraryStorage getStorage()
    {
        if (this.storage == null)
        {
            this.storage = new UserLibraryStorage(null, FILE_SUFFIX);
        }
        return this.storage;
    }

    private VectorLibraryWriter getWriter()
    {
        if (this.writer == null)
        {
            this.writer = new VectorLibraryWriter();
        }
        return this.writer;
    }

    /**
     * @return true if the user has at least one library
     */
    public boolean hasLibraries()
    {
        return !getLibraries().isEmpty();
    }

    /**
     * @return true if the side bars show the user libraries (Library &gt; Show in tools), true by default
     */
    public boolean isShownInTools()
    {
        return this.shownInTools;
    }

    /**
     * @param isShown false to hide the section of the user libraries in every side bar (and its button in the rail); the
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
    public UserLibrary findLibrary(String name)
    {
        for (UserLibrary aLibrary : getLibraries())
        {
            if (aLibrary.getName().equalsIgnoreCase(name))
            {
                return aLibrary;
            }
        }
        return null;
    }

    /**
     * Adds a library, or replaces the one of the same name, and keeps it in its storage
     *
     * @param name of the library
     * @param text the library file
     * @return the library added
     * @throws IOException if it can't be written
     */
    public UserLibrary add(String name, String text) throws IOException
    {
        UserLibrary library;
        synchronized (this)
        {
            getLibraries();
            UserLibrary former = findLibrary(name);
            String fileName = former != null ? former.getFileName() : getStorage().createFileName(name, this::isTaken);
            getStorage().write(fileName, text);
            library = new UserLibrary(fileName, text);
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
    public UserLibrary rename(UserLibrary library, String name) throws IOException
    {
        String newName = cleanLibraryName(name);
        UserLibrary renamed;
        synchronized (this)
        {
            getLibraries();
            UserLibrary other = findLibrary(newName);
            if (other != null && other != library)
            {
                throw new IllegalArgumentException("name taken: " + newName);
            }
            renamed = replace(library, getWriter().renameLibrary(library.getText(), newName), null, null);
        }
        fireChange();
        return renamed;
    }

    /**
     * Creates an empty library, to which the user then adds elements of a diagram
     *
     * @param name of the library, not empty
     * @return the library created
     * @throws IllegalArgumentException if the name is empty or another library has it
     * @throws IOException if its file can't be written
     */
    public UserLibrary create(String name) throws IOException
    {
        String newName = cleanLibraryName(name);
        if (findLibrary(newName) != null)
        {
            throw new IllegalArgumentException("name taken: " + newName);
        }
        return add(newName, getWriter().createLibrary(newName));
    }

    /**
     * @return the name on one line
     * @throws IllegalArgumentException if it is empty
     */
    private String cleanLibraryName(String name)
    {
        String newName = name == null ? "" : name.replaceAll("[\r\n]+", " ").trim();
        if (newName.isEmpty())
        {
            throw new IllegalArgumentException("empty name");
        }
        return newName;
    }

    /**
     * Adds a shape at the end of a library
     *
     * @param library where it goes
     * @param name wanted for it; a number is added if a shape of the library already has it
     * @param block the lines of the shape after its "=== name ===" line
     * @return the library with the shape (a new object, which replaces the former one); the shape is the one named
     *         {@link #getLastAddedShapeName()}, and is remembered as used last
     * @throws IOException if its file can't be written or the shape can't be read
     */
    public UserLibrary addShape(UserLibrary library, String name, String block) throws IOException
    {
        UserLibrary result;
        synchronized (this)
        {
            getLibraries();
            String shapeName = getWriter().createShapeName(library.getText(), name, aName -> library.findShape(aName) != null);
            result = replace(library, getWriter().addShape(library.getText(), shapeName, block), null, null);
            IShape added = result.findShape(shapeName);
            if (added == null)
            {
                // Not readable: the library stays as it was
                replace(result, library.getText(), null, null);
                throw new IOException("unreadable shape");
            }
            result.markUsed(added);
            this.lastAddedShapeName = shapeName;
        }
        fireChange();
        return result;
    }

    /**
     * @return the name given to the shape added last by {@link #addShape}
     */
    public String getLastAddedShapeName()
    {
        return this.lastAddedShapeName;
    }

    /**
     * Gives a shape of a library another name, in every language
     *
     * @return the library renamed (a new object, which replaces the former one)
     * @throws IllegalArgumentException if the name is empty or another shape of the library has it
     * @throws IOException if its file can't be written
     */
    public UserLibrary renameShape(UserLibrary library, IShape shape, String name) throws IOException
    {
        String newName = getWriter().cleanShapeName(name);
        if (newName.isEmpty())
        {
            throw new IllegalArgumentException("empty name");
        }
        UserLibrary result;
        synchronized (this)
        {
            getLibraries();
            IShape other = library.findShape(newName);
            if (other != null && other != shape)
            {
                throw new IllegalArgumentException("name taken: " + newName);
            }
            String text = getWriter().renameShape(library.getText(), shape.getName(), newName);
            result = replace(library, text, shape.getName(), newName);
        }
        fireChange();
        return result;
    }

    /**
     * Removes a shape of a library; the diagrams using it keep their copies
     *
     * @return the library without it (a new object, which replaces the former one)
     * @throws IOException if its file can't be written
     */
    public UserLibrary removeShape(UserLibrary library, IShape shape) throws IOException
    {
        UserLibrary result;
        synchronized (this)
        {
            getLibraries();
            result = replace(library, getWriter().removeShape(library.getText(), shape.getName()), null, null);
        }
        fireChange();
        return result;
    }

    /**
     * Writes the new text of a library and puts the library read from it in place of the former one, keeping the shapes used last
     *
     * @param oldShapeName a shape renamed, null if none
     * @param newShapeName its new name
     */
    private UserLibrary replace(UserLibrary library, String text, String oldShapeName, String newShapeName) throws IOException
    {
        getStorage().write(library.getFileName(), text);
        UserLibrary replaced = new UserLibrary(library.getFileName(), text);
        List<IShape> recent = new ArrayList<IShape>(library.getRecentShapes());
        for (int i = recent.size() - 1; i >= 0; i--)
        {
            String name = recent.get(i).getName();
            IShape aShape = replaced.findShape(name.equals(oldShapeName) ? newShapeName : name);
            if (aShape != null)
            {
                replaced.markUsed(aShape);
            }
        }
        this.libraries.remove(library);
        this.libraries.add(replaced);
        sort();
        return replaced;
    }

    /**
     * Removes a library and its file; the diagrams using its shapes keep their copies
     *
     * @throws IOException if its file can't be deleted
     */
    public void remove(UserLibrary library) throws IOException
    {
        synchronized (this)
        {
            getLibraries();
            getStorage().delete(library.getFileName());
            this.libraries.remove(library);
        }
        fireChange();
    }

    private boolean isTaken(String fileName)
    {
        for (UserLibrary aLibrary : this.libraries)
        {
            if (aLibrary.getFileName().equalsIgnoreCase(fileName))
            {
                return true;
            }
        }
        return false;
    }

    private void sort()
    {
        this.libraries.sort(Comparator.comparing(aLibrary -> aLibrary.getName().toLowerCase(Locale.ROOT)));
    }

    /**
     * @param listener told when a library is added, changed or removed; kept only as long as its owner keeps it (weak reference),
     *            so a side bar that goes away needs no unregistering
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
    public Map<UserLibrary, List<IShape>> search(String text)
    {
        Map<UserLibrary, List<IShape>> result = new LinkedHashMap<UserLibrary, List<IShape>>();
        String filter = normalize(text);
        if (filter.isEmpty())
        {
            return result;
        }
        for (UserLibrary aLibrary : getLibraries())
        {
            List<IShape> found = new ArrayList<IShape>();
            for (IShape aShape : aLibrary.getShapes())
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
        return text == null ? "" : LibraryTextFile.normalizeKey(text);
    }

    private static final UserLibraries INSTANCE = new UserLibraries();

    private UserLibraryStorage storage;
    private VectorLibraryWriter writer;
    private List<UserLibrary> libraries;
    private volatile boolean shownInTools = true;
    private String lastAddedShapeName;
    private final List<WeakReference<Runnable>> listeners = new ArrayList<WeakReference<Runnable>>();
}
