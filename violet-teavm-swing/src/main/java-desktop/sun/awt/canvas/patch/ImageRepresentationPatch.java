package sun.awt.canvas.patch;

import java.awt.image.IndexColorModel;

import sun.awt.canvas.Patch;
import sun.awt.image.ByteComponentRaster;
import sun.awt.image.ImageRepresentation;
import sun.awt.image.IntegerComponentRaster;

/** What the JDK does in C */
@Patch("sun.awt.image.ImageRepresentation")
final class ImageRepresentationPatch
{
    static boolean setICMpixels(ImageRepresentation image, int x, int y, int w, int h, int[] lut, byte[] pix, int off, int scansize,
            IntegerComponentRaster raster)
    {
        int[] data = raster.getDataStorage();
        int stride = raster.getScanlineStride();
        int pixelStride = raster.getPixelStride();
        int start = raster.getDataOffset(0) + y * stride + x * pixelStride;
        for (int row = 0; row < h; row++)
        {
            int target = start + row * stride;
            int source = off + row * scansize;
            for (int column = 0; column < w; column++)
            {
                data[target] = lut[pix[source + column] & 0xFF];
                target += pixelStride;
            }
        }
        return true;
    }

    static boolean setDiffICM(ImageRepresentation image, int x, int y, int w, int h, int[] lut, int transPix, int numLut,
            IndexColorModel icm, byte[] pix, int off, int scansize, ByteComponentRaster raster, int chanOff)
    {
        // The image then goes on in RGB
        return false;
    }
}
