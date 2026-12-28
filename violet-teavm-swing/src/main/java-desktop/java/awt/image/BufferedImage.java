package java.awt.image;

import java.awt.Graphics2D;
import java.awt.GraphicsEnvironment;
import java.awt.Image;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.Transparency;
import java.awt.color.ColorSpace;
import java.util.Hashtable;
import java.util.Vector;

import sun.awt.canvas.CanvasSurface;
import sun.java2d.StateTrackable.State;
import sun.java2d.StateTracker;

/**
 * An image held by an array of pixels, by a canvas, or by both, each made when it is needed: drawing takes place on the canvas, the
 * pixels being read from it only when they are asked for
 */
public class BufferedImage extends Image implements WritableRenderedImage, Transparency
{
    public static final int TYPE_CUSTOM = 0;
    public static final int TYPE_INT_RGB = 1;
    public static final int TYPE_INT_ARGB = 2;
    public static final int TYPE_INT_ARGB_PRE = 3;
    public static final int TYPE_INT_BGR = 4;
    public static final int TYPE_3BYTE_BGR = 5;
    public static final int TYPE_4BYTE_ABGR = 6;
    public static final int TYPE_4BYTE_ABGR_PRE = 7;
    public static final int TYPE_USHORT_565_RGB = 8;
    public static final int TYPE_USHORT_555_RGB = 9;
    public static final int TYPE_BYTE_GRAY = 10;
    public static final int TYPE_USHORT_GRAY = 11;
    public static final int TYPE_BYTE_BINARY = 12;
    public static final int TYPE_BYTE_INDEXED = 13;

    public BufferedImage(int width, int height, int imageType)
    {
        if (width <= 0 || height <= 0)
        {
            throw new IllegalArgumentException("Width (" + width + ") and height (" + height + ") cannot be <= 0");
        }
        if (imageType < TYPE_INT_RGB || imageType > TYPE_BYTE_INDEXED)
        {
            throw new IllegalArgumentException("Unknown image type " + imageType);
        }
        this.width = width;
        this.height = height;
        this.imageType = imageType;
    }

    public BufferedImage(int width, int height, int imageType, IndexColorModel cm)
    {
        this(width, height, imageType);
        this.colorModel = cm;
        if (imageType == TYPE_BYTE_BINARY)
        {
            int bits = cm.getMapSize() <= 2 ? 1 : cm.getMapSize() <= 4 ? 2 : 4;
            this.raster = Raster.createPackedRaster(DataBuffer.TYPE_BYTE, width, height, 1, bits, null);
        }
        else
        {
            this.raster = Raster.createInterleavedRaster(DataBuffer.TYPE_BYTE, width, height, 1, null);
        }
    }

    public BufferedImage(ColorModel cm, WritableRaster raster, boolean isRasterPremultiplied, Hashtable<?, ?> properties)
    {
        if (!cm.isCompatibleRaster(raster))
        {
            throw new IllegalArgumentException("Raster " + raster + " is incompatible with ColorModel " + cm);
        }
        this.width = raster.getWidth();
        this.height = raster.getHeight();
        this.colorModel = cm;
        this.raster = raster;
        this.imageType = findType(cm, raster);
        if (properties != null)
        {
            this.properties = new Hashtable<Object, Object>(properties);
        }
        if (cm.hasAlpha() && cm.isAlphaPremultiplied() != isRasterPremultiplied)
        {
            this.colorModel = cm.coerceData(raster, isRasterPremultiplied);
            this.imageType = findType(this.colorModel, raster);
        }
    }

    private static int findType(ColorModel cm, WritableRaster raster)
    {
        if (cm instanceof DirectColorModel && raster.getDataBuffer() instanceof DataBufferInt
                && raster.getSampleModel() instanceof SinglePixelPackedSampleModel)
        {
            DirectColorModel direct = (DirectColorModel) cm;
            if (direct.getRedMask() == 0xff0000 && direct.getGreenMask() == 0xff00 && direct.getBlueMask() == 0xff)
            {
                if (!direct.hasAlpha())
                {
                    return TYPE_INT_RGB;
                }
                if (direct.getAlphaMask() == 0xff000000)
                {
                    return direct.isAlphaPremultiplied() ? TYPE_INT_ARGB_PRE : TYPE_INT_ARGB;
                }
            }
            if (direct.getRedMask() == 0xff && direct.getBlueMask() == 0xff0000 && !direct.hasAlpha())
            {
                return TYPE_INT_BGR;
            }
        }
        return TYPE_CUSTOM;
    }

