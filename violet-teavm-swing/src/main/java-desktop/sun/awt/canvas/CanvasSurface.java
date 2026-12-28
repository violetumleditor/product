package sun.awt.canvas;

import org.teavm.jso.JSObject;

/**
 * A canvas drawn by several graphics in turn: remembers which one its state belongs to
 */
public final class CanvasSurface
{
    /**
     * @param canvas shown on the page
     */
    public CanvasSurface(JSObject canvas)
    {
        this.canvas = canvas;
        this.context = Canvas2D.getContext(canvas, false);
    }

    /**
     * @param isReadOften true when its pixels are asked for more than drawn
     */
    public CanvasSurface(int width, int height, boolean isReadOften)
    {
        this.canvas = Canvas2D.createCanvas(width, height);
        this.context = Canvas2D.getContext(this.canvas, isReadOften);
        this.width = width;
        this.height = height;
    }

    /** In pixels */
    public void resize(int newWidth, int newHeight)
    {
        if (newWidth == this.width && newHeight == this.height)
        {
            return;
        }
        this.width = newWidth;
        this.height = newHeight;
        Canvas2D.resize(this.canvas, this.context, Math.max(1, newWidth), Math.max(1, newHeight));
        this.owner = null;
    }

    public JSObject getCanvas()
    {
        return this.canvas;
    }

    public void readPixels(int x, int y, int w, int h, int[] pixels, int offset, int stride, boolean isPremultiplied)
    {
        Canvas2D.readPixels(this.context, x, y, w, h, pixels, offset, stride, isPremultiplied);
    }

    public void writePixels(int x, int y, int w, int h, int[] pixels, int offset, int stride, boolean isPremultiplied,
            boolean isOpaque)
    {
        Canvas2D.writePixels(this.context, x, y, w, h, pixels, offset, stride, isPremultiplied, isOpaque);
    }

    final JSObject canvas;
    final JSObject context;
    int width;
    int height;
    /** The graphics whose clip, colors... the context has now */
    CanvasGraphics2D owner;
}
