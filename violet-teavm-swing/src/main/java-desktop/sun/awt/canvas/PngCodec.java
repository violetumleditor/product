package sun.awt.canvas;

import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.zip.CRC32;
import java.util.zip.DataFormatException;
import java.util.zip.Deflater;
import java.util.zip.Inflater;

/**
 * Reads and writes PNG images
 */
public final class PngCodec
{
    private PngCodec()
    {
    }

    static boolean isPng(byte[] content)
    {
        return content.length > 8 && (content[0] & 255) == 0x89 && content[1] == 'P' && content[2] == 'N' && content[3] == 'G';
    }

    /** @return null if it can't be read */
    static BufferedImage decode(byte[] content)
    {
        return new Reader(content).read();
    }

    private static final class Reader
    {
        Reader(byte[] content)
        {
            this.content = content;
        }

        BufferedImage read()
        {
            ByteArrayOutputStream compressed = new ByteArrayOutputStream();
            int position = 8;
            while (position + 12 <= this.content.length)
            {
                int length = readInt(position);
                int type = readInt(position + 4);
                int start = position + 8;
                if (length < 0 || start + length > this.content.length)
                {
                    break;
                }
                if (type == IHDR)
                {
                    this.width = readInt(start);
                    this.height = readInt(start + 4);
                    this.depth = this.content[start + 8];
                    this.colorType = this.content[start + 9];
                    this.isInterlaced = this.content[start + 12] != 0;
                }
                else if (type == PLTE)
                {
                    this.palette = new int[256];
                    for (int i = 0; i < length / 3; i++)
                    {
                        this.palette[i] = 0xff000000 | (this.content[start + 3 * i] & 255) << 16
                                | (this.content[start + 3 * i + 1] & 255) << 8 | this.content[start + 3 * i + 2] & 255;
                    }
                }
                else if (type == TRNS)
                {
                    readTransparency(start, length);
                }
                else if (type == IDAT)
                {
                    compressed.write(this.content, start, length);
                }
                else if (type == IEND)
                {
                    break;
                }
                position = start + length + 4;
            }
            if (this.width <= 0 || this.height <= 0 || (long) this.width * this.height > MAX_PIXELS)
            {
                return null;
            }
            return createImage(compressed.toByteArray());
        }

        private void readTransparency(int start, int length)
        {
            if (this.colorType == 3 && this.palette != null)
            {
                for (int i = 0; i < length && i < 256; i++)
                {
                    this.palette[i] = this.palette[i] & 0xffffff | (this.content[start + i] & 255) << 24;
                }
            }
            else if (this.colorType == 0)
            {
                this.transparentColor = readShort(start);
            }
            else if (this.colorType == 2)
            {
                this.transparentColor = (long) readShort(start) << 32 | (long) readShort(start + 2) << 16 | readShort(start + 4);
            }
        }

        private BufferedImage createImage(byte[] compressed)
        {
            this.channels = this.colorType == 2 ? 3 : this.colorType == 4 ? 2 : this.colorType == 6 ? 4 : 1;
            this.pixels = new int[this.width * this.height];
            Inflater inflater = new Inflater();
            inflater.setInput(compressed);
            try
            {
                if (this.isInterlaced)
                {
                    for (int[] pass : PASSES)
                    {
                        readPass(inflater, pass[0], pass[1], pass[2], pass[3]);
                    }
                }
                else
                {
                    readPass(inflater, 0, 0, 1, 1);
                }
            }
            catch (DataFormatException e)
            {
                // What was read is kept
            }
            inflater.end();
            boolean isOpaque = this.colorType != 4 && this.colorType != 6 && this.transparentColor < 0;
            if (isOpaque && this.colorType == 3)
            {
                for (int i = 0; i < this.pixels.length && isOpaque; i++)
                {
                    isOpaque = this.pixels[i] >>> 24 == 255;
                }
            }
            BufferedImage result = new BufferedImage(this.width, this.height,
                    isOpaque ? BufferedImage.TYPE_INT_RGB : BufferedImage.TYPE_INT_ARGB);
            result.setRGB(0, 0, this.width, this.height, this.pixels, 0, this.width);
            return result;
        }

