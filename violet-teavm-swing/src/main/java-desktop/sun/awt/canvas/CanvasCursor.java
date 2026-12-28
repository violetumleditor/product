package sun.awt.canvas;

import java.awt.Cursor;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.Point;
import java.awt.image.BufferedImage;

/**
 * A cursor drawn by the application, and the names the browser gives to the others
 */
final class CanvasCursor extends Cursor
{
    CanvasCursor(Image image, Point hotSpot, String name)
    {
        super(name);
        BufferedImage drawn = CanvasImages.toBufferedImage(image);
        if (drawn == null || drawn.getWidth() > 128 || drawn.getHeight() > 128)
        {
            BufferedImage small = new BufferedImage(32, 32, BufferedImage.TYPE_INT_ARGB);
            if (drawn != null)
            {
                Graphics2D g2 = small.createGraphics();
                g2.drawImage(drawn, 0, 0, 32, 32, null);
                g2.dispose();
            }
            drawn = small;
        }
        this.css = "url(" + Canvas2D.toDataUrl(drawn.getDrawnSurface().getCanvas()) + ") " + hotSpot.x + " " + hotSpot.y + ", default";
    }

    static String toCss(Cursor cursor)
    {
        if (cursor == null)
        {
            return "default";
        }
        if (cursor instanceof CanvasCursor)
        {
            return ((CanvasCursor) cursor).css;
        }
        int type = cursor.getType();
        return type >= 0 && type < NAMES.length ? NAMES[type] : "default";
    }

    private static final String[] NAMES = { "default", "crosshair", "text", "wait", "nesw-resize", "nwse-resize", "nwse-resize",
            "nesw-resize", "ns-resize", "ns-resize", "ew-resize", "ew-resize", "pointer", "move" };

    private final String css;
}
