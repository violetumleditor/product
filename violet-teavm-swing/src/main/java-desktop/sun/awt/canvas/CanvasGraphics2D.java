package sun.awt.canvas;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GraphicsConfiguration;
import java.awt.Image;
import java.awt.LinearGradientPaint;
import java.awt.MultipleGradientPaint;
import java.awt.Paint;
import java.awt.RadialGradientPaint;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.RenderingHints.Key;
import java.awt.Shape;
import java.awt.Stroke;
import java.awt.TexturePaint;
import java.awt.font.FontRenderContext;
import java.awt.font.GlyphVector;
import java.awt.font.TextLayout;
import java.awt.geom.AffineTransform;
import java.awt.geom.Arc2D;
import java.awt.geom.Area;
import java.awt.geom.Ellipse2D;
import java.awt.geom.GeneralPath;
import java.awt.geom.Line2D;
import java.awt.geom.NoninvertibleTransformException;
import java.awt.geom.PathIterator;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.awt.image.BufferedImageOp;
import java.awt.image.ImageObserver;
import java.awt.image.MultiResolutionImage;
import java.awt.image.RenderedImage;
import java.awt.image.renderable.RenderableImage;
import java.text.AttributedCharacterIterator;
import java.util.Map;

import org.teavm.jso.JSObject;

import sun.awt.ConstrainableGraphics;

/**
 * Draws on a canvas.
 * <p>
 * The paths are given to it in pixels, the transform of the canvas being only used for the width of the lines, the texts, the
 * images and the gradients. Several graphics draw on the same canvas: the one drawing gives it its clip and colors again when
 * another one drew before.
 */
public final class CanvasGraphics2D extends Graphics2D implements ConstrainableGraphics
{
    /**
     * @param surface drawn on
     * @param scaleX pixels per unit
     */
    public CanvasGraphics2D(CanvasSurface surface, double scaleX, double scaleY, Color foreground, Color background, Font font)
    {
        this.surface = surface;
        this.transform = AffineTransform.getScaleInstance(scaleX, scaleY);
        this.color = foreground == null ? Color.BLACK : foreground;
        this.paint = this.color;
        this.background = background == null ? Color.WHITE : background;
        this.font = font == null ? DEFAULT_FONT : font;
        this.right = surface.width;
        this.bottom = surface.height;
        this.rightmost = this.right;
        this.bottommost = this.bottom;
        this.hints = new RenderingHints(null);
    }

    private CanvasGraphics2D(CanvasGraphics2D model)
    {
        this.surface = model.surface;
        this.transform = new AffineTransform(model.transform);
        this.color = model.color;
        this.paint = model.paint;
        this.background = model.background;
        this.font = model.font;
        this.stroke = model.stroke;
        this.composite = model.composite;
        this.left = model.left;
        this.top = model.top;
        this.right = model.right;
        this.bottom = model.bottom;
        this.leftmost = model.leftmost;
        this.topmost = model.topmost;
        this.rightmost = model.rightmost;
        this.bottommost = model.bottommost;
        this.clipShapes = model.clipShapes;
        this.isBounded = model.isBounded;
        this.hints = (RenderingHints) model.hints.clone();
        this.isAntialiased = model.isAntialiased;
        this.isStrokePure = model.isStrokePure;
        this.isSmooth = model.isSmooth;
    }

    /**
     * Moves the origin and limits the drawing to a part of the surface, whatever clip is set afterwards
     */
    @Override
    public void constrain(int x, int y, int width, int height)
    {
        translate(x, y);
        clipRect(0, 0, width, height);
        this.leftmost = this.left;
        this.topmost = this.top;
        this.rightmost = this.right;
        this.bottommost = this.bottom;
    }

    /** A part of the clip which is not a rectangle, in pixels, with what was clipped before */
    private static final class ClipShape
    {
        ClipShape(Shape shape, ClipShape next)
        {
            this.shape = shape;
            this.next = next;
        }

        private final Shape shape;
        private final ClipShape next;
    }

    // State of the canvas

    /** @return false when there is nothing to draw */
    private boolean prepare()
    {
        if (this.right <= this.left || this.bottom <= this.top)
        {
            return false;
        }
        if (this.surface.owner != this || this.isClipChanged)
        {
            JSObject context = this.surface.context;
            this.surface.owner = this;
            this.isClipChanged = false;
            Canvas2D.resetState(context);
            if (this.left > 0 || this.top > 0 || this.right < this.surface.width || this.bottom < this.surface.height)
            {
                Canvas2D.clipRect(context, this.left, this.top, this.right - this.left, this.bottom - this.top);
            }
            for (ClipShape clip = this.clipShapes; clip != null; clip = clip.next)
            {
                boolean isEvenOdd = sendPath(clip.shape.getPathIterator(null), false, false);
                Canvas2D.clip(context, isEvenOdd);
            }
            this.sentPaint = null;
            this.sentStroke = null;
            this.sentFont = null;
            this.sentComposite = AlphaComposite.SrcOver;
            this.isSentSmooth = true;
        }
        if (this.sentComposite != this.composite)
        {
            this.sentComposite = this.composite;
            sendComposite();
        }
        return true;
    }

    private void sendComposite()
    {
        String operation = "source-over";
        double alpha = 1;
        if (this.composite instanceof AlphaComposite)
        {
            AlphaComposite value = (AlphaComposite) this.composite;
            alpha = value.getAlpha();
            switch (value.getRule())
            {
            case AlphaComposite.CLEAR:
                operation = "destination-out";
                alpha = 1;
                break;
            case AlphaComposite.DST_OVER:
                operation = "destination-over";
                break;
            case AlphaComposite.SRC_IN:
                operation = "source-in";
                break;
            case AlphaComposite.DST_IN:
                operation = "destination-in";
                break;
            case AlphaComposite.SRC_OUT:
                operation = "source-out";
                break;
            case AlphaComposite.DST_OUT:
                operation = "destination-out";
                break;
            case AlphaComposite.SRC_ATOP:
                operation = "source-atop";
                break;
            case AlphaComposite.DST_ATOP:
                operation = "destination-atop";
                break;
            case AlphaComposite.XOR:
                operation = "xor";
                break;
            default:
            }
        }
        else if (this.composite instanceof XorComposite)
        {
            operation = "difference";
        }
        Canvas2D.setComposite(this.surface.context, operation, alpha);
    }

