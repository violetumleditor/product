package com.horstmann.violet.web;

import java.io.IOException;

import com.horstmann.violet.application.uml.UmlProduct;

/**
 * Violet UML Editor in a web page
 */
public final class UMLEditorWeb
{
    private UMLEditorWeb()
    {
    }

    /** @param args given by the page */
    public static void main(String[] args) throws IOException
    {
        WebLauncher.launch(new UmlProduct(), args);
    }
}
