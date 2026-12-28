/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.framework.file.export.pdf;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GraphicsConfiguration;
import java.awt.Image;
import java.awt.Paint;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.Stroke;
import java.awt.font.FontRenderContext;
import java.awt.font.GlyphVector;
import java.awt.font.TextLayout;
import java.awt.geom.AffineTransform;
import java.awt.geom.Area;
import java.awt.geom.Dimension2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.NoninvertibleTransformException;
import java.awt.geom.PathIterator;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.awt.image.BufferedImageOp;
import java.awt.image.ImageObserver;
import java.awt.image.RenderedImage;
import java.awt.image.renderable.RenderableImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.text.AttributedCharacterIterator;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.Deflater;
import java.util.zip.DeflaterOutputStream;

/**
 * A Graphics2D writing a PDF of one or several pages, with no library: every shape becomes a PDF path (strokes are filled as their outline, as
 * Java2D draws them), texts are filled as the outlines of their glyphs (Violet's texts already are), images are embedded
 * deflated, with their transparency as a soft mask. A paint other than a plain color is drawn into an image.
 *
 * Usage: create it with the page size, draw, then {@link #writePdf(OutputStream)}.
 */
public class PdfGraphics2D extends Graphics2D
{

    /**
     * What every copy made by {@link #create()} shares: the page being written
     */
    private static class Page
    {
        final double width;
        final double height;
        final StringBuilder content = new StringBuilder();
        /** The images and the transparencies, shared by the pages of the document */
        final List<byte[]> objects;
        /** How many objects come before them: the catalog, the list of pages, and two per page */
        final int firstObjects;
        final Map<String, Integer> images = new LinkedHashMap<String, Integer>();
        final Map<String, Integer> alphaStates = new LinkedHashMap<String, Integer>();
        final BufferedImage scratch = new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB);

        Page(double width, double height, List<byte[]> objects, int firstObjects)
        {
            this.objects = objects;
            this.firstObjects = firstObjects;
            this.width = width;
            this.height = height;
        }