    /** With the rule SRC, what is drawn replaces what was there: erased first, the canvas having this rule for its whole area only */
    private boolean isReplacing()
    {
        if (!(this.composite instanceof AlphaComposite) || ((AlphaComposite) this.composite).getRule() != AlphaComposite.SRC)
        {
            return false;
        }
        return ((AlphaComposite) this.composite).getAlpha() < 1 || this.paint == null
                || this.paint.getTransparency() != java.awt.Transparency.OPAQUE;
    }

    private boolean isClearing()
    {
        return this.composite instanceof AlphaComposite && ((AlphaComposite) this.composite).getRule() == AlphaComposite.CLEAR;
    }

    private void sendPaint()
    {
        Paint wanted = isClearing() ? Color.BLACK : this.paint;
        if (this.sentPaint == wanted)
        {
            return;
        }
        this.sentPaint = wanted;
        JSObject context = this.surface.context;
        this.isPaintTransformed = false;
        if (wanted instanceof Color)
        {
            Canvas2D.setStyle(context, toCss((Color) wanted));
        }
        else if (wanted instanceof GradientPaint)
        {
            this.isPaintTransformed = true;
            sendGradient((GradientPaint) wanted);
        }
        else if (wanted instanceof MultipleGradientPaint)
        {
            this.isPaintTransformed = true;
            sendGradient((MultipleGradientPaint) wanted);
        }
        else if (wanted instanceof TexturePaint)
        {
            this.isPaintTransformed = true;
            TexturePaint texture = (TexturePaint) wanted;
            Rectangle2D anchor = texture.getAnchorRect();
            BufferedImage image = texture.getImage();
            Canvas2D.setStyle(context, Canvas2D.createPattern(context, image.getDrawnSurface().canvas, anchor.getX(), anchor.getY(),
                    anchor.getWidth() / image.getWidth(), anchor.getHeight() / image.getHeight()));
        }
        else
        {
            Canvas2D.setStyle(context, "#808080");
        }
    }

    private void sendGradient(GradientPaint gradient)
    {
        Point2D p1 = gradient.getPoint1();
        Point2D p2 = gradient.getPoint2();
        JSObject context = this.surface.context;
        if (!gradient.isCyclic())
        {
            JSObject result = Canvas2D.createLinearGradient(context, p1.getX(), p1.getY(), p2.getX(), p2.getY());
            Canvas2D.addStop(result, 0, toCss(gradient.getColor1()));
            Canvas2D.addStop(result, 1, toCss(gradient.getColor2()));
            Canvas2D.setStyle(context, result);
            return;
        }
        // To and fro, enough times for what is drawn here
        double dx = p2.getX() - p1.getX();
        double dy = p2.getY() - p1.getY();
        JSObject result = Canvas2D.createLinearGradient(context, p1.getX() - CYCLES * dx, p1.getY() - CYCLES * dy,
                p1.getX() + CYCLES * dx, p1.getY() + CYCLES * dy);
        for (int i = 0; i <= 2 * CYCLES; i++)
        {
            Canvas2D.addStop(result, i / (2.0 * CYCLES), toCss(i % 2 == 0 ? gradient.getColor1() : gradient.getColor2()));
        }
        Canvas2D.setStyle(context, result);
    }

    private void sendGradient(MultipleGradientPaint gradient)
    {
        JSObject context = this.surface.context;
        JSObject result;
        if (gradient instanceof LinearGradientPaint)
        {
            LinearGradientPaint linear = (LinearGradientPaint) gradient;
            result = Canvas2D.createLinearGradient(context, linear.getStartPoint().getX(), linear.getStartPoint().getY(),
                    linear.getEndPoint().getX(), linear.getEndPoint().getY());
        }
        else
        {
            RadialGradientPaint radial = (RadialGradientPaint) gradient;
            result = Canvas2D.createRadialGradient(context, radial.getFocusPoint().getX(), radial.getFocusPoint().getY(),
                    radial.getCenterPoint().getX(), radial.getCenterPoint().getY(), radial.getRadius());
        }
        float[] fractions = gradient.getFractions();
        Color[] colors = gradient.getColors();
        for (int i = 0; i < fractions.length; i++)
        {
            Canvas2D.addStop(result, fractions[i], toCss(colors[i]));
        }
        Canvas2D.setStyle(context, result);
    }

    static String toCss(Color color)
    {
        int rgb = color.getRGB();
        int alpha = rgb >>> 24;
        if (alpha == 255)
        {
            String hexadecimal = Integer.toHexString(rgb & 0xffffff);
            return "#000000".substring(0, 7 - hexadecimal.length()) + hexadecimal;
        }
        return "rgba(" + (rgb >> 16 & 255) + "," + (rgb >> 8 & 255) + "," + (rgb & 255) + "," + alpha / 255.0 + ")";
    }

    private void sendTransform(AffineTransform value)
    {
        Canvas2D.setTransform(this.surface.context, value.getScaleX(), value.getShearY(), value.getShearX(), value.getScaleY(),
                value.getTranslateX(), value.getTranslateY());
    }

    private void resetTransform()
    {
        Canvas2D.setTransform(this.surface.context, 1, 0, 0, 1, 0, 0);
    }

