package com.horstmann.violet.workspace.sidebar.colortools;

import java.awt.Color;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * A background + border color pair, and the palette offered to the user.
 */
public class ColorChoice
{

    /**
     * No color of its own. Never change it: files keep the colors of their elements, and an element of these colors is one
     * that has the default colors.
     */
    public static final ColorChoice DEFAULT = new ColorChoice(Color.WHITE, new Color(191,191,191));

    /** Background of a transparent choice: white without opacity, saved with its alpha */
    public static final Color TRANSPARENT_BACKGROUND = new Color(255, 255, 255, 0);
    // Each choice: a very light tint as background, a deep and frank border of the same hue, readable as a text color.
    // The grey keeps its border: it is the default color of the texts and the links.
    public static final ColorChoice PASTEL_GREY = new ColorChoice(new Color(241,243,246), new Color(91,91,91));
    public static final ColorChoice PASTEL_RED = new ColorChoice(new Color(252,233,231), new Color(192,57,43));
    public static final ColorChoice PASTEL_RED_ORANGE = new ColorChoice(new Color(253,237,228), new Color(222,94,52));
    public static final ColorChoice PASTEL_YELLOW_ORANGE = new ColorChoice(new Color(254,242,229), new Color(230,126,34));
    public static final ColorChoice PASTEL_YELLOW = new ColorChoice(new Color(255,248,220), new Color(204,153,0));
    public static final ColorChoice PASTEL_PEA_GREEN = new ColorChoice(new Color(243,247,227), new Color(124,158,38));
    public static final ColorChoice PASTEL_GREEN = new ColorChoice(new Color(232,245,234), new Color(46,125,50));
    public static final ColorChoice PASTEL_GREEN_CYAN = new ColorChoice(new Color(227,244,241), new Color(0,137,123));
    public static final ColorChoice PASTEL_CYAN = new ColorChoice(new Color(226,244,250), new Color(0,145,184));
    public static final ColorChoice PASTEL_CYAN_BLUE = new ColorChoice(new Color(229,240,251), new Color(41,121,190));
    public static final ColorChoice PASTEL_BLUE = new ColorChoice(new Color(233,239,250), new Color(47,85,151));
    public static final ColorChoice PASTEL_BLUE_VIOLET = new ColorChoice(new Color(237,237,250), new Color(84,84,170));
    public static final ColorChoice PASTEL_VIOLET = new ColorChoice(new Color(242,236,250), new Color(112,48,160));
    public static final ColorChoice PASTEL_VIOLET_MAGENTA = new ColorChoice(new Color(247,235,248), new Color(150,60,150));
    public static final ColorChoice PASTEL_MAGENTA = new ColorChoice(new Color(252,234,243), new Color(204,51,128));
    public static final ColorChoice PASTEL_MAGENTA_RED = new ColorChoice(new Color(252,233,237), new Color(196,60,92));
    public static final ColorChoice PASTEL_BLACK = new ColorChoice(new Color(226,228,232), new Color(0,0,0));

    /** Color choices offered in the side bar, in display order: the default one, shown as a crossed square, last */
    public static final List<ColorChoice> PALETTE = Collections.unmodifiableList(Arrays.asList(
            PASTEL_GREY,
            PASTEL_RED,
            PASTEL_RED_ORANGE,
            PASTEL_YELLOW_ORANGE,
            PASTEL_YELLOW,
            PASTEL_PEA_GREEN,
            PASTEL_GREEN,
            PASTEL_GREEN_CYAN,
            PASTEL_CYAN,
            PASTEL_CYAN_BLUE,
            PASTEL_BLUE,
            PASTEL_BLUE_VIOLET,
            PASTEL_VIOLET,
            PASTEL_VIOLET_MAGENTA,
            PASTEL_MAGENTA,
            PASTEL_MAGENTA_RED,
            PASTEL_BLACK,
            DEFAULT));

    public static final Color DEFAULT_TEXT_COLOR = PASTEL_GREY.getBorderColor();

    /** Color of the line of an edge that has none of its own: the second choice of the palette, black being too dark */
    public static final Color DEFAULT_EDGE_COLOR = PASTEL_GREY.getBorderColor();

    /**
     * Text colors offered to the user : the border colors of the palette, in the same order, but for the default choice, whose
     * place the crossed swatch of the text palette takes
     */
    public static final List<Color> TEXT_COLOR_LIST = Collections.unmodifiableList(borderColorsOf(PALETTE.subList(0, PALETTE.size() - 1)));

    private final Color backgroundColor;

    private final Color borderColor;

    public ColorChoice(Color backgroundColor, Color borderColor)
    {
        this.backgroundColor = backgroundColor;
        this.borderColor = borderColor;
    }

    public Color getBackgroundColor()
    {
        return backgroundColor;
    }

    public com.horstmann.violet.framework.graphics.Color getFrameworkBackgroundColor()
    {
        return toFrameworkColor(this.backgroundColor);
    }

    public Color getBorderColor()
    {
        return borderColor;
    }

    public com.horstmann.violet.framework.graphics.Color getFrameworkBorderColor()
    {
        return toFrameworkColor(this.borderColor);
    }

    /**
     * @return this choice with its border color only : its background is the default one
     */
    public ColorChoice withoutBackground()
    {
        return new ColorChoice(DEFAULT.getBackgroundColor(), this.borderColor);
    }

    /**
     * @return this choice with its border color only and no background at all: what lies behind the element shows through
     */
    public ColorChoice withTransparentBackground()
    {
        return new ColorChoice(TRANSPARENT_BACKGROUND, this.borderColor);
    }

    /**
     * @return true if the background lets what lies behind show through (see {@link #withTransparentBackground()})
     */
    public boolean isTransparent()
    {
        return this.backgroundColor != null && this.backgroundColor.getAlpha() == 0;
    }

    /**
     * @return this choice filled with its border color: the contrast is inverted, the default text of a node turning white
     */
    public ColorChoice filled()
    {
        return new ColorChoice(this.borderColor, this.borderColor);
    }

    /**
     * @return true if the background is the border color (see {@link #filled()})
     */
    public boolean isFilled()
    {
        return Objects.equals(this.backgroundColor, this.borderColor);
    }

    /**
     * Two choices of the same colors are the same choice
     */
    @Override
    public boolean equals(Object other)
    {
        if (!(other instanceof ColorChoice))
        {
            return false;
        }
        ColorChoice otherChoice = (ColorChoice) other;
        return Objects.equals(this.backgroundColor, otherChoice.backgroundColor)
                && Objects.equals(this.borderColor, otherChoice.borderColor);
    }

    @Override
    public int hashCode()
    {
        return Objects.hash(this.backgroundColor, this.borderColor);
    }

    private static List<Color> borderColorsOf(List<ColorChoice> choices)
    {
        List<Color> borderColors = new ArrayList<Color>();
        for (ColorChoice aChoice : choices)
        {
            borderColors.add(aChoice.getBorderColor());
        }
        return borderColors;
    }

    private static com.horstmann.violet.framework.graphics.Color toFrameworkColor(Color color)
    {
        return color == null ? null : new com.horstmann.violet.framework.graphics.Color(color.getRed(), color.getGreen(),
                color.getBlue(), color.getAlpha());
    }

}
