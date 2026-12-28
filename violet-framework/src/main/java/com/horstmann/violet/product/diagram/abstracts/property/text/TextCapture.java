/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.product.diagram.abstracts.property.text;

import java.awt.Color;
import java.awt.geom.AffineTransform;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.List;

/**
 * Records the texts of a drawing of the graph instead of drawing them, so that an export to another editor (draw.io, Visio)
 * writes them as texts of its own, which the user can still edit, rather than as the outlines of their characters. Opened by
 * {@link #begin()} on the thread drawing the graph, closed by {@link #end()}; meanwhile every
 * {@link com.horstmann.violet.product.diagram.abstracts.property.MultiLineString} drawn is recorded here and draws nothing.
 */
public final class TextCapture
{
    /**
     * A text met while drawing
     *
     * @param owner the element being drawn when the text was met (see {@link TextCapture#setOwner(Object)})
     * @param source the string drawn, the same object each time it is drawn
     * @param lines its lines of styled pieces
     * @param lineJustifications the alignment of each line, null where a line has none of its own
     * @param justification the alignment of the lines without one of their own
     * @param size the size of the pieces without one of their own
     * @param bold true if the whole text is bold
     * @param underlined true if the whole text is underlined
     * @param color the color of the pieces without one of their own
     * @param white true if the text lies upon a node filled with its border color: it is drawn white there
     * @param area the rectangle its lines are aligned in, centered vertically, in the user space of the graphics
     * @param transform from that user space to the device space of the graphics
     */
    public record CapturedText(Object owner, Object source, List<List<TextRun>> lines, List<Integer> lineJustifications,
            int justification, float size, boolean bold, boolean underlined, Color color, boolean white, Rectangle2D area,
            AffineTransform transform)
    {
    }

    private TextCapture()
    {
    }

    /**
     * Starts recording the texts drawn by the current thread
     *
     * @return the recording, to give to {@link #end()}
     */
    public static TextCapture begin()
    {
        TextCapture capture = new TextCapture();
        CURRENT.set(capture);
        return capture;
    }

    /**
     * Stops recording the texts drawn by the current thread
     */
    public static void end()
    {
        CURRENT.remove();
    }

    /**
     * @return true while the texts drawn by the current thread are recorded instead of drawn
     */
    public static boolean isCapturing()
    {
        return CURRENT.get() != null;
    }

    /**
     * Records a text drawn by the current thread, if it is recording
     */
    public static void add(Object source, List<List<TextRun>> lines, List<Integer> lineJustifications, int justification,
            float size, boolean bold, boolean underlined, Color color, boolean white, Rectangle2D area, AffineTransform transform)
    {
        TextCapture capture = CURRENT.get();
        if (capture == null)
        {
            return;
        }
        capture.texts.add(new CapturedText(capture.owner, source, lines, lineJustifications, justification, size, bold,
                underlined, color, white, area, transform));
    }

    /**
     * @param owner the element about to be drawn: the texts met next belong to it
     */
    public void setOwner(Object owner)
    {
        this.owner = owner;
    }

    /**
     * @return the texts recorded, in drawing order
     */
    public List<CapturedText> getTexts()
    {
        return this.texts;
    }

    private static final ThreadLocal<TextCapture> CURRENT = new ThreadLocal<TextCapture>();

    private final List<CapturedText> texts = new ArrayList<CapturedText>();
    private Object owner;
}
