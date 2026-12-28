package sun.awt.canvas;

import org.teavm.jso.JSBody;
import org.teavm.jso.JSFunctor;
import org.teavm.jso.JSObject;
import org.teavm.jso.JSByRef;

/**
 * What the web page gives: the only place talking to the document
 */
public final class Browser
{
    private Browser()
    {
    }

    @JSFunctor
    public interface Action extends JSObject
    {
        void run();
    }

    @JSFunctor
    public interface PointerListener extends JSObject
    {
        /**
         * @param type 0 press, 1 release, 2 move (or drag), 3 enter, 4 leave, 5 cancelled
         * @param button 0 none, 1 left, 2 middle, 3 right
         * @param modifiers extended modifiers of AWT, buttons down included
         */
        void onPointer(int type, double x, double y, int button, int modifiers, boolean isTouch);
    }

    @JSFunctor
    public interface WheelListener extends JSObject
    {
        void onWheel(double x, double y, double rotation, int modifiers);
    }

    @JSFunctor
    public interface KeyListener extends JSObject
    {
        /** @return true when the browser must do nothing with this key */
        boolean onKey(boolean isPressed, String key, String code, int location, int modifiers, boolean isRepeated);
    }

    @JSFunctor
    public interface TextListener extends JSObject
    {
        void onText(String text);
    }

    @JSFunctor
    public interface SizeListener extends JSObject
    {
        void onSize(int width, int height);
    }

    /** Where the windows are shown: the element of id "swing-desktop", else the whole page */
    @JSBody(script = "var d = document.getElementById('swing-desktop');"
            + "if (!d) { d = document.createElement('div'); d.id = 'swing-desktop';"
            + " d.style.cssText = 'position:fixed;left:0;top:0;width:100%;height:100%;overflow:hidden;touch-action:none'; document.body.appendChild(d); }"
            + "return d;")
    public static native JSObject getDesktop();

    @JSBody(script = "return Math.max(1, Math.round(document.getElementById('swing-desktop').getBoundingClientRect().width));")
    private static native int readWidth();

    @JSBody(script = "return Math.max(1, Math.round(document.getElementById('swing-desktop').getBoundingClientRect().height));")
    private static native int readHeight();

    public static int getScreenWidth()
    {
        getDesktop();
        return readWidth();
    }

    public static int getScreenHeight()
    {
        getDesktop();
        return readHeight();
    }

    /** Pixels of the screen per unit of AWT */
    @JSBody(script = "return Math.min(4, Math.max(0.5, window.devicePixelRatio || 1));")
    public static native double getPixelRatio();

    @JSBody(params = { "listener" }, script = "window.addEventListener('resize', function() { var r = document.getElementById('swing-desktop').getBoundingClientRect(); listener(Math.max(1, Math.round(r.width)), Math.max(1, Math.round(r.height))); });"
            + "if (window.ResizeObserver) { new ResizeObserver(function() { var r = document.getElementById('swing-desktop').getBoundingClientRect(); listener(Math.max(1, Math.round(r.width)), Math.max(1, Math.round(r.height))); }).observe(document.getElementById('swing-desktop')); }")
    public static native void listenToSize(SizeListener listener);

    @JSBody(params = { "action", "delay" }, script = "return setTimeout(action, delay);")
    public static native int setTimeout(Action action, int delay);

    @JSBody(params = { "id" }, script = "clearTimeout(id);")
    public static native void clearTimeout(int id);

    @JSBody(params = { "action" }, script = "requestAnimationFrame(function() { action(); });")
    public static native void onNextFrame(Action action);

    // Windows

