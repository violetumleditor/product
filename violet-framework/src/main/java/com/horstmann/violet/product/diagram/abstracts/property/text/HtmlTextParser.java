package com.horstmann.violet.product.diagram.abstracts.property.text;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.horstmann.violet.framework.graphics.Color;
import com.horstmann.violet.product.diagram.abstracts.property.MultiLineString;

/**
 * Reads the HTML of a {@link MultiLineString} as lines of styled text. It knows the few tags this HTML is made of, written by
 * {@link MultiLineString} itself or by the text pane of its editor: line breaks, paragraphs, bold, italic, underline, font,
 * size and color. The style of the first block (alignment, default size, underline) is the one of the whole text; another
 * block may have an alignment of its own. A parser reads one text.
 */
public class HtmlTextParser
{
    /**
     * @param html the text of a multiline string
     * @return its lines, each as pieces of text of one style; an empty list for an empty line
     */
    public List<List<TextRun>> parse(String html)
    {
        int position = 0;
        while (position < html.length())
        {
            int tagStart = html.indexOf('<', position);
            if (tagStart < 0)
            {
                addText(html.substring(position));
                break;
            }
            addText(html.substring(position, tagStart));
            if (html.startsWith("<!--", tagStart))
            {
                int commentEnd = html.indexOf("-->", tagStart);
                position = commentEnd < 0 ? html.length() : commentEnd + 3;
                continue;
            }
            int tagEnd = html.indexOf('>', tagStart);
            Matcher tag = tagEnd < 0 ? null : TAG.matcher(html.substring(tagStart + 1, tagEnd));
            if (tag == null || !tag.matches())
            {
                // A lone "<" is a character like another
                addText("<");
                position = tagStart + 1;
                continue;
            }
            handleTag(tag.group(2).toLowerCase(), !tag.group(1).isEmpty(), tag.group(3));
            position = tagEnd + 1;
        }
        if (!getCurrentLine().isEmpty())
        {
            endLine();
        }
        return getLines();
    }

    /**
     * @return the alignment of the text read, one of {@link MultiLineString.Justification}, null if the text doesn't tell it
     */
    public Integer getJustification()
    {
        // The body only tells the style of a text without any paragraph yet
        return this.justification != null ? this.justification : this.bodyJustification;
    }

    /**
     * @return the alignment of each line read, one of {@link MultiLineString.Justification}, null for a line that doesn't tell it
     */
    public List<Integer> getLineJustifications()
    {
        if (this.lineJustifications == null)
        {
            this.lineJustifications = new ArrayList<Integer>();
        }
        return this.lineJustifications;
    }

    /**
     * @return the default font size of the text read, null if the text doesn't tell it
     */
    public Float getDefaultSize()
    {
        return this.defaultSize != null ? this.defaultSize : this.bodyDefaultSize;
    }

    /**
     * @return true if the text read tells it is underlined as a whole
     */
    public boolean isUnderlined()
    {
        return this.isUnderlined || this.isBodyUnderlined;
    }

    /**
     * @return true if the text read tells it is bold as a whole
     */
    public boolean isBold()
    {
        return this.isBold || this.isBodyBold;
    }

    private void handleTag(String name, boolean isClosing, String attributes)
    {
        if (HIDDEN_TAGS.contains(name))
        {
            this.hiddenDepth = Math.max(0, this.hiddenDepth + (isClosing ? -1 : 1));
            return;
        }
        if (this.hiddenDepth > 0)
        {
            return;
        }
        if ("body".equals(name))
        {
            if (!isClosing)
            {
                this.bodyJustification = readAlignment(attributes);
                this.bodyDefaultSize = readDefaultSize(attributes);
                this.isBodyUnderlined = readUnderline(attributes);
                this.isBodyBold = readBold(attributes);
            }
        }
        else if ("br".equals(name))
        {
            endLine();
        }
        else if (BLOCK_TAGS.contains(name))
        {
            if (isClosing)
            {
                closeBlock();
            }
            else
            {
                readBlockStyle(attributes);
                openBlock(readAlignment(attributes));
            }
        }
        else if (isClosing)
        {
            closeStyle(name);
        }
        else if (!attributes.endsWith("/"))
        {
            getOpenTags().push(new OpenTag(name, readStyle(name, attributes)));
        }
    }

