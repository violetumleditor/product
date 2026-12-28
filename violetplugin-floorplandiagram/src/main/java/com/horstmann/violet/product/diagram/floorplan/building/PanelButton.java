package com.horstmann.violet.product.diagram.floorplan.building;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.QuadCurve2D;
import java.awt.geom.RoundRectangle2D;
import java.util.function.BiConsumer;

import javax.swing.SwingUtilities;

/**
 * A button of the panel of the building: a level of the stack, the roofs, a picture to choose, an eye...
 */
final class PanelButton extends PanelComponent
{
    /**
     * What it looks like
     */
    enum Look
    {
        /** One of the choices of a switch */
        SWITCH,
        /** Looks from the other side */
        FLIP,
        /** Exchanges a picture and the plan */
        ENLARGE,
        /** A level */
        LEVEL,
        /** The roofs */
        ROOFS,
        /** Where a level can be added */
        ADD,
        /** Shows a level in shadow */
        EYE,
        /** Opens a menu */
        MORE,
        /** Folds a card, or unfolds it */
        FOLD
    }

    /**
     * @param isOn true for the plan or the picture shown, a level in shadow
     * @param action called at a click or a right click, with this button
     */
    PanelButton(Look look, String text, String tooltip, boolean isOn, BiConsumer<PanelButton, MouseEvent> action)
    {
        this.look = look;
        this.text = text;
        this.isOn = isOn;
        setToolTipText(tooltip);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        addMouseListener(new MouseAdapter()
        {
            @Override
            public void mouseReleased(MouseEvent e)
            {
                if (PanelButton.this.contains(e.getPoint()) && (SwingUtilities.isLeftMouseButton(e) || SwingUtilities.isRightMouseButton(e)))
                {
                    action.accept(PanelButton.this, e);
                }
            }

            @Override
            public void mouseEntered(MouseEvent e)
            {
                setHovered(true);
            }

            @Override
            public void mouseExited(MouseEvent e)
            {
                setHovered(false);
            }
        });
    }

    private void setHovered(boolean newValue)
    {
        this.isHovered = newValue;
        repaint();
    }

    Look getLook()
    {
        return this.look;
    }

    String getText()
    {
        return this.text;
    }

    boolean isOn()
    {
        return this.isOn;
    }

    /**
     * Shows a small text below its name
     */
    void setDetail(String newValue)
    {
        this.detail = newValue;
    }

    /**
     * @param newValue a small button at the right end of this one
     */
    void setSideButton(PanelButton newValue)
    {
        this.sideButton = newValue;
        add(newValue);
    }

    PanelButton getSideButton()
    {
        return this.sideButton;
    }

    @Override
    public void doLayout()
    {
        if (this.sideButton != null)
        {
            this.sideButton.setBounds(getWidth() - SIDE_WIDTH, 0, SIDE_WIDTH, getHeight());
        }
    }

    private boolean isIcon()
    {
        return this.look == Look.MORE || this.look == Look.EYE || this.look == Look.ENLARGE || this.look == Look.FLIP
                || this.look == Look.FOLD;
    }

    @Override
    public Dimension getPreferredSize()
    {
        boolean isRow = this.look == Look.LEVEL || this.look == Look.ROOFS;
        if (isIcon())
        {
            return new Dimension(SIDE_WIDTH, BUTTON_HEIGHT);
        }
        // Measured bold, so that nothing moves when another one is chosen
        int width = getFontMetrics(getTextFont(true, TEXT_SIZE)).stringWidth(this.text) + 2 * PADDING;
        return new Dimension(width, isRow ? ROW_HEIGHT : this.look == Look.ADD ? ADD_HEIGHT : BUTTON_HEIGHT);
    }

    @Override
    protected void paintComponent(Graphics g)
    {
        Graphics2D g2 = createGraphics(g);
        Color accent = getAccent();
        Color background = getPanelColor();
        if (isIcon())
        {
            paintIconButton(g2);
        }
        else if (this.look == Look.LEVEL || this.look == Look.ROOFS)
        {
            paintRow(g2);
        }
        else
        {
            Shape outline = new RoundRectangle2D.Double(0.5, 0.5, getWidth() - 1, getHeight() - 1, 10, 10);
            boolean isFilled = this.isOn && this.look == Look.SWITCH;
            if (isFilled || this.isHovered)
            {
                g2.setColor(isFilled ? accent : mix(accent, background, 0.14));
                g2.fill(outline);
            }
            g2.setColor(isFilled ? accent : this.isHovered ? mix(accent, background, 0.6) : getLineColor());
            if (this.look == Look.ADD)
            {
                g2.setStroke(new BasicStroke(1f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND, 1f, new float[] { 3f, 3f }, 0f));
            }
            g2.draw(outline);
            g2.setColor(isFilled ? Color.WHITE : this.look == Look.ADD && !this.isHovered ? getSoftTextColor() : getTextColor());
            g2.setFont(getTextFont(isFilled, TEXT_SIZE));
            FontMetrics metrics = g2.getFontMetrics();
            g2.drawString(this.text, (getWidth() - metrics.stringWidth(this.text)) / 2f,
                    (getHeight() + metrics.getAscent() - metrics.getDescent()) / 2f);
        }
        g2.dispose();
    }

