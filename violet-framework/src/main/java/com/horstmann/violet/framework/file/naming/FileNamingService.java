/*
 Violet - A program for editing UML diagrams.

 Copyright (C) 2007 Cay S. Horstmann (http://horstmann.com)
 Alexandre de Pellegrin (http://alexdp.free.fr);

 This program is free software; you can redistribute it and/or modify
 it under the terms of the GNU General Public License as published by
 the Free Software Foundation; either version 2 of the License, or
 (at your option) any later version.

 This program is distributed in the hope that it will be useful,
 but WITHOUT ANY WARRANTY; without even the implied warranty of
 MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 GNU General Public License for more details.

 You should have received a copy of the GNU General Public License
 along with this program; if not, write to the Free Software
 Foundation, Inc., 59 Temple Place, Suite 330, Boston, MA  02111-1307  USA
 */

package com.horstmann.violet.framework.file.naming;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.horstmann.violet.framework.injection.bean.ManiocFramework.ManagedBean;
import com.horstmann.violet.framework.injection.resources.ResourceBundleInjector;
import com.horstmann.violet.framework.injection.resources.annotation.ResourceBundleBean;

/**
 * This file provides common file services
 * 
 * @author Alexandre de Pellegrin
 * 
 */
@ManagedBean
public class FileNamingService
{

    /**
     * Default constructor
     */
    public FileNamingService()
    {
        ResourceBundleInjector.getInjector().inject(this);
    }


    /**
     * Edits the file path so that it ends in the desired extension.
     * 
     * @param original the file to use as a starting point
     * @param toBeRemoved the extension that is to be removed before adding the desired extension. Use null if nothing needs to be
     *            removed.
     * @param desired the desired extension (e.g. ".png"), or a | separated list of extensions
     * @return original if it already has the desired extension, or a new file with the edited file path
     */
    public String changeFileExtension(String original, String toBeRemoved, String desired)
    {
        if (original == null) return null;
        int n = desired.indexOf('|');
        if (n >= 0) desired = desired.substring(0, n);
        String path = original;
        if (!path.toLowerCase().endsWith(desired.toLowerCase()))
        {
            if (toBeRemoved != null && path.toLowerCase().endsWith(toBeRemoved.toLowerCase())) path = path.substring(0, path
                    .length()
                    - toBeRemoved.length());
            path = path + desired;
        }
        return path;
    }


    /**
     * @return the filters of the diagram files: one, ".violet.html", whatever the type of the diagram, which its content tells
     */
    public ExtensionFilter[] getFileFilters()
    {
        return new ExtensionFilter[] { getExtensionFilter() };
    }

    /**
     * @return the filter of the diagram files (".violet.html"), the same for every type of diagram: files saved by older versions
     *         keep their type in their name ("orders.class.violet.html"), which is then only a part of the name
     */
    public ExtensionFilter getExtensionFilter()
    {
        return new ExtensionFilter(this.defaultFileFilterName, this.defaultFileExtension);
    }

    /**
     * @return the extension filters of the images that can be imported
     */
    public ExtensionFilter[] getImageExtensionFilters()
    {
        ExtensionFilter[] filters = new ExtensionFilter[2];
        filters[0] = new ExtensionFilter(this.imageFileType1FilterName, this.imageFileType1Extension);
        filters[1] = new ExtensionFilter(this.imageFileType2FilterName, this.imageFileType2Extension);
        return filters;
    }

    /**
     * @return the extension filter for image export. PNG only: JPEG can't be encoded in the browser
     *         (no native javajpeg library in CheerpJ), and it blurs the lines of a diagram
     */
    public ExtensionFilter getImageExportExtensionFilter()
    {
        return new ExtensionFilter(this.imageFileType2FilterName, this.imageFileType2Extension);
    }

    /**
     * @param diagramFilename name of a diagram file (e.g. "orders.violet.html")
     * @param exportFilter the filter of the exported format
     * @return the name of the exported file, which only loses ".html" (e.g. "orders.violet.png"),
     *         or null if the diagram has no name
     */
    public String getExportFilename(String diagramFilename, ExtensionFilter exportFilter)
    {
        return changeFileExtension(diagramFilename, ".html", exportFilter.getExtension());
    }

    /**
     * @param filename a diagram filename (e.g. "orders.violet.html")
     * @param diagramFilter the filter of the diagram type
     * @return the part of the name the user can change (e.g. "orders")
     */
    public String getEditableFilename(String filename, ExtensionFilter diagramFilter)
    {
        String extension = diagramFilter.getExtension();
        if (filename.toLowerCase().endsWith(extension.toLowerCase()))
        {
            return filename.substring(0, filename.length() - extension.length());
        }
        return filename;
    }

