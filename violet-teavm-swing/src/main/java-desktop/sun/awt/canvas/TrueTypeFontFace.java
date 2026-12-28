package sun.awt.canvas;

import java.awt.geom.AffineTransform;
import java.awt.geom.GeneralPath;
import java.util.HashMap;
import java.util.Map;

/**
 * A TrueType font, read from its file: widths and outlines, without hinting
 */
final class TrueTypeFontFace extends FontFace
{
    TrueTypeFontFace(byte[] content)
    {
        this.data = content;
        int start = 0;
        if (content.length < 12)
        {
            throw new IllegalArgumentException("Not a font");
        }
        if (readInt(0) == 0x74746366)
        {
            // A collection: its first font
            start = readInt(12);
        }
        int count = readUnsignedShort(start + 4);
        for (int i = 0; i < count; i++)
        {
            int entry = start + 12 + i * 16;
            String tag = "" + (char) content[entry] + (char) content[entry + 1] + (char) content[entry + 2] + (char) content[entry + 3];
            this.tables.put(tag, readInt(entry + 8));
        }
        if (!this.tables.containsKey("glyf") || !this.tables.containsKey("cmap"))
        {
            throw new IllegalArgumentException("Not a TrueType font");
        }
        int head = this.tables.get("head");
        this.unitsPerEm = readUnsignedShort(head + 18);
        this.isLongLoca = readShort(head + 50) != 0;
        int hhea = this.tables.get("hhea");
        this.ascent = readShort(hhea + 4);
        this.descent = -readShort(hhea + 6);
        this.leading = readShort(hhea + 8);
        this.metricCount = readUnsignedShort(hhea + 34);
        this.glyphCount = readUnsignedShort(this.tables.get("maxp") + 4);
        int macStyle = readUnsignedShort(head + 44);
        this.isBold = (macStyle & 1) != 0;
        this.isItalic = (macStyle & 2) != 0;
        this.hmtx = this.tables.get("hmtx");
        this.loca = this.tables.get("loca");
        this.glyf = this.tables.get("glyf");
        findCharacterMap();
        this.family = readName(1);
        this.fullName = readName(4);
    }

    private void findCharacterMap()
    {
        int cmap = this.tables.get("cmap");
        int count = readUnsignedShort(cmap + 2);
        for (int i = 0; i < count; i++)
        {
            int platform = readUnsignedShort(cmap + 4 + i * 8);
            int encoding = readUnsignedShort(cmap + 6 + i * 8);
            int offset = cmap + readInt(cmap + 8 + i * 8);
            int format = readUnsignedShort(offset);
            boolean isUnicode = platform == 0 || (platform == 3 && (encoding == 1 || encoding == 10));
            if (isUnicode && (format == 12 || (format == 4 && this.mapFormat != 12)))
            {
                this.mapFormat = format;
                this.map = offset;
            }
        }
    }

    private String readName(int wanted)
    {
        Integer name = this.tables.get("name");
        if (name == null)
        {
            return "Unknown";
        }
        int count = readUnsignedShort(name + 2);
        int strings = name + readUnsignedShort(name + 4);
        String result = null;
        for (int i = 0; i < count; i++)
        {
            int entry = name + 6 + i * 12;
            if (readUnsignedShort(entry + 6) != wanted)
            {
                continue;
            }
            int platform = readUnsignedShort(entry);
            int length = readUnsignedShort(entry + 8);
            int offset = strings + readUnsignedShort(entry + 10);
            StringBuilder text = new StringBuilder();
            int step = platform == 1 ? 1 : 2;
            for (int j = 0; j < length; j += step)
            {
                text.append(step == 1 ? (char) (this.data[offset + j] & 0xff) : (char) readUnsignedShort(offset + j));
            }
            if (result == null || (platform == 3 && readUnsignedShort(entry + 4) == 0x409))
            {
                result = text.toString();
            }
        }
        return result == null ? "Unknown" : result;
    }