    /**
     * Keeps the style of the text as a whole, which {@link MultiLineString} writes on its first block: alignment, default
     * font size, underline. The first block that tells one of them wins.
     *
     * @param attributes of an opening block tag
     */
    private void readBlockStyle(String attributes)
    {
        if (this.justification == null)
        {
            this.justification = readAlignment(attributes);
        }
        if (this.defaultSize == null)
        {
            this.defaultSize = readDefaultSize(attributes);
        }
        this.isUnderlined = this.isUnderlined || readUnderline(attributes);
        this.isBold = this.isBold || readBold(attributes);
    }

    /**
     * @param attributes of an opening tag
     * @return true if their style makes the text bold
     */
    private boolean readBold(String attributes)
    {
        String css = readValue(STYLE_ATTRIBUTE, attributes);
        String weight = css == null ? null : readValue(CSS_FONT_WEIGHT, css);
        return weight != null && isBoldWeight(weight);
    }

    /**
     * @param weight a CSS font weight
     * @return true if it is bold
     */
    private boolean isBoldWeight(String weight)
    {
        return weight.trim().matches("(?i)bold(er)?|[6-9]00");
    }

    /**
     * @param attributes of an opening tag
     * @return the font size their style gives, null if none
     */
    private Float readDefaultSize(String attributes)
    {
        String css = readValue(STYLE_ATTRIBUTE, attributes);
        if (css == null)
        {
            return null;
        }
        float size = readCssSize(TextStyle.PLAIN, readValue(CSS_FONT_SIZE, css)).size();
        return size > 0 ? size : null;
    }

    /**
     * @param attributes of an opening tag
     * @return true if their style underlines the text
     */
    private boolean readUnderline(String attributes)
    {
        String css = readValue(STYLE_ATTRIBUTE, attributes);
        String decoration = css == null ? null : readValue(CSS_TEXT_DECORATION, css);
        return decoration != null && decoration.toLowerCase().contains("underline");
    }

    /**
     * @param attributes of an opening tag
     * @return the alignment they give, one of {@link MultiLineString.Justification}, null if none
     */
    private Integer readAlignment(String attributes)
    {
        String css = readValue(STYLE_ATTRIBUTE, attributes);
        String alignment = css == null ? null : readValue(CSS_TEXT_ALIGN, css);
        if (alignment == null)
        {
            alignment = readValue(ALIGN_ATTRIBUTE, attributes);
        }
        if ("left".equalsIgnoreCase(alignment))
        {
            return MultiLineString.Justification.LEFT;
        }
        if ("center".equalsIgnoreCase(alignment))
        {
            return MultiLineString.Justification.CENTER;
        }
        if ("right".equalsIgnoreCase(alignment))
        {
            return MultiLineString.Justification.RIGHT;
        }
        return null;
    }

    /**
     * @param alignment of the block, null to take the one of the block around it
     */
    private void openBlock(Integer alignment)
    {
        if (!getCurrentLine().isEmpty())
        {
            endLine();
        }
        this.pendingSpace = false;
        getOpenBlocks().push(new OpenBlock(getLines().size(), alignment != null ? alignment : getBlockJustification()));
    }

    /**
     * Ends the line of the block. An empty block is an empty line, as the text pane writes one paragraph per line.
     */
    private void closeBlock()
    {
        OpenBlock block = getOpenBlocks().peek();
        boolean isEmptyBlock = block != null && block.start() == getLines().size();
        if (!getCurrentLine().isEmpty() || isEmptyBlock)
        {
            endLine();
        }
        getOpenBlocks().poll();
        this.pendingSpace = false;
    }

    private void endLine()
    {
        getLines().add(getCurrentLine());
        getLineJustifications().add(getBlockJustification());
        this.currentLine = null;
        this.pendingSpace = false;
    }

