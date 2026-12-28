/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.framework.shape.library.common;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;


/**
 * The syntax shared by the text files of libraries ({@code .ascii-shapes.txt}, {@code .vector-shapes.txt}) and by the copy of a
 * shape a diagram keeps: shapes start with a line "=== Name ===". The lines before the first shape give the name of the library
 * in each language ("library_en: Basic shapes", "library_fr: Formes de base") and properties shared by all its shapes ("texts:
 * upright"); lines starting with # are comments. Each shape gives its properties ("size: 120 x 60", "name_fr: Hexagone"), then
 * its drawing, which the reader of its kind reads.
 */
public final class LibraryTextFile
{
    /** The line starting a shape */
    public static final Pattern BLOCK = Pattern.compile("^===\\s*(.+?)\\s*===\\s*$");

    /** A size, "120 x 60" */
    public static final Pattern SIZE = Pattern.compile("(\\d+(?:[.,]\\d+)?)\\s*[x×]\\s*(\\d+(?:[.,]\\d+)?)", Pattern.CASE_INSENSITIVE);

    private static final Pattern HEAD_PROPERTY = Pattern.compile("^\\s*([^:]+?)\\s*:\\s*(.*)$");
    /** A property line of a shape: a key of words, maybe ending with a quoted label (label_fr "Cancel": Annuler) */
    private static final Pattern PROPERTY = Pattern.compile("^([A-Za-zÀ-ÿ][A-Za-zÀ-ÿ0-9 '_]*?(?:\\s*\"[^\"]*\")?)\\s*:\\s*(.*)$");
    /** The keys of the properties as the libraries were first written, in French */
    private static final Map<String, String> FRENCH_KEYS = Map.of("taille", "size", "pas", "step", "fond", "background", "textes",
            "texts", "lissage", "smoothing", "arrondi", "radius", "liens", "links", "couleur", "color", "bibliotheque", "library");

    /**
     * A shape of the file
     *
     * @param name its English name, from its "=== name ===" line
     * @param properties those of the head of the file then its own, keys normalized (see {@link LibraryTextFile#toPropertyKey})
     * @param drawing the lines after its properties, trailing blank lines left out
     * @param source the shape as a library of one shape, self-contained: what a diagram copies
     */
    public record Block(String name, Map<String, String> properties, List<String> drawing, String source)
    {
        /**
         * @return the value of a property, or the default value
         */
        public String get(String key, String defaultValue)
        {
            return this.properties.getOrDefault(key, defaultValue);
        }

        /**
         * @return true if the property says yes (yes, oui, ja, true)
         */
        public boolean isYes(String key)
        {
            String value = normalizeKey(get(key, ""));
            return value.equals("oui") || value.equals("yes") || value.equals("true") || value.equals("ja");
        }

        /**
         * @return true for a shape drawn by vector paths ("vector: yes")
         */
        public boolean isVector()
        {
            return isYes("vector");
        }

        /**
         * @return its size at creation ("size: 120 x 60"), or null if it gives none
         */
        public double[] getSize()
        {
            Matcher size = SIZE.matcher(get("size", ""));
            if (!size.find())
            {
                return null;
            }
            return new double[] { Double.parseDouble(size.group(1).replace(',', '.')), Double.parseDouble(size.group(2).replace(',', '.')) };
        }

        /**
         * @return true if it lies in background and carries what it surrounds ("background: yes")
         */
        public boolean isBackground()
        {
            return isYes("background");
        }

        /**
         * @return true if its texts stay upright when it turns ("texts: upright")
         */
        public boolean isUprightText()
        {
            String value = normalizeKey(get("texts", ""));
            return value.startsWith("upright") || value.startsWith("droit");
        }

        /**
         * @return true if its lines take the color of the links while no color was chosen ("color: links")
         */
        public boolean isLinkColored()
        {
            String value = normalizeKey(get("color", ""));
            return value.startsWith("link") || value.startsWith("lien");
        }

        /**
         * @return its name in the language of the user interface (its properties name_fr...), else in English, else as
         *         written
         */
        public String getLocalizedName()
        {
            return localize(this.properties, "name", "", this.name);
        }

        /**
         * @param text a fixed label of the shape, as drawn in the library
         * @return the label in the language of the user interface (its properties label_de "text"...), else in English,
         *         else as written
         */
        public String getLocalizedLabel(String text)
        {
            return localize(this.properties, "label", " \"" + text + "\"", text);
        }
    }

    private LibraryTextFile(String name, String localizedName, List<Block> blocks)
    {
        this.name = name;
        this.localizedName = localizedName;
        this.blocks = blocks;
    }

