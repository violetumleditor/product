package sun.awt.canvas.patch;

import javax.xml.parsers.DocumentBuilderFactory;

import sun.awt.canvas.Patch;
import sun.awt.canvas.xml.BrowserDocumentBuilderFactory;

@Patch("javax.xml.parsers.DocumentBuilderFactory")
final class DocumentBuilderFactoryPatch
{
    static DocumentBuilderFactory newInstance()
    {
        return new BrowserDocumentBuilderFactory();
    }
}