    /**
     * @return the alignment of the block being read, null if it doesn't tell it
     */
    private Integer getBlockJustification()
    {
        OpenBlock block = getOpenBlocks().peek();
        return block == null ? null : block.justification();
    }

    private void closeStyle(String name)
    {
        for (OpenTag openTag : getOpenTags())
        {
            if (openTag.name().equals(name))
            {
                Iterator<OpenTag> tags = getOpenTags().iterator();
                while (tags.next() != openTag)
                {
                    tags.remove();
                }
                tags.remove();
                return;
            }
        }
    }

    private TextStyle getCurrentStyle()
    {
        OpenTag innerTag = getOpenTags().peek();
        return innerTag == null ? TextStyle.PLAIN : innerTag.style();
    }

    /**
     * @param name of an opening tag
     * @param attributes of this tag
     * @return the style of the text inside this tag
     */
    private TextStyle readStyle(String name, String attributes)
    {
        TextStyle style = getCurrentStyle();
        switch (name)
        {
        case "b":
        case "strong":
            style = style.withBold(true);
            break;
        case "i":
        case "em":
            style = style.withItalic(true);
            break;
        case "u":
            style = style.withUnderlined(true);
            break;
        case "font":
            style = readColor(style, readValue(COLOR_ATTRIBUTE, attributes));
            style = readFont(style, readValue(FACE_ATTRIBUTE, attributes));
            style = readFontTagSize(style, readValue(SIZE_ATTRIBUTE, attributes));
            break;
        default:
            break;
        }
        String css = readValue(STYLE_ATTRIBUTE, attributes);
        if (css == null)
        {
            return style;
        }
        style = readColor(style, readValue(CSS_COLOR, css));
        style = readFont(style, readValue(CSS_FONT_FAMILY, css));
        style = readCssSize(style, readValue(CSS_FONT_SIZE, css));
        String weight = readValue(CSS_FONT_WEIGHT, css);
        if (weight != null)
        {
            style = style.withBold(isBoldWeight(weight));
        }
        String slant = readValue(CSS_FONT_STYLE, css);
        if (slant != null)
        {
            style = style.withItalic(slant.matches("(?i)italic|oblique"));
        }
        return style;
    }

    /**
     * @param pattern of an attribute or of a CSS declaration, its value in the first group that matches
     * @param source the attributes of a tag, or its CSS
     * @return the value, null if absent
     */
    private String readValue(Pattern pattern, String source)
    {
        Matcher matcher = pattern.matcher(source);
        if (!matcher.find())
        {
            return null;
        }
        for (int i = 1; i <= matcher.groupCount(); i++)
        {
            if (matcher.group(i) != null)
            {
                return matcher.group(i).trim();
            }
        }
        return null;
    }

    private TextStyle readColor(TextStyle style, String value)
    {
        Color color = value == null ? null : parseColor(value);
        return color == null ? style : style.withColor(color);
    }

    private Color parseColor(String source)
    {
        String value = source.trim().toLowerCase();
        if (value.startsWith("#"))
        {
            return parseHexColor(value.substring(1));
        }
        if (value.startsWith("rgb(") && value.endsWith(")"))
        {
            return parseRgbColor(value.substring(4, value.length() - 1), false);
        }
        if (value.startsWith("rgba(") && value.endsWith(")"))
        {
            return parseRgbColor(value.substring(5, value.length() - 1), true);
        }
        return NAMED_COLORS.get(value);
    }

    private Color parseHexColor(String hex)
    {
        try
        {
            if (hex.length() == 3)
            {
                int red = Integer.parseInt(hex.substring(0, 1) + hex.substring(0, 1), 16);
                int green = Integer.parseInt(hex.substring(1, 2) + hex.substring(1, 2), 16);
                int blue = Integer.parseInt(hex.substring(2, 3) + hex.substring(2, 3), 16);
                return new Color(red, green, blue);
            }
            if (hex.length() == 6)
            {
                int red = Integer.parseInt(hex.substring(0, 2), 16);
                int green = Integer.parseInt(hex.substring(2, 4), 16);
                int blue = Integer.parseInt(hex.substring(4, 6), 16);
                return new Color(red, green, blue);
            }
        }
        catch (NumberFormatException ignored)
        {
        }
        return null;
    }

