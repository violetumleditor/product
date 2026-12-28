package sun.awt.canvas;

import org.teavm.jso.JSBody;
import org.teavm.jso.JSFunctor;
import org.teavm.jso.JSObject;
import org.teavm.jso.JSByRef;

/**
 * What the web page gives: the only place talking to the document.
 * <p>
 * In a script, no name of one letter: once the page is minified, TeaVM gives such names to the parameters, and both would be mixed.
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
    @JSBody(script = "var desktop = document.getElementById('swing-desktop');"
            + "if (!desktop) { desktop = document.createElement('div'); desktop.id = 'swing-desktop';"
            + " desktop.style.cssText = 'position:fixed;left:0;top:0;width:100%;height:100%;overflow:hidden;touch-action:none'; document.body.appendChild(desktop); }"
            + "return desktop;")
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

    @JSBody(params = { "listener" }, script = "window.addEventListener('resize', function() { var bounds = document.getElementById('swing-desktop').getBoundingClientRect(); listener(Math.max(1, Math.round(bounds.width)), Math.max(1, Math.round(bounds.height))); });"
            + "if (window.ResizeObserver) { new ResizeObserver(function() { var bounds = document.getElementById('swing-desktop').getBoundingClientRect(); listener(Math.max(1, Math.round(bounds.width)), Math.max(1, Math.round(bounds.height))); }).observe(document.getElementById('swing-desktop')); }")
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
    @JSBody(params = { "isDecorated", "isResizable" }, script = "var element = document.createElement('div'); element.className = 'awt-window' + (isDecorated ? ' awt-decorated' : '');"
            + "element.style.cssText = 'position:absolute;display:none;overflow:hidden;box-sizing:content-box;outline:none';"
            + "var canvas = document.createElement('canvas'); canvas.width = 1; canvas.height = 1; canvas.style.cssText = 'position:absolute;left:0;touch-action:none;user-select:none;-webkit-user-select:none;outline:none';"
            + "if (isDecorated) { var titleBar = document.createElement('div'); titleBar.className = 'awt-title-bar';"
            + " titleBar.style.cssText = 'position:absolute;left:0;top:0;right:0;height:30px;line-height:30px;user-select:none;-webkit-user-select:none;touch-action:none;cursor:default;white-space:nowrap;overflow:hidden';"
            + " var titleText = document.createElement('span'); titleText.className = 'awt-title'; titleText.style.cssText = 'position:absolute;left:12px;right:40px;overflow:hidden;text-overflow:ellipsis';"
            + " var closeButton = document.createElement('button'); closeButton.className = 'awt-close'; closeButton.tabIndex = -1; closeButton.setAttribute('aria-label', 'Close');"
            + " closeButton.style.cssText = 'position:absolute;right:0;top:0;width:40px;height:30px;border:none;background:none;color:inherit;font:16px sans-serif;cursor:default';"
            + " closeButton.textContent = '\\u2715'; titleBar.appendChild(titleText); titleBar.appendChild(closeButton); element.appendChild(titleBar); element.titleBar = titleBar; element.titleText = titleText; element.closeButton = closeButton; }"
            + "element.appendChild(canvas); element.canvas = canvas; document.getElementById('swing-desktop').appendChild(element); return element;")
    public static native JSObject createWindow(boolean isDecorated, boolean isResizable);

    @JSBody(params = { "window" }, script = "return window.canvas;")
    public static native JSObject getCanvas(JSObject window);

    @JSBody(params = { "window", "title" }, script = "if (window.titleText) { window.titleText.textContent = title; }")
    public static native void setTitle(JSObject window, String title);

    /** Bounds of the window, title bar included, the canvas (already sized in pixels) filling the rest */
    @JSBody(params = { "window", "x", "y", "width", "height", "top" }, script = "var frameStyle = window.style; frameStyle.left = x + 'px'; frameStyle.top = y + 'px'; frameStyle.width = width + 'px'; frameStyle.height = height + 'px';"
            + "var canvasStyle = window.canvas.style; canvasStyle.top = top + 'px'; canvasStyle.width = width + 'px'; canvasStyle.height = (height - top) + 'px';")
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
    @JSBody(params = { "window", "moved", "closed" }, script = "if (!window.titleBar) { return; } var title = window.titleBar, from = null;"
            + "title.addEventListener('pointerdown', function(event) { if (event.target === window.closeButton) { return; } from = { x: event.clientX - window.offsetLeft, y: event.clientY - window.offsetTop }; title.setPointerCapture(event.pointerId); event.preventDefault(); });"
            + "title.addEventListener('pointermove', function(event) { if (from) { moved(Math.round(event.clientX - from.x), Math.max(0, Math.round(event.clientY - from.y))); } });"
            + "title.addEventListener('pointerup', function() { from = null; }); title.addEventListener('pointercancel', function() { from = null; });"
            + "window.closeButton.addEventListener('pointerdown', function(event) { event.preventDefault(); });"
            + "window.closeButton.addEventListener('click', function() { closed(); });")
    public static native void listenToDecorations(JSObject window, SizeListener moved, Action closed);

    private static final String MODIFIERS = "function getModifiers(event) { var result = 0; if (event.shiftKey) result |= 64; if (event.ctrlKey) result |= 128; if (event.metaKey) result |= 256; if (event.altKey) result |= 512;"
            + " if (event.getModifierState && event.getModifierState('AltGraph')) { result |= 8192; result &= ~(128 | 512); }"
            + " var pressed = event.buttons || 0; if (pressed & 1) result |= 1024; if (pressed & 4) result |= 2048; if (pressed & 2) result |= 4096; return result; }";

    @JSBody(params = { "window", "listener", "wheel" }, script = MODIFIERS
            + "var canvas = window.canvas, down = null;"
            + "function send(type, event, button) { var bounds = canvas.getBoundingClientRect(); listener(type, event.clientX - bounds.left + 0, event.clientY - bounds.top + canvas.offsetTop, button, getModifiers(event), event.pointerType !== 'mouse'); }"
            + "function getButton(event) { return event.button === 0 ? 1 : event.button === 1 ? 2 : event.button === 2 ? 3 : 0; }"
            + "canvas.addEventListener('pointerdown', function(event) { if (!event.isPrimary) { return; } try { canvas.setPointerCapture(event.pointerId); } catch (failure) { } down = true; event.preventDefault(); send(0, event, getButton(event)); });"
            // Another button pressed or released while one is down comes as a move
            + "canvas.addEventListener('pointermove', function(event) { if (!event.isPrimary) { return; } if (event.button > 0 || (event.button === 0 && event.pointerType === 'mouse')) { var on = event.buttons & (event.button === 0 ? 1 : event.button === 1 ? 4 : 2); send(on ? 0 : 1, event, getButton(event)); return; } send(2, event, 0); });"
            + "canvas.addEventListener('pointerup', function(event) { if (!event.isPrimary) { return; } down = null; send(1, event, getButton(event)); });"
            + "canvas.addEventListener('pointercancel', function(event) { if (!event.isPrimary) { return; } down = null; send(1, event, 1); });"
            + "canvas.addEventListener('pointerenter', function(event) { if (event.isPrimary) { send(3, event, 0); } });"
            + "canvas.addEventListener('pointerleave', function(event) { if (event.isPrimary) { send(4, event, 0); } });"
            + "canvas.addEventListener('contextmenu', function(event) { event.preventDefault(); });"
            + "canvas.addEventListener('mousedown', function(event) { event.preventDefault(); });"
            + "canvas.addEventListener('wheel', function(event) { event.preventDefault(); var bounds = canvas.getBoundingClientRect(); var distance = event.deltaY || event.deltaX; var modifiers = getModifiers(event); if (!event.deltaY && event.deltaX) { modifiers |= 64; }"
            + " distance = event.deltaMode === 1 ? distance / 3 : event.deltaMode === 2 ? distance : distance / 100; wheel(event.clientX - bounds.left, event.clientY - bounds.top + canvas.offsetTop, distance, modifiers); }, { passive: false });")
    public static native void listenToPointer(JSObject window, PointerListener listener, WheelListener wheel);

    /**
     * The keyboard goes through a hidden text area, which has the focus of the page: so the accents typed with two keys, the input
     * methods and the keyboard of a phone work
     */
    @JSBody(params = { "listener", "typed", "pasted" }, script = MODIFIERS
            + "var field = document.createElement('textarea'); field.id = 'swing-keyboard'; field.setAttribute('autocapitalize', 'off'); field.setAttribute('autocomplete', 'off'); field.setAttribute('autocorrect', 'off'); field.spellcheck = false; field.setAttribute('aria-hidden', 'true');"
            + "field.style.cssText = 'position:fixed;left:0;top:0;width:1px;height:1px;opacity:0;border:0;padding:0;font-size:16px;resize:none;pointer-events:none;z-index:-1'; document.body.appendChild(field);"
            + "window.$swingKeyboard = field; var composing = false, handled = false;"
            + "function key(down, event) { if (event.isComposing || event.keyCode === 229 || event.key === 'Dead' || event.key === 'Unidentified') { return; }"
            + " var paste = down && (event.ctrlKey || event.metaKey) && !event.altKey && (event.key === 'v' || event.key === 'V');"
            + " var stop = listener(down, event.key || '', event.code || '', event.location || 0, getModifiers(event), !!event.repeat); if (stop && !paste) { event.preventDefault(); } event.stopPropagation(); }"
            + "field.addEventListener('keydown', function(event) { key(true, event); }); field.addEventListener('keyup', function(event) { key(false, event); });"
            // Not in the text area: when nothing has the focus of the page
            + "window.addEventListener('keydown', function(event) { var active = document.activeElement; if (active === field || (active && /INPUT|TEXTAREA|SELECT/.test(active.tagName))) { return; } key(true, event); });"
            + "window.addEventListener('keyup', function(event) { var active = document.activeElement; if (active === field || (active && /INPUT|TEXTAREA|SELECT/.test(active.tagName))) { return; } key(false, event); });"
            + "field.addEventListener('compositionstart', function() { composing = true; });"
            + "field.addEventListener('compositionend', function(event) { composing = false; handled = true; setTimeout(function() { handled = false; }, 0); if (event.data) { typed(event.data); } field.value = ''; });"
            + "field.addEventListener('beforeinput', function(event) { if (event.inputType === 'deleteContentBackward' && !composing) { typed('\\b'); event.preventDefault(); }"
            + " else if (event.inputType === 'insertLineBreak' && !composing) { typed('\\n'); event.preventDefault(); } });"
            + "field.addEventListener('input', function(event) { if (composing || handled) { return; } var value = field.value; field.value = ''; if (value && event.inputType !== 'insertFromPaste') { typed(value); } });"
            // A press gives the keys back to the application, once something else of the page has taken them
            + "document.getElementById('swing-desktop').addEventListener('pointerdown', function(event) { if (event.pointerType !== 'touch' && document.activeElement !== field) { field.focus({ preventScroll: true }); } });"
            + "document.addEventListener('paste', function(event) { var active = document.activeElement; if (active && active !== field && /INPUT|TEXTAREA/.test(active.tagName)) { return; } var pastedData = event.clipboardData && event.clipboardData.getData('text/plain'); if (pastedData) { event.preventDefault(); pasted(pastedData); } });")
    public static native void listenToKeyboard(KeyListener listener, TextListener typed, TextListener pasted);

    /**
     * @param isTextExpected on a touch screen, shows the keyboard only then
     */
    @JSBody(params = { "isTextExpected" }, script = "var field = window.$swingKeyboard; if (!field) { return; }"
            + "var touch = window.matchMedia && window.matchMedia('(pointer: coarse)').matches;"
            + "if (touch && !isTextExpected) { if (document.activeElement === field) { field.blur(); } return; }"
            + "if (document.activeElement !== field) { field.focus({ preventScroll: true }); }")
    public static native void focusKeyboard(boolean isTextExpected);

    @JSBody(params = { "text" }, script = "if (navigator.clipboard && navigator.clipboard.writeText) { navigator.clipboard.writeText(text)['catch'](function() { }); }")
    public static native void writeClipboard(String text);

    @JSBody(params = { "canvas" }, script = "try { if (navigator.clipboard && window.ClipboardItem) { navigator.clipboard.write([new ClipboardItem({ 'image/png': new Promise(function(done) { canvas.toBlob(done, 'image/png'); }) })])['catch'](function() { }); } } catch (error) { }")
    public static native void writeClipboardImage(JSObject canvas);

    @JSBody(script = "return /Mac|iPhone|iPad/.test(navigator.platform || '');")
    public static native boolean isMac();

    @JSBody(params = { "url" }, script = "window.open(url, '_blank');")
    public static native void openPage(String url);

    @JSBody(params = { "message" }, script = "console.error(message);")
    public static native void reportError(String message);

    // Storage of the preferences

    @JSBody(params = { "key" }, script = "try { return window.localStorage.getItem(key); } catch (error) { return null; }")
    public static native String getStoredItem(String key);

    @JSBody(params = { "key", "value" }, script = "try { if (value === null) { window.localStorage.removeItem(key); } else { window.localStorage.setItem(key, value); } } catch (error) { }")
    public static native void setStoredItem(String key, String value);

    @JSBody(params = { "prefix" }, script = "var result = []; try { for (var index = 0; index < window.localStorage.length; index++) { var name = window.localStorage.key(index); if (name.indexOf(prefix) === 0) { result.push(name); } } } catch (error) { } return result;")
    public static native String[] getStoredKeys(String prefix);
}
