package sun.awt.canvas.xml;

import java.io.IOException;
import java.io.InputStream;
import java.io.Reader;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import javax.xml.parsers.DocumentBuilder;

import org.teavm.jso.JSBody;
import org.w3c.dom.DOMImplementation;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.xml.sax.EntityResolver;
import org.xml.sax.ErrorHandler;
import org.xml.sax.InputSource;
import org.xml.sax.SAXException;

import com.sun.org.apache.xerces.internal.dom.DOMImplementationImpl;
import com.sun.org.apache.xerces.internal.dom.DocumentImpl;

/**
 * Has the browser read an XML document, then makes the one of the JDK: much less code in the page than its parser. No document type:
 * refused, as an attack often needs one.
 */
public final class BrowserDocumentBuilder extends DocumentBuilder
{
    BrowserDocumentBuilder(boolean isNamespaceAware)
    {
        this.isNamespaceAware = isNamespaceAware;
    }

    @Override
    public Document parse(InputSource source) throws SAXException, IOException
    {
        return build(read(source));
    }

    private Document build(String text) throws SAXException
    {
        String[] parts = readDocument(text);
        Document document = newDocument();
        Node parent = document;
        for (int i = 0; i < parts.length; i++)
        {
            String part = parts[i];
            String content = part.substring(1);
            switch (part.charAt(0))
            {
            case '<':
                i++;
                parent = parent.appendChild(this.isNamespaceAware ? document.createElementNS(toNamespace(parts[i]), content)
                        : document.createElement(content));
                break;
            case '@':
                if (this.isNamespaceAware)
                {
                    ((Element) parent).setAttributeNS(toNamespace(parts[i + 1]), content, parts[i + 2]);
                }
                else
                {
                    ((Element) parent).setAttribute(content, parts[i + 2]);
                }
                i += 2;
                break;
            case '>':
                parent = parent.getParentNode();
                break;
            case 't':
                parent.appendChild(document.createTextNode(content));
                break;
            default:
                throw new SAXException(content);
            }
        }
        return document;
    }

    private static String toNamespace(String value)
    {
        return value.isEmpty() ? null : value;
    }

    /**
     * @return what the document holds, in order: "&lt;name" then the namespace, "@name" then the namespace and the value, "ttext",
     *         "&gt;" at the end of an element, "!message" when it can't be read
     */
    @JSBody(params = { "text" }, script = "var tree = new DOMParser().parseFromString(text, 'application/xml'), result = [];"
            + "var error = tree.getElementsByTagName('parsererror')[0]; if (error) { return ['!' + (error.textContent || 'Not an XML document').trim()]; }"
            + "if (tree.doctype) { return ['!DOCTYPE is disallowed']; }"
            + "var node = tree.documentElement, root = node;"
            + "while (node) { if (node.nodeType === 1) { result.push('<' + node.nodeName, node.namespaceURI || '');"
            + " for (var index = 0; index < node.attributes.length; index++) { var attribute = node.attributes[index]; result.push('@' + attribute.nodeName, attribute.namespaceURI || '', attribute.value); }"
            + " if (node.firstChild) { node = node.firstChild; continue; } result.push('>'); }"
            + " else if (node.nodeType === 3 || node.nodeType === 4) { result.push('t' + node.data); }"
            + " while (node !== root && !node.nextSibling) { node = node.parentNode; result.push('>'); }"
            + " node = node === root ? null : node.nextSibling; } return result;")
    private static native String[] readDocument(String text);

    private static String read(InputSource source) throws IOException
    {
        Reader reader = source.getCharacterStream();
        if (reader != null)
        {
            StringBuilder result = new StringBuilder();
            char[] buffer = new char[8192];
            for (int count = reader.read(buffer); count >= 0; count = reader.read(buffer))
            {
                result.append(buffer, 0, count);
            }
            return result.toString();
        }
        InputStream input = source.getByteStream();
        if (input == null)
        {
            throw new IOException("No document at " + source.getSystemId());
        }
        byte[] content = input.readAllBytes();
        return new String(content, source.getEncoding() == null ? findCharset(content) : Charset.forName(source.getEncoding()));
    }

    private static Charset findCharset(byte[] content)
    {
        if (content.length > 1 && (content[0] == (byte) 0xFF && content[1] == (byte) 0xFE || content[0] == '<' && content[1] == 0))
        {
            return StandardCharsets.UTF_16LE;
        }
        if (content.length > 1 && (content[0] == (byte) 0xFE && content[1] == (byte) 0xFF || content[0] == 0 && content[1] == '<'))
        {
            return StandardCharsets.UTF_16BE;
        }
        Matcher encoding = ENCODING.matcher(new String(content, 0, Math.min(200, content.length), StandardCharsets.ISO_8859_1));
        return encoding.find() && Charset.isSupported(encoding.group(1)) ? Charset.forName(encoding.group(1)) : StandardCharsets.UTF_8;
    }

    @Override
    public boolean isNamespaceAware()
    {
        return this.isNamespaceAware;
    }

    @Override
    public boolean isValidating()
    {
        return false;
    }

    @Override
    public void setEntityResolver(EntityResolver resolver)
    {
        // No entity but those of XML
    }

    @Override
    public void setErrorHandler(ErrorHandler handler)
    {
        // The errors are thrown
    }

    @Override
    public Document newDocument()
    {
        DocumentImpl result = new DocumentImpl();
        result.setErrorChecking(false);
        return result;
    }

    @Override
    public DOMImplementation getDOMImplementation()
    {
        return DOMImplementationImpl.getDOMImplementation();
    }

    private static final Pattern ENCODING = Pattern.compile("^[^<]{0,3}<\\?xml[^>]*encoding\\s*=\\s*[\"']([\\w.:-]+)[\"']");

    private final boolean isNamespaceAware;
}