    private Color parseRgbColor(String csv, boolean withAlpha)
    {
        String[] parts = csv.split(",");
        if (parts.length != (withAlpha ? 4 : 3))
        {
            return null;
        }
        try
        {
            int red = parseRgbComponent(parts[0]);
            int green = parseRgbComponent(parts[1]);
            int blue = parseRgbComponent(parts[2]);
            int alpha = 255;
            if (withAlpha)
            {
                double a = Double.parseDouble(parts[3].trim());
                alpha = (int) Math.round(Math.max(0, Math.min(1, a)) * 255);
            }
            return new Color(red, green, blue, alpha);
        }
        catch (NumberFormatException ignored)
        {
            return null;
        }
    }

    private int parseRgbComponent(String part)
    {
        String value = part.trim();
        if (value.endsWith("%"))
        {
            double percentage = Double.parseDouble(value.substring(0, value.length() - 1).trim());
            return clamp((int) Math.round(percentage * 2.55));
        }
        return clamp((int) Math.round(Double.parseDouble(value)));
    }

    private int clamp(int value)
    {
        return Math.max(0, Math.min(255, value));
    }

    /**
     * @param style to complete
     * @param families font families
     * @return the style with their font, unchanged if none of them is bundled
     */
    private TextStyle readFont(TextStyle style, String families)
    {
        DiagramFont font = DiagramFont.fromFamilies(families);
        return font == null ? style : style.withFont(font);
    }

    /**
     * @param style to complete
     * @param value of the size attribute of a font tag: one of the 7 HTML sizes, relative to the size 3 when signed
     * @return the style with this size
     */
    private TextStyle readFontTagSize(TextStyle style, String value)
    {
        if (value == null || !value.matches("[+-]?\\d{1,3}"))
        {
            return style;
        }
        boolean isRelative = value.startsWith("+") || value.startsWith("-");
        int index = Integer.parseInt(value.replace("+", "")) + (isRelative ? 3 : 0);
        return style.withSize(HTML_FONT_SIZES[Math.max(1, Math.min(HTML_FONT_SIZES.length, index)) - 1]);
    }

    /**
     * @param style to complete
     * @param value of a font-size declaration, in points or in pixels
     * @return the style with this size
     */
    private TextStyle readCssSize(TextStyle style, String value)
    {
        Matcher size = value == null ? null : CSS_LENGTH.matcher(value);
        if (size == null || !size.matches())
        {
            return style;
        }
        float number = Float.parseFloat(size.group(1));
        // The texts were drawn by Swing so far, where a pixel is 1.3 point
        return style.withSize("px".equalsIgnoreCase(size.group(2)) ? number * 1.3f : number);
    }

    /**
     * Adds the text found between two tags to the current line. The line breaks of the HTML source, with the indentation that
     * follows them, count as one space inside a line and as nothing at its ends. Other spaces are all kept, as typed. The
     * indentation may come after a tag that follows the line break (the text pane writes "&lt;font&gt;\n&lt;/font&gt;    &lt;/p&gt;"):
     * kept, these spaces would widen the line and shift it when centered.
     */
    private void addText(String source)
    {
        if (this.hiddenDepth > 0 || source.isEmpty())
        {
            return;
        }
        String withoutSourceBreaks = SOURCE_LINE_BREAK.matcher(source.replace('\t', ' ')).replaceAll("\n");
        if (this.isAfterSourceLineBreak)
        {
            withoutSourceBreaks = withoutSourceBreaks.replaceFirst("^ +", "");
        }
        if (!withoutSourceBreaks.isEmpty())
        {
            this.isAfterSourceLineBreak = withoutSourceBreaks.endsWith("\n");
        }
        String text = decodeEntities(withoutSourceBreaks);
        StringBuilder characters = new StringBuilder();
        for (int i = 0; i < text.length(); i++)
        {
            char character = text.charAt(i);
            if (character == '\n')
            {
                this.pendingSpace = this.pendingSpace || characters.length() > 0 || !getCurrentLine().isEmpty();
                continue;
            }
            if (this.pendingSpace)
            {
                characters.append(' ');
                this.pendingSpace = false;
            }
            characters.append(character);
        }
        if (characters.length() == 0)
        {
            return;
        }
        List<TextRun> line = getCurrentLine();
        TextStyle style = getCurrentStyle();
        TextRun lastRun = line.isEmpty() ? null : line.get(line.size() - 1);
        if (lastRun != null && lastRun.style().equals(style))
        {
            line.set(line.size() - 1, new TextRun(lastRun.text() + characters, style));
        }
        else
        {
            line.add(new TextRun(characters.toString(), style));
        }
    }

