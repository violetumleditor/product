/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.framework.shape.library.vector;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.Predicate;
import java.util.regex.Matcher;

import com.horstmann.violet.framework.shape.library.common.LibraryTextFile;

/**
 * Changes the text of a library of vector shapes: each method takes the text of the library and gives the new one
 */
public class VectorLibraryWriter
{
    /**
     * @param name of the library
     * @return the text of an empty library of vector shapes
     */
    public String createLibrary(String name)
    {
        return "# Custom library made in Violet\nlibrary: " + name + "\nlibrary_en: " + name + "\nvector: yes\n";
    }

    /**
     * @param text of the library
     * @param shapeName of the new shape, not taken (see {@link #createShapeName})
     * @param block the lines of the shape after its "=== name ===" line
     * @return the text with the shape added at its end
     */
    public String addShape(String text, String shapeName, String block)
    {
        StringBuilder result = new StringBuilder(text);
        while (result.length() > 0 && result.charAt(result.length() - 1) == '\n')
        {
            result.setLength(result.length() - 1);
        }
        result.append("\n\n=== ").append(shapeName).append(" ===\n").append(block);
        if (!block.endsWith("\n"))
        {
            result.append('\n');
        }
        return result.toString();
    }

    /**
     * @return the text of a library whose names (library, library_en, library_fr...) are replaced by one name, in every language
     */
    public String renameLibrary(String text, String name)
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
            if (isInHead && trimmed.matches("(?i)library(_[a-z]{2})?\\s*:.*"))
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
     * Gives a shape another name, in every language: its names in other languages, which would hide the new one, are dropped
     *
     * @throws IllegalArgumentException if the library has no shape of that name
     */
    public String renameShape(String text, String oldName, String newName)
    {
        List<String> lines = new ArrayList<String>(Arrays.asList(text.split("\n", -1)));
        int start = findBlock(lines, oldName);
        if (start < 0)
        {
            throw new IllegalArgumentException("unknown shape: " + oldName);
        }
        lines.set(start, "=== " + newName + " ===");
        for (int i = start + 1; i < lines.size() && !isBlockStart(lines.get(i));)
        {
            if (lines.get(i).trim().matches("(?i)name_[a-z]{2}\\s*:.*"))
            {
                lines.remove(i);
            }
            else
            {
                i++;
            }
        }
        return String.join("\n", lines);
    }

    /**
     * @throws IllegalArgumentException if the library has no shape of that name
     */
    public String removeShape(String text, String shapeName)
    {
        List<String> lines = new ArrayList<String>(Arrays.asList(text.split("\n", -1)));
        int start = findBlock(lines, shapeName);
        if (start < 0)
        {
            throw new IllegalArgumentException("unknown shape: " + shapeName);
        }
        int end = start + 1;
        while (end < lines.size() && !isBlockStart(lines.get(end)))
        {
            end++;
        }
        lines.subList(start, end).clear();
        while (start > 0 && start <= lines.size() && lines.get(start - 1).trim().isEmpty()
                && (start == lines.size() || lines.get(start).trim().isEmpty() || isBlockStart(lines.get(start))))
        {
            lines.remove(start - 1);
            start--;
        }
        String result = String.join("\n", lines);
        return result.endsWith("\n") ? result : result + "\n";
    }

    /**
     * @param text of the library
     * @param name wanted
     * @param isTaken tells whether a shape of the library has a name besides those of its blocks (its names in other languages)
     * @return the name, or the name followed by a number, that no shape of the library has
     */
    public String createShapeName(String text, String name, Predicate<String> isTaken)
    {
        String base = cleanShapeName(name);
        if (base.isEmpty())
        {
            base = "Shape";
        }
        List<String> lines = Arrays.asList(text.split("\n", -1));
        String result = base;
        for (int i = 2; isTaken.test(result) || findBlock(lines, result) >= 0; i++)
        {
            result = base + " " + i;
        }
        return result;
    }

    /**
     * @return a name of shape on one line, without the marks of a block
     */
    public String cleanShapeName(String name)
    {
        return name == null ? "" : name.replaceAll("[\r\n]+", " ").replace("===", "=").trim();
    }

    /**
     * @return the index of the "=== name ===" line of a shape, -1 if none
     */
    private int findBlock(List<String> lines, String shapeName)
    {
        for (int i = 0; i < lines.size(); i++)
        {
            Matcher m = LibraryTextFile.BLOCK.matcher(lines.get(i));
            if (m.matches() && m.group(1).equals(shapeName))
            {
                return i;
            }
        }
        return -1;
    }

    private boolean isBlockStart(String line)
    {
        return LibraryTextFile.BLOCK.matcher(line).matches();
    }
}