    private ColorModel createColorModel()
    {
        switch (this.imageType)
        {
        case TYPE_INT_RGB:
            return new DirectColorModel(24, 0xff0000, 0xff00, 0xff, 0);
        case TYPE_INT_ARGB:
            return ColorModel.getRGBdefault();
        case TYPE_INT_ARGB_PRE:
            return new DirectColorModel(ColorSpace.getInstance(ColorSpace.CS_sRGB), 32, 0xff0000, 0xff00, 0xff, 0xff000000, true,
                    DataBuffer.TYPE_INT);
        case TYPE_INT_BGR:
            return new DirectColorModel(24, 0xff, 0xff00, 0xff0000);
        case TYPE_USHORT_565_RGB:
            return new DirectColorModel(16, 0xf800, 0x07e0, 0x1f);
        case TYPE_USHORT_555_RGB:
            return new DirectColorModel(15, 0x7c00, 0x03e0, 0x1f);
        case TYPE_3BYTE_BGR:
            return new ComponentColorModel(ColorSpace.getInstance(ColorSpace.CS_sRGB), new int[] { 8, 8, 8 }, false, false, OPAQUE,
                    DataBuffer.TYPE_BYTE);
        case TYPE_4BYTE_ABGR:
        case TYPE_4BYTE_ABGR_PRE:
            return new ComponentColorModel(ColorSpace.getInstance(ColorSpace.CS_sRGB), new int[] { 8, 8, 8, 8 }, true,
                    this.imageType == TYPE_4BYTE_ABGR_PRE, TRANSLUCENT, DataBuffer.TYPE_BYTE);
        case TYPE_BYTE_BINARY:
        {
            byte[] levels = { 0, (byte) 255 };
            return new IndexColorModel(1, 2, levels, levels, levels);
        }
        default:
        {
            // Shades of grey, also for the indexed colors
            byte[] levels = new byte[256];
            for (int i = 0; i < 256; i++)
            {
                levels[i] = (byte) i;
            }
            return new IndexColorModel(8, 256, levels, levels, levels);
        }
        }
    }

    private WritableRaster createRaster()
    {
        switch (this.imageType)
        {
        case TYPE_3BYTE_BGR:
            return Raster.createInterleavedRaster(DataBuffer.TYPE_BYTE, this.width, this.height, this.width * 3, 3,
                    new int[] { 2, 1, 0 }, null);
        case TYPE_4BYTE_ABGR:
        case TYPE_4BYTE_ABGR_PRE:
            return Raster.createInterleavedRaster(DataBuffer.TYPE_BYTE, this.width, this.height, this.width * 4, 4,
                    new int[] { 3, 2, 1, 0 }, null);
        case TYPE_BYTE_BINARY:
            return Raster.createPackedRaster(DataBuffer.TYPE_BYTE, this.width, this.height, 1, 1, null);
        case TYPE_BYTE_GRAY:
        case TYPE_USHORT_GRAY:
        case TYPE_BYTE_INDEXED:
            return Raster.createInterleavedRaster(DataBuffer.TYPE_BYTE, this.width, this.height, 1, null);
        default:
            return getColorModel().createCompatibleWritableRaster(this.width, this.height);
        }
    }

    /** The array of pixels, up to date */
    private WritableRaster pull()
    {
        if (this.raster == null)
        {
            this.raster = createRaster();
            if (this.surface == null)
            {
                return this.raster;
            }
            this.isCanvasNewer = true;
        }
        if (this.isCanvasNewer)
        {
            this.isCanvasNewer = false;
            if (isDirect())
            {
                DataBufferInt buffer = (DataBufferInt) this.raster.getDataBuffer();
                this.surface.readPixels(0, 0, this.width, this.height, buffer.data, getRasterOffset(), getRasterStride(),
                        this.imageType == TYPE_INT_ARGB_PRE);
            }
            else
            {
                int[] line = new int[this.width * this.height];
                this.surface.readPixels(0, 0, this.width, this.height, line, 0, this.width, false);
                writeToRaster(0, 0, this.width, this.height, line, 0, this.width);
            }
            this.drawnState = getState();
        }
        return this.raster;
    }