    private String decodeEntities(String text)
    {
        if (text.indexOf('&') < 0)
        {
            return text;
        }
        Matcher entity = ENTITY.matcher(text);
        StringBuilder decoded = new StringBuilder();
        while (entity.find())
        {
            entity.appendReplacement(decoded, Matcher.quoteReplacement(decodeEntity(entity.group(), entity.group(1))));
        }
        entity.appendTail(decoded);
        return decoded.toString();
    }

    /**
     * @param entity as written, returned as is when unknown
     * @param name its name, or # and its code
     * @return the character
     */
    private String decodeEntity(String entity, String name)
    {
        switch (name)
        {
        case "amp":
            return "&";
        case "lt":
            return "<";
        case "gt":
            return ">";
        case "quot":
            return "\"";
        case "apos":
            return "'";
        case "nbsp":
            return " ";
        default:
            break;
        }
        if (!name.startsWith("#"))
        {
            return entity;
        }
        try
        {
            boolean isHexadecimal = name.startsWith("#x") || name.startsWith("#X");
            int code = isHexadecimal ? Integer.parseInt(name.substring(2), 16) : Integer.parseInt(name.substring(1));
            if (code == NO_BREAK_SPACE)
            {
                return " ";
            }
            return Character.isValidCodePoint(code) ? new String(Character.toChars(code)) : entity;
        }
        catch (NumberFormatException e)
        {
            return entity;
        }
    }

    private List<List<TextRun>> getLines()
    {
        if (this.lines == null)
        {
            this.lines = new ArrayList<List<TextRun>>();
        }
        return this.lines;
    }

    private List<TextRun> getCurrentLine()
    {
        if (this.currentLine == null)
        {
            this.currentLine = new ArrayList<TextRun>();
        }
        return this.currentLine;
    }

    private Deque<OpenTag> getOpenTags()
    {
        if (this.openTags == null)
        {
            this.openTags = new ArrayDeque<OpenTag>();
        }
        return this.openTags;
    }

    private Deque<OpenBlock> getOpenBlocks()
    {
        if (this.openBlocks == null)
        {
            this.openBlocks = new ArrayDeque<OpenBlock>();
        }
        return this.openBlocks;
    }

    /**
     * An inline tag met and not closed yet.
     *
     * @param name of the tag
     * @param style of the text inside it
     */
    private record OpenTag(String name, TextStyle style)
    {
    }

    /**
     * A block met and not closed yet.
     *
     * @param start index of its first line
     * @param justification of its lines, null if not told
     */
    private record OpenBlock(int start, Integer justification)
    {
    }

