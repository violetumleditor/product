package com.horstmann.violet.product.diagram.floorplan.building;

import java.util.ArrayList;
import java.util.List;

/**
 * A side of the outline of a roof: a slope rises from it, or the wall rises up to the roof along it (a gable)
 *
 * @param isSloping true for a slope
 * @param pitch of the slope, in percent
 * @param overhang how far the roof goes beyond the wall, in cm
 * @param start height above the floor of the level its slope starts at, in cm; null for the one of the whole roof
 */
public record RoofSide(boolean isSloping, int pitch, int overhang, Integer start)
{
    public RoofSide withSloping(boolean newValue)
    {
        return new RoofSide(newValue, this.pitch, this.overhang, this.start);
    }

    public RoofSide withPitch(int newValue)
    {
        return new RoofSide(this.isSloping, Math.max(0, Math.min(MAX_PITCH, newValue)), this.overhang, this.start);
    }

    public RoofSide withOverhang(int newValue)
    {
        return new RoofSide(this.isSloping, this.pitch, Math.max(0, Math.min(MAX_OVERHANG, newValue)), this.start);
    }

    public RoofSide withStart(Integer newValue)
    {
        return new RoofSide(this.isSloping, this.pitch, this.overhang, newValue == null ? null : Math.max(0, newValue));
    }

    /**
     * @return the sides as written in a file: "s:30:50" for a slope, "g:30:20" for a gable, "s:30:50:120" starting at 120 cm
     */
    static String format(List<RoofSide> sides)
    {
        StringBuilder text = new StringBuilder();
        for (RoofSide aSide : sides)
        {
            text.append(text.length() == 0 ? "" : " ").append(aSide.isSloping ? "s" : "g").append(':').append(aSide.pitch)
                    .append(':').append(aSide.overhang).append(aSide.start == null ? "" : ":" + aSide.start);
        }
        return text.toString();
    }

    /**
     * @return the sides written by {@link #format(List)}
     */
    static List<RoofSide> parse(String text)
    {
        List<RoofSide> sides = new ArrayList<RoofSide>();
        if (text == null || text.isBlank())
        {
            return sides;
        }
        for (String aSide : text.trim().split("\\s+"))
        {
            String[] values = aSide.split(":");
            sides.add(new RoofSide(!"g".equals(values[0]), values.length > 1 ? Integer.parseInt(values[1]) : DEFAULT_PITCH,
                    values.length > 2 ? Integer.parseInt(values[2]) : DEFAULT_OVERHANG,
                    values.length > 3 ? Integer.valueOf(values[3]) : null));
        }
        return sides;
    }

    static final int DEFAULT_PITCH = 100;

    static final int DEFAULT_OVERHANG = 0;

    static final int MAX_PITCH = 400;

    static final int MAX_OVERHANG = 300;
}
