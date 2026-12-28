package sun.awt.canvas;

import java.awt.AWTEvent;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dialog;
import java.awt.Dimension;
import java.awt.EventQueue;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Frame;
import java.awt.Image;
import java.awt.Insets;
import java.awt.Point;
import java.awt.PrintJob;
import java.awt.RenderingHints;
import java.awt.SystemTray;
import java.awt.Toolkit;
import java.awt.TrayIcon;
import java.awt.Window;
import java.awt.datatransfer.Clipboard;
import java.awt.event.ComponentEvent;
import java.awt.font.TextAttribute;
import java.awt.im.InputMethodHighlight;
import java.awt.image.BufferedImage;
import java.awt.image.ImageObserver;
import java.awt.image.ImageProducer;
import java.awt.peer.DialogPeer;
import java.awt.peer.FramePeer;
import java.awt.peer.KeyboardFocusManagerPeer;
import java.awt.peer.MouseInfoPeer;
import java.awt.peer.SystemTrayPeer;
import java.awt.peer.TrayIconPeer;
import java.awt.peer.WindowPeer;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.URL;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Properties;

import sun.awt.AppContext;
import sun.awt.LightweightFrame;
import sun.awt.SunToolkit;

/**
 * The toolkit whose windows are canvases of the page
 */
public final class CanvasToolkit extends SunToolkit
{
    public static CanvasToolkit getInstance()
    {
        if (instance == null)
        {
            instance = new CanvasToolkit();
            Browser.getDesktop();
            CanvasKeyboard.start();
            Browser.listenToSize((width, height) -> CanvasWindowPeer.onScreenResized());
        }
        return instance;
    }

    static double getScale()
    {
        return Browser.getPixelRatio();
    }

    static int getScreenWidth()
    {
        return Browser.getScreenWidth();
    }

    static int getScreenHeight()
    {
        return Browser.getScreenHeight();
    }

    static FontMetrics getMetrics(Font font)
    {
        FontMetrics result = METRICS.get(font);
        if (result == null)
        {
            if (METRICS.size() > 200)
            {
                METRICS.clear();
            }
            result = new CanvasFontMetrics(font);
            METRICS.put(font, result);
        }
        return result;
    }

    /** Has the event dispatch thread handle an event of the page */
    static void post(AWTEvent event)
    {
        postEvent(AppContext.getAppContext(), event);
    }

    // Windows

    @Override
    public WindowPeer createWindow(Window target)
    {
        return new CanvasWindowPeer(target, false);
    }

    @Override
    public FramePeer createFrame(Frame target)
    {
        return new CanvasWindowPeer(target, !target.isUndecorated());
    }

    @Override
    public DialogPeer createDialog(Dialog target)
    {
        return new CanvasWindowPeer(target, !target.isUndecorated());
    }

    @Override
    public FramePeer createLightweightFrame(LightweightFrame target)
    {
        throw new UnsupportedOperationException();
    }

    @Override
    public TrayIconPeer createTrayIcon(TrayIcon target)
    {
        throw new UnsupportedOperationException();
    }

    @Override
    public SystemTrayPeer createSystemTray(SystemTray target)
    {
        throw new UnsupportedOperationException();
    }

    @Override
    public boolean isTraySupported()
    {
        return false;
    }

    @Override
    public boolean isDesktopSupported()
    {
        return false;
    }

    @Override
    public boolean isTaskbarSupported()
    {
        return false;
    }

    @Override
    public KeyboardFocusManagerPeer getKeyboardFocusManagerPeer()
    {
        return CanvasFocusManagerPeer.getInstance();
    }

    @Override
    public MouseInfoPeer getMouseInfoPeer()
    {
        return new MouseInfoPeer()
        {
            @Override
            public int fillPointWithCoords(Point point)
            {
                point.setLocation(CanvasWindowPeer.getMouseLocation());
                return 0;
            }

            @Override
            public boolean isWindowUnderMouse(Window w)
            {
                return CanvasWindowPeer.isUnderMouse(w);
            }
        };
    }

    @Override
    protected boolean syncNativeQueue(long timeout)
    {
        return false;
    }

    @Override
    public void grab(Window w)
    {
        CanvasWindowPeer.grab(w);
    }

    @Override
    public void ungrab(Window w)
    {
        CanvasWindowPeer.ungrab(w);
    }

    @Override
    public boolean isModalityTypeSupported(Dialog.ModalityType modalityType)
    {
        return true;
    }

    @Override
    public boolean isModalExclusionTypeSupported(Dialog.ModalExclusionType modalExclusionType)
    {
        return true;
    }

    @Override
    public boolean isAlwaysOnTopSupported()
    {
        return true;
    }

    @Override
    public boolean isFrameStateSupported(int state)
    {
        return state == Frame.NORMAL || state == Frame.MAXIMIZED_BOTH;
    }

    @Override
    public boolean isWindowOpacitySupported()
    {
        return true;
    }

    @Override
    public boolean isWindowTranslucencySupported()
    {
        return true;
    }

    @Override
    public boolean isTranslucencyCapable(java.awt.GraphicsConfiguration gc)
    {
        return true;
    }

    // Screen

    @Override
    public Dimension getScreenSize()
    {
        return new Dimension(getScreenWidth(), getScreenHeight());
    }

