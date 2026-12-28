package sun.awt.canvas;

import java.awt.image.BufferedImage;

/**
 * Reads the first picture of a GIF
 */
final class GifDecoder
{
    private GifDecoder(byte[] content)
    {
        this.content = content;
    }

    static boolean isGif(byte[] content)
    {
        return content.length > 13 && content[0] == 'G' && content[1] == 'I' && content[2] == 'F';
    }

    /** @return null if it can't be read */
    static BufferedImage decode(byte[] content)
    {
        try
        {
            return new GifDecoder(content).read();
        }
        catch (IndexOutOfBoundsException e)
        {
            return null;
        }
    }

    private BufferedImage read()
    {
        int width = readShort(6);
        int height = readShort(8);
        int flags = this.content[10] & 255;
        this.position = 13;
        int[] globalColors = (flags & 128) == 0 ? null : readColors(2 << (flags & 7));
        int transparent = -1;
        while (true)
        {
            int block = next();
            if (block == 0x21)
            {
                if (next() == 0xf9)
                {
                    int graphics = this.content[this.position + 1];
                    if ((graphics & 1) != 0)
                    {
                        transparent = this.content[this.position + 4] & 255;
                    }
                }
                skipBlocks();
            }
            else if (block == 0x2c)
            {
                return readPicture(width, height, globalColors, transparent);
            }
            else
            {
                return null;
            }
        }
    }

    private BufferedImage readPicture(int width, int height, int[] globalColors, int transparent)
    {
        int left = readShort(this.position);
        int top = readShort(this.position + 2);
        int columns = readShort(this.position + 4);
        int rows = readShort(this.position + 6);
        int flags = this.content[this.position + 8] & 255;
        this.position += 9;
        int[] colors = (flags & 128) == 0 ? globalColors : readColors(2 << (flags & 7));
        if (colors == null)
        {
            return null;
        }
        if (transparent >= 0 && transparent < colors.length)
        {
            colors = colors.clone();
            colors[transparent] = 0;
        }
        byte[] indexes = readIndexes(columns * rows);
        boolean isInterlaced = (flags & 64) != 0;
        int totalWidth = Math.max(width, left + columns);
        int totalHeight = Math.max(height, top + rows);
        int[] pixels = new int[totalWidth * totalHeight];
        int source = 0;
        for (int pass = isInterlaced ? 0 : 3; pass < 4; pass++)
        {
            int start = isInterlaced ? STARTS[pass] : 0;
            int step = isInterlaced ? STEPS[pass] : 1;
            for (int y = start; y < rows; y += step)
            {
                int target = (top + y) * totalWidth + left;
                for (int x = 0; x < columns; x++)
                {
                    int index = indexes[source++] & 255;
                    pixels[target + x] = index < colors.length ? colors[index] : 0;
                }
            }
        }
        BufferedImage result = new BufferedImage(totalWidth, totalHeight, BufferedImage.TYPE_INT_ARGB);
        result.setRGB(0, 0, totalWidth, totalHeight, pixels, 0, totalWidth);
        return result;
    }

    /** Variable length LZW codes */
    private byte[] readIndexes(int count)
    {
        byte[] result = new byte[count];
        int minimumSize = next();
        int clear = 1 << minimumSize;
        int[] prefixes = new int[4097];
        byte[] suffixes = new byte[4097];
        byte[] stack = new byte[4097];
        for (int i = 0; i < clear; i++)
        {
            suffixes[i] = (byte) i;
        }
        int size = minimumSize + 1;
        int available = clear + 2;
        int former = -1;
        int first = 0;
        int bits = 0;
        int bitCount = 0;
        int blockLeft = 0;
        int written = 0;
        while (written < count)
        {
            while (bitCount < size)
            {
                if (blockLeft == 0)
                {
                    blockLeft = next();
                    if (blockLeft == 0)
                    {
                        return result;
                    }
                }
                bits |= next() << bitCount;
                bitCount += 8;
                blockLeft--;
            }
            int code = bits & (1 << size) - 1;
            bits >>>= size;
            bitCount -= size;
            if (code == clear)
            {
                size = minimumSize + 1;
                available = clear + 2;
                former = -1;
                continue;
            }
            if (code == clear + 1)
            {
                break;
            }
            int depth = 0;
            int current = code;
            if (former >= 0 && code >= available)
            {
                stack[depth++] = (byte) first;
                current = former;
            }
            while (current > clear)
            {
                stack[depth++] = suffixes[current];
                current = prefixes[current];
            }
            first = suffixes[current] & 255;
            stack[depth++] = (byte) first;
            if (former >= 0 && available < 4096)
            {
                prefixes[available] = former;
                suffixes[available] = (byte) first;
                available++;
                if (available == 1 << size && size < 12)
                {
                    size++;
                }
            }
            former = code;
            while (depth > 0 && written < count)
            {
                result[written++] = stack[--depth];
            }
        }
        return result;
    }

    private int[] readColors(int count)
    {
        int[] result = new int[count];
        for (int i = 0; i < count; i++)
        {
            result[i] = 0xff000000 | next() << 16 | next() << 8 | next();
        }
        return result;
    }

    private void skipBlocks()
    {
        int length = next();
        while (length > 0)
        {
            this.position += length;
            length = next();
        }
    }

    private int next()
    {
        return this.content[this.position++] & 255;
    }

    private int readShort(int offset)
    {
        return this.content[offset] & 255 | (this.content[offset + 1] & 255) << 8;
    }

    private static final int[] STARTS = { 0, 4, 2, 1 };
    private static final int[] STEPS = { 8, 8, 4, 2 };

    private final byte[] content;
    private int position;
}
