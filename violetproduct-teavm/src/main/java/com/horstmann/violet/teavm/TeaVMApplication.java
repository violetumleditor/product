package com.horstmann.violet.teavm;

import org.teavm.jso.dom.html.HTMLDocument;
import org.teavm.jso.dom.html.HTMLElement;
import org.teavm.jso.browser.Window;

/** TeaVM browser entry point. */
public final class TeaVMApplication
{
    private TeaVMApplication() {}

    public static void main(String[] args)
    {
        HTMLDocument document = Window.current().getDocument();
        HTMLElement root = document.createElement("main");
        root.setAttribute("class", "violet-teavm-shell");
        root.setInnerHTML("<header><strong>Violet UML Editor</strong><span>TeaVM preview</span></header>"
                + "<section><canvas id='violet-canvas' width='1200' height='760'></canvas></section>");
        document.getBody().appendChild(root);
    }
}
