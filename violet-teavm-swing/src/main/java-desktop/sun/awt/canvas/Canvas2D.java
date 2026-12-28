package sun.awt.canvas;

import org.teavm.jso.JSBody;
import org.teavm.jso.JSByRef;
import org.teavm.jso.JSObject;

/**
 * The drawing instructions of a canvas, each one call whatever the length of the path
 */
final class Canvas2D
{
    private Canvas2D()
    {
    }

    @JSBody(params = { "width", "height" }, script = "var canvas = document.createElement('canvas'); canvas.width = width; canvas.height = height; return canvas;")
    static native JSObject createCanvas(int width, int height);

    @JSBody(params = { "canvas", "isReadOften" }, script = "var graphics = canvas.getContext('2d', isReadOften ? { willReadFrequently: true } : undefined); graphics.save(); return graphics;")
    static native JSObject getContext(JSObject canvas, boolean isReadOften);

    /** Changes the size, the drawing kept at the same place */
    @JSBody(params = { "canvas", "context", "width", "height" }, script = "var old = null; if (canvas.width > 1 && canvas.height > 1) { old = document.createElement('canvas'); old.width = canvas.width; old.height = canvas.height; old.getContext('2d').drawImage(canvas, 0, 0); }"
            + "canvas.width = width; canvas.height = height; if (old) { context.drawImage(old, 0, 0); } context.save();")
    static native void resize(JSObject canvas, JSObject context, int width, int height);

    @JSBody(params = { "g" }, script = "g.restore(); g.save();")
    static native void resetState(JSObject g);

    @JSBody(params = { "g", "x", "y", "w", "h" }, script = "g.beginPath(); g.rect(x, y, w, h); g.clip();")
    static native void clipRect(JSObject g, double x, double y, double w, double h);

    @JSBody(params = { "g", "evenOdd" }, script = "g.clip(evenOdd ? 'evenodd' : 'nonzero');")
    static native void clip(JSObject g, boolean evenOdd);

    /**
     * @param ops 0 move, 1 line, 2 quadratic, 3 cubic, 4 close, as in PathIterator
     */
    @JSBody(params = { "g", "ops", "count", "c" }, script = "g.beginPath(); var at = 0; for (var index = 0; index < count; index++) { switch (ops[index]) {"
            + "case 0: g.moveTo(c[at], c[at + 1]); at += 2; break; case 1: g.lineTo(c[at], c[at + 1]); at += 2; break;"
            + "case 2: g.quadraticCurveTo(c[at], c[at + 1], c[at + 2], c[at + 3]); at += 4; break;"
            + "case 3: g.bezierCurveTo(c[at], c[at + 1], c[at + 2], c[at + 3], c[at + 4], c[at + 5]); at += 6; break;"
            + "default: g.closePath(); } }")
    static native void path(JSObject g, @JSByRef byte[] ops, int count, @JSByRef double[] c);

    @JSBody(params = { "g", "evenOdd" }, script = "g.fill(evenOdd ? 'evenodd' : 'nonzero');")
    static native void fill(JSObject g, boolean evenOdd);

    @JSBody(params = { "g" }, script = "g.stroke();")
    static native void stroke(JSObject g);

    @JSBody(params = { "g", "x", "y", "w", "h" }, script = "g.fillRect(x, y, w, h);")
    static native void fillRect(JSObject g, double x, double y, double w, double h);

    @JSBody(params = { "g", "x", "y", "w", "h" }, script = "g.clearRect(x, y, w, h);")
    static native void clearRect(JSObject g, double x, double y, double w, double h);

    @JSBody(params = { "g", "a", "b", "c", "d", "e", "f" }, script = "g.setTransform(a, b, c, d, e, f);")
    static native void setTransform(JSObject g, double a, double b, double c, double d, double e, double f);

    @JSBody(params = { "g", "width", "cap", "join", "miter", "dash", "phase" }, script = "g.lineWidth = width; g.lineCap = cap === 0 ? 'butt' : cap === 1 ? 'round' : 'square';"
            + "g.lineJoin = join === 0 ? 'miter' : join === 1 ? 'round' : 'bevel'; g.miterLimit = miter; g.setLineDash(dash ? Array.prototype.slice.call(dash) : []); g.lineDashOffset = phase;")
    static native void setStroke(JSObject g, double width, int cap, int join, double miter, @JSByRef float[] dash, double phase);

    @JSBody(params = { "g", "style" }, script = "g.fillStyle = style; g.strokeStyle = style;")
    static native void setStyle(JSObject g, String style);

    @JSBody(params = { "g", "style" }, script = "g.fillStyle = style; g.strokeStyle = style;")
    static native void setStyle(JSObject g, JSObject style);

    @JSBody(params = { "g", "operation", "alpha" }, script = "g.globalCompositeOperation = operation; g.globalAlpha = alpha;")
    static native void setComposite(JSObject g, String operation, double alpha);

    @JSBody(params = { "g", "x1", "y1", "x2", "y2" }, script = "return g.createLinearGradient(x1, y1, x2, y2);")
    static native JSObject createLinearGradient(JSObject g, double x1, double y1, double x2, double y2);

