/*
 Violet - A program for editing UML diagrams.

 Copyright (C) 2007 Cay S. Horstmann (http://horstmann.com)
 Alexandre de Pellegrin (http://alexdp.free.fr);

 This program is free software; you can redistribute it and/or modify
 it under the terms of the GNU General Public License as published by
 the Free Software Foundation; either version 2 of the License, or
 (at your option) any later version.

 This program is distributed in the hope that it will be useful,
 but WITHOUT ANY WARRANTY; without even the implied warranty of
 MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 GNU General Public License for more details.

 You should have received a copy of the GNU General Public License
 along with this program; if not, write to the Free Software
 Foundation, Inc., 59 Temple Place, Suite 330, Boston, MA  02111-1307  USA
 */

package com.horstmann.violet.framework.file.export;

import com.horstmann.violet.framework.file.export.drawio.DrawioDiagramWriter;
import com.horstmann.violet.framework.file.export.pdf.PdfGraphics2D;
import com.horstmann.violet.framework.file.export.visio.VisioDiagramWriter;
import com.horstmann.violet.framework.theme.DarkDiagramGraphics2D;
import com.horstmann.violet.framework.util.ClipboardPipe;
import com.horstmann.violet.product.diagram.abstracts.IGraph;

import java.awt.*;
import java.awt.geom.Dimension2D;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.OutputStream;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.List;

public class FileExportService
{
    /**
     * Return the image correspondiojng to the graph
     *
     * @param graph
     * @return bufferedImage. To convert it into an image, use the syntax :
     * Toolkit.getDefaultToolkit().createImage(bufferedImage.getSource());
     * @author Alexandre de Pellegrin
     */
    public static BufferedImage getImage(IGraph graph)
    {
        return getImage(graph, 1);
    }

    /**
     * @param graph
     * @param scale number of image pixels per graph unit (2 = twice as sharp, for high density screens and zooming in)
     * @return the image of the graph, of the size of {@link #getImageSize(IGraph)} multiplied by the scale
     */
    public static BufferedImage getImage(IGraph graph, double scale)
    {
        BufferedImage image = createImage(graph, scale);
        renderIGraphToGraphics2D(graph, (Graphics2D) image.getGraphics(), scale);
        return image;
    }

    /**
     * @param graph
     * @return the image of the graph as the dark theme shows it on screen (lightness mirrored, hues and pasted images
     * kept, see DarkDiagramGraphics2D), for the dark mode of the saved HTML files
     */
    public static BufferedImage getDarkImage(IGraph graph)
    {
        return getDarkImage(graph, 1);
    }

    /**
     * @param graph
     * @param scale number of image pixels per graph unit
     * @return the dark image of the graph (see {@link #getDarkImage(IGraph)}) at this scale
     */
    public static BufferedImage getDarkImage(IGraph graph, double scale)
    {
        BufferedImage image = createImage(graph, scale);
        renderIGraphToGraphics2D(graph, new DarkDiagramGraphics2D((Graphics2D) image.getGraphics()), scale);
        return image;
    }

    /**
     * @param graph
     * @return the size of the image of the graph at scale 1, in graph units
     */
    public static Dimension getImageSize(IGraph graph)
    {
        Rectangle2D bounds = graph.getClipBounds();
        return new Dimension((int) bounds.getWidth() + 1, (int) bounds.getHeight() + 1);
    }

    private static BufferedImage createImage(IGraph graph, double scale)
    {
        Dimension size = getImageSize(graph);
        return new BufferedImage((int) Math.ceil(size.width * scale), (int) Math.ceil(size.height * scale), BufferedImage.TYPE_INT_RGB);
    }

    /**
     * Export graph to clipboard (Do not merge with exportToClipBoard(). Used in Eclipse plugin)
     *
     * @param graph
     * @author Alexandre de Pellegrin
     */
    public static void exportToclipBoard(IGraph graph)
    {
        BufferedImage bImage = getImage(graph);
        ClipboardPipe pipe = new ClipboardPipe(bImage);
        Toolkit.getDefaultToolkit().getSystemClipboard().setContents(pipe, null);
    }