    /**
     * Gives a path to the canvas
     *
     * @param isNormalized true to bring the points to the pixels, so that the lines are sharp
     * @param isOdd true when the line is an odd number of pixels wide: its middle goes through the middle of a pixel
     * @return true for the even-odd winding rule
     */
    private boolean sendPath(PathIterator path, boolean isNormalized, boolean isOdd)
    {
        byte[] ops = pathOps;
        double[] points = pathPoints;
        int opCount = 0;
        int pointCount = 0;
        double shift = isOdd ? 0.5 : 0;
        double adjustX = 0;
        double adjustY = 0;
        double moveAdjustX = 0;
        double moveAdjustY = 0;
        while (!path.isDone())
        {
            if (opCount == ops.length)
            {
                ops = java.util.Arrays.copyOf(ops, opCount * 2);
                pathOps = ops;
            }
            if (pointCount + 6 > points.length)
            {
                points = java.util.Arrays.copyOf(points, pointCount * 2 + 6);
                pathPoints = points;
            }
            int op = path.currentSegment(segment);
            ops[opCount++] = (byte) op;
            int length = op == PathIterator.SEG_CLOSE ? 0 : op == PathIterator.SEG_CUBICTO ? 6 : op == PathIterator.SEG_QUADTO ? 4 : 2;
            if (isNormalized && length > 0)
            {
                double x = segment[length - 2];
                double y = segment[length - 1];
                double newAdjustX = (isOdd ? Math.floor(x) : Math.rint(x)) + shift - x;
                double newAdjustY = (isOdd ? Math.floor(y) : Math.rint(y)) + shift - y;
                if (length == 4)
                {
                    segment[0] += (adjustX + newAdjustX) / 2;
                    segment[1] += (adjustY + newAdjustY) / 2;
                }
                else if (length == 6)
                {
                    segment[0] += adjustX;
                    segment[1] += adjustY;
                    segment[2] += newAdjustX;
                    segment[3] += newAdjustY;
                }
                segment[length - 2] = x + newAdjustX;
                segment[length - 1] = y + newAdjustY;
                adjustX = newAdjustX;
                adjustY = newAdjustY;
                if (op == PathIterator.SEG_MOVETO)
                {
                    moveAdjustX = adjustX;
                    moveAdjustY = adjustY;
                }
            }
            else if (length == 0)
            {
                adjustX = moveAdjustX;
                adjustY = moveAdjustY;
            }
            for (int i = 0; i < length; i++)
            {
                points[pointCount++] = segment[i];
            }
            path.next();
        }
        Canvas2D.path(this.surface.context, ops, opCount, points);
        return path.getWindingRule() == PathIterator.WIND_EVEN_ODD;
    }

    // Shapes

    @Override
    public void fill(Shape shape)
    {
        if (this.paint == null || !prepare())
        {
            return;
        }
        if (shape instanceof Rectangle2D && isAligned())
        {
            Rectangle2D rectangle = (Rectangle2D) shape;
            fillDeviceRect(rectangle.getX(), rectangle.getY(), rectangle.getWidth(), rectangle.getHeight(), !this.isAntialiased);
            return;
        }
        if (!isInClip(shape, 0))
        {
            return;
        }
        boolean isEvenOdd = sendPath(shape.getPathIterator(this.transform), false, false);
        paintPath(isEvenOdd);
    }

    /** Fills the path given to the canvas */
    private void paintPath(boolean isEvenOdd)
    {
        JSObject context = this.surface.context;
        if (isReplacing())
        {
            erase(() -> Canvas2D.fill(context, isEvenOdd));
        }
        sendPaint();
        if (this.isPaintTransformed)
        {
            sendTransform(this.transform);
            Canvas2D.fill(context, isEvenOdd);
            resetTransform();
        }
        else
        {
            Canvas2D.fill(context, isEvenOdd);
        }
    }

    private void erase(Runnable drawing)
    {
        Canvas2D.setComposite(this.surface.context, "destination-out", 1);
        Canvas2D.setStyle(this.surface.context, "#000");
        this.sentPaint = null;
        drawing.run();
        sendComposite();
    }

    private boolean isAligned()
    {
        return this.transform.getShearX() == 0 && this.transform.getShearY() == 0;
    }

    /** Leaves out what lies away from the clip */
    private boolean isInClip(Shape shape, double margin)
    {
        Rectangle2D bounds = shape.getBounds2D();
        if (bounds == null)
        {
            return false;
        }
        double m = margin;
        double x1 = bounds.getX() - m;
        double y1 = bounds.getY() - m;
        double x2 = bounds.getMaxX() + m;
        double y2 = bounds.getMaxY() + m;
        double a = this.transform.getScaleX();
        double b = this.transform.getShearY();
        double c = this.transform.getShearX();
        double d = this.transform.getScaleY();
        double e = this.transform.getTranslateX();
        double f = this.transform.getTranslateY();
        double minX = Math.min(a * x1, a * x2) + Math.min(c * y1, c * y2) + e;
        double maxX = Math.max(a * x1, a * x2) + Math.max(c * y1, c * y2) + e;
        double minY = Math.min(b * x1, b * x2) + Math.min(d * y1, d * y2) + f;
        double maxY = Math.max(b * x1, b * x2) + Math.max(d * y1, d * y2) + f;
        return maxX >= this.left - 1 && minX <= this.right + 1 && maxY >= this.top - 1 && minY <= this.bottom + 1;
    }

    /**
     * Fills a rectangle whose sides stay horizontal and vertical
     *
     * @param isSharp true to fill whole pixels only: those whose middle lies in the rectangle
     */
    private void fillDeviceRect(double x, double y, double width, double height, boolean isSharp)
    {
        double x1 = x * this.transform.getScaleX() + this.transform.getTranslateX();
        double y1 = y * this.transform.getScaleY() + this.transform.getTranslateY();
        double x2 = x1 + width * this.transform.getScaleX();
        double y2 = y1 + height * this.transform.getScaleY();
        if (x2 < x1)
        {
            double swapped = x1;
            x1 = x2;
            x2 = swapped;
        }
        if (y2 < y1)
        {
            double swapped = y1;
            y1 = y2;
            y2 = swapped;
        }
        if (isSharp)
        {
            x1 = Math.ceil(x1 - 0.5);
            y1 = Math.ceil(y1 - 0.5);
            x2 = Math.ceil(x2 - 0.5);
            y2 = Math.ceil(y2 - 0.5);
        }
        // Nothing far away: a canvas loses its precision
        x1 = Math.max(x1, this.left - 2);
        y1 = Math.max(y1, this.top - 2);
        double w = Math.min(x2, this.right + 2) - x1;
        double h = Math.min(y2, this.bottom + 2) - y1;
        if (w <= 0 || h <= 0)
        {
            return;
        }
        JSObject context = this.surface.context;
        if (isReplacing())
        {
            Canvas2D.clearRect(context, x1, y1, w, h);
        }
        sendPaint();
        if (this.isPaintTransformed)
        {
            Canvas2D.path(context, new byte[] { 0, 1, 1, 1, 4 }, 5,
                    new double[] { x1, y1, x1 + w, y1, x1 + w, y1 + h, x1, y1 + h });
            paintPath(false);
            return;
        }
        Canvas2D.fillRect(context, x1, y1, w, h);
    }