    /**
     * @param text content of the file
     * @param fileName its name, the name of the library if the file gives none
     * @return the file read
     */
    public static LibraryTextFile parse(String text, String fileName)
    {
        Map<String, String> head = new LinkedHashMap<String, String>();
        List<String> blockNames = new ArrayList<String>();
        List<List<String>> blockLines = new ArrayList<List<String>>();
        List<String> current = null;
        for (String line : text.replace("\r", "").split("\n", -1))
        {
            Matcher m = BLOCK.matcher(line);
            if (m.matches())
            {
                current = new ArrayList<String>();
                blockNames.add(m.group(1));
                blockLines.add(current);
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
            Matcher p = HEAD_PROPERTY.matcher(line);
            if (p.matches())
            {
                head.put(toPropertyKey(p.group(1)), p.group(2).trim());
            }
        }
        // Its names ("library_en") name the library only, they don't go with its shapes
        Map<String, String> names = new HashMap<String, String>();
        head.keySet().removeIf(aKey ->
        {
            if (!aKey.startsWith("library"))
            {
                return false;
            }
            names.put(aKey, head.get(aKey));
            return true;
        });
        String libraryName = names.getOrDefault("library_en", names.get("library"));
        String name = libraryName == null || libraryName.isEmpty() ? fileName : libraryName;
        // The properties shared by its shapes go with each one, in the copy a diagram keeps
        StringBuilder headText = new StringBuilder();
        for (Map.Entry<String, String> anEntry : head.entrySet())
        {
            headText.append(anEntry.getKey()).append(": ").append(anEntry.getValue()).append('\n');
        }
        List<Block> blocks = new ArrayList<Block>();
        for (int i = 0; i < blockNames.size(); i++)
        {
            blocks.add(createBlock(blockNames.get(i), blockLines.get(i), head, headText.toString()));
        }
        return new LibraryTextFile(name, localize(names, "library", "", name), List.copyOf(blocks));
    }

    private static Block createBlock(String name, List<String> lines, Map<String, String> head, String headText)
    {
        List<String> trimmed = new ArrayList<String>(lines);
        while (!trimmed.isEmpty() && trimmed.get(trimmed.size() - 1).trim().isEmpty())
        {
            trimmed.remove(trimmed.size() - 1);
        }
        String source = headText + "\n=== " + name + " ===\n" + String.join("\n", trimmed) + "\n";
        Map<String, String> properties = new HashMap<String, String>(head);
        int i = 0;
        while (i < trimmed.size())
        {
            String line = trimmed.get(i);
            if (line.trim().isEmpty() || line.trim().startsWith("#"))
            {
                i++;
                continue;
            }
            Matcher m = PROPERTY.matcher(line);
            if (!m.matches() || line.trim().matches("figure\\b.*"))
            {
                // The first line of a drawing: a vector figure ("figure : M 0 0 ...") is no property
                break;
            }
            properties.put(toPropertyKey(m.group(1)), m.group(2).trim());
            i++;
        }
        return new Block(name, Map.copyOf(properties), List.copyOf(trimmed.subList(i, trimmed.size())), source);
    }

    /**
     * @return the English name of the library
     */
    public String getName()
    {
        return this.name;
    }

    /**
     * @return the name of the library in the language of the user interface (library_fr...), else in English, else as written
     */
    public String getLocalizedName()
    {
        return this.localizedName;
    }

    /**
     * @return its shapes, in the order of the file
     */
    public List<Block> getBlocks()
    {
        return this.blocks;
    }

    /**
     * @return the key in lower case, without accents nor extra spaces ("Poignée a" gives "poignee a")
     */
    public static String normalizeKey(String key)
    {
        return Normalizer.normalize(key, Normalizer.Form.NFD).replaceAll("\\p{M}", "").toLowerCase().replaceAll("\\s+", " ").trim();
    }

    /**
     * @return the key of a property, normalized, in English: the copies of the shapes older diagrams keep were written with
     *         French keys ("taille" gives "size", "Poignée a" gives "handle a")
     */
    public static String toPropertyKey(String key)
    {
        String normalized = normalizeKey(key);
        if (normalized.startsWith("poignee "))
        {
            return "handle " + normalized.substring("poignee ".length());
        }
        return FRENCH_KEYS.getOrDefault(normalized, normalized);
    }

    /**
     * @param properties the properties holding the translations, keys normalized
     * @param prefix what precedes the language in the key of a translation ("name" for name_de)
     * @param suffix what follows the language in the key of a translation ("", or {@code  "label"} for a label)
     * @param text the text as written
     * @return its translation in the language of the user interface, else in English, else the text itself
     */
    private static String localize(Map<String, String> properties, String prefix, String suffix, String text)
    {
        for (String aLanguage : List.of(Locale.getDefault().getLanguage(), "en"))
        {
            String translation = properties.get(normalizeKey(prefix + "_" + aLanguage + suffix));
            if (translation != null && !translation.isEmpty())
            {
                return translation;
            }
        }
        return text;
    }

    private final String name;
    private final String localizedName;
    private final List<Block> blocks;
}
