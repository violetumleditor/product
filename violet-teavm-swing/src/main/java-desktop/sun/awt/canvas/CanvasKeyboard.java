package sun.awt.canvas;

import java.awt.Window;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.util.HashMap;
import java.util.Map;

/**
 * Turns the keys of the browser into events of AWT
 */
final class CanvasKeyboard
{
    private CanvasKeyboard()
    {
    }

    static void start()
    {
        Browser.listenToKeyboard(CanvasKeyboard::onKey, CanvasKeyboard::onText, text -> CanvasClipboard.getInstance().onTextPasted(text));
    }

    /** @return true when the browser must not handle this key */
    private static boolean onKey(boolean isPressed, String key, String code, int location, int modifiers, boolean isRepeated)
    {
        Window window = CanvasFocusManagerPeer.getInstance().getCurrentFocusedWindow();
        if (window == null || isLeftToBrowser(key, modifiers))
        {
            return false;
        }
        int keyCode = getKeyCode(key, code);
        boolean isCommand = (modifiers & (InputEvent.CTRL_DOWN_MASK | InputEvent.META_DOWN_MASK)) != 0;
        char character = getCharacter(key, keyCode, (modifiers & InputEvent.CTRL_DOWN_MASK) != 0);
        int keyLocation = location == 1 ? KeyEvent.KEY_LOCATION_LEFT
                : location == 2 ? KeyEvent.KEY_LOCATION_RIGHT : location == 3 ? KeyEvent.KEY_LOCATION_NUMPAD : KeyEvent.KEY_LOCATION_STANDARD;
        long when = System.currentTimeMillis();
        CanvasToolkit.post(new KeyEvent(window, isPressed ? KeyEvent.KEY_PRESSED : KeyEvent.KEY_RELEASED, when, modifiers, keyCode,
                character, keyLocation));
        if (isPressed && character != KeyEvent.CHAR_UNDEFINED)
        {
            CanvasToolkit.post(new KeyEvent(window, KeyEvent.KEY_TYPED, when, modifiers, KeyEvent.VK_UNDEFINED, character,
                    KeyEvent.KEY_LOCATION_UNKNOWN));
        }
        return isCommand || character != KeyEvent.CHAR_UNDEFINED || keyCode != KeyEvent.VK_UNDEFINED;
    }

    /** What reloads the page or opens the tools of the browser */
    private static boolean isLeftToBrowser(String key, int modifiers)
    {
        if (key.equals("F5") || key.equals("F11") || key.equals("F12"))
        {
            return true;
        }
        boolean isCommand = (modifiers & (InputEvent.CTRL_DOWN_MASK | InputEvent.META_DOWN_MASK)) != 0;
        boolean isShifted = (modifiers & InputEvent.SHIFT_DOWN_MASK) != 0;
        return isCommand && (key.equalsIgnoreCase("r") || isShifted && (key.equalsIgnoreCase("i") || key.equalsIgnoreCase("j")));
    }

    /** A text which doesn't come from a key: accents typed with two keys, input methods, keyboard of a phone */
    private static void onText(String text)
    {
        Window window = CanvasFocusManagerPeer.getInstance().getCurrentFocusedWindow();
        if (window == null)
        {
            return;
        }
        long when = System.currentTimeMillis();
        for (int i = 0; i < text.length(); i++)
        {
            char character = text.charAt(i);
            boolean isKey = character == '\b' || character == '\n';
            if (isKey)
            {
                CanvasToolkit.post(new KeyEvent(window, KeyEvent.KEY_PRESSED, when, 0, character, character));
            }
            CanvasToolkit.post(new KeyEvent(window, KeyEvent.KEY_TYPED, when, 0, KeyEvent.VK_UNDEFINED, character));
            if (isKey)
            {
                CanvasToolkit.post(new KeyEvent(window, KeyEvent.KEY_RELEASED, when, 0, character, character));
            }
        }
    }

    private static char getCharacter(String key, int keyCode, boolean isControlDown)
    {
        if (key.length() == 1)
        {
            char character = key.charAt(0);
            char upper = Character.toUpperCase(character);
            if (isControlDown && upper >= '@' && upper <= '_')
            {
                return (char) (upper - '@');
            }
            return character;
        }
        switch (keyCode)
        {
        case KeyEvent.VK_ENTER:
            return '\n';
        case KeyEvent.VK_BACK_SPACE:
            return '\b';
        case KeyEvent.VK_TAB:
            return '\t';
        case KeyEvent.VK_ESCAPE:
            return 27;
        case KeyEvent.VK_DELETE:
            return 127;
        default:
            return KeyEvent.CHAR_UNDEFINED;
        }
    }

