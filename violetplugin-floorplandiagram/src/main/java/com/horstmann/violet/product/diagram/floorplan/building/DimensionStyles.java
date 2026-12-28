package com.horstmann.violet.product.diagram.floorplan.building;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Line2D;
import java.awt.geom.Point2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Consumer;

/**
 * How the user wants each automatic dimension of a sheet to be drawn: as usual, lighter, not printed. Whatever draws one asks here for
 * its color first, naming it after the elements it measures, so that its style follows them; asked the same way without drawing, it also
 * tells which dimensions there are and where.
 */
final class DimensionStyles
{
    /**
     * @param row the line it is written on with others, null if it is alone
     * @param key names it on its sheet, after the elements it measures
     * @param from where its line starts
     * @param to where its line ends
     * @return the color it is drawn with, null if it isn't drawn
     */
    Color getInk(Graphics2D g2, String row, String key, Point2D from, Point2D to)
    {
        return getInk(g2, row, key, DimensionStyle.NORMAL, from, to, null);
    }

    /**
     * @param usual its style when nothing was chosen for it alone
     * @param room the dimension of a room it is a part of, null for the others
     */
    Color getInk(Graphics2D g2, String row, String key, DimensionStyle usual, Point2D from, Point2D to, RoomDimension room)
    {
        DimensionStyle style = key == null ? usual : this.styles.getOrDefault(key, usual);
        if (this.found != null)
        {
            this.found.add(new DrawnDimension(row, key, new Line2D.Double(from, to), style, usual, room, null));
            return null;
        }
        return style.isDrawn(g2) ? style.getColor() : null;
    }

    /**
     * @param drawing draws the dimensions, among other things
     * @return those it draws, the hidden ones included
     */
    List<DrawnDimension> find(Consumer<Graphics2D> drawing)
    {
        List<DrawnDimension> former = this.found;
        this.found = new ArrayList<DrawnDimension>();
        Graphics2D g2 = new BufferedImage(1, 1, BufferedImage.TYPE_INT_RGB).createGraphics();
        try
        {
            drawing.accept(g2);
            return this.found;
        }
        finally
        {
            this.found = former;
            g2.dispose();
        }
    }

    /**
     * Chooses the style of a dimension
     *
     * @param usual its style when nothing is chosen: not kept then
     */
    void put(String key, DimensionStyle style, DimensionStyle usual)
    {
        if (style == usual)
        {
            this.styles.remove(key);
        }
        else
        {
            this.styles.put(key, style);
        }
    }

    /**
     * @return what is saved: "key=LIGHT;key=SCREEN_ONLY", null for nothing
     */
    String toText()
    {
        StringBuilder text = new StringBuilder();
        this.styles.forEach((aKey, aStyle) -> text.append(text.length() == 0 ? "" : ";").append(aKey).append('=').append(aStyle.name()));
        return text.length() == 0 ? null : text.toString();
    }

    void readText(String text)
    {
        this.styles.clear();
        for (String anEntry : text == null ? new String[0] : text.split(";"))
        {
            int end = anEntry.lastIndexOf('=');
            for (DimensionStyle aStyle : DimensionStyle.values())
            {
                if (end > 0 && aStyle.name().equals(anEntry.substring(end + 1)))
                {
                    this.styles.put(anEntry.substring(0, end), aStyle);
                }
            }
        }
    }

    private final Map<String, DimensionStyle> styles = new TreeMap<String, DimensionStyle>();

    /** Those asked for while they are looked for, null while they are drawn */
    private List<DrawnDimension> found;
}