    /**
     * Export graph to PDF file: a page of its size, or the pages it composes itself ({@link IPagedGraph})
     *
     * @param graph
     * @param out   output stream to file
     * @author Michał Leśniak
     */
    public static void exportToPdf(IGraph graph, OutputStream out)
    {
        List<IPagedGraph.Page> pages = graph instanceof IPagedGraph ? ((IPagedGraph) graph).getPages() : List.of();
        if (!pages.isEmpty())
        {
            exportPagesToPdf(pages, out);
            return;
        }
        Rectangle2D bounds = graph.getClipBounds();
        PdfGraphics2D g = new PdfGraphics2D(Math.max(1, bounds.getWidth()), Math.max(1, bounds.getHeight()));
        renderIGraphToGraphics2D(graph, g, 1);
        try
        {
            g.writePdf(out);
        }
        catch (IOException e)
        {
            throw new UncheckedIOException(e);
        }
    }

    private static void exportPagesToPdf(List<IPagedGraph.Page> pages, OutputStream out)
    {
        List<Dimension2D> sizes = new ArrayList<Dimension2D>();
        for (IPagedGraph.Page aPage : pages)
        {
            sizes.add(new PageSize(aPage.getWidth(), aPage.getHeight()));
        }
        List<PdfGraphics2D> drawings = PdfGraphics2D.createPages(sizes);
        for (int i = 0; i < pages.size(); i++)
        {
            pages.get(i).draw(drawings.get(i));
        }
        try
        {
            PdfGraphics2D.writePdf(drawings, out);
        }
        catch (IOException e)
        {
            throw new UncheckedIOException(e);
        }
    }

    /** A size that isn't rounded, as {@link Dimension} does */
    private static final class PageSize extends Dimension2D
    {
        PageSize(double width, double height)
        {
            setSize(width, height);
        }

        @Override
        public double getWidth()
        {
            return this.width;
        }

        @Override
        public double getHeight()
        {
            return this.height;
        }

        @Override
        public void setSize(double newWidth, double newHeight)
        {
            this.width = newWidth;
            this.height = newHeight;
        }

        private double width;

        private double height;
    }

    /**
     * Exports the graph as a draw.io file: shapes drawn as Violet draws them, editable texts, links attached to their nodes (see
     * {@link DiagramExport})
     *
     * @param graph the diagram
     * @param title its name, the name of the page
     * @param out output stream to the file
     */
    public static void exportToDrawio(IGraph graph, String title, OutputStream out) throws IOException
    {
        out.write(DrawioDiagramWriter.write(DiagramExport.of(graph), title).getBytes(java.nio.charset.StandardCharsets.UTF_8));
    }

    /**
     * Exports the graph as a Visio drawing (.vsdx): shapes drawn as Violet draws them, editable texts, links glued to their nodes
     * (see {@link DiagramExport})
     *
     * @param graph the diagram
     * @param title its name, the name of the page
     * @param out output stream to the file
     */
    public static void exportToVisio(IGraph graph, String title, OutputStream out) throws IOException
    {
        out.write(VisioDiagramWriter.write(DiagramExport.of(graph), title));
    }

    /**
     * Draws a horizontal band of the image of {@link #getImage(IGraph, double)} or {@link #getDarkImage(IGraph, double)}, made
     * by {@link #createEmptyImage(IGraph, double)}: the same pixels as drawing it whole, in steps short enough to keep the
     * application responsive (see the auto-save); only the elements near the band are drawn. The band is drawn with a margin
     * into a buffer, then only its own lines are copied: the antialiasing of a shape cut by the clip differs by a shade on the line
     * of the cut.
     *
     * @param graph the diagram, unchanged since the image was made
     * @param image the image to draw in
     * @param buffer an image as wide as it, {@link #getBandBufferHeight(int)} high, reused from band to band
     * @param isDark true for the dark image
     * @param scale its scale
     * @param top first line of the band, in pixels of the image
     * @param bottom line after the band, at most {@code top + bandHeight}
     */
    public static void renderBand(IGraph graph, BufferedImage image, BufferedImage buffer, boolean isDark, double scale, int top,
            int bottom)
    {
        Graphics2D g2 = buffer.createGraphics();
        try
        {
            g2.translate(0, BAND_MARGIN - top);
            g2.clipRect(0, top - BAND_MARGIN, image.getWidth(), bottom - top + 2 * BAND_MARGIN);
            renderIGraphToGraphics2D(graph, isDark ? new DarkDiagramGraphics2D(g2) : g2, scale);
        }
        finally
        {
            g2.dispose();
        }
        image.getRaster().setDataElements(0, top, buffer.getRaster().createChild(0, BAND_MARGIN, image.getWidth(), bottom - top, 0, 0, null));
    }