        private void readPass(Inflater inflater, int left, int top, int stepX, int stepY) throws DataFormatException
        {
            int columns = (this.width - left + stepX - 1) / stepX;
            int rows = (this.height - top + stepY - 1) / stepY;
            if (columns <= 0 || rows <= 0)
            {
                return;
            }
            int bits = this.channels * this.depth;
            int stride = (columns * bits + 7) / 8;
            int size = Math.max(1, bits / 8);
            byte[] line = new byte[stride + 1];
            byte[] former = new byte[stride + 1];
            for (int row = 0; row < rows; row++)
            {
                int read = 0;
                while (read < line.length)
                {
                    int count = inflater.inflate(line, read, line.length - read);
                    if (count <= 0)
                    {
                        return;
                    }
                    read += count;
                }
                undoFilter(line, former, size);
                int target = (top + row * stepY) * this.width + left;
                for (int column = 0; column < columns; column++)
                {
                    this.pixels[target + column * stepX] = getColor(line, column);
                }
                byte[] exchanged = former;
                former = line;
                line = exchanged;
            }
        }

        private static void undoFilter(byte[] line, byte[] former, int size)
        {
            int filter = line[0];
            for (int i = 1; i < line.length; i++)
            {
                int a = i > size ? line[i - size] & 255 : 0;
                int b = former[i] & 255;
                int added = 0;
                if (filter == 1)
                {
                    added = a;
                }
                else if (filter == 2)
                {
                    added = b;
                }
                else if (filter == 3)
                {
                    added = (a + b) / 2;
                }
                else if (filter == 4)
                {
                    int c = i > size ? former[i - size] & 255 : 0;
                    int p = a + b - c;
                    int pa = Math.abs(p - a);
                    int pb = Math.abs(p - b);
                    int pc = Math.abs(p - c);
                    added = pa <= pb && pa <= pc ? a : pb <= pc ? b : c;
                }
                line[i] += (byte) added;
            }
        }

        private int getColor(byte[] line, int column)
        {
            if (this.colorType == 3)
            {
                return this.palette == null ? 0 : this.palette[getSample(line, column)];
            }
            int first = getSample(line, column * this.channels);
            if (this.channels <= 2)
            {
                int alpha = this.channels == 2 ? toByte(getSample(line, column * 2 + 1)) : first == this.transparentColor ? 0 : 255;
                return alpha << 24 | toByte(first) * 0x10101;
            }
            int green = getSample(line, column * this.channels + 1);
            int blue = getSample(line, column * this.channels + 2);
            int alpha = 255;
            if (this.channels == 4)
            {
                alpha = toByte(getSample(line, column * 4 + 3));
            }
            else if (this.transparentColor >= 0 && ((long) first << 32 | (long) green << 16 | blue) == this.transparentColor)
            {
                alpha = 0;
            }
            return alpha << 24 | toByte(first) << 16 | toByte(green) << 8 | toByte(blue);
        }

        private int getSample(byte[] line, int index)
        {
            if (this.depth == 8)
            {
                return line[1 + index] & 255;
            }
            if (this.depth == 16)
            {
                return (line[1 + 2 * index] & 255) << 8 | line[2 + 2 * index] & 255;
            }
            int bit = index * this.depth;
            return line[1 + bit / 8] >> 8 - this.depth - bit % 8 & (1 << this.depth) - 1;
        }

        private int toByte(int sample)
        {
            return this.depth == 8 ? sample : this.depth == 16 ? sample >> 8 : sample * 255 / ((1 << this.depth) - 1);
        }

        private int readShort(int position)
        {
            return (this.content[position] & 255) << 8 | this.content[position + 1] & 255;
        }

