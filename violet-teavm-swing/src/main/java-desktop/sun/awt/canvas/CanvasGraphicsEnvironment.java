package sun.awt.canvas;

import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.GraphicsConfiguration;
import java.awt.GraphicsDevice;
import java.awt.GraphicsEnvironment;
import java.awt.ImageCapabilities;
import java.awt.Rectangle;
import java.awt.Transparency;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.awt.image.ColorModel;
import java.awt.image.DirectColorModel;
import java.awt.image.VolatileImage;
import java.util.Locale;

/**
 * The page, seen as a screen
 */
public final class CanvasGraphicsEnvironment extends GraphicsEnvironment
{
    public static GraphicsConfiguration getConfiguration()
    {
        return DEVICE.configuration;
    }

    @Override
    public GraphicsDevice[] getScreenDevices()
    {
        return new GraphicsDevice[] { DEVICE };
    }

    @Override
    public GraphicsDevice getDefaultScreenDevice()
    {
        return DEVICE;
    }

    @Override
    public Graphics2D createGraphics(BufferedImage img)
    {
        return img.createGraphics();
    }

    @Override
    public Font[] getAllFonts()
    {
        String[] names = getAvailableFontFamilyNames();
        Font[] result = new Font[names.length];
        for (int i = 0; i < names.length; i++)
        {
            result[i] = new Font(names[i], Font.PLAIN, 1);
        }
        return result;
    }

    @Override
    public String[] getAvailableFontFamilyNames()
    {
        return FontFaces.getFamilies();
    }

    @Override
    public String[] getAvailableFontFamilyNames(Locale l)
    {
        return FontFaces.getFamilies();
    }

    private static final class Device extends GraphicsDevice
    {
        @Override
        public int getType()
        {
            return TYPE_RASTER_SCREEN;
        }

        @Override
        public String getIDstring()
        {
            return "page";
        }

        @Override
        public GraphicsConfiguration[] getConfigurations()
        {
            return new GraphicsConfiguration[] { this.configuration };
        }

        @Override
        public GraphicsConfiguration getDefaultConfiguration()
        {
            return this.configuration;
        }

        @Override
        public boolean isWindowTranslucencySupported(WindowTranslucency kind)
        {
            return true;
        }

        private final Configuration configuration = new Configuration();
    }

    private static final class Configuration extends GraphicsConfiguration
    {
        @Override
        public GraphicsDevice getDevice()
        {
            return DEVICE;
        }

        @Override
        public BufferedImage createCompatibleImage(int width, int height)
        {
            return new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        }

        @Override
        public BufferedImage createCompatibleImage(int width, int height, int transparency)
        {
            return new BufferedImage(width, height,
                    transparency == Transparency.OPAQUE ? BufferedImage.TYPE_INT_RGB : BufferedImage.TYPE_INT_ARGB_PRE);
        }

        @Override
        public VolatileImage createCompatibleVolatileImage(int width, int height)
        {
            return new CanvasVolatileImage(width, height, Transparency.OPAQUE);
        }

        @Override
        public VolatileImage createCompatibleVolatileImage(int width, int height, int transparency)
        {
            return new CanvasVolatileImage(width, height, transparency);
        }

        @Override
        public VolatileImage createCompatibleVolatileImage(int width, int height, ImageCapabilities caps, int transparency)
        {
            return new CanvasVolatileImage(width, height, transparency);
        }

        @Override
        public ColorModel getColorModel()
        {
            return OPAQUE;
        }

        @Override
        public ColorModel getColorModel(int transparency)
        {
            return transparency == Transparency.OPAQUE ? OPAQUE : ColorModel.getRGBdefault();
        }

        @Override
        public AffineTransform getDefaultTransform()
        {
            double scale = CanvasToolkit.getScale();
            return AffineTransform.getScaleInstance(scale, scale);
        }

        @Override
        public AffineTransform getNormalizingTransform()
        {
            return new AffineTransform();
        }

        @Override
        public Rectangle getBounds()
        {
            return new Rectangle(0, 0, CanvasToolkit.getScreenWidth(), CanvasToolkit.getScreenHeight());
        }

        private static final ColorModel OPAQUE = new DirectColorModel(24, 0xff0000, 0xff00, 0xff);
    }

    private static final Device DEVICE = new Device();
}
