/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.application.ai;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.font.FontRenderContext;
import java.awt.font.LineBreakMeasurer;
import java.awt.font.TextAttribute;
import java.awt.font.TextLayout;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.text.AttributedString;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import javax.swing.JComponent;

/**
 * A text wrapped on the width it is given, its {@code **bold**} parts in bold, its lines ({@code \n}) kept, optionally after a
 * check mark (a point of a list). Its color is a tone of the current theme, read when painting.
 */
class WrappedText extends JComponent implements HeightForWidth
{
    /** Color of the text */
    enum Tone
    {
        TEXT, MUTED, ERROR, SUCCESS
    }

    /** What goes before the text */
    enum Mark
    {
        NONE, COMMON, ACCENT
    }

    private static final Pattern BOLD = Pattern.compile("\\*\\*(.+?)\\*\\*");

    private static final FontRenderContext FRC = new FontRenderContext(null, true, true);

    private static final int MARK_ROOM = 26;

    private String text;

    private final int style;

    private final float size;

    private Tone tone;

    private final Mark mark;

    WrappedText(String text, int style, float size, Tone tone, Mark mark)
    {
        this.text = text;
        this.style = style;
        this.size = size;
        this.tone = tone;
        this.mark = mark;
    }

    WrappedText(String text, int style, float size, Tone tone)
    {
        this(text, style, size, tone, Mark.NONE);
    }

    void setText(String text, Tone tone)
    {
        this.text = text;
        this.tone = tone;
        revalidate();
        repaint();
    }

    @Override
    public int getHeightForWidth(int width)
    {
        int height = 0;
        for (TextLayout line : getLines(width))
        {
            height += getLineHeight(line);
        }
        return height;
    }

    @Override
    public Dimension getPreferredSize()
    {
        int width = getWidth() > 0 ? getWidth() : 300;
        return new Dimension(width, getHeightForWidth(width));
    }

    @Override
    protected void paintComponent(Graphics graphics)
    {
        AiPalette p = AiPalette.current();
        Graphics2D g2 = (Graphics2D) graphics.create();
        try
        {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
            List<TextLayout> lines = getLines(getWidth());
            if (this.mark != Mark.NONE && !lines.isEmpty())
            {
                double firstHeight = getLineHeight(lines.get(0));
                paintMark(g2, p, firstHeight / 2);
            }
            g2.setColor(getColor(p));
            float y = 0;
            int x = this.mark == Mark.NONE ? 0 : MARK_ROOM;
            for (TextLayout line : lines)
            {
                float lineHeight = getLineHeight(line);
                float baseline = y + (lineHeight - line.getAscent() - line.getDescent()) / 2 + line.getAscent();
                line.draw(g2, x, baseline);
                y += lineHeight;
            }
        }
        finally
        {
            g2.dispose();
        }
    }

    private void paintMark(Graphics2D g2, AiPalette p, double centerY)
    {
        Color color = this.mark == Mark.COMMON ? p.common : p.accent;
        double radius = 8.5;
        g2.setColor(AiPalette.alpha(color, p.isDark ? 0.22 : 0.13));
        g2.fill(new Ellipse2D.Double(1, centerY - radius, 2 * radius, 2 * radius));
        Path2D check = new Path2D.Double();
        check.moveTo(1 + radius - 4, centerY + 0.2);
        check.lineTo(1 + radius - 1.2, centerY + 3);
        check.lineTo(1 + radius + 4, centerY - 3);
        g2.setColor(color);
        g2.setStroke(new BasicStroke(1.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.draw(check);
    }

    private Color getColor(AiPalette p)
    {
        switch (this.tone)
        {
        case MUTED:
            return p.textMuted;
        case ERROR:
            return p.error;
        case SUCCESS:
            return p.success;
        default:
            return p.text;
        }
    }

    private float getLineHeight(TextLayout line)
    {
        return Math.round(this.size * 1.5f);
    }

    /**
     * @return the lines of the text at this width
     */
    private List<TextLayout> getLines(int width)
    {
        List<TextLayout> lines = new ArrayList<>();
        float wrappingWidth = Math.max(40, width - (this.mark == Mark.NONE ? 0 : MARK_ROOM));
        Font plain = AiPalette.font(this.style, this.size);
        Font bold = AiPalette.font(Font.BOLD, this.size);
        for (String paragraph : this.text.split("\n", -1))
        {
            StringBuilder shown = new StringBuilder();
            List<int[]> boldRanges = new ArrayList<>();
            Matcher matcher = BOLD.matcher(paragraph);
            int last = 0;
            while (matcher.find())
            {
                shown.append(paragraph, last, matcher.start());
                int start = shown.length();
                shown.append(matcher.group(1));
                boldRanges.add(new int[] { start, shown.length() });
                last = matcher.end();
            }
            shown.append(paragraph.substring(last));
            if (shown.length() == 0)
            {
                // An empty line keeps its height
                lines.add(new TextLayout(" ", plain, FRC));
                continue;
            }
            AttributedString attributed = new AttributedString(shown.toString());
            attributed.addAttribute(TextAttribute.FONT, plain);
            for (int[] range : boldRanges)
            {
                attributed.addAttribute(TextAttribute.FONT, bold, range[0], range[1]);
            }
            LineBreakMeasurer measurer = new LineBreakMeasurer(attributed.getIterator(), FRC);
            while (measurer.getPosition() < shown.length())
            {
                lines.add(measurer.nextLayout(wrappingWidth));
            }
        }
        return lines;
    }
}
