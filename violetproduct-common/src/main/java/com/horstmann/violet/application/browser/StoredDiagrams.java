/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.application.browser;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.horstmann.violet.framework.plugin.IDiagramPlugin;
import com.horstmann.violet.framework.plugin.PluginRegistry;

/**
 * The diagrams kept in a folder (the browser storage) which the running application opens. The applications of the family share
 * this storage, so those of another one are left out.
 */
public class StoredDiagrams {

    private static final String FILE_SUFFIX = ".violet.html";

    /** The XML content of a diagram file, in its script block, and its first element */
    private static final Pattern ROOT_ELEMENT_PATTERN = Pattern.compile(
            "id=\"content\"[^>]*>\\s*<!\\[CDATA\\[\\s*(?:<\\?xml[^>]*\\?>\\s*)?<([A-Za-z_][\\w.\\-]*)",
            Pattern.CASE_INSENSITIVE);

    private final File directory;

    private final PluginRegistry pluginRegistry;

    public StoredDiagrams(File directory, PluginRegistry pluginRegistry) {
        this.directory = directory;
        this.pluginRegistry = pluginRegistry;
    }

    /**
     * @param file of the storage
     * @param type name of its kind of diagram ("Class diagram"), or an empty text if unknown
     */
    public record StoredDiagram(File file, String type) {
    }

    /**
     * @return the diagrams, most recently modified first
     */
    public List<StoredDiagram> list() {
        List<StoredDiagram> result = new ArrayList<StoredDiagram>();
        File[] files = this.directory.listFiles(File::isFile);
        if (files == null) {
            return result;
        }
        Arrays.sort(files, Comparator.comparingLong(File::lastModified).reversed());
        for (File aFile : files) {
            if (!aFile.getName().toLowerCase(Locale.ROOT).endsWith(FILE_SUFFIX)) {
                continue;
            }
            // The file name tells nothing of the kind of diagram: the root element of the content names its graph class
            String rootElementName = readRootElementName(aFile);
            if (this.pluginRegistry.findLeftOutPlugin(rootElementName) == null) {
                result.add(new StoredDiagram(aFile, getType(rootElementName)));
            }
        }
        return result;
    }

    private String getType(String rootElementName) {
        IDiagramPlugin plugin = this.pluginRegistry.findDiagramPlugin(rootElementName);
        // Menu order prefixes such as "1." are not part of the name
        return plugin != null ? plugin.getName().replaceFirst("^\\d+\\.", "") : "";
    }

    /**
     * @return the name of the first element of the XML content of a diagram file ("classDiagramGraph"), or null if it can't be
     *         read. Files of the browser storage have no images, so they are small enough to be read whole.
     */
    private String readRootElementName(File file) {
        try (InputStream in = new FileInputStream(file)) {
            Matcher matcher = ROOT_ELEMENT_PATTERN.matcher(new String(in.readAllBytes(), StandardCharsets.UTF_8));
            return matcher.find() ? matcher.group(1) : null;
        } catch (IOException e) {
            return null;
        }
    }
}
