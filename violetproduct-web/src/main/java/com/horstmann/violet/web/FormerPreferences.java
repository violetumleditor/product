package com.horstmann.violet.web;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.util.prefs.BackingStoreException;
import java.util.prefs.Preferences;

import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;

import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;
import org.xml.sax.InputSource;
import org.xml.sax.SAXException;

import com.horstmann.violet.application.browser.BrowserInterfaceService;
import com.horstmann.violet.application.product.IVioletProduct;
import com.horstmann.violet.framework.userpreferences.DefaultUserPreferencesDao;

/**
 * The preferences of the users of the former web version, which ran with CheerpJ: files as those of the JDK for Linux, beside the
 * diagrams. Read once, so that the opened and recent diagrams of the user are found again.
 */
final class FormerPreferences
{
    private FormerPreferences()
    {
    }

    static void read(IVioletProduct product)
    {
        Preferences preferences = Preferences.userNodeForPackage(DefaultUserPreferencesDao.class);
        if (product.getPreferencesNode() != null)
        {
            preferences = preferences.node(product.getPreferencesNode());
        }
        try
        {
            File file = new File(BrowserInterfaceService.STORAGE_DIRECTORY + "/.java/.userPrefs" + preferences.absolutePath(), "prefs.xml");
            if (preferences.keys().length > 0 || !file.exists())
            {
                return;
            }
            // Without its document type, which names a page of the web
            String text;
            try (InputStream input = new FileInputStream(file))
            {
                text = new String(input.readAllBytes(), StandardCharsets.UTF_8).replaceFirst("<!DOCTYPE[^>]*>", "");
            }
            Document document = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(new InputSource(new StringReader(text)));
            NodeList entries = document.getElementsByTagName("entry");
            for (int i = 0; i < entries.getLength(); i++)
            {
                Element entry = (Element) entries.item(i);
                preferences.put(entry.getAttribute("key"), entry.getAttribute("value"));
            }
            preferences.flush();
        }
        catch (BackingStoreException | IOException | SAXException | ParserConfigurationException e)
        {
            System.err.println("Former preferences not read: " + e.getMessage());
        }
    }
}
