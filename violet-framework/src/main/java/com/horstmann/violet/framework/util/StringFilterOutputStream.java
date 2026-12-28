/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.framework.util;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.io.UnsupportedEncodingException;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;

/**
 * This class is an outputstream filter. It means that it will filter the given inputstream and replace all the key ocurrences
 * issued form the map by its value.
 * 
 * Very important note : due to outputstream behaviour, it can be filtered only after having retreived all data. In other words,
 * when close() method is called. So, filtering and writing to outputstream is done during close().
 * 
 * @author Alexandre de Pellegrin
 * 
 */
public class StringFilterOutputStream extends ByteArrayOutputStream
{

    /**
     * Default constructor
     * 
     * @param out outputstream to filter
     * @param replaceMap pairs of key/value to filter
     */
    public StringFilterOutputStream(OutputStream out, Map<String, String> replaceMap)
    {
        super();
        this.replaceMap = replaceMap;
        this.originalOutputStream = out;
    }

    /*
     * (non-Javadoc)
     * 
     * @see java.io.ByteArrayOutputStream#close()
     */
    public void close() throws IOException
    {
        String filteredContent = getFilteredContent(this.toString("UTF-8"), this.replaceMap);
        try
        {
            this.originalOutputStream.write(filteredContent.getBytes("UTF-8"));
        }
        catch (UnsupportedEncodingException ex)
        {
            ex.printStackTrace();
            this.originalOutputStream.write(filteredContent.getBytes());
        }
        this.originalOutputStream.close();
        super.close();
    }

    /**
     * Filters a string and replaces all key courrences issed from the map by its valye
     * 
     * @param input string
     * @param replaceMap key = searchedString / value = replaceString
     * @return filtered string
     */
    private String getFilteredContent(String input, Map<String, String> replaceMap)
    {
        Set<String> set = replaceMap.keySet();
        for (Iterator<String> iter = set.iterator(); iter.hasNext();)
        {
            String searchedStr = iter.next();
            String replaceStr = replaceMap.get(searchedStr);
            input = input.replaceAll(searchedStr, replaceStr);
        }
        return input;
    }

    /**
     * Map containing pairs of key/value as searchedString/replaceString
     */
    private Map<String, String> replaceMap;

    /**
     * The outputstream to filter
     */
    private OutputStream originalOutputStream;

}
