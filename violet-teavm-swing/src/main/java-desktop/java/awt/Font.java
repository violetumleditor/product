package java.awt;

import java.awt.font.FontRenderContext;
import java.awt.font.GlyphVector;
import java.awt.font.LineMetrics;
import java.awt.font.TextAttribute;
import java.awt.font.TransformAttribute;
import java.awt.geom.AffineTransform;
import java.awt.geom.Rectangle2D;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.text.AttributedCharacterIterator.Attribute;
import java.text.CharacterIterator;
import java.util.HashMap;
import java.util.Hashtable;
import java.util.Locale;
import java.util.Map;

import sun.awt.canvas.CanvasGlyphVector;
import sun.awt.canvas.CanvasLineMetrics;
import sun.awt.canvas.FontFace;
import sun.awt.canvas.FontFaces;

/**
 * A font of the browser, or one loaded by the application (see FontFaces)
 */
public class Font implements java.io.Serializable
{
    public static final String DIALOG = "Dialog";
    public static final String DIALOG_INPUT = "DialogInput";
    public static final String SANS_SERIF = "SansSerif";
    public static final String SERIF = "Serif";
    public static final String MONOSPACED = "Monospaced";
    public static final int PLAIN = 0;
    public static final int BOLD = 1;
    public static final int ITALIC = 2;
    public static final int ROMAN_BASELINE = 0;
    public static final int CENTER_BASELINE = 1;
    public static final int HANGING_BASELINE = 2;
    public static final int TRUETYPE_FONT = 0;
    public static final int TYPE1_FONT = 1;
    public static final int LAYOUT_LEFT_TO_RIGHT = 0;
    public static final int LAYOUT_RIGHT_TO_LEFT = 1;
    public static final int LAYOUT_NO_START_CONTEXT = 2;
    public static final int LAYOUT_NO_LIMIT_CONTEXT = 4;

    protected String name;
    protected int style;
    protected int size;
    protected float pointSize;

    public Font(String name, int style, int size)
    {
        this(name == null ? "Default" : name, (style & ~3) == 0 ? style : 0, size, null, null);
    }

    private Font(String name, int style, float size, AffineTransform transform, FontFace createdFace)
    {
        this.name = name;
        this.style = style;
        this.pointSize = size;
        this.size = (int) (size + 0.5);
        this.transform = transform == null || transform.isIdentity() ? null : new AffineTransform(transform);
        this.createdFace = createdFace;
    }

    public Font(Map<? extends Attribute, ?> attributes)
    {
        this("Dialog", PLAIN, 12, null, null);
        apply(attributes);
    }

    protected Font(Font font)
    {
        this(font.name, font.style, font.pointSize, font.transform, font.createdFace);
        this.extraAttributes = font.extraAttributes;
    }

    private void apply(Map<? extends Attribute, ?> attributes)
    {
        if (attributes == null)
        {
            return;
        }
        Object font = attributes.get(TextAttribute.FONT);
        if (font instanceof Font)
        {
            Font model = (Font) font;
            this.name = model.name;
            this.style = model.style;
            this.pointSize = model.pointSize;
            this.transform = model.transform;
            this.createdFace = model.createdFace;
            this.extraAttributes = model.extraAttributes;
        }
        Object family = attributes.get(TextAttribute.FAMILY);
        if (family != null && !family.toString().equals(this.name))
        {
            this.name = family.toString();
            this.createdFace = null;
        }
        Object weight = attributes.get(TextAttribute.WEIGHT);
        if (weight instanceof Number)
        {
            this.style = this.style & ~BOLD | (((Number) weight).floatValue() >= 1.5f ? BOLD : 0);
        }
        Object posture = attributes.get(TextAttribute.POSTURE);
        if (posture instanceof Number)
        {
            this.style = this.style & ~ITALIC | (((Number) posture).floatValue() >= 0.1f ? ITALIC : 0);
        }
        Object newSize = attributes.get(TextAttribute.SIZE);
        if (newSize instanceof Number)
        {
            this.pointSize = ((Number) newSize).floatValue();
        }
        Object newTransform = attributes.get(TextAttribute.TRANSFORM);
        if (newTransform instanceof TransformAttribute)
        {
            AffineTransform value = ((TransformAttribute) newTransform).getTransform();
            this.transform = value.isIdentity() ? null : value;
        }
        this.size = (int) (this.pointSize + 0.5);
        for (Attribute key : new Attribute[] { TextAttribute.UNDERLINE, TextAttribute.STRIKETHROUGH, TextAttribute.TRACKING })
        {
            if (attributes.containsKey(key))
            {
                Map<TextAttribute, Object> extra = this.extraAttributes == null ? new HashMap<TextAttribute, Object>()
                        : new HashMap<TextAttribute, Object>(this.extraAttributes);
                extra.put((TextAttribute) key, attributes.get(key));
                this.extraAttributes = extra;
            }
        }
        this.face = null;
    }

