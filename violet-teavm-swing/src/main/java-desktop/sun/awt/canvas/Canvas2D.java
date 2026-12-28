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

    @JSBody(params = { "width", "height" }, script = "var c = document.createElement('canvas'); c.width = width; c.height = height; return c;")
    static native JSObject createCanvas(int width, int height);

    @JSBody(params = { "canvas", "isReadOften" }, script = "var g = canvas.getContext('2d', isReadOften ? { willReadFrequently: true } : undefined); g.save(); return g;")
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
    @JSBody(params = { "g", "ops", "count", "c" }, script = "g.beginPath(); var p = 0; for (var i = 0; i < count; i++) { switch (ops[i]) {"
            + "case 0: g.moveTo(c[p], c[p + 1]); p += 2; break; case 1: g.lineTo(c[p], c[p + 1]); p += 2; break;"
            + "case 2: g.quadraticCurveTo(c[p], c[p + 1], c[p + 2], c[p + 3]); p += 4; break;"
            + "case 3: g.bezierCurveTo(c[p], c[p + 1], c[p + 2], c[p + 3], c[p + 4], c[p + 5]); p += 6; break;"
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

    @JSBody(params = { "g", "canvas", "x", "y", "sx", "sy" }, script = "var p = g.createPattern(canvas, 'repeat'); p.setTransform(new DOMMatrix([sx, 0, 0, sy, x, y])); return p;")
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

    @JSBody(params = { "g" }, script = "var m = g.measureText('Hg'); return m.fontBoundingBoxAscent || 0;")
    static native double getFontAscent(JSObject g);

    @JSBody(params = { "g" }, script = "var m = g.measureText('Hg'); return m.fontBoundingBoxDescent || 0;")
    static native double getFontDescent(JSObject g);

    /** Pixels of a canvas into an array: alpha, red, green, blue */
    @JSBody(params = { "g", "x", "y", "w", "h", "pixels", "offset", "stride", "isPremultiplied" }, script = "var d = new Uint32Array(g.getImageData(x, y, w, h).data.buffer); var s = 0;"
            + "for (var j = 0; j < h; j++) { var o = offset + j * stride; for (var i = 0; i < w; i++) { var v = d[s++], a = v >>> 24;"
            + " if (isPremultiplied && a < 255) { if (a === 0) { pixels[o++] = 0; continue; }"
            + " var r = Math.round((v & 255) * a / 255), n = Math.round((v >> 8 & 255) * a / 255), b = Math.round((v >> 16 & 255) * a / 255); pixels[o++] = a << 24 | r << 16 | n << 8 | b; }"
            + " else { pixels[o++] = (v & 0xff00ff00) | (v & 255) << 16 | (v >> 16 & 255); } } }")
    static native void readPixels(JSObject g, int x, int y, int w, int h, @JSByRef int[] pixels, int offset, int stride, boolean isPremultiplied);

    @JSBody(params = { "g", "x", "y", "w", "h", "pixels", "offset", "stride", "isPremultiplied", "isOpaque" }, script = "var m = g.createImageData(w, h); var d = new Uint32Array(m.data.buffer); var s = 0;"
            + "for (var j = 0; j < h; j++) { var o = offset + j * stride; for (var i = 0; i < w; i++) { var v = pixels[o++]; if (isOpaque) { v |= 0xff000000; } var a = v >>> 24;"
            + " if (isPremultiplied && a < 255) { if (a === 0) { d[s++] = 0; continue; }"
            + " var r = Math.min(255, Math.round((v >> 16 & 255) * 255 / a)), n = Math.min(255, Math.round((v >> 8 & 255) * 255 / a)), b = Math.min(255, Math.round((v & 255) * 255 / a)); d[s++] = a << 24 | b << 16 | n << 8 | r; }"
            + " else { d[s++] = (v & 0xff00ff00) | (v & 255) << 16 | (v >> 16 & 255); } } } g.putImageData(m, x, y);")
    static native void writePixels(JSObject g, int x, int y, int w, int h, @JSByRef int[] pixels, int offset, int stride, boolean isPremultiplied, boolean isOpaque);

    @JSBody(params = { "canvas" }, script = "return canvas.toDataURL('image/png');")
    static native String toDataUrl(JSObject canvas);
}