    /** Content of a tag: "/" when closing, name, attributes */
    private static final Pattern TAG = Pattern.compile("(/?)\\s*([a-zA-Z][a-zA-Z0-9]*)(.*)", Pattern.DOTALL);
    private static final Pattern COLOR_ATTRIBUTE = attribute("color");
    private static final Pattern FACE_ATTRIBUTE = attribute("face");
    private static final Pattern SIZE_ATTRIBUTE = attribute("size");
    private static final Pattern STYLE_ATTRIBUTE = attribute("style");
    private static final Pattern ALIGN_ATTRIBUTE = attribute("align");
    private static final Pattern CSS_TEXT_ALIGN = declaration("text-align");
    private static final Pattern CSS_TEXT_DECORATION = declaration("text-decoration");
    private static final Pattern CSS_COLOR = declaration("color");
    private static final Pattern CSS_FONT_FAMILY = declaration("font-family");
    private static final Pattern CSS_FONT_SIZE = declaration("font-size");
    private static final Pattern CSS_FONT_WEIGHT = declaration("font-weight");
    private static final Pattern CSS_FONT_STYLE = declaration("font-style");
    private static final Pattern CSS_LENGTH = Pattern.compile("(\\d+(?:\\.\\d+)?)\\s*(pt|px)?", Pattern.CASE_INSENSITIVE);
    private static final Pattern SOURCE_LINE_BREAK = Pattern.compile(" *[\\r\\n][ \\r\\n]*");
    private static final Pattern ENTITY = Pattern.compile("&(#[0-9]{1,7}|#[xX][0-9a-fA-F]{1,6}|[a-zA-Z]{2,8});");
    private static final int NO_BREAK_SPACE = 0xA0;

    /** Tags whose content is not part of the text */
    private static final Set<String> HIDDEN_TAGS = Set.of("head", "title", "style", "script");
    /** Tags that start on a new line and end theirs */
    private static final Set<String> BLOCK_TAGS = Set.of("p", "div", "h1", "h2", "h3", "h4", "h5", "h6", "li", "tr", "pre",
            "blockquote");
    /** The 7 sizes of the font tag, as the text pane of the editor writes them */
    private static final int[] HTML_FONT_SIZES = { 8, 10, 12, 14, 18, 24, 36 };

    private static Pattern attribute(String name)
    {
        return Pattern.compile("(?<![\\w-])" + name + "\\s*=\\s*(?:\"([^\"]*)\"|'([^']*)'|([^\\s\"']+))",
                Pattern.CASE_INSENSITIVE);
    }

    private static Pattern declaration(String name)
    {
        return Pattern.compile("(?:^|;)\\s*" + name + "\\s*:\\s*([^;]+)", Pattern.CASE_INSENSITIVE);
    }

    private List<List<TextRun>> lines;
    private List<TextRun> currentLine;
    private Deque<OpenTag> openTags;
    private Deque<OpenBlock> openBlocks;
    private List<Integer> lineJustifications;
    private Integer justification;
    private Integer bodyJustification;
    private Float defaultSize;
    private Float bodyDefaultSize;
    private boolean isUnderlined;
    private boolean isBodyUnderlined;
    private boolean isBold;
    private boolean isBodyBold;
    private boolean pendingSpace;
    /** True when the last text read ends with a line break of the HTML source: the spaces that follow are its indentation */
    private boolean isAfterSourceLineBreak;
    private int hiddenDepth;

    private static final Map<String, Color> NAMED_COLORS = Map.ofEntries(
            Map.entry("black", new Color(0, 0, 0)),
            Map.entry("silver", new Color(192, 192, 192)),
            Map.entry("gray", new Color(128, 128, 128)),
            Map.entry("white", new Color(255, 255, 255)),
            Map.entry("maroon", new Color(128, 0, 0)),
            Map.entry("red", new Color(255, 0, 0)),
            Map.entry("purple", new Color(128, 0, 128)),
            Map.entry("fuchsia", new Color(255, 0, 255)),
            Map.entry("green", new Color(0, 128, 0)),
            Map.entry("lime", new Color(0, 255, 0)),
            Map.entry("olive", new Color(128, 128, 0)),
            Map.entry("yellow", new Color(255, 255, 0)),
            Map.entry("navy", new Color(0, 0, 128)),
            Map.entry("blue", new Color(0, 0, 255)),
            Map.entry("teal", new Color(0, 128, 128)),
            Map.entry("aqua", new Color(0, 255, 255)),
            Map.entry("orange", new Color(255, 165, 0)));
}