    /**
     * @param isDecorated true for a title bar
     * @return the window: its element, with the properties canvas, titleBar and title
     */
    @JSBody(params = { "isDecorated", "isResizable" }, script = "var w = document.createElement('div'); w.className = 'awt-window' + (isDecorated ? ' awt-decorated' : '');"
            + "w.style.cssText = 'position:absolute;display:none;overflow:hidden;box-sizing:content-box;outline:none';"
            + "var c = document.createElement('canvas'); c.width = 1; c.height = 1; c.style.cssText = 'position:absolute;left:0;touch-action:none;user-select:none;-webkit-user-select:none;outline:none';"
            + "if (isDecorated) { var t = document.createElement('div'); t.className = 'awt-title-bar';"
            + " t.style.cssText = 'position:absolute;left:0;top:0;right:0;height:30px;line-height:30px;user-select:none;-webkit-user-select:none;touch-action:none;cursor:default;white-space:nowrap;overflow:hidden';"
            + " var s = document.createElement('span'); s.className = 'awt-title'; s.style.cssText = 'position:absolute;left:12px;right:40px;overflow:hidden;text-overflow:ellipsis';"
            + " var b = document.createElement('button'); b.className = 'awt-close'; b.tabIndex = -1; b.setAttribute('aria-label', 'Close');"
            + " b.style.cssText = 'position:absolute;right:0;top:0;width:40px;height:30px;border:none;background:none;color:inherit;font:16px sans-serif;cursor:default';"
            + " b.textContent = '\\u2715'; t.appendChild(s); t.appendChild(b); w.appendChild(t); w.titleBar = t; w.titleText = s; w.closeButton = b; }"
            + "w.appendChild(c); w.canvas = c; document.getElementById('swing-desktop').appendChild(w); return w;")
    public static native JSObject createWindow(boolean isDecorated, boolean isResizable);

    @JSBody(params = { "window" }, script = "return window.canvas;")
    public static native JSObject getCanvas(JSObject window);

    @JSBody(params = { "window", "title" }, script = "if (window.titleText) { window.titleText.textContent = title; }")
    public static native void setTitle(JSObject window, String title);

    /** Bounds of the window, title bar included, the canvas (already sized in pixels) filling the rest */
    @JSBody(params = { "window", "x", "y", "width", "height", "top" }, script = "var s = window.style; s.left = x + 'px'; s.top = y + 'px'; s.width = width + 'px'; s.height = height + 'px';"
            + "var c = window.canvas.style; c.top = top + 'px'; c.width = width + 'px'; c.height = (height - top) + 'px';")
    public static native void setWindowBounds(JSObject window, int x, int y, int width, int height, int top);

    @JSBody(params = { "window", "isVisible" }, script = "window.style.display = isVisible ? 'block' : 'none';")
    public static native void setWindowVisible(JSObject window, boolean isVisible);

    @JSBody(params = { "window", "z" }, script = "window.style.zIndex = z;")
    public static native void setWindowLayer(JSObject window, int z);

    @JSBody(params = { "window", "opacity" }, script = "window.style.opacity = opacity;")
    public static native void setWindowOpacity(JSObject window, double opacity);

    @JSBody(params = { "window", "isActive" }, script = "if (isActive) { window.classList.add('awt-active'); } else { window.classList.remove('awt-active'); }")
    public static native void setWindowActive(JSObject window, boolean isActive);

    @JSBody(params = { "window" }, script = "window.remove();")
    public static native void removeWindow(JSObject window);

    @JSBody(params = { "window", "cursor" }, script = "window.canvas.style.cursor = cursor;")
    public static native void setCursor(JSObject window, String cursor);

    @JSBody(params = { "title" }, script = "document.title = title;")
    public static native void setPageTitle(String title);

    /** Drag of the title bar and its close button */
    @JSBody(params = { "window", "moved", "closed" }, script = "if (!window.titleBar) { return; } var t = window.titleBar, from = null;"
            + "t.addEventListener('pointerdown', function(e) { if (e.target === window.closeButton) { return; } from = { x: e.clientX - window.offsetLeft, y: e.clientY - window.offsetTop }; t.setPointerCapture(e.pointerId); e.preventDefault(); });"
            + "t.addEventListener('pointermove', function(e) { if (from) { moved(Math.round(e.clientX - from.x), Math.max(0, Math.round(e.clientY - from.y))); } });"
            + "t.addEventListener('pointerup', function() { from = null; }); t.addEventListener('pointercancel', function() { from = null; });"
            + "window.closeButton.addEventListener('pointerdown', function(e) { e.preventDefault(); });"
            + "window.closeButton.addEventListener('click', function() { closed(); });")
    public static native void listenToDecorations(JSObject window, SizeListener moved, Action closed);

