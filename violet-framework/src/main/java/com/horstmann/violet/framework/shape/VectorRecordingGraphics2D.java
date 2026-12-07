package com.horstmann.violet.framework.shape;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics;
import java.awt.Rectangle;
import java.awt.Shape;
import java.awt.geom.AffineTransform;
import java.awt.geom.Area;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import javax.imageio.ImageIO;

import com.horstmann.violet.framework.file.export.PdfGraphics2D;

/**
 * A Graphics2D recording what is drawn as the figures of a vector shape (see {@link VectorDrawing}), in device space: a plain
 * line drawn with a {@link BasicStroke} stays a line (so that it keeps its thickness when the shape is stretched), any other
 * stroke and every fill (texts are filled glyph outlines) become filled figures, images and gradients become pictures. The
 * clip is applied to the fills. Each figure tells the part it was drawn for ({@link #setPart(String)}), so that a group can be
 * split again. Built on {@link PdfGraphics2D}, which keeps the state (transform, clip, colors, copies).
 */
class VectorRecordingGraphics2D extends PdfGraphics2D
{
    /**
     * A figure, in device space
     *
     * @param path filled with the even-odd rule, drawn whole
     * @param fill color of its closed parts, or null
     * @param line color of its lines, or null
     * @param weight width of its lines
     * @param dashed true for dashed lines
     * @param png the picture drawn in the box of its path, or null
     * @param part the element it was drawn for, or null
     */
    record RecordedFigure(Path2D path, Color fill, Color line, double weight, boolean dashed, byte[] png, String part)
    {
    }

    /** What every copy made by {@link #create()} shares */
    private static class Recording
    {
        final List<RecordedFigure> figures = new ArrayList<RecordedFigure>();
        String part;
    }

    VectorRecordingGraphics2D()
    {
        super(1, 1);
        this.recording = new Recording();
    }

    private VectorRecordingGraphics2D(VectorRecordingGraphics2D other)
    {
        super(other);
        this.recording = other.recording;
    }

    /**
     * @param part the element the next figures are drawn for, null for none
     */
    void setPart(String part)
    {
        this.recording.part = part;
    }

    /**
     * @return the figures recorded, in drawing order
     */
    List<RecordedFigure> getFigures()
    {
        return this.recording.figures;
    }

    @Override
    public Graphics create()
    {
        return new VectorRecordingGraphics2D(this);
    }

    @Override
    public void draw(Shape s)
    {
        if (s == null)
        {
            return;
        }
        if (!(getStroke() instanceof BasicStroke) || !(getPaint() instanceof Color))
        {
            super.draw(s);
            return;
        }
        BasicStroke stroke = (BasicStroke) getStroke();
        AffineTransform transform = getTransform();
        Shape deviceShape = transform.createTransformedShape(s);
        Area clip = getDeviceClip();
        if (clip != null)
        {
            Rectangle2D bounds = transform.createTransformedShape(stroke.createStrokedShape(s)).getBounds2D();
            if (!clip.intersects(bounds))
            {
                return;
            }
            if (!clip.contains(bounds))
            {
                // Partly clipped: its visible outline only
                super.draw(s);
                return;
            }
        }
        Color color = withExtraAlpha((Color) getPaint());
        if (color.getAlpha() == 0)
        {
            return;
        }
        double scale = Math.sqrt(Math.abs(transform.getDeterminant()));
        double weight = stroke.getLineWidth() * scale;
        add(new RecordedFigure(new Path2D.Double(deviceShape), null, color, weight, stroke.getDashArray() != null, null,
                this.recording.part));
    }

    @Override
    protected void fillWithColor(Shape deviceShape, Color c)
    {
        Color color = withExtraAlpha(c);
        if (color.getAlpha() == 0)
        {
            return;
        }
        Shape shape = deviceShape;
        Area clip = getDeviceClip();
        if (clip != null)
        {
            Rectangle2D bounds = deviceShape.getBounds2D();
            if (!clip.intersects(bounds))
            {
                return;
            }
            if (!clip.contains(bounds))
            {
                Area visible = new Area(deviceShape);
                visible.intersect(clip);
                if (visible.isEmpty())
                {
                    return;
                }
                shape = visible;
            }
        }
        Path2D path = new Path2D.Double(Path2D.WIND_EVEN_ODD);
        path.append(shape, false);
        add(new RecordedFigure(path, color, null, 1, false, null, this.recording.part));
    }

    @Override
    protected void placeImage(BufferedImage image, AffineTransform toDevice, float alpha)
    {
        if (alpha <= 0)
        {
            return;
        }
        Shape box = toDevice.createTransformedShape(new Rectangle(image.getWidth(), image.getHeight())).getBounds2D();
        Area clip = getDeviceClip();
        if (clip != null && !clip.intersects(box.getBounds2D()))
        {
            return;
        }
        try
        {
            ByteArrayOutputStream png = new ByteArrayOutputStream();
            if (!ImageIO.write(image, "png", png))
            {
                return;
            }
            add(new RecordedFigure(new Path2D.Double(box), null, null, 1, false, png.toByteArray(), this.recording.part));
        }
        catch (IOException | RuntimeException e)
        {
            // A picture that can't be written is left out
        }
    }

    /**
     * Adds a figure, unless it draws nothing; a plain fill following another of the same color and part, apart from it, joins it (the glyphs of a text
     * make one figure instead of one each)
     */
    private void add(RecordedFigure figure)
    {
        Rectangle2D bounds = figure.path().getBounds2D();
        if (figure.path().getCurrentPoint() == null || bounds.getWidth() == 0 && bounds.getHeight() == 0)
        {
            // Draws nothing (an empty arrow head...), and would stretch the box of the drawing to its origin
            return;
        }
        List<RecordedFigure> figures = this.recording.figures;
        if (!figures.isEmpty() && figure.fill() != null && figure.line() == null && figure.png() == null)
        {
            RecordedFigure last = figures.get(figures.size() - 1);
            if (last.fill() != null && last.line() == null && last.png() == null && last.fill().equals(figure.fill())
                    && java.util.Objects.equals(last.part(), figure.part())
                    && !last.path().getBounds2D().intersects(figure.path().getBounds2D()))
            {
                last.path().append(figure.path(), false);
                return;
            }
        }
        figures.add(figure);
    }

    private Color withExtraAlpha(Color c)
    {
        float extra = getExtraAlpha();
        if (extra >= 1)
        {
            return c;
        }
        return new Color(c.getRed(), c.getGreen(), c.getBlue(), Math.round(c.getAlpha() * Math.max(0, extra)));
    }

    private final Recording recording;
}