    /** The canvas, up to date: what the pixels hold is copied if they changed since the last time */
    private CanvasSurface push()
    {
        boolean isNew = this.surface == null;
        if (isNew)
        {
            this.surface = new CanvasSurface(this.width, this.height, this.raster != null);
            if (this.raster == null && getTransparency() == OPAQUE)
            {
                Graphics2D g = getBackgroundGraphics();
                g.setColor(java.awt.Color.BLACK);
                g.fillRect(0, 0, this.width, this.height);
            }
        }
        if (this.raster == null || this.isCanvasNewer || (!isNew && isUnchanged()))
        {
            return this.surface;
        }
        if (isDirect())
        {
            DataBufferInt buffer = (DataBufferInt) this.raster.getDataBuffer();
            this.surface.writePixels(0, 0, this.width, this.height, buffer.data, getRasterOffset(), getRasterStride(),
                    this.imageType == TYPE_INT_ARGB_PRE, this.imageType == TYPE_INT_RGB);
        }
        else
        {
            int[] pixels = readFromRaster(0, 0, this.width, this.height, null, 0, this.width);
            this.surface.writePixels(0, 0, this.width, this.height, pixels, 0, this.width, false, false);
        }
        this.drawnState = getState();
        return this.surface;
    }

    private Graphics2D getBackgroundGraphics()
    {
        return new sun.awt.canvas.CanvasGraphics2D(this.surface, 1, 1, java.awt.Color.BLACK, java.awt.Color.WHITE, null);
    }

    private boolean isDirect()
    {
        return this.imageType == TYPE_INT_ARGB || this.imageType == TYPE_INT_RGB || this.imageType == TYPE_INT_ARGB_PRE;
    }

    private int getRasterOffset()
    {
        SinglePixelPackedSampleModel model = (SinglePixelPackedSampleModel) this.raster.getSampleModel();
        return this.raster.getDataBuffer().getOffset() + model.getOffset(this.raster.getMinX() - this.raster.getSampleModelTranslateX(),
                this.raster.getMinY() - this.raster.getSampleModelTranslateY());
    }

    private int getRasterStride()
    {
        return ((SinglePixelPackedSampleModel) this.raster.getSampleModel()).getScanlineStride();
    }

    private StateTracker getState()
    {
        return this.raster.getDataBuffer().theTrackable.getStateTracker();
    }

    /** An array given to the application can't be watched: it is copied each time */
    private boolean isUnchanged()
    {
        return this.drawnState != null && this.raster.getDataBuffer().theTrackable.getState() != State.UNTRACKABLE
                && this.drawnState.isCurrent();
    }

    /** @return the canvas holding the image, to draw it elsewhere */
    public CanvasSurface getDrawnSurface()
    {
        return push();
    }

    /** @return the canvas holding the image, about to be drawn on */
    public CanvasSurface getSurfaceToDrawOn()
    {
        CanvasSurface result = push();
        this.isCanvasNewer = true;
        return result;
    }

    public int getType()
    {
        return this.imageType;
    }

    public ColorModel getColorModel()
    {
        if (this.colorModel == null)
        {
            this.colorModel = createColorModel();
        }
        return this.colorModel;
    }

    public WritableRaster getRaster()
    {
        return pull();
    }

    public WritableRaster getAlphaRaster()
    {
        return getColorModel().getAlphaRaster(pull());
    }

    public int getRGB(int x, int y)
    {
        checkPlace(x, y, 1, 1);
        if (this.raster == null || this.isCanvasNewer)
        {
            pull();
        }
        if (this.imageType == TYPE_INT_ARGB || this.imageType == TYPE_INT_RGB)
        {
            int value = ((DataBufferInt) this.raster.getDataBuffer()).data[getRasterOffset() + y * getRasterStride() + x];
            return this.imageType == TYPE_INT_RGB ? value | 0xff000000 : value;
        }
        return getColorModel().getRGB(this.raster.getDataElements(x, y, null));
    }

