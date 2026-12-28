package com.horstmann.violet.teavm.swing;

import java.io.ByteArrayInputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.net.URL;
import java.net.URLConnection;
import java.net.URLStreamHandler;
import java.util.HashMap;
import java.util.Map;

import org.teavm.jso.JSBody;
import org.teavm.jso.JSByRef;

/**
 * The files the application finds beside its classes. The page loads them before it starts the application, as one archive made by
 * {@link ResourcePacker}, in the variable swingResources.
 */
public final class PageResources
{
    private PageResources()
    {
    }

    /** @return the content of a file, or null if there is none */
    public static InputStream open(String path)
    {
        int[] place = getPlaces().get(path);
        return place == null ? null : new ByteArrayInputStream(content, place[0], place[1]);
    }

    /** @return where to read a file, or null if there is none */
    public static URL getUrl(String path)
    {
        if (!getPlaces().containsKey(path))
        {
            return null;
        }
        try
        {
            return new URL(null, PROTOCOL + ":/" + path, HANDLER);
        }
        catch (IOException e)
        {
            throw new UncheckedIOException(e);
        }
    }

    private static Map<String, int[]> getPlaces()
    {
        if (places == null)
        {
            places = new HashMap<String, int[]>();
            content = load();
            if (content.length > 0)
            {
                readPlaces();
            }
        }
        return places;
    }

    private static void readPlaces()
    {
        try (DataInputStream input = new DataInputStream(new ByteArrayInputStream(content)))
        {
            int start = input.readInt();
            int count = input.readInt();
            for (int i = 0; i < count; i++)
            {
                String path = input.readUTF();
                int size = input.readInt();
                places.put(path, new int[] { start, size });
                start += size;
            }
        }
        catch (IOException e)
        {
            throw new UncheckedIOException(e);
        }
    }

    @JSBody(script = "return globalThis.swingResources ? new Int8Array(globalThis.swingResources) : new Int8Array(0);")
    @JSByRef
    private static native byte[] load();

    private static final class Handler extends URLStreamHandler
    {
        @Override
        protected URLConnection openConnection(URL url) throws IOException
        {
            return new URLConnection(url)
            {
                @Override
                public void connect()
                {
                }

                @Override
                public InputStream getInputStream() throws IOException
                {
                    InputStream result = PageResources.open(getURL().getPath().substring(1));
                    if (result == null)
                    {
                        throw new IOException("Nothing at " + getURL());
                    }
                    return result;
                }
            };
        }
    }

    private static final String PROTOCOL = "resource";
    private static final URLStreamHandler HANDLER = new Handler();

    private static Map<String, int[]> places;
    private static byte[] content;
}