    /**
     * @param editedFilename a name typed by the user, with or without its extension
     * @param diagramFilter the filter of the diagram type
     * @return the complete filename (e.g. "orders.violet.html"), or null if it can't be used as a name. Directories aren't
     *         accepted, nor characters refused by a filesystem or used to store the file in user preferences.
     */
    public String getFilenameFromEdition(String editedFilename, ExtensionFilter diagramFilter)
    {
        String name = getEditableFilename(editedFilename.trim(), diagramFilter).trim();
        if (name.isEmpty() || INVALID_FILENAME_CHARACTERS.matcher(name).find())
        {
            return null;
        }
        return name + diagramFilter.getExtension();
    }

    /**
     * @param filename name of a picked diagram file, maybe with the copy number a browser adds to a file downloaded again
     *            ("orders.violet (2).html", "orders.violet(2).html")
     * @return the name of the diagram file without that number ("orders.violet.html"), which tells the diagram by its name, or
     *         null if the file doesn't end with the extension of the diagram files
     */
    public String getFilenameWithoutCopyNumber(String filename)
    {
        return getFilenameWithoutCopyNumber(filename, this.defaultFileExtension);
    }

    /**
     * @param filename name of a picked diagram file, maybe with the copy number a browser adds to a file downloaded again
     * @param diagramExtension extension of the diagram files (".violet.html")
     * @return the name of the file without that number, ending with the given extension, or null if the file doesn't have
     *         that extension. A copy number may follow any part of the extension but the last one (Chrome: before ".html"),
     *         never the diagram name: "orders (2).violet.html" may be a name chosen by the user.
     */
    public String getFilenameWithoutCopyNumber(String filename, String diagramExtension)
    {
        if (filename == null || diagramExtension == null || diagramExtension.isEmpty())
        {
            return null;
        }
        String[] parts = diagramExtension.substring(1).split("\\.");
        StringBuilder regex = new StringBuilder("(.+)");
        for (int i = 0; i < parts.length; i++)
        {
            if (i > 0)
            {
                regex.append(COPY_NUMBER_REGEX);
            }
            regex.append(Pattern.quote("." + parts[i]));
        }
        Matcher matcher = Pattern.compile(regex.toString(), Pattern.CASE_INSENSITIVE).matcher(filename.trim());
        if (!matcher.matches() || matcher.group(1).trim().isEmpty())
        {
            return null;
        }
        return matcher.group(1) + diagramExtension;
    }

    /**
     * Copy number of a file downloaded again: " (2)" (Chrome, Edge), "(2)" (Firefox)
     */
    private static final String COPY_NUMBER_REGEX = "(?:\\s?\\(\\d+\\))?";

    /**
     * @return the extension filter for pdf export
     */
    public ExtensionFilter getPdfExtensionFilter()
    {
        ExtensionFilter filter = new ExtensionFilter(this.pdfFileTypeFilterName, this.pdfFileTypeExtension);
        return filter;
    }


    /**
     * @return the extension filter for the export to draw.io
     */
    public ExtensionFilter getDrawioExtensionFilter()
    {
        return new ExtensionFilter(this.drawioFileTypeFilterName, this.drawioFileTypeExtension);
    }

    /**
     * @return the extension filter for the export to Visio
     */
    public ExtensionFilter getVisioExtensionFilter()
    {
        return new ExtensionFilter(this.visioFileTypeFilterName, this.visioFileTypeExtension);
    }

    @ResourceBundleBean(key="files.drawio.name")
    private String drawioFileTypeFilterName;

    @ResourceBundleBean(key="files.drawio.extension")
    private String drawioFileTypeExtension;

    @ResourceBundleBean(key="files.visio.name")
    private String visioFileTypeFilterName;

    @ResourceBundleBean(key="files.visio.extension")
    private String visioFileTypeExtension;

    @ResourceBundleBean(key="files.pdf.name")
    private String pdfFileTypeFilterName;

    @ResourceBundleBean(key="files.pdf.extension")
    private String pdfFileTypeExtension;

    private static final Pattern INVALID_FILENAME_CHARACTERS = Pattern.compile("[\\\\/:*?\"<>|\\p{Cntrl}]");

    @ResourceBundleBean(key="files.image.type1.name")
    private String imageFileType1FilterName;
    
    @ResourceBundleBean(key="files.image.type1.extension")
    private String imageFileType1Extension;
    
    @ResourceBundleBean(key="files.image.type2.name")
    private String imageFileType2FilterName;
    
    @ResourceBundleBean(key="files.image.type2.extension")
    private String imageFileType2Extension;

    @ResourceBundleBean(key="files.global.name")
    private String defaultFileFilterName;
    
    @ResourceBundleBean(key="files.global.extension")
    private String defaultFileExtension;


}
