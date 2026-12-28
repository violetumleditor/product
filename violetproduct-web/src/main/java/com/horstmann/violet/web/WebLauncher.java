package com.horstmann.violet.web;

import java.io.File;
import java.io.IOException;
import java.util.Locale;
import java.util.Map;

import com.horstmann.violet.application.browser.BrowserInterfaceService;
import com.horstmann.violet.application.product.IVioletProduct;
import com.horstmann.violet.application.product.VioletLauncher;
import com.horstmann.violet.teavm.swing.StoredFileSystem;

/**
 * Starts an application in the page of the online editor
 */
final class WebLauncher
{
    private WebLauncher()
    {
    }

    /**
     * @param product the application
     * @param args given by the page
     */
    static void launch(IVioletProduct product, String[] args) throws IOException
    {
        // First of all: the texts are read in this language. With a country, which the formats of numbers need for their currency.
        String language = WebPage.getLanguage();
        Locale.setDefault(Locale.of(language, COUNTRIES.getOrDefault(language, "US")));
        new File(BrowserInterfaceService.STAGING_DIRECTORY).mkdirs();
        try
        {
            StoredFileSystem.start(BrowserInterfaceService.STORAGE_DIRECTORY);
        }
        catch (IOException e)
        {
            // Some private windows: the application works, its diagrams are to be downloaded
            System.err.println("The browser keeps no file: " + e.getMessage());
        }
        FormerPreferences.read(product);
        WebPage page = new WebPage();
        page.stageReceivedFiles();
        BrowserInterfaceService.setPage(page);
        try
        {
            VioletLauncher.launch(product, args);
        }
        catch (RuntimeException e)
        {
            // The console of the browser would only tell the last of the causes
            e.printStackTrace();
            throw e;
        }
    }

    private static final Map<String, String> COUNTRIES = Map.of("fr", "FR", "de", "DE", "pl", "PL");
}
