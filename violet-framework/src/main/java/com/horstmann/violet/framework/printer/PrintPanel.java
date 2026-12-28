/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.framework.printer;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Rectangle2D;
import java.awt.print.PageFormat;
import java.awt.print.Pageable;
import java.awt.print.Printable;
import java.awt.print.PrinterException;
import java.awt.print.PrinterJob;

import javax.print.attribute.HashPrintRequestAttributeSet;
import javax.print.attribute.PrintRequestAttributeSet;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JPanel;

import com.horstmann.violet.framework.injection.resources.ResourceBundleInjector;
import com.horstmann.violet.framework.injection.resources.annotation.ResourceBundleBean;
import com.horstmann.violet.framework.swingextension.RolloverButtonUI;
import com.horstmann.violet.framework.theme.ITheme;
import com.horstmann.violet.framework.theme.ThemeManager;
import com.horstmann.violet.product.diagram.abstracts.IGraph;

/**
 * Prints a diagram at the size the user chooses, over as many pages as it takes: they are shown side by side, as they will be once
 * assembled.
 */
public class PrintPanel extends JPanel
{
    /** A click makes the diagram that much larger or smaller: twice the surface */
    private static final double SIZE_STEP = Math.sqrt(2);

    private final IGraph graph;

    private final PrintRequestAttributeSet printerSettings = new HashPrintRequestAttributeSet();

    private final JComponent preview = new Preview();

    /** Paper, orientation and margins */
    private PageFormat paper = PrinterJob.getPrinterJob().defaultPage();

    /** Size of the diagram on the paper, 1 for a point per pixel */
    private double size = 1;

    @ResourceBundleBean(key = "dialog.print.more")
    private JButton moreButton;

    @ResourceBundleBean(key = "dialog.print.fewer")
    private JButton fewerButton;

    @ResourceBundleBean(key = "dialog.print.one")
    private JButton onePageButton;

    @ResourceBundleBean(key = "dialog.print.page")
    private JButton pageSetupButton;

    @ResourceBundleBean(key = "dialog.print.print")
    private JButton printButton;

    /**
     * @param diagram to print
     */
    public PrintPanel(IGraph diagram)
    {
        super(new BorderLayout());
        this.graph = diagram;
        ResourceBundleInjector.getInjector().inject(this);
        add(createButtonBar(), BorderLayout.NORTH);
        JPanel previewArea = new JPanel(new BorderLayout());
        previewArea.setOpaque(false);
        previewArea.setBorder(BorderFactory.createEmptyBorder(10, 0, 0, 0));
        previewArea.add(this.preview);
        add(previewArea, BorderLayout.CENTER);
    }

    private JComponent createButtonBar()
    {
        ITheme theme = ThemeManager.getInstance().getTheme();
        Box bar = Box.createHorizontalBox();
        bar.setOpaque(true);
        bar.setBackground(theme.getRolloverButtonDefaultColor());
        bar.setBorder(BorderFactory.createEmptyBorder(1, 1, 1, 1));
        RolloverButtonUI look = new RolloverButtonUI(theme.getRolloverButtonRolloverColor(), theme.getRolloverButtonRolloverBorderColor(),
                theme.getRolloverButtonDefaultColor());
        addButton(bar, look, this.moreButton, () -> this.size *= SIZE_STEP);
        addButton(bar, look, this.fewerButton, () -> this.size /= SIZE_STEP);
        addButton(bar, look, this.onePageButton, this::fitOnOnePage);
        addButton(bar, look, this.pageSetupButton, this::choosePaper);
        addButton(bar, look, this.printButton, this::print);
        return bar;
    }

    private void addButton(JComponent bar, RolloverButtonUI look, JButton button, Runnable action)
    {
        button.setUI(look);
        button.addActionListener(e -> {
            action.run();
            this.preview.repaint();
        });
        bar.add(button);
    }

    private void fitOnOnePage()
    {
        while (new Sheets().count() > 1)
        {
            this.size /= SIZE_STEP;
        }
    }