    @JSBody(params = { "g", "fx", "fy", "cx", "cy", "r" }, script = "return g.createRadialGradient(fx, fy, 0, cx, cy, r);")
    static native JSObject createRadialGradient(JSObject g, double fx, double fy, double cx, double cy, double r);

    @JSBody(params = { "gradient", "offset", "color" }, script = "gradient.addColorStop(offset, color);")
    static native void addStop(JSObject gradient, double offset, String color);

    @JSBody(params = { "g", "canvas", "x", "y", "sx", "sy" }, script = "var pattern = g.createPattern(canvas, 'repeat'); pattern.setTransform(new DOMMatrix([sx, 0, 0, sy, x, y])); return pattern;")
    static native JSObject createPattern(JSObject g, JSObject canvas, double x, double y, double sx, double sy);

    @JSBody(params = { "g", "isSmooth" }, script = "g.imageSmoothingEnabled = isSmooth; if (isSmooth) { g.imageSmoothingQuality = 'high'; }")
    static native void setSmoothing(JSObject g, boolean isSmooth);

    @JSBody(params = { "g", "canvas", "sx", "sy", "sw", "sh", "x", "y", "w", "h" }, script = "g.drawImage(canvas, sx, sy, sw, sh, x, y, w, h);")
    static native void drawImage(JSObject g, JSObject canvas, double sx, double sy, double sw, double sh, double x, double y, double w, double h);

    @JSBody(params = { "g", "font" }, script = "g.font = font; g.fontKerning = 'none'; g.textRendering = 'geometricPrecision';")
    static native void setFont(JSObject g, String font);

    @JSBody(params = { "g", "text", "x", "y" }, script = "g.fillText(text, x, y);")
    static native void fillText(JSObject g, String text, double x, double y);

    @JSBody(params = { "g", "text" }, script = "return g.measureText(text).width;")
    static native double measureText(JSObject g, String text);

    @JSBody(params = { "g" }, script = "var metrics = g.measureText('Hg'); return metrics.fontBoundingBoxAscent || 0;")
    static native double getFontAscent(JSObject g);

    @JSBody(params = { "g" }, script = "var metrics = g.measureText('Hg'); return metrics.fontBoundingBoxDescent || 0;")
    static native double getFontDescent(JSObject g);

    /** Pixels of a canvas into an array: alpha, red, green, blue */
    @JSBody(params = { "g", "x", "y", "w", "h", "pixels", "offset", "stride", "isPremultiplied" }, script = "var data = new Uint32Array(g.getImageData(x, y, w, h).data.buffer); var source = 0;"
            + "for (var row = 0; row < h; row++) { var target = offset + row * stride; for (var column = 0; column < w; column++) { var pixel = data[source++], alpha = pixel >>> 24;"
            + " if (isPremultiplied && alpha < 255) { if (alpha === 0) { pixels[target++] = 0; continue; }"
            + " var red = Math.round((pixel & 255) * alpha / 255), green = Math.round((pixel >> 8 & 255) * alpha / 255), blue = Math.round((pixel >> 16 & 255) * alpha / 255); pixels[target++] = alpha << 24 | red << 16 | green << 8 | blue; }"
            + " else { pixels[target++] = (pixel & 0xff00ff00) | (pixel & 255) << 16 | (pixel >> 16 & 255); } } }")
    static native void readPixels(JSObject g, int x, int y, int w, int h, @JSByRef int[] pixels, int offset, int stride, boolean isPremultiplied);

    @JSBody(params = { "g", "x", "y", "w", "h", "pixels", "offset", "stride", "isPremultiplied", "isOpaque" }, script = "var image = g.createImageData(w, h); var data = new Uint32Array(image.data.buffer); var target = 0;"
            + "for (var row = 0; row < h; row++) { var source = offset + row * stride; for (var column = 0; column < w; column++) { var pixel = pixels[source++]; if (isOpaque) { pixel |= 0xff000000; } var alpha = pixel >>> 24;"
            + " if (isPremultiplied && alpha < 255) { if (alpha === 0) { data[target++] = 0; continue; }"
            + " var red = Math.min(255, Math.round((pixel >> 16 & 255) * 255 / alpha)), green = Math.min(255, Math.round((pixel >> 8 & 255) * 255 / alpha)), blue = Math.min(255, Math.round((pixel & 255) * 255 / alpha)); data[target++] = alpha << 24 | blue << 16 | green << 8 | red; }"
            + " else { data[target++] = (pixel & 0xff00ff00) | (pixel & 255) << 16 | (pixel >> 16 & 255); } } } g.putImageData(image, x, y);")
    static native void writePixels(JSObject g, int x, int y, int w, int h, @JSByRef int[] pixels, int offset, int stride, boolean isPremultiplied, boolean isOpaque);

    @JSBody(params = { "canvas" }, script = "return canvas.toDataURL('image/png');")
    static native String toDataUrl(JSObject canvas);
}
