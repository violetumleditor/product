/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.product.diagram.abstracts.edge;

import java.util.ArrayList;
import java.util.List;

/**
 * The path of a segmented edge whose segments were dragged by the user, as it is kept and saved: horizontal and vertical segments
 * in turn, each known by its fixed coordinate (y of a horizontal segment, x of a vertical one). The first coordinate is relative
 * to the location of the start node, the last one to the location of the end node (the first one if there is only one), so that
 * the ends follow their nodes; the others are on the graph, so that the segments between stay in place.
 * <p>
 * An end the user dropped upon the end of another edge is shared: it keeps that attachment point instead of being kept off the
 * other ends of its side (see {@link EndSeparator}).
 *
 * @param isFirstHorizontal true if the first segment is horizontal
 * @param coordinates one coordinate per segment
 * @param isStartShared true if the start shares its attachment point with another edge
 * @param isEndShared true if the end shares its attachment point with another edge
 */
public record MovedSegments(boolean isFirstHorizontal, List<Double> coordinates, boolean isStartShared, boolean isEndShared)
{

    /**
     * A path whose ends are not shared
     */
    public MovedSegments(boolean isFirstHorizontal, List<Double> coordinates)
    {
        this(isFirstHorizontal, coordinates, false, false);
    }

    /**
     * @param text as written by {@link #toText()}
     * @return the segments, or null if the text can't be read
     */
    public static MovedSegments fromText(String text)
    {
        if (text == null || text.length() < 3)
        {
            return null;
        }
        List<Double> coordinates = new ArrayList<Double>();
        boolean isStartShared = false;
        boolean isEndShared = false;
        try
        {
            String[] items = text.substring(2).split(";");
            for (int i = 0; i < items.length; i++)
            {
                String anItem = items[i];
                if (anItem.startsWith(SHARED))
                {
                    anItem = anItem.substring(SHARED.length());
                    isStartShared = isStartShared || i == 0;
                    isEndShared = isEndShared || i == items.length - 1;
                }
                coordinates.add(Double.valueOf(anItem));
            }
        }
        catch (NumberFormatException e)
        {
            return null;
        }
        return coordinates.isEmpty() ? null
                : new MovedSegments(text.startsWith(HORIZONTAL), coordinates, isStartShared, isEndShared);
    }

    /**
     * @return the text saved in the file: H or V (first segment), then the coordinates, such as "H:30.0;250.0;10.0", a shared end
     *         marked with = ("H:=30.0;250.0;10.0"; a single segment holds both ends)
     */
    public String toText()
    {
        StringBuilder text = new StringBuilder(this.isFirstHorizontal ? HORIZONTAL : VERTICAL).append(':');
        int last = this.coordinates.size() - 1;
        for (int i = 0; i <= last; i++)
        {
            boolean isShared = (i == 0 && this.isStartShared) || (i == last && this.isEndShared);
            text.append(i > 0 ? ";" : "").append(isShared ? SHARED : "").append(this.coordinates.get(i));
        }
        return text.toString();
    }

    /**
     * @return the same path, its ends shared or not
     */
    public MovedSegments withSharedEnds(boolean isStartShared, boolean isEndShared)
    {
        return new MovedSegments(this.isFirstHorizontal, this.coordinates, isStartShared, isEndShared);
    }

    /**
     * @return true if the start of the other path is at the same place as this one's
     */
    public boolean isSameStart(MovedSegments other)
    {
        return other != null && other.isFirstHorizontal == this.isFirstHorizontal
                && Math.abs(other.coordinates.get(0) - this.coordinates.get(0)) < SAME_PLACE;
    }

    /**
     * @return true if the end of the other path is at the same place as this one's
     */
    public boolean isSameEnd(MovedSegments other)
    {
        return other != null && other.isLastHorizontal() == isLastHorizontal() && other.coordinates.size() > 0
                && Math.abs(other.coordinates.get(other.coordinates.size() - 1) - this.coordinates.get(this.coordinates.size() - 1))
                        < SAME_PLACE;
    }

    private boolean isLastHorizontal()
    {
        return ((this.coordinates.size() - 1) % 2 == 0) == this.isFirstHorizontal;
    }

    private static final String HORIZONTAL = "H";

    private static final String VERTICAL = "V";

    private static final String SHARED = "=";

    private static final double SAME_PLACE = 0.01;

}