    public int[] getRGB(int startX, int startY, int w, int h, int[] rgbArray, int offset, int scansize)
    {
        checkPlace(startX, startY, w, h);
        pull();
        return readFromRaster(startX, startY, w, h, rgbArray, offset, scansize);
    }

    private int[] readFromRaster(int startX, int startY, int w, int h, int[] rgbArray, int offset, int scansize)
    {
        int[] result = rgbArray == null ? new int[offset + h * scansize] : rgbArray;
        if (this.imageType == TYPE_INT_ARGB || this.imageType == TYPE_INT_RGB)
        {
            int[] data = ((DataBufferInt) this.raster.getDataBuffer()).data;
            int opaque = this.imageType == TYPE_INT_RGB ? 0xff000000 : 0;
            int stride = getRasterStride();
            int start = getRasterOffset() + startY * stride + startX;
            for (int y = 0; y < h; y++)
            {
                for (int x = 0; x < w; x++)
                {
                    result[offset + y * scansize + x] = data[start + y * stride + x] | opaque;
                }
            }
            return result;
        }
        Object pixel = null;
        ColorModel model = getColorModel();
        for (int y = 0; y < h; y++)
        {
            for (int x = 0; x < w; x++)
            {
                pixel = this.raster.getDataElements(startX + x, startY + y, pixel);
                result[offset + y * scansize + x] = model.getRGB(pixel);
            }
        }
        return result;
    }

    public void setRGB(int x, int y, int rgb)
    {
        checkPlace(x, y, 1, 1);
        if (this.raster == null || this.isCanvasNewer)
        {
            pull();
        }
        this.raster.setDataElements(x, y, getColorModel().getDataElements(rgb, null));
    }

    public void setRGB(int startX, int startY, int w, int h, int[] rgbArray, int offset, int scansize)
    {
        checkPlace(startX, startY, w, h);
        pull();
        writeToRaster(startX, startY, w, h, rgbArray, offset, scansize);
    }

    private void writeToRaster(int startX, int startY, int w, int h, int[] rgbArray, int offset, int scansize)
    {
        if (this.imageType == TYPE_INT_ARGB || this.imageType == TYPE_INT_RGB)
        {
            DataBufferInt buffer = (DataBufferInt) this.raster.getDataBuffer();
            int stride = getRasterStride();
            int start = getRasterOffset() + startY * stride + startX;
            for (int y = 0; y < h; y++)
            {
                System.arraycopy(rgbArray, offset + y * scansize, buffer.data, start + y * stride, w);
            }
            buffer.theTrackable.markDirty();
            return;
        }
        Object pixel = null;
        ColorModel model = getColorModel();
        for (int y = 0; y < h; y++)
        {
            for (int x = 0; x < w; x++)
            {
                pixel = model.getDataElements(rgbArray[offset + y * scansize + x], pixel);
                this.raster.setDataElements(startX + x, startY + y, pixel);
            }
        }
    }

    private void checkPlace(int x, int y, int w, int h)
    {
        if (x < 0 || y < 0 || x + w > this.width || y + h > this.height)
        {
            throw new ArrayIndexOutOfBoundsException("Coordinate out of bounds!");
        }
    }

    public int getWidth()
    {
        return this.width;
    }

    public int getHeight()
    {
        return this.height;
    }

    public int getWidth(ImageObserver observer)
    {
        return this.width;
    }

    public int getHeight(ImageObserver observer)
    {
        return this.height;
    }

    public ImageProducer getSource()
    {
        pull();
        return new MemoryImageSource(this.width, this.height, ColorModel.getRGBdefault(),
                readFromRaster(0, 0, this.width, this.height, null, 0, this.width), 0, this.width);
    }

    public Object getProperty(String name, ImageObserver observer)
    {
        return getProperty(name);
    }

    public Object getProperty(String name)
    {
        Object value = this.properties == null ? null : this.properties.get(name);
        return value == null ? UndefinedProperty : value;
    }

    public java.awt.Graphics getGraphics()
    {
        return createGraphics();
    }

