package com.horstmann.violet.web;

import java.io.IOException;

import com.horstmann.violet.application.home.HomeProduct;

/**
 * Violet Home Editor in a web page
 */
public final class HomeEditorWeb
{
    private HomeEditorWeb()
    {
    }

    /** @param args given by the page */
    public static void main(String[] args) throws IOException
    {
        WebLauncher.launch(new HomeProduct(), args);
    }
}