    @Override
    public void draw(Shape shape)
    {
        if (this.paint == null || !prepare())
        {
            return;
        }
        if (!(this.stroke instanceof BasicStroke))
        {
            fill(this.stroke.createStrokedShape(shape));
            return;
        }
        BasicStroke basic = (BasicStroke) this.stroke;
        double margin = basic.getLineWidth() * (basic.getLineJoin() == BasicStroke.JOIN_MITER ? Math.min(4, basic.getMiterLimit()) : 1) + 1;
        if (!isInClip(shape, margin))
        {
            return;
        }
        double scale = Math.sqrt(Math.abs(this.transform.getDeterminant()));
        double width = basic.getLineWidth() * scale;
        // The thinnest line is one pixel wide
        double least = this.isAntialiased ? 0 : 1;
        double drawnWidth = width == 0 ? 1 : Math.max(least, width);
        boolean isOdd = Math.max(1, Math.round(drawnWidth)) % 2 == 1;
        JSObject context = this.surface.context;
        sendPath(shape.getPathIterator(this.transform), !this.isStrokePure, isOdd);
        boolean isUniform = isAligned() ? Math.abs(this.transform.getScaleX()) == Math.abs(this.transform.getScaleY())
                : Math.abs(this.transform.getScaleX() * this.transform.getShearX()
                        + this.transform.getScaleY() * this.transform.getShearY()) < 1e-6
                        && Math.abs(Math.hypot(this.transform.getScaleX(), this.transform.getShearY())
                                - Math.hypot(this.transform.getShearX(), this.transform.getScaleY())) < 1e-6;
        if (isReplacing())
        {
            sendStroke(basic, drawnWidth, scale);
            erase(() -> Canvas2D.stroke(context));
        }
        sendPaint();
        if (isUniform && !this.isPaintTransformed)
        {
            sendStroke(basic, drawnWidth, scale);
            Canvas2D.stroke(context);
            return;
        }
        sendStroke(basic, drawnWidth / (scale == 0 ? 1 : scale), 1);
        sendTransform(this.transform);
        Canvas2D.stroke(context);
        resetTransform();
    }

    private void sendStroke(BasicStroke basic, double width, double scale)
    {
        if (this.sentStroke == basic && this.sentStrokeWidth == width && this.sentStrokeScale == scale)
        {
            return;
        }
        this.sentStroke = basic;
        this.sentStrokeWidth = width;
        this.sentStrokeScale = scale;
        float[] dash = basic.getDashArray();
        if (dash != null)
        {
            for (int i = 0; i < dash.length; i++)
            {
                dash[i] *= (float) scale;
            }
        }
        Canvas2D.setStroke(this.surface.context, width, basic.getEndCap(), basic.getLineJoin(), basic.getMiterLimit(), dash == null ? NO_DASH : dash,
                basic.getDashPhase() * scale);
    }

    /** A thin plain line without antialiasing is made of whole pixels */
    private boolean isPixelStroke()
    {
        return !this.isAntialiased && isAligned() && this.stroke instanceof BasicStroke
                && ((BasicStroke) this.stroke).getDashArray() == null && ((BasicStroke) this.stroke).getLineWidth() <= 1
                && this.transform.getScaleX() > 0 && this.transform.getScaleY() > 0;
    }

    /** Pixels of a line one unit wide */
    private double getPixelWidth(double scale)
    {
        return Math.max(1, Math.round(scale)) / scale;
    }

    @Override
    public void drawLine(int x1, int y1, int x2, int y2)
    {
        if ((x1 == x2 || y1 == y2) && isPixelStroke())
        {
            if (this.paint != null && prepare())
            {
                double w = getPixelWidth(this.transform.getScaleX());
                double h = getPixelWidth(this.transform.getScaleY());
                fillDeviceRect(Math.min(x1, x2), Math.min(y1, y2), Math.abs(x2 - x1) + w, Math.abs(y2 - y1) + h, true);
            }
            return;
        }
        draw(new Line2D.Double(x1, y1, x2, y2));
    }

    @Override
    public void drawRect(int x, int y, int width, int height)
    {
        if (width < 0 || height < 0)
        {
            return;
        }
        if (isPixelStroke() && this.paint != null)
        {
            if (prepare())
            {
                double w = getPixelWidth(this.transform.getScaleX());
                double h = getPixelWidth(this.transform.getScaleY());
                fillDeviceRect(x, y, width + w, h, true);
                if (height > 0)
                {
                    fillDeviceRect(x, y + height, width + w, h, true);
                    fillDeviceRect(x, y + h, w, height - h, true);
                    if (width > 0)
                    {
                        fillDeviceRect(x + width, y + h, w, height - h, true);
                    }
                }
            }
            return;
        }
        draw(new Rectangle(x, y, width, height));
    }

    @Override
    public void fillRect(int x, int y, int width, int height)
    {
        if (width > 0 && height > 0)
        {
            fill(new Rectangle(x, y, width, height));
        }
    }

    @Override
    public void clearRect(int x, int y, int width, int height)
    {
        Paint savedPaint = this.paint;
        Composite savedComposite = this.composite;
        this.paint = this.background;
        this.composite = AlphaComposite.Src;
        fillRect(x, y, width, height);
        this.paint = savedPaint;
        this.composite = savedComposite;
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
        draw(new Arc2D.Double(x, y, width, height, startAngle, arcAngle, Arc2D.OPEN));
    }

    @Override
    public void fillArc(int x, int y, int width, int height, int startAngle, int arcAngle)
    {
        fill(new Arc2D.Double(x, y, width, height, startAngle, arcAngle, Arc2D.PIE));
    }

