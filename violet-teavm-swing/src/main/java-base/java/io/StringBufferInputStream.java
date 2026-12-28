package java.io;

import java.nio.charset.StandardCharsets;

/**
 * Reads the characters of a string as bytes
 */
public class StringBufferInputStream extends ByteArrayInputStream
{
    public StringBufferInputStream(String text)
    {
        super(text.getBytes(StandardCharsets.ISO_8859_1));
    }
}