    @Override
    public int getGlyphCode(int character)
    {
        if (this.map == 0)
        {
            return 0;
        }
        if (this.mapFormat == 12)
        {
            int low = 0;
            int high = readInt(this.map + 12) - 1;
            while (low <= high)
            {
                int middle = (low + high) >>> 1;
                int group = this.map + 16 + middle * 12;
                if (character < readInt(group))
                {
                    high = middle - 1;
                }
                else if (character > readInt(group + 4))
                {
                    low = middle + 1;
                }
                else
                {
                    return readInt(group + 8) + character - readInt(group);
                }
            }
            return 0;
        }
        if (character > 0xffff)
        {
            return 0;
        }
        int doubleCount = readUnsignedShort(this.map + 6);
        int ends = this.map + 14;
        int low = 0;
        int high = doubleCount / 2 - 1;
        while (low < high)
        {
            int middle = (low + high) >>> 1;
            if (readUnsignedShort(ends + middle * 2) < character)
            {
                low = middle + 1;
            }
            else
            {
                high = middle;
            }
        }
        int starts = ends + doubleCount + 2;
        int start = readUnsignedShort(starts + low * 2);
        if (character < start || character > readUnsignedShort(ends + low * 2))
        {
            return 0;
        }
        int delta = readUnsignedShort(starts + doubleCount + low * 2);
        int rangePlace = starts + 2 * doubleCount + low * 2;
        int range = readUnsignedShort(rangePlace);
        if (range == 0)
        {
            return (character + delta) & 0xffff;
        }
        int glyph = readUnsignedShort(rangePlace + range + (character - start) * 2);
        return glyph == 0 ? 0 : (glyph + delta) & 0xffff;
    }

    @Override
    public boolean canDisplay(int character)
    {
        return getGlyphCode(character) != 0;
    }

    @Override
    public double getAdvance(int character)
    {
        if (character < 32)
        {
            return 0;
        }
        if (character < this.latinAdvances.length)
        {
            if (this.latinAdvances[character] == 0)
            {
                this.latinAdvances[character] = readAdvance(getGlyphCode(character));
            }
            return this.latinAdvances[character];
        }
        return readAdvance(getGlyphCode(character));
    }

    private double readAdvance(int glyph)
    {
        return (double) readUnsignedShort(this.hmtx + 4 * Math.min(glyph, this.metricCount - 1)) / this.unitsPerEm;
    }

    @Override
    public GeneralPath getOutline(int character)
    {
        int glyph = getGlyphCode(character);
        GeneralPath result = this.outlines.get(glyph);
        if (result == null)
        {
            result = new GeneralPath(GeneralPath.WIND_NON_ZERO);
            double scale = 1.0 / this.unitsPerEm;
            addGlyph(result, glyph, new AffineTransform(scale, 0, 0, -scale, 0, 0), 0);
            this.outlines.put(glyph, result);
        }
        return result;
    }

    private void addGlyph(GeneralPath path, int glyph, AffineTransform transform, int depth)
    {
        int start = readLocation(glyph);
        if (depth > 8 || start == readLocation(glyph + 1))
        {
            return;
        }
        int place = this.glyf + start;
        int contourCount = readShort(place);
        place += 10;
        if (contourCount < 0)
        {
            addParts(path, place, transform, depth);
            return;
        }
        int[] ends = new int[contourCount];
        for (int i = 0; i < contourCount; i++)
        {
            ends[i] = readUnsignedShort(place);
            place += 2;
        }
        int pointCount = contourCount == 0 ? 0 : ends[contourCount - 1] + 1;
        place += 2 + readUnsignedShort(place);
        byte[] flags = new byte[pointCount];
        for (int i = 0; i < pointCount; i++)
        {
            byte flag = this.data[place++];
            flags[i] = flag;
            if ((flag & 8) != 0)
            {
                int repeated = this.data[place++] & 0xff;
                while (repeated-- > 0)
                {
                    flags[++i] = flag;
                }
            }
        }
        double[] points = new double[pointCount * 2];
        for (int axis = 0; axis < 2; axis++)
        {
            int isShort = 2 << axis;
            int isSame = 16 << axis;
            int value = 0;
            for (int i = 0; i < pointCount; i++)
            {
                if ((flags[i] & isShort) != 0)
                {
                    int distance = this.data[place++] & 0xff;
                    value += (flags[i] & isSame) != 0 ? distance : -distance;
                }
                else if ((flags[i] & isSame) == 0)
                {
                    value += readShort(place);
                    place += 2;
                }
                points[i * 2 + axis] = value;
            }
        }
        transform.transform(points, 0, points, 0, pointCount);
        int first = 0;
        for (int end : ends)
        {
            addContour(path, points, flags, first, end);
            first = end + 1;
        }
    }

