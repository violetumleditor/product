package sun.awt.canvas;

import java.awt.Graphics2D;
import java.awt.GraphicsConfiguration;
import java.awt.ImageCapabilities;
import java.awt.Transparency;
import java.awt.image.BufferedImage;
import java.awt.image.ImageObserver;
import java.awt.image.VolatileImage;

/**
 * An image which is never lost
 */
public final class CanvasVolatileImage extends VolatileImage
{
    CanvasVolatileImage(int width, int height, int transparency)
    {
        this.image = new BufferedImage(width, height,
                transparency == Transparency.OPAQUE ? BufferedImage.TYPE_INT_RGB : BufferedImage.TYPE_INT_ARGB_PRE);
        this.transparency = transparency;
    }

    BufferedImage getImage()
    {
        return this.image;
    }

    @Override
    public BufferedImage getSnapshot()
    {
        BufferedImage result = new BufferedImage(getWidth(), getHeight(), this.image.getType());
        Graphics2D g2 = result.createGraphics();
        g2.drawImage(this.image, 0, 0, null);
        g2.dispose();
        return result;
    }

    @Override
    public int getWidth()
    {
        return this.image.getWidth();
    }

    @Override
    public int getHeight()
    {
        return this.image.getHeight();
    }

    @Override
    public Graphics2D createGraphics()
    {
        return this.image.createGraphics();
    }

    @Override
    public int validate(GraphicsConfiguration gc)
    {
        return IMAGE_OK;
    }

    @Override
    public boolean contentsLost()
    {
        return false;
    }

    @Override
    public ImageCapabilities getCapabilities()
    {
        return new ImageCapabilities(true);
    }

    @Override
    public int getWidth(ImageObserver observer)
    {
        return getWidth();
    }

    @Override
    public int getHeight(ImageObserver observer)
    {
        return getHeight();
    }

    @Override
    public Object getProperty(String name, ImageObserver observer)
    {
        return this.image.getProperty(name, observer);
    }

    @Override
    public int getTransparency()
    {
        return this.transparency;
    }

    private final BufferedImage image;
    private final int transparency;
}
