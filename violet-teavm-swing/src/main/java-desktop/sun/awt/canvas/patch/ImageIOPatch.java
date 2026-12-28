package sun.awt.canvas.patch;

import sun.awt.canvas.Patch;

@Patch("javax.imageio.ImageIO")
final class ImageIOPatch
{
    static void staticInit()
    {
    }

    static java.awt.image.BufferedImage read(java.io.InputStream input) throws java.io.IOException
    {
        if (input == null)
        {
            throw new IllegalArgumentException("input == null!");
        }
        return sun.awt.canvas.CanvasImages.decode(input.readAllBytes());
    }

    static java.awt.image.BufferedImage read(java.io.File file) throws java.io.IOException
    {
        try (java.io.InputStream input = new java.io.FileInputStream(file))
        {
            return read(input);
        }
    }

    static java.awt.image.BufferedImage read(java.net.URL url) throws java.io.IOException
    {
        try (java.io.InputStream input = url.openStream())
        {
            return read(input);
        }
    }

    static boolean write(java.awt.image.RenderedImage image, String format, java.io.OutputStream output) throws java.io.IOException
    {
        if (!format.equalsIgnoreCase("png") || !(image instanceof java.awt.image.BufferedImage))
        {
            return false;
        }
        output.write(sun.awt.canvas.PngCodec.encode((java.awt.image.BufferedImage) image));
        return true;
    }

    static boolean write(java.awt.image.RenderedImage image, String format, java.io.File file) throws java.io.IOException
    {
        try (java.io.OutputStream output = new java.io.FileOutputStream(file))
        {
            return write(image, format, output);
        }
    }

    /** Only tells whether there is one */
    static java.util.Iterator<javax.imageio.ImageWriter> getImageWritersByFormatName(String format)
    {
        java.util.List<javax.imageio.ImageWriter> writers = new java.util.ArrayList<javax.imageio.ImageWriter>();
        if (format.equalsIgnoreCase("png"))
        {
            writers.add(null);
        }
        return writers.iterator();
    }

    static String[] getWriterFormatNames()
    {
        return new String[] { "png" };
    }
}