    private static void addContour(GeneralPath path, double[] points, byte[] flags, int first, int last)
    {
        int count = last - first + 1;
        if (count < 2)
        {
            return;
        }
        int start = -1;
        for (int i = 0; i < count && start < 0; i++)
        {
            if ((flags[first + i] & 1) != 0)
            {
                start = i;
            }
        }
        double startX;
        double startY;
        int offset;
        if (start < 0)
        {
            // Only control points: starts halfway between the last one and the first one
            startX = (points[first * 2] + points[last * 2]) / 2;
            startY = (points[first * 2 + 1] + points[last * 2 + 1]) / 2;
            offset = 0;
        }
        else
        {
            startX = points[(first + start) * 2];
            startY = points[(first + start) * 2 + 1];
            offset = start + 1;
        }
        path.moveTo(startX, startY);
        boolean isControlled = false;
        double controlX = 0;
        double controlY = 0;
        int steps = start < 0 ? count : count - 1;
        for (int i = 0; i < steps; i++)
        {
            int index = first + (offset + i) % count;
            double x = points[index * 2];
            double y = points[index * 2 + 1];
            if ((flags[index] & 1) != 0)
            {
                if (isControlled)
                {
                    path.quadTo(controlX, controlY, x, y);
                }
                else
                {
                    path.lineTo(x, y);
                }
                isControlled = false;
            }
            else
            {
                if (isControlled)
                {
                    path.quadTo(controlX, controlY, (controlX + x) / 2, (controlY + y) / 2);
                }
                controlX = x;
                controlY = y;
                isControlled = true;
            }
        }
        if (isControlled)
        {
            path.quadTo(controlX, controlY, startX, startY);
        }
        path.closePath();
    }

    private void addParts(GeneralPath path, int start, AffineTransform transform, int depth)
    {
        int place = start;
        int flags;
        do
        {
            flags = readUnsignedShort(place);
            int glyph = readUnsignedShort(place + 2);
            place += 4;
            double dx = 0;
            double dy = 0;
            if ((flags & 1) != 0)
            {
                if ((flags & 2) != 0)
                {
                    dx = readShort(place);
                    dy = readShort(place + 2);
                }
                place += 4;
            }
            else
            {
                if ((flags & 2) != 0)
                {
                    dx = this.data[place];
                    dy = this.data[place + 1];
                }
                place += 2;
            }
            double a = 1;
            double b = 0;
            double c = 0;
            double d = 1;
            if ((flags & 8) != 0)
            {
                a = readShort(place) / 16384.0;
                d = a;
                place += 2;
            }
            else if ((flags & 0x40) != 0)
            {
                a = readShort(place) / 16384.0;
                d = readShort(place + 2) / 16384.0;
                place += 4;
            }
            else if ((flags & 0x80) != 0)
            {
                a = readShort(place) / 16384.0;
                b = readShort(place + 2) / 16384.0;
                c = readShort(place + 4) / 16384.0;
                d = readShort(place + 6) / 16384.0;
                place += 8;
            }
            AffineTransform part = new AffineTransform(transform);
            part.concatenate(new AffineTransform(a, b, c, d, dx, dy));
            addGlyph(path, glyph, part, depth + 1);
        }
        while ((flags & 0x20) != 0);
    }

    private int readLocation(int glyph)
    {
        return this.isLongLoca ? readInt(this.loca + glyph * 4) : readUnsignedShort(this.loca + glyph * 2) * 2;
    }

    private int readUnsignedShort(int place)
    {
        return (this.data[place] & 0xff) << 8 | this.data[place + 1] & 0xff;
    }

    private int readShort(int place)
    {
        return (short) readUnsignedShort(place);
    }

    private int readInt(int place)
    {
        return readUnsignedShort(place) << 16 | readUnsignedShort(place + 2);
    }

    @Override
    public String getFamily()
    {
        return this.family;
    }

    @Override
    public String getFullName()
    {
        return this.fullName;
    }

    @Override
    public boolean isBold()
    {
        return this.isBold;
    }

    @Override
    public boolean isItalic()
    {
        return this.isItalic;
    }

    @Override
    public double getAscent()
    {
        return (double) this.ascent / this.unitsPerEm;
    }

    @Override
    public double getDescent()
    {
        return (double) this.descent / this.unitsPerEm;
    }

    @Override
    public double getLeading()
    {
        return (double) this.leading / this.unitsPerEm;
    }

    @Override
    public int getGlyphCount()
    {
        return this.glyphCount;
    }

    private final byte[] data;
    private final Map<String, Integer> tables = new HashMap<String, Integer>();
    private final int unitsPerEm;
    private final boolean isLongLoca;
    private final int ascent;
    private final int descent;
    private final int leading;
    private final int metricCount;
    private final int glyphCount;
    private final boolean isBold;
    private final boolean isItalic;
    private final int hmtx;
    private final int loca;
    private final int glyf;
    private final String family;
    private final String fullName;
    private int mapFormat;
    private int map;
    private final double[] latinAdvances = new double[0x250];
    private final Map<Integer, GeneralPath> outlines = new HashMap<Integer, GeneralPath>();
}