    private static GeneralPath createPath(int[] xPoints, int[] yPoints, int nPoints, boolean isClosed)
    {
        GeneralPath result = new GeneralPath(GeneralPath.WIND_EVEN_ODD, nPoints + 1);
        for (int i = 0; i < nPoints; i++)
        {
            if (i == 0)
            {
                result.moveTo(xPoints[i], yPoints[i]);
            }
            else
            {
                result.lineTo(xPoints[i], yPoints[i]);
            }
        }
        if (isClosed && nPoints > 0)
        {
            result.closePath();
        }
        return result;
    }

    @Override
    public void drawPolyline(int[] xPoints, int[] yPoints, int nPoints)
    {
        draw(createPath(xPoints, yPoints, nPoints, false));
    }

    @Override
    public void drawPolygon(int[] xPoints, int[] yPoints, int nPoints)
    {
        draw(createPath(xPoints, yPoints, nPoints, true));
    }

    @Override
    public void fillPolygon(int[] xPoints, int[] yPoints, int nPoints)
    {
        fill(createPath(xPoints, yPoints, nPoints, true));
    }

    @Override
    public void copyArea(int x, int y, int width, int height, int dx, int dy)
    {
        if (!isAligned() || !prepare())
        {
            return;
        }
        double sx = this.transform.getScaleX();
        double sy = this.transform.getScaleY();
        double toX = Math.rint((x + dx) * sx + this.transform.getTranslateX());
        double toY = Math.rint((y + dy) * sy + this.transform.getTranslateY());
        double w = Math.rint(width * sx);
        double h = Math.rint(height * sy);
        double shiftX = Math.rint(dx * sx);
        double shiftY = Math.rint(dy * sy);
        // Only what is shown is copied
        double x1 = Math.max(Math.max(toX, this.left), shiftX);
        double y1 = Math.max(Math.max(toY, this.top), shiftY);
        double x2 = Math.min(Math.min(toX + w, this.right), this.surface.width + shiftX);
        double y2 = Math.min(Math.min(toY + h, this.bottom), this.surface.height + shiftY);
        if (x2 > x1 && y2 > y1)
        {
            Canvas2D.drawImage(this.surface.context, this.surface.canvas, x1 - shiftX, y1 - shiftY, x2 - x1, y2 - y1, x1, y1, x2 - x1,
                    y2 - y1);
        }
    }

    // Texts

    @Override
    public void drawString(String text, int x, int y)
    {
        drawString(text, (float) x, (float) y);
    }

    @Override
    public void drawString(String text, float x, float y)
    {
        if (text == null)
        {
            throw new NullPointerException("String is null");
        }
        drawText(this.font, text, x, y);
    }

    private void drawText(Font usedFont, String text, float x, float y)
    {
        if (text.isEmpty() || this.paint == null || !prepare())
        {
            return;
        }
        String css = usedFont.getFace().getCssFont(usedFont.getSize2D());
        if (css == null || isReplacing())
        {
            fill(new CanvasGlyphVector(usedFont, getFontRenderContext(), text).getOutline(x, y));
            return;
        }
        double height = usedFont.getSize2D() * 1.5;
        if (!isInClip(new Rectangle2D.Double(x, y - height, usedFont.getWidth(text, 0, text.length()), 2 * height), height))
        {
            return;
        }
        JSObject context = this.surface.context;
        if (!css.equals(this.sentFont))
        {
            this.sentFont = css;
            Canvas2D.setFont(context, css);
        }
        sendPaint();
        AffineTransform textTransform = new AffineTransform(this.transform);
        textTransform.translate(x, y);
        if (usedFont.isTransformed())
        {
            textTransform.concatenate(usedFont.getTransform());
        }
        if (isAligned())
        {
            // The baseline on a pixel, sharper
            textTransform = new AffineTransform(textTransform.getScaleX(), textTransform.getShearY(), textTransform.getShearX(),
                    textTransform.getScaleY(), textTransform.getTranslateX(), Math.rint(textTransform.getTranslateY()));
        }
        sendTransform(textTransform);
        Canvas2D.fillText(context, text.indexOf('\t') < 0 && text.indexOf('\n') < 0 ? text : text.replace("\t", "").replace("\n", ""), 0, 0);
        resetTransform();
    }

    @Override
    public void drawString(AttributedCharacterIterator iterator, int x, int y)
    {
        drawString(iterator, (float) x, (float) y);
    }

    @Override
    public void drawString(AttributedCharacterIterator iterator, float x, float y)
    {
        new TextLayout(iterator, getFontRenderContext()).draw(this, x, y);
    }

    @Override
    public void drawGlyphVector(GlyphVector glyphs, float x, float y)
    {
        String text = glyphs instanceof CanvasGlyphVector ? ((CanvasGlyphVector) glyphs).getPlainText() : null;
        if (text != null && glyphs.getFont().getFace().getCssFont(1) != null)
        {
            drawText(glyphs.getFont(), text, x, y);
            return;
        }
        fill(glyphs.getOutline(x, y));
    }

    @Override
    public FontRenderContext getFontRenderContext()
    {
        if (this.fontRenderContext == null)
        {
            AffineTransform scale = new AffineTransform(this.transform.getScaleX(), this.transform.getShearY(), this.transform.getShearX(),
                    this.transform.getScaleY(), 0, 0);
            this.fontRenderContext = new FontRenderContext(scale, true, true);
        }
        return this.fontRenderContext;
    }

    @Override
    public Font getFont()
    {
        return this.font;
    }

    @Override
    public void setFont(Font newFont)
    {
        if (newFont != null)
        {
            this.font = newFont;
        }
    }

    @Override
    public FontMetrics getFontMetrics(Font f)
    {
        return CanvasToolkit.getMetrics(f);
    }

    // Images

