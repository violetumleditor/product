package com.horstmann.violet.product.diagram.floorplan.building;

import java.awt.Color;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Writes a volume as the page of a saved file draws it, turned by its reader: the faces sorted in their tree, their colors already
 * lit, their lines; in centimeters, as JSON (read by {@code drawModel} in the template of the page)
 */
class VolumeWriter
{
    VolumeWriter()
    {
        this.out.append('{');
    }

    VolumeWriter number(String name, double value)
    {
        key(name).append(format(value));
        return this;
    }

    VolumeWriter text(String name, String value)
    {
        key(name).append('"').append(value).append('"');
        return this;
    }

    VolumeWriter numbers(String name, double... values)
    {
        key(name).append('[');
        for (int i = 0; i < values.length; i++)
        {
            this.out.append(i == 0 ? "" : ",").append(format(values[i]));
        }
        this.out.append(']');
        return this;
    }

    VolumeWriter points(String name, List<double[]> points)
    {
        key(name);
        writePoints(points);
        return this;
    }

    VolumeWriter open(String name)
    {
        key(name).append('{');
        return this;
    }

    VolumeWriter openItem()
    {
        separate().append('{');
        return this;
    }

    VolumeWriter openList(String name)
    {
        key(name).append('[');
        return this;
    }

    VolumeWriter item(List<double[]> points)
    {
        separate();
        writePoints(points);
        return this;
    }

    VolumeWriter close()
    {
        this.out.append('}');
        return this;
    }

    VolumeWriter closeList()
    {
        this.out.append(']');
        return this;
    }

    /**
     * Writes the faces of a part of the building, null for none
     */
    VolumeWriter tree(String name, VolumeTree tree, Lighting lighting)
    {
        if (tree != null)
        {
            open(name);
            double[] n = tree.getNormal();
            key("n").append('[').append(formatExactly(n[0])).append(',').append(formatExactly(n[1])).append(',').append(formatExactly(n[2]))
                    .append(']');
            openList("f");
            for (VolumeFace aFace : tree.getFaces())
            {
                double[] m = aFace.getNormal();
                openItem();
                face(aFace, lighting);
                number("s", n[0] * m[0] + n[1] * m[1] + n[2] * m[2] > 0 ? 1 : -1);
                close();
            }
            closeList();
            tree("a", tree.getFront(), lighting);
            tree("b", tree.getBack(), lighting);
            close();
        }
        return this;
    }

    private void face(VolumeFace face, Lighting lighting)
    {
        points("p", face.getPoints());
        StringBuilder sides = new StringBuilder();
        for (int i = 0; i < face.getPoints().size(); i++)
        {
            sides.append(face.isOutlined(i) ? '1' : '0');
        }
        text("o", sides.toString());
        number("c", getColor(lighting.light(face.getColor(), face.getNormal())));
        List<double[][]> tiles = face.getCovering() == null ? List.of() : face.getTiles(face.getCovering().getDetail(TILES_SCALE));
        if (!tiles.isEmpty())
        {
            key("t").append('[');
            for (int i = 0; i < tiles.size(); i++)
            {
                this.out.append(i == 0 ? "" : ",");
                writeCoordinates(tiles.get(i)[0]);
                this.out.append(',');
                writeCoordinates(tiles.get(i)[1]);
            }
            this.out.append(']');
            number("l", getColor(lighting.light(face.getCovering().getLineColor(), face.getNormal())));
        }
        faces("k", face.getDecals(), lighting);
        // What is seen through a hole
        faces("i", face.getInside(), lighting);
    }

    private void faces(String name, List<VolumeFace> faces, Lighting lighting)
    {
        if (!faces.isEmpty())
        {
            openList(name);
            for (VolumeFace aFace : faces)
            {
                openItem();
                face(aFace, lighting);
                double[] n = aFace.getNormal();
                if ("i".equals(name))
                {
                    key("n").append('[').append(formatExactly(n[0])).append(',').append(formatExactly(n[1])).append(',')
                            .append(formatExactly(n[2])).append(']');
                }
                close();
            }
            closeList();
        }
    }

    /**
     * How the sun changes a color on a face
     */
    interface Lighting
    {
        Color light(Color color, double[] normal);
    }

    private int getColor(Color color)
    {
        return this.colors.computeIfAbsent(toCss(color), aColor -> this.colors.size());
    }

    static String toCss(Color color)
    {
        return color.getAlpha() == 255 ? String.format("#%06x", color.getRGB() & 0xFFFFFF)
                : "rgba(" + color.getRed() + "," + color.getGreen() + "," + color.getBlue() + "," + Math.round(color.getAlpha() / 2.55) / 100.0 + ")";
    }

    /**
     * @return the whole text, once everything is written
     */
    String finish()
    {
        openList("colors");
        this.colors.keySet().forEach(aColor -> separate().append('"').append(aColor).append('"'));
        closeList();
        close();
        return this.out.toString();
    }

    private void writePoints(List<double[]> points)
    {
        this.out.append('[');
        for (int i = 0; i < points.size(); i++)
        {
            this.out.append(i == 0 ? "" : ",");
            writeCoordinates(points.get(i));
        }
        this.out.append(']');
    }

    private void writeCoordinates(double[] p)
    {
        this.out.append(format(p[0])).append(',').append(format(p[1])).append(',').append(format(p[2]));
    }

    private StringBuilder key(String name)
    {
        return separate().append('"').append(name).append("\":");
    }

    private StringBuilder separate()
    {
        char last = this.out.charAt(this.out.length() - 1);
        return last == '{' || last == '[' ? this.out : this.out.append(',');
    }

    /**
     * To the millimeter
     */
    private String format(double value)
    {
        long tenths = Math.round(value * 10);
        return tenths % 10 == 0 ? Long.toString(tenths / 10) : Double.toString(tenths / 10.0);
    }

    private String formatExactly(double value)
    {
        return Double.toString(Math.round(value * 1e5) / 1e5);
    }

    private final StringBuilder out = new StringBuilder();

    private final Map<String, Integer> colors = new LinkedHashMap<String, Integer>();

    /** The size the tiles are drawn for: the building seen whole */
    private static final double TILES_SCALE = 0.5;
}
