package com.horstmann.violet.application.ai;

import java.awt.BasicStroke;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D;

import javax.swing.JComponent;

/**
 * The skill in the artificial intelligence dialog, as a card: a rounded white panel with a soft shadow, headed by its name and
 * a badge telling what sets it apart, in the teal of the common tools.
 */
class SkillCard extends ColumnPanel
{
    static final int NOMINAL_WIDTH = 460;

    private static final int ARC = 18;

    SkillCard(String title, String badge)
    {
        super(12, new Insets(18, 20, 20, 20), NOMINAL_WIDTH);
        add(new Title(title, badge));
    }

    @Override
    protected void paintComponent(Graphics graphics)
    {
        AiPalette p = AiPalette.current();
        Graphics2D g2 = (Graphics2D) graphics.create();
        try
        {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            double w = getWidth();
            double h = getHeight();
            for (int i = 3; i >= 1; i--)
            {
                g2.setColor(AiPalette.alpha(p.shadow, 0.45 / i));
                g2.fill(new RoundRectangle2D.Double(1, 1 + i, w - 2, h - 2 - i, ARC + i, ARC + i));
            }
            RoundRectangle2D card = new RoundRectangle2D.Double(1, 1, w - 2, h - 4, ARC, ARC);
            g2.setColor(p.card);
            g2.fill(card);
            g2.setStroke(new BasicStroke(1f));
            g2.setColor(p.cardBorder);
            g2.draw(card);
        }
        finally
        {
            g2.dispose();
        }
    }

    /**
     * The name in bold, the badge as a pill: beside the name when there is room, else below it
     */
    private class Title extends JComponent implements HeightForWidth
    {
        private static final int ONE_LINE = 32;

        private final String title;

        private final String badge;

        Title(String title, String badge)
        {
            this.title = title;
            this.badge = badge;
        }

        private Font getTitleFont()
        {
            return AiPalette.font(Font.BOLD, 17f);
        }

        private Font getBadgeFont()
        {
            return AiPalette.font(Font.BOLD, 11f);
        }

        private int getBadgeWidth()
        {
            return getFontMetrics(getBadgeFont()).stringWidth(this.badge) + 20;
        }

        private boolean isBadgeBeside(int width)
        {
            int titleWidth = getFontMetrics(getTitleFont()).stringWidth(this.title);
            return titleWidth + 10 + getBadgeWidth() <= width;
        }

        @Override
        public int getHeightForWidth(int width)
        {
            return isBadgeBeside(width) ? ONE_LINE : ONE_LINE + 26;
        }

        @Override
        public Dimension getPreferredSize()
        {
            int width = getWidth() > 0 ? getWidth() : NOMINAL_WIDTH - 40;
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
                g2.setFont(getTitleFont());
                FontMetrics titleMetrics = g2.getFontMetrics();
                float baseline = (ONE_LINE + titleMetrics.getAscent() - titleMetrics.getDescent()) / 2f;
                g2.setColor(p.text);
                g2.drawString(this.title, 0, baseline);

                double badgeX;
                double badgeY;
                if (isBadgeBeside(getWidth()))
                {
                    badgeX = titleMetrics.stringWidth(this.title) + 10;
                    badgeY = (ONE_LINE - 22) / 2.0;
                }
                else
                {
                    badgeX = 0;
                    badgeY = ONE_LINE + 2;
                }
                int badgeWidth = getBadgeWidth();
                g2.setColor(AiPalette.alpha(p.common, p.isDark ? 0.24 : 0.12));
                g2.fill(new RoundRectangle2D.Double(badgeX, badgeY, badgeWidth, 22, 22, 22));
                g2.setColor(p.common);
                g2.setFont(getBadgeFont());
                FontMetrics badgeMetrics = g2.getFontMetrics();
                g2.drawString(this.badge, (float) (badgeX + 10),
                        (float) (badgeY + (22 + badgeMetrics.getAscent() - badgeMetrics.getDescent()) / 2.0));
            }
            finally
            {
                g2.dispose();
            }
        }
    }
}