    private void paintRow(Graphics2D g2)
    {
        Color accent = getAccent();
        Color background = getPanelColor();
        if (this.isOn || this.isHovered)
        {
            g2.setColor(mix(accent, background, this.isOn ? 0.24 : 0.1));
            g2.fill(new RoundRectangle2D.Double(0, 0, getWidth(), getHeight(), 10, 10));
        }
        else
        {
            g2.setColor(mix(getTextColor(), background, 0.05));
            g2.fill(new RoundRectangle2D.Double(0, 0, getWidth(), getHeight(), 10, 10));
        }
        if (this.isOn)
        {
            g2.setColor(accent);
            g2.fill(new RoundRectangle2D.Double(0, 5, 3, getHeight() - 10, 3, 3));
        }
        int width = getWidth() - PADDING - (this.sideButton == null ? 4 : SIDE_WIDTH);
        double middle = getHeight() / 2.0;
        if (this.detail != null)
        {
            g2.setFont(getTextFont(false, DETAIL_SIZE));
            FontMetrics metrics = g2.getFontMetrics();
            g2.setColor(getSoftTextColor());
            g2.drawString(shorten(this.detail, metrics, width), PADDING, (float) (middle + metrics.getAscent() + 0.5));
            middle -= metrics.getHeight() / 2.0;
        }
        g2.setFont(getTextFont(this.isOn, NAME_SIZE));
        g2.setColor(getTextColor());
        FontMetrics metrics = g2.getFontMetrics();
        g2.drawString(shorten(this.text, metrics, width), PADDING, (float) (middle + (metrics.getAscent() - metrics.getDescent()) / 2.0 + 0.5));
    }

    private void paintIconButton(Graphics2D g2)
    {
        double x = getWidth() / 2.0;
        double y = getHeight() / 2.0;
        if (this.isHovered)
        {
            g2.setColor(mix(getAccent(), getPanelColor(), 0.3));
            g2.fill(new Ellipse2D.Double(x - 13, y - 13, 26, 26));
        }
        if (this.look == Look.MORE)
        {
            g2.setColor(getTextColor());
            for (int i = -1; i <= 1; i++)
            {
                g2.fill(new Ellipse2D.Double(x + i * 5 - 1.4, y - 1.4, 2.8, 2.8));
            }
            return;
        }
        g2.setColor(this.isOn && this.look != Look.FOLD ? getAccent() : mix(getTextColor(), getPanelColor(), this.look == Look.EYE ? 0.45 : 0.75));
        g2.setStroke(new BasicStroke(1.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        if (this.look == Look.FOLD)
        {
            // A chevron, telling where the card goes
            double tip = this.isOn ? 2.5 : -2.5;
            g2.draw(new Line2D.Double(x - 5, y - tip, x, y + tip));
            g2.draw(new Line2D.Double(x, y + tip, x + 5, y - tip));
            return;
        }
        if (this.look == Look.FLIP)
        {
            // Two arrows, one each way
            for (int aWay : new int[] { -1, 1 })
            {
                double line = y + aWay * 3.5;
                g2.draw(new Line2D.Double(x - 7, line, x + 7, line));
                g2.draw(new Line2D.Double(x + aWay * 7, line, x + aWay * 3.5, line - 3.5));
                g2.draw(new Line2D.Double(x + aWay * 7, line, x + aWay * 3.5, line + 3.5));
            }
            return;
        }
        if (this.look == Look.ENLARGE)
        {
            // Two arrows along a diagonal, outwards, or inwards once enlarged
            for (int aWay : new int[] { -1, 1 })
            {
                double tip = this.isOn ? 1.5 : 6.5;
                double tail = this.isOn ? 6.5 : 1.5;
                double back = this.isOn ? 4 : -4;
                g2.draw(new Line2D.Double(x + aWay * tail, y - aWay * tail, x + aWay * tip, y - aWay * tip));
                g2.draw(new Line2D.Double(x + aWay * tip, y - aWay * tip, x + aWay * (tip + back), y - aWay * tip));
                g2.draw(new Line2D.Double(x + aWay * tip, y - aWay * tip, x + aWay * tip, y - aWay * (tip + back)));
            }
            return;
        }
        g2.draw(new QuadCurve2D.Double(x - 9, y, x, y - 12, x + 9, y));
        g2.draw(new QuadCurve2D.Double(x - 9, y, x, y + 12, x + 9, y));
        Ellipse2D pupil = new Ellipse2D.Double(x - 2.8, y - 2.8, 5.6, 5.6);
        if (this.isOn)
        {
            g2.fill(pupil);
        }
        else
        {
            // Closed: crossed out
            g2.draw(pupil);
            g2.draw(new Line2D.Double(x - 7, y + 7, x + 7, y - 7));
        }
    }

    private final Look look;

    private final String text;

    private final boolean isOn;

    private String detail;

    private PanelButton sideButton;

    private boolean isHovered;

    static final int ROW_HEIGHT = 36;

    private static final int ADD_HEIGHT = 22;

    static final int BUTTON_HEIGHT = 26;

    private static final int SIDE_WIDTH = 28;

    private static final int PADDING = 9;

    private static final float TEXT_SIZE = 12f;

    private static final float NAME_SIZE = 12.5f;

    private static final float DETAIL_SIZE = 10.5f;
}