    private static int getKeyCode(String key, String code)
    {
        // The keys of the number pad are told by their place
        if (code.startsWith("Numpad"))
        {
            String name = code.substring(6);
            if (name.length() == 1 && key.length() == 1)
            {
                return KeyEvent.VK_NUMPAD0 + name.charAt(0) - '0';
            }
            switch (name)
            {
            case "Add":
                return KeyEvent.VK_ADD;
            case "Subtract":
                return KeyEvent.VK_SUBTRACT;
            case "Multiply":
                return KeyEvent.VK_MULTIPLY;
            case "Divide":
                return KeyEvent.VK_DIVIDE;
            case "Decimal":
                return key.length() == 1 ? KeyEvent.VK_DECIMAL : KeyEvent.VK_DELETE;
            default:
            }
        }
        if (key.length() == 1)
        {
            // The letter typed, whatever the layout of the keyboard
            char character = Character.toUpperCase(key.charAt(0));
            if (character >= 'A' && character <= 'Z' || character >= '0' && character <= '9' || character == ' ')
            {
                return character;
            }
            Integer known = CHARACTERS.get(character);
            if (known != null)
            {
                return known;
            }
            if (code.startsWith("Digit"))
            {
                return code.charAt(5);
            }
            if (code.startsWith("Key") && character > 127)
            {
                return code.charAt(3);
            }
            return character < 0x10000 && character > 127 ? 0x1000000 + character : KeyEvent.VK_UNDEFINED;
        }
        if (key.length() <= 3 && key.charAt(0) == 'F' && Character.isDigit(key.charAt(1)))
        {
            int number = Integer.parseInt(key.substring(1));
            return number <= 12 ? KeyEvent.VK_F1 + number - 1 : KeyEvent.VK_F13 + number - 13;
        }
        Integer named = NAMES.get(key);
        return named == null ? KeyEvent.VK_UNDEFINED : named;
    }

    private static final Map<Character, Integer> CHARACTERS = new HashMap<Character, Integer>();
    private static final Map<String, Integer> NAMES = new HashMap<String, Integer>();
    static
    {
        char[] characters = { '&', '*', '"', '<', '>', '{', '}', '@', ':', '^', '$', '!', '(', '#', '+', ')', '_', ',', '-', '.', '/',
                ';', '=', '[', '\\', ']', '`', '\'' };
        int[] codes = { KeyEvent.VK_AMPERSAND, KeyEvent.VK_ASTERISK, KeyEvent.VK_QUOTEDBL, KeyEvent.VK_LESS, KeyEvent.VK_GREATER,
                KeyEvent.VK_BRACELEFT, KeyEvent.VK_BRACERIGHT, KeyEvent.VK_AT, KeyEvent.VK_COLON, KeyEvent.VK_CIRCUMFLEX, KeyEvent.VK_DOLLAR,
                KeyEvent.VK_EXCLAMATION_MARK, KeyEvent.VK_LEFT_PARENTHESIS, KeyEvent.VK_NUMBER_SIGN, KeyEvent.VK_PLUS,
                KeyEvent.VK_RIGHT_PARENTHESIS, KeyEvent.VK_UNDERSCORE, KeyEvent.VK_COMMA, KeyEvent.VK_MINUS, KeyEvent.VK_PERIOD,
                KeyEvent.VK_SLASH, KeyEvent.VK_SEMICOLON, KeyEvent.VK_EQUALS, KeyEvent.VK_OPEN_BRACKET, KeyEvent.VK_BACK_SLASH,
                KeyEvent.VK_CLOSE_BRACKET, KeyEvent.VK_BACK_QUOTE, KeyEvent.VK_QUOTE };
        for (int i = 0; i < characters.length; i++)
        {
            CHARACTERS.put(characters[i], codes[i]);
        }
        NAMES.put("Enter", KeyEvent.VK_ENTER);
        NAMES.put("Backspace", KeyEvent.VK_BACK_SPACE);
        NAMES.put("Tab", KeyEvent.VK_TAB);
        NAMES.put("Escape", KeyEvent.VK_ESCAPE);
        NAMES.put("Delete", KeyEvent.VK_DELETE);
        NAMES.put("Insert", KeyEvent.VK_INSERT);
        NAMES.put("Home", KeyEvent.VK_HOME);
        NAMES.put("End", KeyEvent.VK_END);
        NAMES.put("PageUp", KeyEvent.VK_PAGE_UP);
        NAMES.put("PageDown", KeyEvent.VK_PAGE_DOWN);
        NAMES.put("ArrowLeft", KeyEvent.VK_LEFT);
        NAMES.put("ArrowRight", KeyEvent.VK_RIGHT);
        NAMES.put("ArrowUp", KeyEvent.VK_UP);
        NAMES.put("ArrowDown", KeyEvent.VK_DOWN);
        NAMES.put("Shift", KeyEvent.VK_SHIFT);
        NAMES.put("Control", KeyEvent.VK_CONTROL);
        NAMES.put("Alt", KeyEvent.VK_ALT);
        NAMES.put("AltGraph", KeyEvent.VK_ALT_GRAPH);
        NAMES.put("Meta", KeyEvent.VK_META);
        NAMES.put("CapsLock", KeyEvent.VK_CAPS_LOCK);
        NAMES.put("NumLock", KeyEvent.VK_NUM_LOCK);
        NAMES.put("ScrollLock", KeyEvent.VK_SCROLL_LOCK);
        NAMES.put("Pause", KeyEvent.VK_PAUSE);
        NAMES.put("ContextMenu", KeyEvent.VK_CONTEXT_MENU);
        NAMES.put("PrintScreen", KeyEvent.VK_PRINTSCREEN);
        NAMES.put("Help", KeyEvent.VK_HELP);
        NAMES.put("Clear", KeyEvent.VK_CLEAR);
        NAMES.put("Cancel", KeyEvent.VK_CANCEL);
        NAMES.put("Undo", KeyEvent.VK_UNDO);
        NAMES.put("Copy", KeyEvent.VK_COPY);
        NAMES.put("Cut", KeyEvent.VK_CUT);
        NAMES.put("Paste", KeyEvent.VK_PASTE);
    }
}