    public Graphics2D createGraphics()
    {
        return new sun.awt.canvas.CanvasGraphics2D(getSurfaceToDrawOn(), 1, 1, java.awt.Color.WHITE, java.awt.Color.BLACK, null);
    }

    public BufferedImage getSubimage(int x, int y, int w, int h)
    {
        return new BufferedImage(getColorModel(), pull().createWritableChild(x, y, w, h, 0, 0, null),
                getColorModel().isAlphaPremultiplied(), this.properties);
    }

    public boolean isAlphaPremultiplied()
    {
        return this.imageType == TYPE_INT_ARGB_PRE || getColorModel().isAlphaPremultiplied();
    }

    public void coerceData(boolean isAlphaPremultiplied)
    {
        if (getColorModel().hasAlpha() && isAlphaPremultiplied() != isAlphaPremultiplied)
        {
            this.colorModel = getColorModel().coerceData(pull(), isAlphaPremultiplied);
            this.imageType = findType(this.colorModel, this.raster);
        }
    }

    public String toString()
    {
        return "BufferedImage@" + Integer.toHexString(hashCode()) + ": type = " + this.imageType + " " + this.width + "x" + this.height;
    }

    public Vector<RenderedImage> getSources()
    {
        return null;
    }

    public String[] getPropertyNames()
    {
        if (this.properties == null || this.properties.isEmpty())
        {
            return null;
        }
        return this.properties.keySet().toArray(new String[0]);
    }

    public int getMinX()
    {
        return 0;
    }

    public int getMinY()
    {
        return 0;
    }

    public SampleModel getSampleModel()
    {
        return pull().getSampleModel();
    }

    public int getNumXTiles()
    {
        return 1;
    }

    public int getNumYTiles()
    {
        return 1;
    }

    public int getMinTileX()
    {
        return 0;
    }

    public int getMinTileY()
    {
        return 0;
    }

    public int getTileWidth()
    {
        return this.width;
    }

    public int getTileHeight()
    {
        return this.height;
    }

    public int getTileGridXOffset()
    {
        return 0;
    }

    public int getTileGridYOffset()
    {
        return 0;
    }

    public Raster getTile(int tileX, int tileY)
    {
        return pull();
    }

    public Raster getData()
    {
        return getData(new Rectangle(0, 0, this.width, this.height));
    }

    public Raster getData(Rectangle rect)
    {
        WritableRaster source = pull();
        WritableRaster result = Raster.createWritableRaster(source.getSampleModel().createCompatibleSampleModel(rect.width, rect.height),
                new Point(rect.x, rect.y));
        result.setRect(source);
        return result;
    }

    public WritableRaster copyData(WritableRaster outRaster)
    {
        if (outRaster == null)
        {
            return (WritableRaster) getData();
        }
        WritableRaster source = pull();
        outRaster.setRect(source);
        return outRaster;
    }

    public void setData(Raster r)
    {
        pull().setRect(r);
    }

    public void addTileObserver(TileObserver to)
    {
    }

    public void removeTileObserver(TileObserver to)
    {
    }

    public boolean isTileWritable(int tileX, int tileY)
    {
        return true;
    }

    public Point[] getWritableTileIndices()
    {
        return new Point[] { new Point(0, 0) };
    }

    public boolean hasTileWriters()
    {
        return true;
    }

    public WritableRaster getWritableTile(int tileX, int tileY)
    {
        return pull();
    }

    public void releaseWritableTile(int tileX, int tileY)
    {
    }

    public int getTransparency()
    {
        switch (this.imageType)
        {
        case TYPE_INT_ARGB:
        case TYPE_INT_ARGB_PRE:
            return TRANSLUCENT;
        case TYPE_INT_RGB:
            return OPAQUE;
        default:
            return getColorModel().getTransparency();
        }
    }

    private final int width;
    private final int height;
    private int imageType;
    private ColorModel colorModel;
    private Hashtable<Object, Object> properties;
    private WritableRaster raster;
    private CanvasSurface surface;
    /** Drawn on since its pixels were read */
    private boolean isCanvasNewer;
    /** State of the pixels when the canvas took them, or the other way */
    private StateTracker drawnState;
}