    public static Font getFont(Map<? extends Attribute, ?> attributes)
    {
        Object font = attributes.get(TextAttribute.FONT);
        if (font instanceof Font && attributes.size() == 1)
        {
            return (Font) font;
        }
        return new Font(attributes);
    }

    /** @return the characters of this font */
    public FontFace getFace()
    {
        if (this.face == null)
        {
            this.face = this.createdFace == null ? FontFaces.find(this.name, this.style) : findStyle(this.createdFace);
        }
        return this.face;
    }

    /** A font loaded has one style only: the others are those loaded of the same family */
    private FontFace findStyle(FontFace created)
    {
        boolean isBold = (this.style & BOLD) != 0;
        boolean isItalic = (this.style & ITALIC) != 0;
        if (this.style == PLAIN || (created.isBold() == isBold && created.isItalic() == isItalic))
        {
            return created;
        }
        FontFace result = FontFaces.find(created.getFamily(), this.style);
        return result.getCssFont(1) == null ? result : created;
    }

    public static boolean textRequiresLayout(char[] chars, int start, int end)
    {
        return false;
    }

    public static Font[] createFonts(InputStream fontStream) throws FontFormatException, IOException
    {
        return new Font[] { createFont(TRUETYPE_FONT, fontStream) };
    }

    public static Font[] createFonts(File fontFile) throws FontFormatException, IOException
    {
        return new Font[] { createFont(TRUETYPE_FONT, fontFile) };
    }

    public static Font createFont(int fontFormat, InputStream fontStream) throws FontFormatException, IOException
    {
        if (fontFormat != TRUETYPE_FONT)
        {
            throw new IllegalArgumentException("font format not recognized");
        }
        try
        {
            FontFace created = FontFaces.load(fontStream.readAllBytes());
            return new Font(created.getFullName(), PLAIN, 1, null, created);
        }
        catch (RuntimeException e)
        {
            throw new FontFormatException("Unsupported font: " + e);
        }
    }

    public static Font createFont(int fontFormat, File fontFile) throws FontFormatException, IOException
    {
        try (InputStream in = new FileInputStream(fontFile))
        {
            return createFont(fontFormat, in);
        }
    }

    public AffineTransform getTransform()
    {
        return this.transform == null ? new AffineTransform() : new AffineTransform(this.transform);
    }

    public String getFamily()
    {
        return getFace().getFamily();
    }

    public String getFamily(Locale l)
    {
        return getFamily();
    }

    public String getPSName()
    {
        return getFontName().replace(' ', '-');
    }

    public String getName()
    {
        return this.name;
    }

    public String getFontName()
    {
        return getFace().getFullName();
    }

    public String getFontName(Locale l)
    {
        return getFontName();
    }

    public int getStyle()
    {
        return this.style;
    }

    public int getSize()
    {
        return this.size;
    }

    public float getSize2D()
    {
        return this.pointSize;
    }

    public boolean isPlain()
    {
        return this.style == PLAIN;
    }

    public boolean isBold()
    {
        return (this.style & BOLD) != 0;
    }

    public boolean isItalic()
    {
        return (this.style & ITALIC) != 0;
    }

    public boolean isTransformed()
    {
        return this.transform != null;
    }

    public boolean hasLayoutAttributes()
    {
        return false;
    }

    public static Font getFont(String nm)
    {
        return getFont(nm, null);
    }

    public static Font getFont(String nm, Font font)
    {
        String value = System.getProperty(nm);
        return value == null ? font : decode(value);
    }