        /** @return the number of the new object (the first objects are written at the end) */
        int addObject(byte[] object)
        {
            this.objects.add(object);
            return this.objects.size() + this.firstObjects;
        }
    }

    /**
     * @param width of the page, in points
     * @param height of the page, in points
     */
    public PdfGraphics2D(double width, double height)
    {
        this(new Page(width, height, new ArrayList<byte[]>(), 4));
    }

    private PdfGraphics2D(Page page)
    {
        this.page = page;
        Graphics2D g = this.page.scratch.createGraphics();
        this.font = g.getFont();
        g.dispose();
    }

    /**
     * @param sizes of the pages of a document, in points
     * @return a page to draw on for each of them, to be written together by {@link #writePdf(List, OutputStream)}
     */
    public static List<PdfGraphics2D> createPages(List<? extends Dimension2D> sizes)
    {
        List<byte[]> objects = new ArrayList<byte[]>();
        List<PdfGraphics2D> pages = new ArrayList<PdfGraphics2D>();
        for (Dimension2D aSize : sizes)
        {
            pages.add(new PdfGraphics2D(new Page(aSize.getWidth(), aSize.getHeight(), objects, 2 + 2 * sizes.size())));
        }
        return pages;
    }

    /**
     * A copy sharing the page, as {@link #create()} makes; for subclasses overriding {@link #create()}
     */
    protected PdfGraphics2D(PdfGraphics2D other)
    {
        this.page = other.page;
        this.transform = new AffineTransform(other.transform);
        this.clip = other.clip == null ? null : new Area(other.clip);
        this.paint = other.paint;
        this.color = other.color;
        this.background = other.background;
        this.stroke = other.stroke;
        this.font = other.font;
        this.composite = other.composite;
        this.hints = (RenderingHints) other.hints.clone();
    }

    /**
     * Writes the whole document
     */
    public void writePdf(OutputStream out) throws IOException
    {
        writePdf(List.of(this), out);
    }

    /**
     * Writes a document of several pages, all those of {@link #createPages(List)}
     */
    public static void writePdf(List<PdfGraphics2D> pages, OutputStream out) throws IOException
    {
        StringBuilder kids = new StringBuilder();
        for (int i = 0; i < pages.size(); i++)
        {
            kids.append(i == 0 ? "" : " ").append(3 + 2 * i).append(" 0 R");
        }
        List<byte[]> all = new ArrayList<byte[]>();
        all.add(ascii("<< /Type /Catalog /Pages 2 0 R >>"));
        all.add(ascii("<< /Type /Pages /Kids [" + kids + "] /Count " + pages.size() + " >>"));
        for (int i = 0; i < pages.size(); i++)
        {
            Page p = pages.get(i).page;
            all.add(ascii("<< /Type /Page /Parent 2 0 R /MediaBox [0 0 " + num(p.width) + " " + num(p.height) + "] /Resources "
                    + getResources(p) + " /Contents " + (4 + 2 * i) + " 0 R /Group << /S /Transparency /CS /DeviceRGB >> >>"));
            // Device space = Java2D space: origin at the top left, y downwards
            all.add(stream("/Filter /FlateDecode",
                    deflate(("1 0 0 -1 0 " + num(p.height) + " cm\n" + p.content).getBytes(StandardCharsets.ISO_8859_1))));
        }
        all.addAll(pages.get(0).page.objects);
        writeObjects(all, out);
    }

    private static String getResources(Page p)
    {
        StringBuilder resources = new StringBuilder("<< ");
        if (!p.images.isEmpty())
        {
            resources.append("/XObject << ");
            for (Map.Entry<String, Integer> e : p.images.entrySet())
            {
                resources.append('/').append(e.getKey()).append(' ').append(e.getValue()).append(" 0 R ");
            }
            resources.append(">> ");
        }
        if (!p.alphaStates.isEmpty())
        {
            resources.append("/ExtGState << ");
            for (Map.Entry<String, Integer> e : p.alphaStates.entrySet())
            {
                resources.append('/').append(e.getKey()).append(' ').append(e.getValue()).append(" 0 R ");
            }
            resources.append(">> ");
        }
        return resources.append(">>").toString();
    }

    private static void writeObjects(List<byte[]> all, OutputStream out) throws IOException
    {
        ByteArrayOutputStream doc = new ByteArrayOutputStream();
        doc.write(ascii("%PDF-1.4\n%âãÏÓ\n"));
        long[] offsets = new long[all.size()];
        for (int i = 0; i < all.size(); i++)
        {
            offsets[i] = doc.size();
            doc.write(ascii((i + 1) + " 0 obj\n"));
            doc.write(all.get(i));
            doc.write(ascii("\nendobj\n"));
        }
        int xref = doc.size();
        StringBuilder table = new StringBuilder("xref\n0 " + (all.size() + 1) + "\n0000000000 65535 f \n");
        for (long offset : offsets)
        {
            table.append(String.format("%010d 00000 n \n", offset));
        }
        table.append("trailer\n<< /Size ").append(all.size() + 1).append(" /Root 1 0 R >>\nstartxref\n").append(xref).append("\n%%EOF\n");
        doc.write(ascii(table.toString()));
        doc.writeTo(out);
        out.flush();
    }

    // ---------------------------------------------------------------- drawing

    @Override
    public void fill(Shape s)
    {
        if (s == null)
        {
            return;
        }
        if (this.paint instanceof Color)
        {
            fillWithColor(this.transform.createTransformedShape(s), (Color) this.paint);
        }
        else
        {
            fillAsImage(s);
        }
    }

    @Override
    public void draw(Shape s)
    {
        if (s != null)
        {
            fill(this.stroke.createStrokedShape(s));
        }
    }

    /**
     * Fills a shape already in device space with a plain color; subclasses may record it instead
     */
    protected void fillWithColor(Shape deviceShape, Color c)
    {
        float alpha = c.getAlpha() / 255f * getExtraAlpha();
        if (alpha <= 0 || isOutsideClip(deviceShape.getBounds2D()))
        {
            return;
        }
        StringBuilder out = this.page.content;
        out.append("q\n");
        appendClip(out);
        appendAlpha(out, alpha);
        out.append(num(c.getRed() / 255.0)).append(' ').append(num(c.getGreen() / 255.0)).append(' ').append(num(c.getBlue() / 255.0))
                .append(" rg\n");
        boolean evenOdd = appendPath(out, deviceShape);
        out.append(evenOdd ? "f*\n" : "f\n");
        out.append("Q\n");
    }

    /**
     * Gradients and textures: the shape is drawn with Java2D into an image, at three times the page resolution
     */
    private void fillAsImage(Shape s)
    {
        Rectangle2D deviceBounds = this.transform.createTransformedShape(s).getBounds2D();
        if (this.clip != null)
        {
            deviceBounds = deviceBounds.createIntersection(this.clip.getBounds2D());
        }
        if (deviceBounds.isEmpty())
        {
            return;
        }
        double scale = 3;
        int w = Math.max(1, (int) Math.ceil(deviceBounds.getWidth() * scale));
        int h = Math.max(1, (int) Math.ceil(deviceBounds.getHeight() * scale));
        BufferedImage image = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = image.createGraphics();
        g.setRenderingHints(this.hints);
        g.scale(scale, scale);
        g.translate(-deviceBounds.getX(), -deviceBounds.getY());
        g.transform(this.transform);
        g.setPaint(this.paint);
        g.setComposite(this.composite);
        g.fill(s);
        g.dispose();
        AffineTransform toDevice = AffineTransform.getTranslateInstance(deviceBounds.getX(), deviceBounds.getY());
        toDevice.scale(1 / scale, 1 / scale);
        placeImage(image, toDevice, 1);
    }

    @Override
    public boolean drawImage(Image img, AffineTransform xform, ImageObserver obs)
    {
        BufferedImage image = toBufferedImage(img);
        if (image == null)
        {
            return true;
        }
        AffineTransform toDevice = new AffineTransform(this.transform);
        if (xform != null)
        {
            toDevice.concatenate(xform);
        }
        placeImage(image, toDevice, getExtraAlpha());
        return true;
    }

    /**
     * @param toDevice maps the pixels of the image to the page
     */
    protected void placeImage(BufferedImage image, AffineTransform toDevice, float alpha)
    {
        if (alpha <= 0 || isOutsideClip(toDevice.createTransformedShape(new Rectangle(image.getWidth(), image.getHeight())).getBounds2D()))
        {
            return;
        }
        String name = addImage(image);
        AffineTransform m = new AffineTransform(toDevice);
        // A PDF image fills the unit square, its first row at the top (y = 1)
        m.concatenate(new AffineTransform(image.getWidth(), 0, 0, -image.getHeight(), 0, image.getHeight()));
        StringBuilder out = this.page.content;
        out.append("q\n");
        appendClip(out);
        appendAlpha(out, alpha);
        out.append(num(m.getScaleX())).append(' ').append(num(m.getShearY())).append(' ').append(num(m.getShearX())).append(' ')
                .append(num(m.getScaleY())).append(' ').append(num(m.getTranslateX())).append(' ').append(num(m.getTranslateY()))
                .append(" cm /").append(name).append(" Do\nQ\n");
    }

    private String addImage(BufferedImage image)
    {
        int w = image.getWidth();
        int h = image.getHeight();
        byte[] rgb = new byte[w * h * 3];
        byte[] alpha = new byte[w * h];
        boolean hasAlpha = false;
        int[] row = new int[w];
        for (int y = 0; y < h; y++)
        {
            image.getRGB(0, y, w, 1, row, 0, w);
            for (int x = 0; x < w; x++)
            {
                int argb = row[x];
                int i = y * w + x;
                rgb[i * 3] = (byte) (argb >> 16);
                rgb[i * 3 + 1] = (byte) (argb >> 8);
                rgb[i * 3 + 2] = (byte) argb;
                alpha[i] = (byte) (argb >>> 24);
                hasAlpha |= (argb >>> 24) != 255;
            }
        }
        String size = "/Width " + w + " /Height " + h + " /BitsPerComponent 8 /Filter /FlateDecode";
        String mask = "";
        if (hasAlpha)
        {
            int maskObject = this.page.addObject(stream("/Type /XObject /Subtype /Image /ColorSpace /DeviceGray " + size, deflate(alpha)));
            mask = " /SMask " + maskObject + " 0 R";
        }
        int object = this.page.addObject(stream("/Type /XObject /Subtype /Image /ColorSpace /DeviceRGB " + size + mask, deflate(rgb)));
        String name = "Im" + (this.page.images.size() + 1);
        this.page.images.put(name, object);
        return name;
    }

    private void appendAlpha(StringBuilder out, float alpha)
    {
        if (alpha >= 1)
        {
            return;
        }
        String value = num(alpha);
        String name = "A" + value.replace('.', '_');
        if (!this.page.alphaStates.containsKey(name))
        {
            this.page.alphaStates.put(name, this.page.addObject(ascii("<< /Type /ExtGState /ca " + value + " /CA " + value + " >>")));
        }
        out.append('/').append(name).append(" gs\n");
    }

    private void appendClip(StringBuilder out)
    {
        if (this.clip != null)
        {
            boolean evenOdd = appendPath(out, this.clip);
            out.append(evenOdd ? "W* n\n" : "W n\n");
        }
    }

    private boolean isOutsideClip(Rectangle2D deviceBounds)
    {
        return this.clip != null && !this.clip.intersects(deviceBounds.getX() - 1, deviceBounds.getY() - 1, deviceBounds.getWidth() + 2,
                deviceBounds.getHeight() + 2);
    }

    /**
     * @return true for the even-odd rule
     */
    private static boolean appendPath(StringBuilder out, Shape deviceShape)
    {
        PathIterator it = deviceShape.getPathIterator(null);
        double[] c = new double[6];
        double lastX = 0, lastY = 0;
        while (!it.isDone())
        {
            switch (it.currentSegment(c))
            {
            case PathIterator.SEG_MOVETO:
                out.append(num(c[0])).append(' ').append(num(c[1])).append(" m\n");
                lastX = c[0];
                lastY = c[1];
                break;
            case PathIterator.SEG_LINETO:
                out.append(num(c[0])).append(' ').append(num(c[1])).append(" l\n");
                lastX = c[0];
                lastY = c[1];
                break;
            case PathIterator.SEG_QUADTO:
                // Quadratic to cubic: control points at two thirds
                out.append(num(lastX + 2 * (c[0] - lastX) / 3)).append(' ').append(num(lastY + 2 * (c[1] - lastY) / 3)).append(' ')
                        .append(num(c[2] + 2 * (c[0] - c[2]) / 3)).append(' ').append(num(c[3] + 2 * (c[1] - c[3]) / 3)).append(' ')
                        .append(num(c[2])).append(' ').append(num(c[3])).append(" c\n");
                lastX = c[2];
                lastY = c[3];
                break;
            case PathIterator.SEG_CUBICTO:
                out.append(num(c[0])).append(' ').append(num(c[1])).append(' ').append(num(c[2])).append(' ').append(num(c[3])).append(' ')
                        .append(num(c[4])).append(' ').append(num(c[5])).append(" c\n");
                lastX = c[4];
                lastY = c[5];
                break;
            case PathIterator.SEG_CLOSE:
                out.append("h\n");
                break;
            }
            it.next();
        }
        return it.getWindingRule() == PathIterator.WIND_EVEN_ODD;
    }

    /**
     * @return the alpha of the current composite, 1 if it has none
     */
    protected float getExtraAlpha()
    {
        return this.composite instanceof AlphaComposite ? ((AlphaComposite) this.composite).getAlpha() : 1f;
    }

    private BufferedImage toBufferedImage(Image img)
    {
        if (img == null)
        {
            return null;
        }
        if (img instanceof BufferedImage)
        {
            return (BufferedImage) img;
        }
        int w = img.getWidth(null);
        int h = img.getHeight(null);
        if (w <= 0 || h <= 0)
        {
            return null;
        }
        BufferedImage image = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = image.createGraphics();
        g.drawImage(img, 0, 0, null);
        g.dispose();
        return image;
    }

    /**
     * @return the clip in device space, null if none (not a copy: don't change it)
     */
    protected Area getDeviceClip()
    {
        return this.clip;
    }

    // ---------------------------------------------------------------- texts: filled outlines

    @Override
    public void drawString(String str, float x, float y)
    {
        if (str != null && !str.isEmpty())
        {
            drawGlyphVector(this.font.createGlyphVector(getFontRenderContext(), str), x, y);
        }
    }

    @Override
    public void drawString(String str, int x, int y)
    {
        drawString(str, (float) x, (float) y);
    }

    @Override
    public void drawString(AttributedCharacterIterator iterator, float x, float y)
    {
        if (iterator.getEndIndex() > iterator.getBeginIndex())
        {
            fill(new TextLayout(iterator, getFontRenderContext()).getOutline(AffineTransform.getTranslateInstance(x, y)));
        }
    }

    @Override
    public void drawString(AttributedCharacterIterator iterator, int x, int y)
    {
        drawString(iterator, (float) x, (float) y);
    }

    @Override
    public void drawGlyphVector(GlyphVector g, float x, float y)
    {
        fill(g.getOutline(x, y));
    }

    // ---------------------------------------------------------------- the rest of Graphics2D, in terms of the above

    @Override
    public void drawLine(int x1, int y1, int x2, int y2)
    {
        draw(new Line2D.Double(x1, y1, x2, y2));
    }

    @Override
    public void fillRect(int x, int y, int width, int height)
    {
        fill(new Rectangle(x, y, width, height));
    }

    @Override
    public void clearRect(int x, int y, int width, int height)
    {
        Paint former = this.paint;
        Composite formerComposite = this.composite;
        setPaint(this.background == null ? Color.WHITE : this.background);
        this.composite = AlphaComposite.SrcOver;
        fillRect(x, y, width, height);
        this.paint = former;
        this.composite = formerComposite;
    }

    @Override
    public void drawRoundRect(int x, int y, int width, int height, int arcWidth, int arcHeight)
    {
        draw(new RoundRectangle2D.Double(x, y, width, height, arcWidth, arcHeight));
    }

    @Override
    public void fillRoundRect(int x, int y, int width, int height, int arcWidth, int arcHeight)
    {
        fill(new RoundRectangle2D.Double(x, y, width, height, arcWidth, arcHeight));
    }

    @Override
    public void drawOval(int x, int y, int width, int height)
    {
        draw(new Ellipse2D.Double(x, y, width, height));
    }

    @Override
    public void fillOval(int x, int y, int width, int height)
    {
        fill(new Ellipse2D.Double(x, y, width, height));
    }

    @Override
    public void drawArc(int x, int y, int width, int height, int startAngle, int arcAngle)
    {
        draw(new java.awt.geom.Arc2D.Double(x, y, width, height, startAngle, arcAngle, java.awt.geom.Arc2D.OPEN));
    }

    @Override
    public void fillArc(int x, int y, int width, int height, int startAngle, int arcAngle)
    {
        fill(new java.awt.geom.Arc2D.Double(x, y, width, height, startAngle, arcAngle, java.awt.geom.Arc2D.PIE));
    }

    @Override
    public void drawPolyline(int[] xPoints, int[] yPoints, int nPoints)
    {
        if (nPoints < 2)
        {
            return;
        }
        java.awt.geom.Path2D.Double path = new java.awt.geom.Path2D.Double();
        path.moveTo(xPoints[0], yPoints[0]);
        for (int i = 1; i < nPoints; i++)
        {
            path.lineTo(xPoints[i], yPoints[i]);
        }
        draw(path);
    }

    @Override
    public void drawPolygon(int[] xPoints, int[] yPoints, int nPoints)
    {
        draw(new java.awt.Polygon(xPoints, yPoints, nPoints));
    }

    @Override
    public void fillPolygon(int[] xPoints, int[] yPoints, int nPoints)
    {
        fill(new java.awt.Polygon(xPoints, yPoints, nPoints));
    }

    @Override
    public boolean drawImage(Image img, int x, int y, ImageObserver observer)
    {
        return drawImage(img, AffineTransform.getTranslateInstance(x, y), observer);
    }

    @Override
    public boolean drawImage(Image img, int x, int y, int width, int height, ImageObserver observer)
    {
        if (img == null || img.getWidth(null) <= 0 || img.getHeight(null) <= 0)
        {
            return true;
        }
        AffineTransform t = AffineTransform.getTranslateInstance(x, y);
        t.scale((double) width / img.getWidth(null), (double) height / img.getHeight(null));
        return drawImage(img, t, observer);
    }

    @Override
    public boolean drawImage(Image img, int x, int y, Color bgcolor, ImageObserver observer)
    {
        return drawImage(img, x, y, img == null ? 0 : img.getWidth(null), img == null ? 0 : img.getHeight(null), bgcolor, observer);
    }

    @Override
    public boolean drawImage(Image img, int x, int y, int width, int height, Color bgcolor, ImageObserver observer)
    {
        fillBackground(x, y, width, height, bgcolor);
        return drawImage(img, x, y, width, height, observer);
    }

    @Override
    public boolean drawImage(Image img, int dx1, int dy1, int dx2, int dy2, int sx1, int sy1, int sx2, int sy2, ImageObserver observer)
    {
        BufferedImage image = toBufferedImage(img);
        if (image == null)
        {
            return true;
        }
        int x = Math.max(0, Math.min(sx1, sx2));
        int y = Math.max(0, Math.min(sy1, sy2));
        int w = Math.min(image.getWidth(), Math.max(sx1, sx2)) - x;
        int h = Math.min(image.getHeight(), Math.max(sy1, sy2)) - y;
        if (w <= 0 || h <= 0)
        {
            return true;
        }
        BufferedImage part = image.getSubimage(x, y, w, h);
        AffineTransform t = AffineTransform.getTranslateInstance(dx1, dy1);
        t.scale((double) (dx2 - dx1) / (sx2 - sx1), (double) (dy2 - dy1) / (sy2 - sy1));
        if (sx2 < sx1 || sy2 < sy1)
        {
            t.translate(sx2 < sx1 ? -w : 0, sy2 < sy1 ? -h : 0);
        }
        return drawImage(part, t, observer);
    }

    @Override
    public boolean drawImage(Image img, int dx1, int dy1, int dx2, int dy2, int sx1, int sy1, int sx2, int sy2, Color bgcolor,
            ImageObserver observer)
    {
        fillBackground(Math.min(dx1, dx2), Math.min(dy1, dy2), Math.abs(dx2 - dx1), Math.abs(dy2 - dy1), bgcolor);
        return drawImage(img, dx1, dy1, dx2, dy2, sx1, sy1, sx2, sy2, observer);
    }

    private void fillBackground(int x, int y, int width, int height, Color bgcolor)
    {
        if (bgcolor != null)
        {
            Paint former = this.paint;
            this.paint = bgcolor;
            fillRect(x, y, width, height);
            this.paint = former;
        }
    }

    @Override
    public void drawImage(BufferedImage img, BufferedImageOp op, int x, int y)
    {
        drawImage(op == null ? img : op.filter(img, null), x, y, null);
    }

    @Override
    public void drawRenderedImage(RenderedImage img, AffineTransform xform)
    {
        if (img instanceof BufferedImage)
        {
            drawImage((BufferedImage) img, xform, null);
        }
    }

    @Override
    public void drawRenderableImage(RenderableImage img, AffineTransform xform)
    {
        drawRenderedImage(img.createDefaultRendering(), xform);
    }

    @Override
    public boolean hit(Rectangle rect, Shape s, boolean onStroke)
    {
        Shape shape = this.transform.createTransformedShape(onStroke ? this.stroke.createStrokedShape(s) : s);
        return shape.intersects(rect);
    }

    @Override
    public void copyArea(int x, int y, int width, int height, int dx, int dy)
    {
        // Nothing to copy from on a page being written
    }

    // ---------------------------------------------------------------- state

    @Override
    public Graphics create()
    {
        return new PdfGraphics2D(this);
    }

    @Override
    public void dispose()
    {
    }

    @Override
    public GraphicsConfiguration getDeviceConfiguration()
    {
        Graphics2D g = this.page.scratch.createGraphics();
        GraphicsConfiguration configuration = g.getDeviceConfiguration();
        g.dispose();
        return configuration;
    }

    @Override
    public void setComposite(Composite comp)
    {
        this.composite = comp == null ? AlphaComposite.SrcOver : comp;
    }

    @Override
    public Composite getComposite()
    {
        return this.composite;
    }

    @Override
    public void setPaint(Paint paint)
    {
        if (paint != null)
        {
            this.paint = paint;
            if (paint instanceof Color)
            {
                this.color = (Color) paint;
            }
        }
    }

    @Override
    public Paint getPaint()
    {
        return this.paint;
    }

    @Override
    public void setColor(Color c)
    {
        if (c != null)
        {
            this.color = c;
            this.paint = c;
        }
    }

    @Override
    public Color getColor()
    {
        return this.color;
    }

    @Override
    public void setPaintMode()
    {
        this.composite = AlphaComposite.SrcOver;
    }

    @Override
    public void setXORMode(Color c1)
    {
        // Not supported in a document: drawn as usual
    }

    @Override
    public void setBackground(Color color)
    {
        this.background = color;
    }

    @Override
    public Color getBackground()
    {
        return this.background;
    }

    @Override
    public void setStroke(Stroke s)
    {
        if (s != null)
        {
            this.stroke = s;
        }
    }

    @Override
    public Stroke getStroke()
    {
        return this.stroke;
    }

    @Override
    public Font getFont()
    {
        return this.font;
    }

    @Override
    public void setFont(Font font)
    {
        if (font != null)
        {
            this.font = font;
        }
    }

    @Override
    public FontMetrics getFontMetrics(Font f)
    {
        Graphics2D g = this.page.scratch.createGraphics();
        g.setRenderingHints(this.hints);
        FontMetrics metrics = g.getFontMetrics(f);
        g.dispose();
        return metrics;
    }

    @Override
    public FontRenderContext getFontRenderContext()
    {
        return new FontRenderContext(new AffineTransform(this.transform.getScaleX(), this.transform.getShearY(), this.transform.getShearX(),
                this.transform.getScaleY(), 0, 0), RenderingHints.VALUE_TEXT_ANTIALIAS_ON, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
    }

    @Override
    public void setRenderingHint(RenderingHints.Key hintKey, Object hintValue)
    {
        this.hints.put(hintKey, hintValue);
    }

    @Override
    public Object getRenderingHint(RenderingHints.Key hintKey)
    {
        return this.hints.get(hintKey);
    }

    @Override
    public void setRenderingHints(Map<?, ?> hints)
    {
        this.hints.clear();
        this.hints.putAll(hints);
    }

    @Override
    public void addRenderingHints(Map<?, ?> hints)
    {
        this.hints.putAll(hints);
    }

    @Override
    public RenderingHints getRenderingHints()
    {
        return (RenderingHints) this.hints.clone();
    }

    @Override
    public void translate(int x, int y)
    {
        this.transform.translate(x, y);
    }

    @Override
    public void translate(double tx, double ty)
    {
        this.transform.translate(tx, ty);
    }

    @Override
    public void rotate(double theta)
    {
        this.transform.rotate(theta);
    }

    @Override
    public void rotate(double theta, double x, double y)
    {
        this.transform.rotate(theta, x, y);
    }

    @Override
    public void scale(double sx, double sy)
    {
        this.transform.scale(sx, sy);
    }

    @Override
    public void shear(double shx, double shy)
    {
        this.transform.shear(shx, shy);
    }

    @Override
    public void transform(AffineTransform tx)
    {
        this.transform.concatenate(tx);
    }

    @Override
    public void setTransform(AffineTransform tx)
    {
        this.transform = new AffineTransform(tx);
    }

    @Override
    public AffineTransform getTransform()
    {
        return new AffineTransform(this.transform);
    }

    @Override
    public Shape getClip()
    {
        if (this.clip == null)
        {
            return null;
        }
        try
        {
            return this.transform.createInverse().createTransformedShape(this.clip);
        }
        catch (NoninvertibleTransformException e)
        {
            return null;
        }
    }

    @Override
    public Rectangle getClipBounds()
    {
        Shape userClip = getClip();
        return userClip == null ? null : userClip.getBounds();
    }

    @Override
    public void clipRect(int x, int y, int width, int height)
    {
        clip(new Rectangle(x, y, width, height));
    }

    @Override
    public void setClip(int x, int y, int width, int height)
    {
        setClip(new Rectangle(x, y, width, height));
    }

    @Override
    public void setClip(Shape clip)
    {
        this.clip = clip == null ? null : new Area(this.transform.createTransformedShape(clip));
    }

    @Override
    public void clip(Shape s)
    {
        if (s == null)
        {
            this.clip = null;
            return;
        }
        Area added = new Area(this.transform.createTransformedShape(s));
        if (this.clip == null)
        {
            this.clip = added;
        }
        else
        {
            this.clip.intersect(added);
        }
    }

    // ---------------------------------------------------------------- PDF helpers

    /**
     * A number with at most 4 decimals. Written digit by digit, as a page holds tens of thousands of them, which String.format makes
     * very slowly
     */
    private static String num(double value)
    {
        long scaled = Math.round(Math.abs(value) * 10000);
        if (scaled == 0)
        {
            return "0";
        }
        StringBuilder text = new StringBuilder();
        if (value < 0)
        {
            text.append('-');
        }
        text.append(scaled / 10000);
        int decimals = (int) (scaled % 10000);
        if (decimals > 0)
        {
            text.append('.');
            for (int unit = 1000; decimals > 0; unit /= 10)
            {
                text.append((char) ('0' + decimals / unit));
                decimals %= unit;
            }
        }
        return text.toString();
    }

    private static byte[] ascii(String s)
    {
        return s.getBytes(StandardCharsets.ISO_8859_1);
    }

    private static byte[] stream(String dictionary, byte[] data)
    {
        ByteArrayOutputStream out = new ByteArrayOutputStream(data.length + 100);
        out.writeBytes(ascii("<< " + dictionary + " /Length " + data.length + " >>\nstream\n"));
        out.writeBytes(data);
        out.writeBytes(ascii("\nendstream"));
        return out.toByteArray();
    }

    private static byte[] deflate(byte[] data)
    {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try (DeflaterOutputStream deflater = new DeflaterOutputStream(out, new Deflater(Deflater.BEST_COMPRESSION)))
        {
            deflater.write(data);
        }
        catch (IOException e)
        {
            throw new IllegalStateException(e);
        }
        return out.toByteArray();
    }

    private final Page page;
    private AffineTransform transform = new AffineTransform();
    /** In device space, null = no clip */
    private Area clip;
    private Paint paint = Color.BLACK;
    private Color color = Color.BLACK;
    private Color background = Color.WHITE;
    private Stroke stroke = new BasicStroke();
    private Font font;
    private Composite composite = AlphaComposite.SrcOver;
    private RenderingHints hints = new RenderingHints(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
}