    /**
     * @param bandHeight the most lines of a band
     * @return the height of the buffer of {@link #renderBand}
     */
    public static int getBandBufferHeight(int bandHeight)
    {
        return bandHeight + 2 * BAND_MARGIN;
    }

    /** Lines drawn above and below a band, left out of the image: more than the margin of 40 graph units (80 px at scale 2) beyond
     * which AbstractGraph leaves out the elements out of the clip, a few of which draw beyond it */
    private static final int BAND_MARGIN = 128;

    /**
     * @param graph
     * @param scale
     * @return an empty image for {@link #renderBand(IGraph, BufferedImage, boolean, double, int, int)}, of the size of the image
     *         of the graph at this scale
     */
    public static BufferedImage createEmptyImage(IGraph graph, double scale)
    {
        return createImage(graph, scale);
    }

    private static Graphics2D renderIGraphToGraphics2D(IGraph graph, Graphics2D g2, double scale)
    {
        Rectangle2D bounds = graph.getClipBounds();

        g2.scale(scale, scale);
        g2.translate(-bounds.getX(), -bounds.getY());
        g2.setColor(Color.WHITE);
        g2.fill(new Rectangle2D.Double(bounds.getX(), bounds.getY(), bounds.getWidth() + 1, bounds.getHeight() + 1));

        g2.setColor(Color.BLACK);
        g2.setBackground(Color.WHITE);

        graph.draw(g2);

        return g2;
    }

    /**
     * Auteur : a.depellegrin<br>
     * Definition : Exports class diagram graph to xmi <br>
     *
     * @param graph to export
     * @param out   to write result
     */
    public static void exportToXMI(IGraph graph, OutputStream out)
    {
        // if (!(graph instanceof ClassDiagramGraph))
        // {
        // // Only exports class diagrams
        // return;
        // }
        // try
        // {
        // // Gets xsl files
        // ResourceBundle fileResourceBundle = ResourceBundle.getBundle(ResourceBundleConstant.FILE_STRINGS, Locale.getDefault());
        // URL xslResource1 = FileExportService.class.getResource(fileResourceBundle.getString("files.xmi.step1.xsl"));
        // URL xslResource2 = FileExportService.class.getResource(fileResourceBundle.getString("files.xmi.step2.xsl"));
        // // Converts graph to Violet's XML
        // ByteArrayOutputStream graphOut = new ByteArrayOutputStream();
        // FileExportService.write(graph, graphOut);
        // ByteArrayInputStream graphIn = new ByteArrayInputStream(graphOut.toByteArray());
        // // XSL transform - step 1
        // ByteArrayOutputStream xmiOut = new ByteArrayOutputStream();
        // InputStream xslResource1InputStream = xslResource1.openStream();
        // TransformerFactory factory = TransformerFactory.newInstance();
        // Transformer transformer = factory.newTransformer(new StreamSource(xslResource1InputStream));
        // transformer.transform(new StreamSource(graphIn), new StreamResult(xmiOut));
        // // XSL transform - step 2
        // ByteArrayInputStream xmiIn = new ByteArrayInputStream(xmiOut.toByteArray());
        // InputStream xslResource2InputStream = xslResource2.openStream();
        // transformer = factory.newTransformer(new StreamSource(xslResource2InputStream));
        // transformer.transform(new StreamSource(xmiIn), new StreamResult(out));
        // // Closes unused streams
        // xslResource1InputStream.close();
        // xslResource2InputStream.close();
        // graphOut.close();
        // graphIn.close();
        // xmiOut.close();
        // xmiIn.close();
        // }
        // catch (Exception e)
        // {
        // // Well... we tried!
        // }
    }

}
