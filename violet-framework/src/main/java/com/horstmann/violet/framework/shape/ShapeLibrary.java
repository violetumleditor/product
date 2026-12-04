package com.horstmann.violet.framework.shape;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * A library of shapes: a text file whose shapes start with a line "=== Name ===". The lines before the first shape give its name
 * in each language ("library_en: Basic shapes", "library_fr: Formes de base", "library_de: Grundformen") and properties shared
 * by all its shapes ("texts: upright"); lines starting with # are comments.
 */
public class ShapeLibrary
{
    private static final Pattern BLOCK = Pattern.compile("^===\\s*(.+?)\\s*===\\s*$");
    private static final Pattern PROPERTY = Pattern.compile("^\\s*([^:]+?)\\s*:\\s*(.*)$");

    /**
     * @param text content of the file
     * @param fileName its name, the name of the library if the file gives none
     */
    public ShapeLibrary(String text, String fileName)
    {
        Map<String, String> head = new LinkedHashMap<String, String>();
        List<String> blockNames = new ArrayList<String>();
        List<List<String>> blocks = new ArrayList<List<String>>();
        List<String> current = null;
        for (String line : text.replace("\r", "").split("\n", -1))
        {
            Matcher m = BLOCK.matcher(line);
            if (m.matches())
            {
                current = new ArrayList<String>();
                blockNames.add(m.group(1));
                blocks.add(current);
                continue;
            }
            if (current != null)
            {
                current.add(line);
                continue;
            }
            if (line.trim().isEmpty() || line.trim().startsWith("#"))
            {
                continue;
            }
            Matcher p = PROPERTY.matcher(line);
            if (p.matches())
            {
                head.put(ShapeDefinition.toPropertyKey(p.group(1)), p.group(2).trim());
            }
        }
        // Its names ("library_en") name the library only, they don't go with its shapes
        head.keySet().removeIf(aKey ->
        {
            if (!aKey.startsWith("library"))
            {
                return false;
            }
            this.names.put(aKey, head.get(aKey));
            return true;
        });
        String libraryName = this.names.getOrDefault("library_en", this.names.get("library"));
        this.name = libraryName == null || libraryName.isEmpty() ? fileName : libraryName;
        // The properties shared by its shapes go with each one, in the copy a diagram keeps
        StringBuilder headText = new StringBuilder();
        for (Map.Entry<String, String> anEntry : head.entrySet())
        {
            headText.append(anEntry.getKey()).append(": ").append(anEntry.getValue()).append('\n');
        }
        for (int i = 0; i < blocks.size(); i++)
        {
            List<String> lines = blocks.get(i);
            List<String> trimmed = new ArrayList<String>(lines);
            while (!trimmed.isEmpty() && trimmed.get(trimmed.size() - 1).trim().isEmpty())
            {
                trimmed.remove(trimmed.size() - 1);
            }
            String source = headText + "\n=== " + blockNames.get(i) + " ===\n" + String.join("\n", trimmed) + "\n";
            ShapeDefinition shape = new ShapeDefinition(blockNames.get(i), lines, head, source);
            for (String anError : shape.getErrors())
            {
                this.errors.add(blockNames.get(i) + ": " + anError);
            }
            if (shape.isValid())
            {
                this.shapes.add(shape);
            }
        }
    }

    /**
     * @return the first shape of a library given as text (the copy a diagram keeps of a shape), or null if it has none
     */
    public static ShapeDefinition parseSingleShape(String source)
    {
        ShapeLibrary library = new ShapeLibrary(source, "");
        return library.getShapes().isEmpty() ? null : library.getShapes().get(0);
    }

    /**
     * @return the English name of the library
     */
    public String getName()
    {
        return this.name;
    }

    /**
     * @return the name of the library in the language of the user interface (its section of the side bar)
     */
    public String getLocalizedName()
    {
        return ShapeDefinition.localize(this.names, "library", "", this.name);
    }

    /**
     * @return the shapes that can be drawn, in the order of the file
     */
    public List<ShapeDefinition> getShapes()
    {
        return this.shapes;
    }

    /**
     * @return the shape of this name, or null
     */
    public ShapeDefinition getShape(String shapeName)
    {
        for (ShapeDefinition aShape : this.shapes)
        {
            if (aShape.getName().equals(shapeName))
            {
                return aShape;
            }
        }
        return null;
    }

    /**
     * @return what prevented reading some shapes, or looks wrong in them
     */
    public List<String> getErrors()
    {
        return this.errors;
    }

    private final String name;
    /** Its names in each language, by key ("library_de") */
    private final Map<String, String> names = new HashMap<String, String>();
    private final List<ShapeDefinition> shapes = new ArrayList<ShapeDefinition>();
    private final List<String> errors = new ArrayList<String>();
}