    private static final String MODIFIERS = "function m(e) { var r = 0; if (e.shiftKey) r |= 64; if (e.ctrlKey) r |= 128; if (e.metaKey) r |= 256; if (e.altKey) r |= 512;"
            + " if (e.getModifierState && e.getModifierState('AltGraph')) { r |= 8192; r &= ~(128 | 512); }"
            + " var b = e.buttons || 0; if (b & 1) r |= 1024; if (b & 4) r |= 2048; if (b & 2) r |= 4096; return r; }";

    @JSBody(params = { "window", "listener", "wheel" }, script = MODIFIERS
            + "var c = window.canvas, down = null;"
            + "function send(type, e, button) { var r = c.getBoundingClientRect(); listener(type, e.clientX - r.left + 0, e.clientY - r.top + c.offsetTop, button, m(e), e.pointerType !== 'mouse'); }"
            + "function b(e) { return e.button === 0 ? 1 : e.button === 1 ? 2 : e.button === 2 ? 3 : 0; }"
            + "c.addEventListener('pointerdown', function(e) { if (!e.isPrimary) { return; } try { c.setPointerCapture(e.pointerId); } catch (x) { } down = true; e.preventDefault(); send(0, e, b(e)); });"
            // Another button pressed or released while one is down comes as a move
            + "c.addEventListener('pointermove', function(e) { if (!e.isPrimary) { return; } if (e.button > 0 || (e.button === 0 && e.pointerType === 'mouse')) { var on = e.buttons & (e.button === 0 ? 1 : e.button === 1 ? 4 : 2); send(on ? 0 : 1, e, b(e)); return; } send(2, e, 0); });"
            + "c.addEventListener('pointerup', function(e) { if (!e.isPrimary) { return; } down = null; send(1, e, b(e)); });"
            + "c.addEventListener('pointercancel', function(e) { if (!e.isPrimary) { return; } down = null; send(1, e, 1); });"
            + "c.addEventListener('pointerenter', function(e) { if (e.isPrimary) { send(3, e, 0); } });"
            + "c.addEventListener('pointerleave', function(e) { if (e.isPrimary) { send(4, e, 0); } });"
            + "c.addEventListener('contextmenu', function(e) { e.preventDefault(); });"
            + "c.addEventListener('mousedown', function(e) { e.preventDefault(); });"
            + "c.addEventListener('wheel', function(e) { e.preventDefault(); var r = c.getBoundingClientRect(); var d = e.deltaY || e.deltaX; var s = m(e); if (!e.deltaY && e.deltaX) { s |= 64; }"
            + " d = e.deltaMode === 1 ? d / 3 : e.deltaMode === 2 ? d : d / 100; wheel(e.clientX - r.left, e.clientY - r.top + c.offsetTop, d, s); }, { passive: false });")
    public static native void listenToPointer(JSObject window, PointerListener listener, WheelListener wheel);