    public static Font decode(String str)
    {
        if (str == null)
        {
            return new Font(DIALOG, PLAIN, 12);
        }
        String family = str;
        int size = 12;
        int style = PLAIN;
        char separator = str.lastIndexOf('-') > str.lastIndexOf(' ') ? '-' : ' ';
        int last = str.lastIndexOf(separator);
        if (last > 0)
        {
            try
            {
                size = Integer.parseInt(str.substring(last + 1));
                family = str.substring(0, last);
                last = family.lastIndexOf(separator);
            }
            catch (NumberFormatException e)
            {
                // No size
            }
        }
        if (last > 0)
        {
            String styleName = family.substring(last + 1).toLowerCase(Locale.ENGLISH);
            boolean isStyle = true;
            switch (styleName)
            {
            case "bolditalic":
                style = BOLD | ITALIC;
                break;
            case "italic":
                style = ITALIC;
                break;
            case "bold":
                style = BOLD;
                break;
            case "plain":
                break;
            default:
                isStyle = false;
            }
            if (isStyle)
            {
                family = family.substring(0, last);
            }
        }
        return new Font(family, style, size);
    }

    public int hashCode()
    {
        return this.name.hashCode() ^ this.style ^ Float.floatToIntBits(this.pointSize);
    }

    public boolean equals(Object obj)
    {
        if (obj == this)
        {
            return true;
        }
        if (!(obj instanceof Font))
        {
            return false;
        }
        Font other = (Font) obj;
        return this.pointSize == other.pointSize && this.style == other.style && this.name.equals(other.name)
                && this.createdFace == other.createdFace
                && (this.transform == null ? other.transform == null : this.transform.equals(other.transform))
                && (this.extraAttributes == null ? other.extraAttributes == null : this.extraAttributes.equals(other.extraAttributes));
    }

    public String toString()
    {
        String styleName = isBold() ? isItalic() ? "bolditalic" : "bold" : isItalic() ? "italic" : "plain";
        return getClass().getName() + "[family=" + getFamily() + ",name=" + this.name + ",style=" + styleName + ",size=" + this.size + "]";
    }

    public int getNumGlyphs()
    {
        return getFace().getGlyphCount();
    }

    public int getMissingGlyphCode()
    {
        return 0;
    }

    public byte getBaselineFor(char c)
    {
        return ROMAN_BASELINE;
    }

    public Map<TextAttribute, ?> getAttributes()
    {
        Map<TextAttribute, Object> result = new Hashtable<TextAttribute, Object>();
        result.put(TextAttribute.FAMILY, this.name);
        result.put(TextAttribute.SIZE, this.pointSize);
        result.put(TextAttribute.WEIGHT, isBold() ? TextAttribute.WEIGHT_BOLD : TextAttribute.WEIGHT_REGULAR);
        result.put(TextAttribute.POSTURE, isItalic() ? TextAttribute.POSTURE_OBLIQUE : TextAttribute.POSTURE_REGULAR);
        if (this.transform != null)
        {
            result.put(TextAttribute.TRANSFORM, new TransformAttribute(this.transform));
        }
        if (this.extraAttributes != null)
        {
            result.putAll(this.extraAttributes);
        }
        return result;
    }

    public Attribute[] getAvailableAttributes()
    {
        return new Attribute[] { TextAttribute.FAMILY, TextAttribute.WEIGHT, TextAttribute.POSTURE, TextAttribute.SIZE,
                TextAttribute.TRANSFORM };
    }

    private Font derive(int newStyle, float newSize, AffineTransform newTransform)
    {
        Font result = new Font(this.name, newStyle, newSize, newTransform, this.createdFace);
        result.extraAttributes = this.extraAttributes;
        if (newStyle == this.style)
        {
            result.face = this.face;
        }
        return result;
    }

    public Font deriveFont(int style, float size)
    {
        return derive(style, size, this.transform);
    }

    public Font deriveFont(int style, AffineTransform trans)
    {
        return derive(style, this.pointSize, trans);
    }

    public Font deriveFont(float size)
    {
        return derive(this.style, size, this.transform);
    }

    public Font deriveFont(AffineTransform trans)
    {
        return derive(this.style, this.pointSize, trans);
    }

    public Font deriveFont(int style)
    {
        return derive(style, this.pointSize, this.transform);
    }

    public Font deriveFont(Map<? extends Attribute, ?> attributes)
    {
        Font result = derive(this.style, this.pointSize, this.transform);
        result.apply(attributes);
        return result;
    }

    public boolean canDisplay(char c)
    {
        return getFace().canDisplay(c);
    }

    public boolean canDisplay(int codePoint)
    {
        return getFace().canDisplay(codePoint);
    }

    public int canDisplayUpTo(String str)
    {
        return canDisplayUpTo(str.toCharArray(), 0, str.length());
    }

