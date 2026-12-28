package sun.awt.canvas.xml;

import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;

/**
 * Makes the readers of XML documents, see {@link BrowserDocumentBuilder}
 */
public final class BrowserDocumentBuilderFactory extends DocumentBuilderFactory
{
    @Override
    public DocumentBuilder newDocumentBuilder()
    {
        return new BrowserDocumentBuilder(isNamespaceAware());
    }

    @Override
    public void setAttribute(String name, Object value)
    {
        throw new IllegalArgumentException(name);
    }

    @Override
    public Object getAttribute(String name)
    {
        throw new IllegalArgumentException(name);
    }

    @Override
    public void setFeature(String name, boolean value)
    {
        // A document is always read as safely as possible
    }

    @Override
    public boolean getFeature(String name)
    {
        return true;
    }

    @Override
    public void setXIncludeAware(boolean isAware)
    {
        if (isAware)
        {
            throw new UnsupportedOperationException();
        }
    }
}