    private boolean drawImagePart(Image image, double dx1, double dy1, double dx2, double dy2, double sx1, double sy1, double sx2,
            double sy2, Color bgcolor, AffineTransform extra)
    {
        if (image == null)
        {
            return true;
        }
        if (dx1 == dx2 || dy1 == dy2 || !prepare())
        {
            return true;
        }
        Image drawn = image;
        if (image instanceof MultiResolutionImage)
        {
            double ratioX = Math.abs((dx2 - dx1) / (sx2 - sx1) * this.transform.getScaleX());
            double ratioY = Math.abs((dy2 - dy1) / (sy2 - sy1) * this.transform.getScaleY());
            int width = image.getWidth(null);
            int height = image.getHeight(null);
            drawn = ((MultiResolutionImage) image).getResolutionVariant(Math.max(1, width * ratioX), Math.max(1, height * ratioY));
            double fx = (double) drawn.getWidth(null) / width;
            double fy = (double) drawn.getHeight(null) / height;
            return drawBitmap(CanvasImages.toBufferedImage(drawn), dx1, dy1, dx2, dy2, sx1 * fx, sy1 * fy, sx2 * fx, sy2 * fy, bgcolor,
                    extra);
        }
        return drawBitmap(CanvasImages.toBufferedImage(drawn), dx1, dy1, dx2, dy2, sx1, sy1, sx2, sy2, bgcolor, extra);
    }

    private boolean drawBitmap(BufferedImage image, double dx1, double dy1, double dx2, double dy2, double sx1, double sy1, double sx2,
            double sy2, Color bgcolor, AffineTransform extra)
    {
        if (image == null)
        {
            return true;
        }
        CanvasSurface source = image.getDrawnSurface();
        // Drawing the image may have used another graphics of this surface
        if (!prepare())
        {
            return true;
        }
        JSObject context = this.surface.context;
        AffineTransform total = new AffineTransform(this.transform);
        if (extra != null)
        {
            total.concatenate(extra);
        }
        double fromX = Math.min(sx1, sx2);
        double fromY = Math.min(sy1, sy2);
        double fromWidth = Math.abs(sx2 - sx1);
        double fromHeight = Math.abs(sy2 - sy1);
        total.translate(sx2 < sx1 ? dx2 : dx1, sy2 < sy1 ? dy2 : dy1);
        double width = sx2 < sx1 ? dx1 - dx2 : dx2 - dx1;
        double height = sy2 < sy1 ? dy1 - dy2 : dy2 - dy1;
        total.scale(width < 0 ? -1 : 1, height < 0 ? -1 : 1);
        width = Math.abs(width);
        height = Math.abs(height);
        boolean isStraight = total.getShearX() == 0 && total.getShearY() == 0 && total.getScaleX() > 0 && total.getScaleY() > 0;
        if (isStraight)
        {
            // On whole pixels, as AWT does: an image copied as it is stays sharp
            double x1 = Math.rint(total.getTranslateX());
            double y1 = Math.rint(total.getTranslateY());
            double x2 = Math.rint(total.getTranslateX() + width * total.getScaleX());
            double y2 = Math.rint(total.getTranslateY() + height * total.getScaleY());
            if (x2 <= this.left || x1 >= this.right || y2 <= this.top || y1 >= this.bottom)
            {
                return true;
            }
            total = AffineTransform.getTranslateInstance(x1, y1);
            width = x2 - x1;
            height = y2 - y1;
        }
        if (width == 0 || height == 0)
        {
            return true;
        }
        boolean isScaled = !isStraight || width != fromWidth || height != fromHeight;
        boolean isSmoothWanted = !isScaled || this.isSmooth;
        if (this.isSentSmooth != isSmoothWanted)
        {
            this.isSentSmooth = isSmoothWanted;
            Canvas2D.setSmoothing(context, isSmoothWanted);
        }
        if (isReplacing())
        {
            sendTransform(total);
            Canvas2D.clearRect(context, 0, 0, width, height);
        }
        sendTransform(total);
        if (bgcolor != null)
        {
            this.sentPaint = null;
            Canvas2D.setStyle(context, toCss(bgcolor));
            Canvas2D.fillRect(context, 0, 0, width, height);
        }
        Canvas2D.drawImage(context, source.canvas, fromX, fromY, fromWidth, fromHeight, 0, 0, width, height);
        resetTransform();
        return true;
    }

    @Override
    public boolean drawImage(Image img, AffineTransform xform, ImageObserver obs)
    {
        if (img == null)
        {
            return true;
        }
        int width = img.getWidth(null);
        int height = img.getHeight(null);
        return drawImagePart(img, 0, 0, width, height, 0, 0, width, height, null, xform);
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
        else if (img != null)
        {
            BufferedImage copy = new BufferedImage(img.getColorModel(), img.copyData(null), img.getColorModel().isAlphaPremultiplied(), null);
            drawImage(copy, xform, null);
        }
    }

    @Override
    public void drawRenderableImage(RenderableImage img, AffineTransform xform)
    {
        drawRenderedImage(img.createDefaultRendering(), xform);
    }

    @Override
    public boolean drawImage(Image img, int x, int y, ImageObserver observer)
    {
        return drawImage(img, x, y, null, observer);
    }

    @Override
    public boolean drawImage(Image img, int x, int y, int width, int height, ImageObserver observer)
    {
        return drawImage(img, x, y, width, height, null, observer);
    }

    @Override
    public boolean drawImage(Image img, int x, int y, Color bgcolor, ImageObserver observer)
    {
        return img == null || drawImage(img, x, y, img.getWidth(null), img.getHeight(null), bgcolor, observer);
    }

    @Override
    public boolean drawImage(Image img, int x, int y, int width, int height, Color bgcolor, ImageObserver observer)
    {
        return img == null || drawImagePart(img, x, y, (double) x + width, (double) y + height, 0, 0, img.getWidth(null),
                img.getHeight(null), bgcolor, null);
    }

    @Override
    public boolean drawImage(Image img, int dx1, int dy1, int dx2, int dy2, int sx1, int sy1, int sx2, int sy2, ImageObserver observer)
    {
        return drawImagePart(img, dx1, dy1, dx2, dy2, sx1, sy1, sx2, sy2, null, null);
    }

    @Override
    public boolean drawImage(Image img, int dx1, int dy1, int dx2, int dy2, int sx1, int sy1, int sx2, int sy2, Color bgcolor,
            ImageObserver observer)
    {
        return drawImagePart(img, dx1, dy1, dx2, dy2, sx1, sy1, sx2, sy2, bgcolor, null);
    }

    // Clip