    /**
     * The keyboard goes through a hidden text area, which has the focus of the page: so the accents typed with two keys, the input
     * methods and the keyboard of a phone work
     */
    @JSBody(params = { "listener", "typed", "pasted" }, script = MODIFIERS
            + "var t = document.createElement('textarea'); t.id = 'swing-keyboard'; t.setAttribute('autocapitalize', 'off'); t.setAttribute('autocomplete', 'off'); t.setAttribute('autocorrect', 'off'); t.spellcheck = false; t.setAttribute('aria-hidden', 'true');"
            + "t.style.cssText = 'position:fixed;left:0;top:0;width:1px;height:1px;opacity:0;border:0;padding:0;font-size:16px;resize:none;pointer-events:none;z-index:-1'; document.body.appendChild(t);"
            + "window.$swingKeyboard = t; var composing = false, handled = false;"
            + "function key(down, e) { if (e.isComposing || e.keyCode === 229 || e.key === 'Dead' || e.key === 'Unidentified') { return; }"
            + " var paste = down && (e.ctrlKey || e.metaKey) && !e.altKey && (e.key === 'v' || e.key === 'V');"
            + " var stop = listener(down, e.key || '', e.code || '', e.location || 0, m(e), !!e.repeat); if (stop && !paste) { e.preventDefault(); } e.stopPropagation(); }"
            + "t.addEventListener('keydown', function(e) { key(true, e); }); t.addEventListener('keyup', function(e) { key(false, e); });"
            // Not in the text area: when nothing has the focus of the page
            + "window.addEventListener('keydown', function(e) { var a = document.activeElement; if (a === t || (a && /INPUT|TEXTAREA|SELECT/.test(a.tagName))) { return; } key(true, e); });"
            + "window.addEventListener('keyup', function(e) { var a = document.activeElement; if (a === t || (a && /INPUT|TEXTAREA|SELECT/.test(a.tagName))) { return; } key(false, e); });"
            + "t.addEventListener('compositionstart', function() { composing = true; });"
            + "t.addEventListener('compositionend', function(e) { composing = false; handled = true; setTimeout(function() { handled = false; }, 0); if (e.data) { typed(e.data); } t.value = ''; });"
            + "t.addEventListener('beforeinput', function(e) { if (e.inputType === 'deleteContentBackward' && !composing) { typed('\\b'); e.preventDefault(); }"
            + " else if (e.inputType === 'insertLineBreak' && !composing) { typed('\\n'); e.preventDefault(); } });"
            + "t.addEventListener('input', function(e) { if (composing || handled) { return; } var v = t.value; t.value = ''; if (v && e.inputType !== 'insertFromPaste') { typed(v); } });"
            // A press gives the keys back to the application, once something else of the page has taken them
            + "document.getElementById('swing-desktop').addEventListener('pointerdown', function(e) { if (e.pointerType !== 'touch' && document.activeElement !== t) { t.focus({ preventScroll: true }); } });"
            + "document.addEventListener('paste', function(e) { var a = document.activeElement; if (a && a !== t && /INPUT|TEXTAREA/.test(a.tagName)) { return; } var d = e.clipboardData && e.clipboardData.getData('text/plain'); if (d) { e.preventDefault(); pasted(d); } });")
    public static native void listenToKeyboard(KeyListener listener, TextListener typed, TextListener pasted);

    /**
     * @param isTextExpected on a touch screen, shows the keyboard only then
     */
    @JSBody(params = { "isTextExpected" }, script = "var t = window.$swingKeyboard; if (!t) { return; }"
            + "var touch = window.matchMedia && window.matchMedia('(pointer: coarse)').matches;"
            + "if (touch && !isTextExpected) { if (document.activeElement === t) { t.blur(); } return; }"
            + "if (document.activeElement !== t) { t.focus({ preventScroll: true }); }")
    public static native void focusKeyboard(boolean isTextExpected);

    @JSBody(params = { "text" }, script = "if (navigator.clipboard && navigator.clipboard.writeText) { navigator.clipboard.writeText(text)['catch'](function() { }); }")
    public static native void writeClipboard(String text);

    @JSBody(params = { "canvas" }, script = "try { if (navigator.clipboard && window.ClipboardItem) { navigator.clipboard.write([new ClipboardItem({ 'image/png': new Promise(function(done) { canvas.toBlob(done, 'image/png'); }) })])['catch'](function() { }); } } catch (e) { }")
    public static native void writeClipboardImage(JSObject canvas);

    @JSBody(script = "return /Mac|iPhone|iPad/.test(navigator.platform || '');")
    public static native boolean isMac();

    @JSBody(params = { "url" }, script = "window.open(url, '_blank');")
    public static native void openPage(String url);

    @JSBody(params = { "message" }, script = "console.error(message);")
    public static native void reportError(String message);

    // Storage of the preferences

    @JSBody(params = { "key" }, script = "try { return window.localStorage.getItem(key); } catch (e) { return null; }")
    public static native String getStoredItem(String key);

    @JSBody(params = { "key", "value" }, script = "try { if (value === null) { window.localStorage.removeItem(key); } else { window.localStorage.setItem(key, value); } } catch (e) { }")
    public static native void setStoredItem(String key, String value);

    @JSBody(params = { "prefix" }, script = "var r = []; try { for (var i = 0; i < window.localStorage.length; i++) { var k = window.localStorage.key(i); if (k.indexOf(prefix) === 0) { r.push(k); } } } catch (e) { } return r;")
    public static native String[] getStoredKeys(String prefix);
}
