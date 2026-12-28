/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.application.menu;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;
import java.util.function.Supplier;

import javax.swing.Icon;
import javax.swing.JMenuItem;
import javax.swing.ToolTipManager;
import javax.swing.UIManager;

import com.horstmann.violet.framework.swingextension.ShapeIcon;
import com.horstmann.violet.framework.swingextension.ToolShapes;

/**
 * Entry of the document menu: a click on its text shows the diagram, a click on the cross at its right end closes it. The type
 * of the diagram is written before the cross, in the color of the shortcuts.
 */
public class DocumentMenuItem extends JMenuItem
{

    /**
     * @param title of the diagram
     * @param typeSupplier gives the name of the diagram's type, asked only once the entry is shown (it may read the file)
     * @param closeAction run when the cross is clicked, the menu still open
     * @param closeToolTip shown over the cross only
     */
    public DocumentMenuItem(String title, Supplier<String> typeSupplier, Runnable closeAction, String closeToolTip)
    {
        super(title);
        this.typeSupplier = typeSupplier;
        this.closeAction = closeAction;
        this.closeToolTip = closeToolTip;
        ToolTipManager.sharedInstance().registerComponent(this);
    }

    @Override
    public String getToolTipText(MouseEvent e)
    {
        if (getCloseButtonBounds().contains(e.getPoint()))
        {
            return this.closeToolTip;
        }
        return null;
    }

    @Override
    public Dimension getPreferredSize()
    {
        Dimension size = super.getPreferredSize();
        int typeWidth = getType().isEmpty() ? 0 : getFontMetrics(getTypeFont()).stringWidth(getType()) + TYPE_GAP;
        return new Dimension(size.width + typeWidth + CLOSE_AREA_WIDTH, size.height);
    }

    @Override
    protected void paintComponent(Graphics g)
    {
        super.paintComponent(g);
        Rectangle closeBounds = getCloseButtonBounds();
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        if (this.isMouseOverCloseButton)
        {
            Color foreground = isArmed() ? UIManager.getColor("MenuItem.selectionForeground") : getForeground();
            g2.setColor(new Color(foreground.getRed(), foreground.getGreen(), foreground.getBlue(), HOVER_ALPHA));
            g2.fill(new RoundRectangle2D.Double(closeBounds.x, closeBounds.y, closeBounds.width, closeBounds.height, 6, 6));
        }
        int iconX = closeBounds.x + (closeBounds.width - CLOSE_ICON_SIZE) / 2;
        int iconY = closeBounds.y + (closeBounds.height - CLOSE_ICON_SIZE) / 2;
        getCloseIcon().paintIcon(this, g2, iconX, iconY);
        paintType(g2, closeBounds);
        g2.dispose();
    }

    @Override
    protected void processMouseEvent(MouseEvent e)
    {
        boolean isOnCloseButton = getCloseButtonBounds().contains(e.getPoint());
        if (e.getID() == MouseEvent.MOUSE_EXITED)
        {
            setMouseOverCloseButton(false);
        }
        if (isOnCloseButton && (e.getID() == MouseEvent.MOUSE_PRESSED || e.getID() == MouseEvent.MOUSE_CLICKED))
        {
            // Kept from the menu item, which would show the diagram
            e.consume();
            return;
        }
        if (isOnCloseButton && e.getID() == MouseEvent.MOUSE_RELEASED)
        {
            e.consume();
            this.closeAction.run();
            return;
        }
        super.processMouseEvent(e);
    }

    @Override
    protected void processMouseMotionEvent(MouseEvent e)
    {
        setMouseOverCloseButton(getCloseButtonBounds().contains(e.getPoint()));
        super.processMouseMotionEvent(e);
    }

    /**
     * Writes the type of the diagram right before the cross
     */
    private void paintType(Graphics2D g2, Rectangle closeBounds)
    {
        String type = getType();
        if (type.isEmpty())
        {
            return;
        }
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g2.setFont(getTypeFont());
        FontMetrics metrics = g2.getFontMetrics();
        int x = closeBounds.x - TYPE_RIGHT_MARGIN - metrics.stringWidth(type);
        int y = (getHeight() - metrics.getHeight()) / 2 + metrics.getAscent();
        g2.setColor(getTypeColor());
        g2.drawString(type, x, y);
    }

    /**
     * @return the color of the shortcuts of the look and feel, which is discreet beside the name
     */
    private Color getTypeColor()
    {
        Color color = UIManager.getColor(isArmed() ? "MenuItem.acceleratorSelectionForeground" : "MenuItem.acceleratorForeground");
        if (color != null)
        {
            return color;
        }
        return isArmed() ? UIManager.getColor("MenuItem.selectionForeground") : getForeground();
    }

    private Font getTypeFont()
    {
        Font acceleratorFont = UIManager.getFont("MenuItem.acceleratorFont");
        return acceleratorFont != null ? acceleratorFont : getFont();
    }

    /**
     * @return the name of the type of the diagram, an empty text if unknown
     */
    private String getType()
    {
        if (this.type == null)
        {
            String suppliedType = this.typeSupplier.get();
            this.type = suppliedType != null ? suppliedType : "";
        }
        return this.type;
    }

    private void setMouseOverCloseButton(boolean isMouseOverCloseButton)
    {
        if (this.isMouseOverCloseButton == isMouseOverCloseButton)
        {
            return;
        }
        this.isMouseOverCloseButton = isMouseOverCloseButton;
        repaint();
    }

    /**
     * @return the area of the cross, at the right end of the item
     */
    private Rectangle getCloseButtonBounds()
    {
        int x = getWidth() - CLOSE_BUTTON_RIGHT_MARGIN - CLOSE_BUTTON_SIZE;
        int y = (getHeight() - CLOSE_BUTTON_SIZE) / 2;
        return new Rectangle(x, y, CLOSE_BUTTON_SIZE, CLOSE_BUTTON_SIZE);
    }

    private Icon getCloseIcon()
    {
        if (this.closeIcon == null)
        {
            this.closeIcon = new ShapeIcon(ToolShapes.CLOSE, CLOSE_ICON_SIZE);
        }
        return this.closeIcon;
    }

    private static final int CLOSE_ICON_SIZE = 10;
    private static final int CLOSE_BUTTON_SIZE = 16;
    private static final int CLOSE_BUTTON_RIGHT_MARGIN = 6;
    private static final int CLOSE_AREA_WIDTH = CLOSE_BUTTON_SIZE + CLOSE_BUTTON_RIGHT_MARGIN + 12;
    private static final int HOVER_ALPHA = 50;
    /** Room between the name and the type, the least added to the width of the entry */
    private static final int TYPE_GAP = 24;
    /** Room between the type and the cross */
    private static final int TYPE_RIGHT_MARGIN = 8;

    private final Supplier<String> typeSupplier;
    private String type;
    private final Runnable closeAction;
    private final String closeToolTip;
    private Icon closeIcon;
    private boolean isMouseOverCloseButton;

}
