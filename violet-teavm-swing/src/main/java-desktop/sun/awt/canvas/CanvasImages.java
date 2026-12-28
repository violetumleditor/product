package sun.awt.canvas;

import java.awt.Image;
import java.awt.image.BufferedImage;
import java.awt.image.ColorModel;
import java.awt.image.ImageConsumer;
import java.awt.image.ImageProducer;
import java.awt.image.MultiResolutionImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Hashtable;

import sun.awt.image.ToolkitImage;

/**
 * Turns every kind of image into a {@link BufferedImage}, at once: nothing is loaded later
 */
public final class CanvasImages
{
    private CanvasImages()
    {
    }

    static BufferedImage toBufferedImage(Image image)
    {
        if (image instanceof BufferedImage)
        {
            return (BufferedImage) image;
        }
        if (image instanceof CanvasVolatileImage)
        {
            return ((CanvasVolatileImage) image).getImage();
        }
        if (image instanceof MultiResolutionImage)
        {
            return toBufferedImage(((MultiResolutionImage) image).getResolutionVariant(image.getWidth(null), image.getHeight(null)));
        }
        if (image instanceof ToolkitImage)
        {
            return produce(image.getSource());
        }
        return null;
    }

    /** Lets a producer give its whole image */
    static BufferedImage produce(ImageProducer producer)
    {
        Collector collector = new Collector();
        producer.startProduction(collector);
        return collector.getImage();
    }

    static byte[] readAll(InputStream input) throws IOException
    {
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        byte[] buffer = new byte[8192];
        int count = input.read(buffer);
        while (count >= 0)
        {
            output.write(buffer, 0, count);
            count = input.read(buffer);
        }
        return output.toByteArray();
    }

    /**
     * @param content of a PNG, GIF, or, read by the browser, any other image it knows
     * @return null if it can't be read
     */
    public static BufferedImage decode(byte[] content)
    {
        if (content == null || content.length < 8)
        {
            return null;
        }
        if (PngCodec.isPng(content))
        {
            return PngCodec.decode(content);
        }
        return GifDecoder.isGif(content) ? GifDecoder.decode(content) : BrowserImageDecoder.decode(content);
    }

    private static final class Collector implements ImageConsumer
    {
        BufferedImage getImage()
        {
            if (this.pixels == null)
            {
                return null;
            }
            BufferedImage result = new BufferedImage(this.width, this.height, BufferedImage.TYPE_INT_ARGB);
            result.setRGB(0, 0, this.width, this.height, this.pixels, 0, this.width);
            return result;
        }

        @Override
        public void setDimensions(int newWidth, int newHeight)
        {
            if (this.pixels == null && newWidth > 0 && newHeight > 0)
            {
                this.width = newWidth;
                this.height = newHeight;
                this.pixels = new int[newWidth * newHeight];
            }
        }

        @Override
        public void setProperties(Hashtable<?, ?> props)
        {
        }

        @Override
        public void setColorModel(ColorModel model)
        {
        }

        @Override
        public void setHints(int hintflags)
        {
        }

        @Override
        public void setPixels(int x, int y, int w, int h, ColorModel model, byte[] given, int off, int scansize)
        {
            int[] colors = null;
            if (model instanceof java.awt.image.IndexColorModel)
            {
                java.awt.image.IndexColorModel indexed = (java.awt.image.IndexColorModel) model;
                colors = new int[indexed.getMapSize()];
                indexed.getRGBs(colors);
            }
            for (int row = 0; row < h && !this.isComplete; row++)
            {
                for (int column = 0; column < w; column++)
                {
                    int value = given[off + row * scansize + column] & 255;
                    set(x + column, y + row, colors == null ? model.getRGB(value) : value < colors.length ? colors[value] : 0);
                }
            }
        }

        @Override
        public void setPixels(int x, int y, int w, int h, ColorModel model, int[] given, int off, int scansize)
        {
            boolean isDefault = model == ColorModel.getRGBdefault();
            for (int row = 0; row < h && !this.isComplete; row++)
            {
                for (int column = 0; column < w; column++)
                {
                    int value = given[off + row * scansize + column];
                    set(x + column, y + row, isDefault ? value : model.getRGB(value));
                }
            }
        }

        private void set(int x, int y, int argb)
        {
            if (this.pixels != null && x >= 0 && y >= 0 && x < this.width && y < this.height)
            {
                this.pixels[y * this.width + x] = argb;
            }
        }

        @Override
        public void imageComplete(int status)
        {
            // Of an animation, the first picture only
            this.isComplete = true;
        }

        private int width;
        private int height;
        private int[] pixels;
        private boolean isComplete;
    }
}