    @Override
    public int getScreenResolution()
    {
        return 96;
    }

    @Override
    public Insets getScreenInsets(java.awt.GraphicsConfiguration gc)
    {
        return new Insets(0, 0, 0, 0);
    }

    @Override
    public FontMetrics getFontMetrics(Font font)
    {
        return getMetrics(font);
    }

    @Override
    public void sync()
    {
    }

    @Override
    public void beep()
    {
    }

    // Images

    @Override
    public Image getImage(String filename)
    {
        return createImage(filename);
    }

    @Override
    public Image getImage(URL url)
    {
        return createImage(url);
    }

    @Override
    public Image createImage(String filename)
    {
        try (InputStream input = new FileInputStream(filename))
        {
            return orMissing(CanvasImages.decode(CanvasImages.readAll(input)));
        }
        catch (IOException e)
        {
            return MISSING;
        }
    }

    @Override
    public Image createImage(URL url)
    {
        if (url == null)
        {
            return null;
        }
        try (InputStream input = url.openStream())
        {
            return orMissing(CanvasImages.decode(CanvasImages.readAll(input)));
        }
        catch (IOException e)
        {
            return MISSING;
        }
    }

    @Override
    public Image createImage(byte[] data, int offset, int length)
    {
        return orMissing(CanvasImages.decode(
                offset == 0 && length == data.length ? data : java.util.Arrays.copyOfRange(data, offset, offset + length)));
    }

    @Override
    public Image createImage(ImageProducer producer)
    {
        return orMissing(CanvasImages.produce(producer));
    }

    private static Image orMissing(BufferedImage image)
    {
        return image == null ? MISSING : image;
    }

    @Override
    public boolean prepareImage(Image image, int width, int height, ImageObserver observer)
    {
        return true;
    }

    @Override
    public int checkImage(Image image, int width, int height, ImageObserver observer)
    {
        return image == MISSING ? ImageObserver.ERROR | ImageObserver.ABORT
                : ImageObserver.ALLBITS | ImageObserver.WIDTH | ImageObserver.HEIGHT;
    }

    // Cursors

    @Override
    public Dimension getBestCursorSize(int preferredWidth, int preferredHeight)
    {
        return new Dimension(Math.min(128, preferredWidth), Math.min(128, preferredHeight));
    }

    @Override
    public int getMaximumCursorColors()
    {
        return Integer.MAX_VALUE;
    }

    @Override
    public Cursor createCustomCursor(Image cursor, Point hotSpot, String name)
    {
        return new CanvasCursor(cursor, hotSpot, name);
    }

    // The rest

    @Override
    public Clipboard getSystemClipboard()
    {
        return CanvasClipboard.getInstance();
    }

    @Override
    public PrintJob getPrintJob(Frame frame, String jobtitle, Properties props)
    {
        return null;
    }

    @Override
    @Deprecated
    public int getMenuShortcutKeyMask()
    {
        return Browser.isMac() ? java.awt.Event.META_MASK : java.awt.Event.CTRL_MASK;
    }

    @Override
    public int getMenuShortcutKeyMaskEx()
    {
        return Browser.isMac() ? java.awt.event.InputEvent.META_DOWN_MASK : java.awt.event.InputEvent.CTRL_DOWN_MASK;
    }

    @Override
    public boolean getLockingKeyState(int keyCode)
    {
        return false;
    }

    @Override
    public Map<TextAttribute, ?> mapInputMethodHighlight(InputMethodHighlight highlight)
    {
        return Collections.emptyMap();
    }

    @Override
    protected void initializeDesktopProperties()
    {
        this.desktopProperties.put("awt.multiClickInterval", MULTI_CLICK_INTERVAL);
        this.desktopProperties.put("DnD.gestureMotionThreshold", 5);
        this.desktopProperties.put("DnD.Autoscroll.initialDelay", 50);
        this.desktopProperties.put("DnD.Autoscroll.interval", 50);
        this.desktopProperties.put("awt.mouse.numButtons", 3);
        this.desktopProperties.put("awt.wheelMousePresent", Boolean.TRUE);
        Map<RenderingHints.Key, Object> fontHints = new HashMap<RenderingHints.Key, Object>();
        fontHints.put(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        this.desktopProperties.put(DESKTOPFONTHINTS, fontHints);
    }

    @Override
    protected RenderingHints getDesktopAAHints()
    {
        return null;
    }

    @Override
    public java.awt.im.spi.InputMethodDescriptor getInputMethodAdapterDescriptor()
    {
        return null;
    }

    @Override
    public boolean areExtraMouseButtonsEnabled()
    {
        return false;
    }

    @Override
    public int getNumberOfButtons()
    {
        return 3;
    }

    @Override
    public EventQueue getSystemEventQueueImpl()
    {
        return (EventQueue) AppContext.getAppContext().get(AppContext.EVENT_QUEUE_KEY);
    }

    /** Tells a component, as if the user did it */
    static void postComponentEvent(Component target, int id)
    {
        post(new ComponentEvent(target, id));
    }

    static final int MULTI_CLICK_INTERVAL = 500;
    private static final Map<Font, FontMetrics> METRICS = new HashMap<Font, FontMetrics>();
    /** Stands for the images which can't be read */
    private static final BufferedImage MISSING = new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB);
    private static CanvasToolkit instance;
}