    @Override
    public void clip(Shape shape)
    {
        if (shape == null)
        {
            // As Java2D since its first version
            throw new NullPointerException("clip(null)");
        }
        addClip(shape);
    }

    private void addClip(Shape shape)
    {
        this.isClipChanged = true;
        this.isBounded = true;
        Rectangle2D rectangle = shape instanceof Rectangle2D ? (Rectangle2D) shape : null;
        if (rectangle != null && isAligned())
        {
            double x1 = rectangle.getX() * this.transform.getScaleX() + this.transform.getTranslateX();
            double x2 = rectangle.getMaxX() * this.transform.getScaleX() + this.transform.getTranslateX();
            double y1 = rectangle.getY() * this.transform.getScaleY() + this.transform.getTranslateY();
            double y2 = rectangle.getMaxY() * this.transform.getScaleY() + this.transform.getTranslateY();
            boolean isEmpty = rectangle.getWidth() <= 0 || rectangle.getHeight() <= 0;
            this.left = Math.max(this.left, roundEdge(Math.min(x1, x2)));
            this.right = isEmpty ? this.left : Math.min(this.right, roundEdge(Math.max(x1, x2)));
            this.top = Math.max(this.top, roundEdge(Math.min(y1, y2)));
            this.bottom = isEmpty ? this.top : Math.min(this.bottom, roundEdge(Math.max(y1, y2)));
            return;
        }
        Shape deviceShape = this.transform.createTransformedShape(shape);
        Rectangle bounds = deviceShape.getBounds();
        this.left = Math.max(this.left, bounds.x);
        this.top = Math.max(this.top, bounds.y);
        this.right = Math.min(this.right, bounds.x + bounds.width);
        this.bottom = Math.min(this.bottom, bounds.y + bounds.height);
        this.clipShapes = new ClipShape(deviceShape, this.clipShapes);
    }

    /** First pixel whose middle lies beyond */
    private static int roundEdge(double value)
    {
        return value > 1e8 ? 100000000 : value < -1e8 ? -100000000 : (int) Math.ceil(value - 0.5);
    }

    @Override
    public void clipRect(int x, int y, int width, int height)
    {
        addClip(new Rectangle2D.Double(x, y, Math.max(0, width), Math.max(0, height)));
    }

    @Override
    public void setClip(int x, int y, int width, int height)
    {
        setClip(new Rectangle2D.Double(x, y, Math.max(0, width), Math.max(0, height)));
    }

    @Override
    public void setClip(Shape clip)
    {
        this.isClipChanged = true;
        this.left = this.leftmost;
        this.top = this.topmost;
        this.right = this.rightmost;
        this.bottom = this.bottommost;
        this.clipShapes = null;
        this.isBounded = false;
        if (clip != null)
        {
            addClip(clip);
        }
    }

    @Override
    public Shape getClip()
    {
        if (!this.isBounded)
        {
            return null;
        }
        AffineTransform inverse = getInverse();
        if (inverse == null)
        {
            return new Rectangle();
        }
        Rectangle2D rectangle = new Rectangle2D.Double(this.left, this.top, Math.max(0, this.right - this.left),
                Math.max(0, this.bottom - this.top));
        if (this.clipShapes == null)
        {
            if (!isAligned())
            {
                return inverse.createTransformedShape(rectangle);
            }
            return toUser(rectangle, inverse);
        }
        if (this.clipShapes.next == null && rectangle.contains(this.clipShapes.shape.getBounds2D()))
        {
            return inverse.createTransformedShape(this.clipShapes.shape);
        }
        Area area = new Area(rectangle);
        for (ClipShape clip = this.clipShapes; clip != null; clip = clip.next)
        {
            area.intersect(new Area(clip.shape));
        }
        return inverse.createTransformedShape(area);
    }

    /** Whole numbers when it can be told by them, as AWT gives a Rectangle */
    private static Rectangle2D toUser(Rectangle2D rectangle, AffineTransform inverse)
    {
        Rectangle2D user = inverse.createTransformedShape(rectangle).getBounds2D();
        double x = Math.rint(user.getX());
        double y = Math.rint(user.getY());
        double w = Math.rint(user.getWidth());
        double h = Math.rint(user.getHeight());
        if (Math.abs(x - user.getX()) < 1e-6 && Math.abs(y - user.getY()) < 1e-6 && Math.abs(w - user.getWidth()) < 1e-6
                && Math.abs(h - user.getHeight()) < 1e-6)
        {
            return new Rectangle((int) x, (int) y, (int) w, (int) h);
        }
        return user;
    }

    private AffineTransform getInverse()
    {
        try
        {
            return this.transform.createInverse();
        }
        catch (NoninvertibleTransformException e)
        {
            return null;
        }
    }

    @Override
    public Rectangle getClipBounds()
    {
        if (!this.isBounded)
        {
            return null;
        }
        AffineTransform inverse = getInverse();
        if (inverse == null)
        {
            return new Rectangle();
        }
        Rectangle2D rectangle = new Rectangle2D.Double(this.left, this.top, Math.max(0, this.right - this.left),
                Math.max(0, this.bottom - this.top));
        if (isAligned())
        {
            return toUser(rectangle, inverse).getBounds();
        }
        return inverse.createTransformedShape(rectangle).getBounds();
    }

    @Override
    public boolean hit(Rectangle rect, Shape s, boolean onStroke)
    {
        Shape tested = onStroke ? this.stroke.createStrokedShape(s) : s;
        return this.transform.createTransformedShape(tested).intersects(rect);
    }

    // Colors

    @Override
    public Color getColor()
    {
        return this.color;
    }

    @Override
    public void setColor(Color newColor)
    {
        if (newColor != null)
        {
            this.color = newColor;
            this.paint = newColor;
        }
    }

    @Override
    public Paint getPaint()
    {
        return this.paint;
    }

    @Override
    public void setPaint(Paint newPaint)
    {
        if (newPaint != null)
        {
            this.paint = newPaint;
            if (newPaint instanceof Color)
            {
                this.color = (Color) newPaint;
            }
        }
    }

    @Override
    public void setPaintMode()
    {
        this.composite = AlphaComposite.SrcOver;
    }

    @Override
    public void setXORMode(Color c1)
    {
        this.composite = new XorComposite();
    }