        private int readInt(int position)
        {
            return readShort(position) << 16 | readShort(position + 2);
        }

        private final byte[] content;
        private int width;
        private int height;
        private int depth;
        private int colorType;
        private boolean isInterlaced;
        private int channels;
        private int[] palette;
        private long transparentColor = -1;
        private int[] pixels;
    }

    public static byte[] encode(BufferedImage image) throws IOException
    {
        int width = image.getWidth();
        int height = image.getHeight();
        boolean isOpaque = !image.getColorModel().hasAlpha();
        int channels = isOpaque ? 3 : 4;
        ByteArrayOutputStream result = new ByteArrayOutputStream();
        DataOutputStream output = new DataOutputStream(result);
        output.writeInt(0x89504e47);
        output.writeInt(0x0d0a1a0a);
        ByteArrayOutputStream header = new ByteArrayOutputStream();
        DataOutputStream headerOutput = new DataOutputStream(header);
        headerOutput.writeInt(width);
        headerOutput.writeInt(height);
        headerOutput.writeByte(8);
        headerOutput.writeByte(isOpaque ? 2 : 6);
        headerOutput.writeByte(0);
        headerOutput.writeByte(0);
        headerOutput.writeByte(0);
        writeChunk(output, IHDR, header.toByteArray(), header.size());

        Deflater deflater = new Deflater();
        byte[] buffer = new byte[65536];
        int[] pixels = new int[width];
        byte[] line = new byte[width * channels + 1];
        byte[] former = new byte[width * channels + 1];
        byte[] filtered = new byte[width * channels + 1];
        for (int y = 0; y < height; y++)
        {
            image.getRGB(0, y, width, 1, pixels, 0, width);
            for (int x = 0, i = 1; x < width; x++)
            {
                int argb = pixels[x];
                line[i++] = (byte) (argb >> 16);
                line[i++] = (byte) (argb >> 8);
                line[i++] = (byte) argb;
                if (!isOpaque)
                {
                    line[i++] = (byte) (argb >>> 24);
                }
            }
            // The difference with the line above: a drawing has large plain areas
            filtered[0] = 2;
            for (int i = 1; i < line.length; i++)
            {
                filtered[i] = (byte) (line[i] - former[i]);
            }
            deflater.setInput(filtered.clone());
            if (y == height - 1)
            {
                deflater.finish();
            }
            while (!deflater.needsInput() || y == height - 1 && !deflater.finished())
            {
                int count = deflater.deflate(buffer, 0, buffer.length);
                if (count == 0)
                {
                    break;
                }
                writeChunk(output, IDAT, buffer, count);
            }
            byte[] exchanged = former;
            former = line;
            line = exchanged;
        }
        deflater.end();
        writeChunk(output, IEND, new byte[0], 0);
        return result.toByteArray();
    }

    private static void writeChunk(DataOutputStream output, int type, byte[] data, int length) throws IOException
    {
        CRC32 crc = new CRC32();
        for (int shift = 24; shift >= 0; shift -= 8)
        {
            crc.update(type >> shift & 255);
        }
        crc.update(data, 0, length);
        output.writeInt(length);
        output.writeInt(type);
        output.write(data, 0, length);
        output.writeInt((int) crc.getValue());
    }

    private static final int IHDR = 0x49484452;
    private static final int PLTE = 0x504c5445;
    private static final int TRNS = 0x74524e53;
    private static final int IDAT = 0x49444154;
    private static final int IEND = 0x49454e44;
    private static final long MAX_PIXELS = 200000000;
    /** Column, row, and steps of the seven passes of an interlaced image */
    private static final int[][] PASSES = { { 0, 0, 8, 8 }, { 4, 0, 8, 8 }, { 0, 4, 4, 8 }, { 2, 0, 4, 4 }, { 0, 2, 2, 4 }, { 1, 0, 2, 2 },
            { 0, 1, 1, 2 } };
}