    public int canDisplayUpTo(char[] text, int start, int limit)
    {
        for (int i = start; i < limit; i++)
        {
            if (!canDisplay(text[i]) && !Character.isSurrogate(text[i]))
            {
                return i;
            }
        }
        return -1;
    }

    public int canDisplayUpTo(CharacterIterator iter, int start, int limit)
    {
        int index = canDisplayUpTo(read(iter, start, limit), 0, limit - start);
        return index < 0 ? -1 : start + index;
    }

    public float getItalicAngle()
    {
        return isItalic() ? 0.21f : 0;
    }

    public boolean hasUniformLineMetrics()
    {
        return true;
    }

    public LineMetrics getLineMetrics(String str, FontRenderContext frc)
    {
        return new CanvasLineMetrics(this, str.length());
    }

    public LineMetrics getLineMetrics(String str, int beginIndex, int limit, FontRenderContext frc)
    {
        return new CanvasLineMetrics(this, limit - beginIndex);
    }

    public LineMetrics getLineMetrics(char[] chars, int beginIndex, int limit, FontRenderContext frc)
    {
        return new CanvasLineMetrics(this, limit - beginIndex);
    }

    public LineMetrics getLineMetrics(CharacterIterator ci, int beginIndex, int limit, FontRenderContext frc)
    {
        return new CanvasLineMetrics(this, limit - beginIndex);
    }

    /** @return the width of a text, in user space */
    public double getWidth(CharSequence text, int start, int limit)
    {
        FontFace usedFace = getFace();
        double result = 0;
        int index = start;
        while (index < limit)
        {
            char character = text.charAt(index++);
            int code = character;
            if (Character.isHighSurrogate(character) && index < limit)
            {
                code = Character.toCodePoint(character, text.charAt(index++));
            }
            result += usedFace.getAdvance(code);
        }
        return result * this.pointSize * (this.transform == null ? 1 : this.transform.getScaleX());
    }

    public Rectangle2D getStringBounds(String str, FontRenderContext frc)
    {
        return getStringBounds(str, 0, str.length(), frc);
    }

    public Rectangle2D getStringBounds(String str, int beginIndex, int limit, FontRenderContext frc)
    {
        LineMetrics metrics = new CanvasLineMetrics(this, limit - beginIndex);
        return new Rectangle2D.Float(0, -metrics.getAscent(), (float) getWidth(str, beginIndex, limit), metrics.getHeight());
    }

    public Rectangle2D getStringBounds(char[] chars, int beginIndex, int limit, FontRenderContext frc)
    {
        return getStringBounds(new String(chars, beginIndex, limit - beginIndex), frc);
    }

    public Rectangle2D getStringBounds(CharacterIterator ci, int beginIndex, int limit, FontRenderContext frc)
    {
        return getStringBounds(new String(read(ci, beginIndex, limit)), frc);
    }

    public Rectangle2D getMaxCharBounds(FontRenderContext frc)
    {
        LineMetrics metrics = new CanvasLineMetrics(this, 1);
        return new Rectangle2D.Float(0, -metrics.getAscent(), (float) getWidth("W", 0, 1), metrics.getHeight());
    }

    private static char[] read(CharacterIterator ci, int start, int limit)
    {
        char[] result = new char[limit - start];
        ci.setIndex(start);
        for (int i = 0; i < result.length; i++)
        {
            result[i] = ci.current();
            ci.next();
        }
        return result;
    }

    public GlyphVector createGlyphVector(FontRenderContext frc, String str)
    {
        return new CanvasGlyphVector(this, frc, str);
    }

    public GlyphVector createGlyphVector(FontRenderContext frc, char[] chars)
    {
        return new CanvasGlyphVector(this, frc, new String(chars));
    }

    public GlyphVector createGlyphVector(FontRenderContext frc, CharacterIterator ci)
    {
        return new CanvasGlyphVector(this, frc, new String(read(ci, ci.getBeginIndex(), ci.getEndIndex())));
    }

    public GlyphVector createGlyphVector(FontRenderContext frc, int[] glyphCodes)
    {
        throw new UnsupportedOperationException("Glyph codes");
    }

    public GlyphVector layoutGlyphVector(FontRenderContext frc, char[] text, int start, int limit, int flags)
    {
        return new CanvasGlyphVector(this, frc, new String(text, start, limit - start));
    }

    private AffineTransform transform;
    /** Given by createFont, null for a font found by its name */
    private transient FontFace createdFace;
    private transient FontFace face;
    /** Underline... */
    private Map<TextAttribute, Object> extraAttributes;
}