    private static final class XorComposite implements Composite
    {
        @Override
        public java.awt.CompositeContext createContext(java.awt.image.ColorModel srcColorModel, java.awt.image.ColorModel dstColorModel,
                RenderingHints hints)
        {
            throw new UnsupportedOperationException();
        }
    }

    @Override
    public Composite getComposite()
    {
        return this.composite;
    }

    @Override
    public void setComposite(Composite comp)
    {
        if (comp == null)
        {
            throw new IllegalArgumentException("null Composite");
        }
        this.composite = comp;
    }

    @Override
    public Color getBackground()
    {
        return this.background;
    }

    @Override
    public void setBackground(Color newBackground)
    {
        this.background = newBackground;
    }

    @Override
    public Stroke getStroke()
    {
        return this.stroke;
    }

    @Override
    public void setStroke(Stroke s)
    {
        if (s == null)
        {
            throw new IllegalArgumentException("null Stroke");
        }
        this.stroke = s;
    }

    @Override
    public GraphicsConfiguration getDeviceConfiguration()
    {
        return CanvasGraphicsEnvironment.getConfiguration();
    }

    // Hints

    @Override
    public void setRenderingHint(Key hintKey, Object hintValue)
    {
        if (hintValue == null)
        {
            this.hints.remove(hintKey);
        }
        else
        {
            this.hints.put(hintKey, hintValue);
        }
        readHints();
    }

    private void readHints()
    {
        this.isAntialiased = this.hints.get(RenderingHints.KEY_ANTIALIASING) == RenderingHints.VALUE_ANTIALIAS_ON;
        this.isStrokePure = this.hints.get(RenderingHints.KEY_STROKE_CONTROL) == RenderingHints.VALUE_STROKE_PURE;
        this.isSmooth = this.hints.get(RenderingHints.KEY_INTERPOLATION) != RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR;
    }

    @Override
    public Object getRenderingHint(Key hintKey)
    {
        Object result = this.hints.get(hintKey);
        if (result == null)
        {
            if (hintKey == RenderingHints.KEY_ANTIALIASING)
            {
                return RenderingHints.VALUE_ANTIALIAS_OFF;
            }
            if (hintKey == RenderingHints.KEY_STROKE_CONTROL)
            {
                return RenderingHints.VALUE_STROKE_DEFAULT;
            }
            if (hintKey == RenderingHints.KEY_TEXT_ANTIALIASING)
            {
                return RenderingHints.VALUE_TEXT_ANTIALIAS_DEFAULT;
            }
            if (hintKey == RenderingHints.KEY_FRACTIONALMETRICS)
            {
                return RenderingHints.VALUE_FRACTIONALMETRICS_DEFAULT;
            }
            if (hintKey == RenderingHints.KEY_RENDERING)
            {
                return RenderingHints.VALUE_RENDER_DEFAULT;
            }
        }
        return result;
    }

    @Override
    public void setRenderingHints(Map<?, ?> newHints)
    {
        this.hints.clear();
        addRenderingHints(newHints);
    }

    @Override
    public void addRenderingHints(Map<?, ?> newHints)
    {
        for (Map.Entry<?, ?> entry : newHints.entrySet())
        {
            if (entry.getValue() != null)
            {
                this.hints.put(entry.getKey(), entry.getValue());
            }
        }
        readHints();
    }

    @Override
    public RenderingHints getRenderingHints()
    {
        return (RenderingHints) this.hints.clone();
    }

    // Transform

    private void forgetTransform()
    {
        this.fontRenderContext = null;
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
        forgetTransform();
    }

    @Override
    public void rotate(double theta, double x, double y)
    {
        this.transform.rotate(theta, x, y);
        forgetTransform();
    }

    @Override
    public void scale(double sx, double sy)
    {
        this.transform.scale(sx, sy);
        forgetTransform();
    }

    @Override
    public void shear(double shx, double shy)
    {
        this.transform.shear(shx, shy);
        forgetTransform();
    }

    @Override
    public void transform(AffineTransform value)
    {
        this.transform.concatenate(value);
        forgetTransform();
    }

    @Override
    public void setTransform(AffineTransform value)
    {
        this.transform.setTransform(value);
        forgetTransform();
    }

    @Override
    public AffineTransform getTransform()
    {
        return new AffineTransform(this.transform);
    }

    @Override
    public Graphics create()
    {
        return new CanvasGraphics2D(this);
    }

    @Override
    public void dispose()
    {
        // Kept usable: nothing to free, and Swing sometimes draws with a graphics it gave back
    }

    /** Times a cyclic gradient is repeated on each side */
    private static final int CYCLES = 50;
    private static final Font DEFAULT_FONT = new Font(Font.DIALOG, Font.PLAIN, 12);

    // Shared by the paths, given one after the other
    private static final double[] segment = new double[6];
    private static byte[] pathOps = new byte[256];
    private static double[] pathPoints = new double[1024];

    private final CanvasSurface surface;
    private final AffineTransform transform;
    private Color color;
    private Paint paint;
    private Color background;
    private Font font;
    private Stroke stroke = DEFAULT_STROKE;
    private static final BasicStroke DEFAULT_STROKE = new BasicStroke();
    private Composite composite = AlphaComposite.SrcOver;
    private RenderingHints hints;
    private boolean isAntialiased;
    private boolean isStrokePure;
    private boolean isSmooth = true;
    private FontRenderContext fontRenderContext;

    // Clip: a rectangle in pixels, and shapes
    private int left;
    private int top;
    private int right;
    private int bottom;
    /** What the clip never goes beyond */
    private int leftmost;
    private int topmost;
    private int rightmost;
    private int bottommost;
    private ClipShape clipShapes;
    /** False without clip set by the user */
    private boolean isBounded;
    private boolean isClipChanged;

    // What the canvas was given last
    private Paint sentPaint;
    private boolean isPaintTransformed;
    private BasicStroke sentStroke;
    private double sentStrokeWidth;
    private double sentStrokeScale;
    private String sentFont;
    private Composite sentComposite;
    private boolean isSentSmooth;

    private static final float[] NO_DASH = new float[0];
}
