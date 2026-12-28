package sun.awt.canvas;

import java.awt.image.BufferedImage;

import org.teavm.interop.Async;
import org.teavm.interop.AsyncCallback;
import org.teavm.jso.JSBody;
import org.teavm.jso.JSByRef;
import org.teavm.jso.JSFunctor;
import org.teavm.jso.JSObject;

/**
 * Has the browser read the images whose format isn't known here (JPEG, WebP...): the thread waits for it
 */
final class BrowserImageDecoder
{
    private BrowserImageDecoder()
    {
    }

    @JSFunctor
    private interface Listener extends JSObject
    {
        void onCanvas(JSObject canvas, int width, int height);
    }

    /** @return null if the browser can't read it */
    @Async
    static native BufferedImage decode(byte[] content);

    private static void decode(byte[] content, AsyncCallback<BufferedImage> callback)
    {
        read(content, (canvas, width, height) ->
        {
            if (canvas == null)
            {
                callback.complete(null);
                return;
            }
            CanvasSurface surface = new CanvasSurface(width, height, true);
            Canvas2D.drawImage(surface.context, canvas, 0, 0, width, height, 0, 0, width, height);
            int[] pixels = new int[width * height];
            surface.readPixels(0, 0, width, height, pixels, 0, width, false);
            BufferedImage result = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
            result.setRGB(0, 0, width, height, pixels, 0, width);
            callback.complete(result);
        });
    }

    @JSBody(params = { "content", "listener" }, script = "var u = URL.createObjectURL(new Blob([content.slice()])); var i = new Image();"
            + "i.onload = function() { URL.revokeObjectURL(u); listener(i, i.naturalWidth, i.naturalHeight); };"
            + "i.onerror = function() { URL.revokeObjectURL(u); listener(null, 0, 0); }; i.src = u;")
    private static native void read(@JSByRef byte[] content, Listener listener);
}