    private void choosePaper()
    {
        PageFormat chosen = PrinterJob.getPrinterJob().pageDialog(this.printerSettings);
        if (chosen != null)
        {
            this.paper = chosen;
        }
    }

    private void print()
    {
        PrinterJob printer = PrinterJob.getPrinterJob();
        printer.setPageable(new Sheets());
        if (!printer.printDialog(this.printerSettings))
        {
            return;
        }
        this.paper = printer.validatePage(this.paper);
        try
        {
            printer.print(this.printerSettings);
        }
        catch (PrinterException e)
        {
            e.printStackTrace();
        }
    }

    /**
     * Draws the whole diagram at its size on the paper, its top left corner at the origin
     */
    private void drawDiagram(Graphics2D g2, Rectangle2D diagramBounds)
    {
        g2.scale(this.size, this.size);
        g2.translate(-diagramBounds.getX(), -diagramBounds.getY());
        g2.setBackground(Color.WHITE);
        g2.setColor(Color.BLACK);
        this.graph.draw(g2);
    }

    /** The pages the diagram takes at its current size, row after row */
    private final class Sheets implements Pageable, Printable
    {
        private final PageFormat format = PrintPanel.this.paper;
        private final Rectangle2D diagram = PrintPanel.this.graph.getClipBounds();
        private final double width = this.format.getImageableWidth();
        private final double height = this.format.getImageableHeight();
        private final int columns = countParts(this.diagram.getWidth(), this.width);
        private final int rows = countParts(this.diagram.getHeight(), this.height);

        private int countParts(double diagramLength, double paperLength)
        {
            return Math.max(1, (int) Math.ceil(diagramLength * PrintPanel.this.size / paperLength));
        }

        int count()
        {
            return this.columns * this.rows;
        }

        @Override
        public int getNumberOfPages()
        {
            return count();
        }

        @Override
        public PageFormat getPageFormat(int index)
        {
            return this.format;
        }

        @Override
        public Printable getPrintable(int index)
        {
            return this;
        }

        @Override
        public int print(Graphics page, PageFormat pageFormat, int index)
        {
            if (index >= count())
            {
                return NO_SUCH_PAGE;
            }
            Graphics2D canvas = (Graphics2D) page.create();
            canvas.translate(pageFormat.getImageableX(), pageFormat.getImageableY());
            canvas.clip(new Rectangle2D.Double(0, 0, this.width, this.height));
            canvas.translate(-this.width * (index % this.columns), -this.height * (index / this.columns));
            drawDiagram(canvas, this.diagram);
            canvas.dispose();
            return PAGE_EXISTS;
        }
    }

    /** The pages side by side, without their margins, as large as the panel allows */
    private final class Preview extends JComponent
    {
        Preview()
        {
            setPreferredSize(new Dimension(450, 300));
        }

        @Override
        protected void paintComponent(Graphics g)
        {
            Sheets sheets = new Sheets();
            double totalWidth = sheets.width * sheets.columns;
            double totalHeight = sheets.height * sheets.rows;
            // One pixel less, for the last lines
            double scale = Math.min((getWidth() - 1) / totalWidth, (getHeight() - 1) / totalHeight);
            Graphics2D canvas = (Graphics2D) g.create();
            canvas.translate((getWidth() - 1 - totalWidth * scale) / 2, (getHeight() - 1 - totalHeight * scale) / 2);
            canvas.scale(scale, scale);
            canvas.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            canvas.setColor(Color.WHITE);
            canvas.fill(new Rectangle2D.Double(0, 0, totalWidth, totalHeight));

            Graphics2D diagramCanvas = (Graphics2D) canvas.create();
            drawDiagram(diagramCanvas, sheets.diagram);
            diagramCanvas.dispose();

            canvas.setColor(Color.LIGHT_GRAY);
            for (int page = 0; page < sheets.count(); page++)
            {
                canvas.draw(new Rectangle2D.Double(sheets.width * (page % sheets.columns), sheets.height * (page / sheets.columns),
                        sheets.width, sheets.height));
            }
            canvas.dispose();
        }
    }
}
