package com.horstmann.violet.mcpserver;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Reads and writes JSON with the plain types of Java, so that the server needs no library: an object is a {@link Map} (order
 * kept), an array a {@link List}, a string a {@link String}, a number a {@link Long} or a {@link Double}, then {@link Boolean} and
 * null.
 */
public class Json
{

    /**
     * @param text one JSON value
     * @return the value
     * @throws IllegalArgumentException if the text isn't JSON
     */
    public Object parse(String text)
    {
        Reader reader = new Reader(text);
        reader.skipBlanks();
        Object value = reader.readValue();
        reader.skipBlanks();
        if (!reader.isAtEnd())
        {
            throw reader.error("Unexpected text after the value");
        }
        return value;
    }

    /**
     * @param value a map, list, string, number, boolean or null (any other object is written as its string)
     * @return its JSON text, on one line
     */
    public String write(Object value)
    {
        StringBuilder out = new StringBuilder();
        write(value, out);
        return out.toString();
    }

    private void write(Object value, StringBuilder out)
    {
        if (value == null)
        {
            out.append("null");
        }
        else if (value instanceof Map)
        {
            out.append('{');
            boolean isFirst = true;
            for (Map.Entry<?, ?> entry : ((Map<?, ?>) value).entrySet())
            {
                if (!isFirst)
                {
                    out.append(',');
                }
                isFirst = false;
                writeString(String.valueOf(entry.getKey()), out);
                out.append(':');
                write(entry.getValue(), out);
            }
            out.append('}');
        }
        else if (value instanceof Iterable)
        {
            out.append('[');
            boolean isFirst = true;
            for (Object item : (Iterable<?>) value)
            {
                if (!isFirst)
                {
                    out.append(',');
                }
                isFirst = false;
                write(item, out);
            }
            out.append(']');
        }
        else if (value instanceof Boolean)
        {
            out.append(value);
        }
        else if (value instanceof Double || value instanceof Float)
        {
            double number = ((Number) value).doubleValue();
            if (Double.isNaN(number) || Double.isInfinite(number))
            {
                out.append("null");
            }
            else if (number == Math.rint(number) && Math.abs(number) < 1e15)
            {
                out.append((long) number);
            }
            else
            {
                out.append(number);
            }
        }
        else if (value instanceof Number)
        {
            out.append(value);
        }
        else
        {
            writeString(value.toString(), out);
        }
    }

    private void writeString(String text, StringBuilder out)
    {
        out.append('"');
        for (int i = 0; i < text.length(); i++)
        {
            char c = text.charAt(i);
            switch (c)
            {
            case '"':
                out.append("\\\"");
                break;
            case '\\':
                out.append("\\\\");
                break;
            case '\n':
                out.append("\\n");
                break;
            case '\r':
                out.append("\\r");
                break;
            case '\t':
                out.append("\\t");
                break;
            case '\b':
                out.append("\\b");
                break;
            case '\f':
                out.append("\\f");
                break;
            default:
                // Line and paragraph separators too: some readers take them for line ends
                if (c < 0x20 || c == ' ' || c == ' ')
                {
                    out.append(String.format("\\u%04x", (int) c));
                }
                else
                {
                    out.append(c);
                }
            }
        }
        out.append('"');
    }

    /** Goes through one text once */
    private static class Reader
    {
        private final String text;

        private int position;

        Reader(String text)
        {
            this.text = text;
        }

        boolean isAtEnd()
        {
            return this.position >= this.text.length();
        }

        IllegalArgumentException error(String message)
        {
            return new IllegalArgumentException(message + " at character " + this.position);
        }

        void skipBlanks()
        {
            while (!isAtEnd() && Character.isWhitespace(this.text.charAt(this.position)))
            {
                this.position++;
            }
        }

        Object readValue()
        {
            if (isAtEnd())
            {
                throw error("Missing value");
            }
            char c = this.text.charAt(this.position);
            switch (c)
            {
            case '{':
                return readObject();
            case '[':
                return readArray();
            case '"':
                return readString();
            case 't':
                return readWord("true", Boolean.TRUE);
            case 'f':
                return readWord("false", Boolean.FALSE);
            case 'n':
                return readWord("null", null);
            default:
                if (c == '-' || (c >= '0' && c <= '9'))
                {
                    return readNumber();
                }
                throw error("Unexpected character '" + c + "'");
            }
        }

        private Object readWord(String word, Object value)
        {
            if (!this.text.startsWith(word, this.position))
            {
                throw error("Unknown word");
            }
            this.position += word.length();
            return value;
        }

        private Map<String, Object> readObject()
        {
            Map<String, Object> object = new LinkedHashMap<String, Object>();
            this.position++;
            skipBlanks();
            if (!isAtEnd() && this.text.charAt(this.position) == '}')
            {
                this.position++;
                return object;
            }
            while (true)
            {
                skipBlanks();
                if (isAtEnd() || this.text.charAt(this.position) != '"')
                {
                    throw error("Expected a name in quotes");
                }
                String name = readString();
                skipBlanks();
                expect(':');
                skipBlanks();
                object.put(name, readValue());
                skipBlanks();
                if (isAtEnd())
                {
                    throw error("Unfinished object");
                }
                char c = this.text.charAt(this.position++);
                if (c == '}')
                {
                    return object;
                }
                if (c != ',')
                {
                    throw error("Expected ',' or '}'");
                }
            }
        }

        private List<Object> readArray()
        {
            List<Object> array = new ArrayList<Object>();
            this.position++;
            skipBlanks();
            if (!isAtEnd() && this.text.charAt(this.position) == ']')
            {
                this.position++;
                return array;
            }
            while (true)
            {
                skipBlanks();
                array.add(readValue());
                skipBlanks();
                if (isAtEnd())
                {
                    throw error("Unfinished array");
                }
                char c = this.text.charAt(this.position++);
                if (c == ']')
                {
                    return array;
                }
                if (c != ',')
                {
                    throw error("Expected ',' or ']'");
                }
            }
        }

        private void expect(char expected)
        {
            if (isAtEnd() || this.text.charAt(this.position) != expected)
            {
                throw error("Expected '" + expected + "'");
            }
            this.position++;
        }

        private String readString()
        {
            this.position++;
            StringBuilder out = new StringBuilder();
            while (true)
            {
                if (isAtEnd())
                {
                    throw error("Unfinished string");
                }
                char c = this.text.charAt(this.position++);
                if (c == '"')
                {
                    return out.toString();
                }
                if (c != '\\')
                {
                    out.append(c);
                    continue;
                }
                if (isAtEnd())
                {
                    throw error("Unfinished escape");
                }
                char escaped = this.text.charAt(this.position++);
                switch (escaped)
                {
                case '"':
                case '\\':
                case '/':
                    out.append(escaped);
                    break;
                case 'n':
                    out.append('\n');
                    break;
                case 'r':
                    out.append('\r');
                    break;
                case 't':
                    out.append('\t');
                    break;
                case 'b':
                    out.append('\b');
                    break;
                case 'f':
                    out.append('\f');
                    break;
                case 'u':
                    if (this.position + 4 > this.text.length())
                    {
                        throw error("Unfinished \\u escape");
                    }
                    try
                    {
                        out.append((char) Integer.parseInt(this.text.substring(this.position, this.position + 4), 16));
                    }
                    catch (NumberFormatException e)
                    {
                        throw error("Bad \\u escape");
                    }
                    this.position += 4;
                    break;
                default:
                    throw error("Unknown escape \\" + escaped);
                }
            }
        }

        private Number readNumber()
        {
            int start = this.position;
            boolean isDecimal = false;
            while (!isAtEnd())
            {
                char c = this.text.charAt(this.position);
                if (c == '.' || c == 'e' || c == 'E')
                {
                    isDecimal = true;
                }
                else if (!(c == '-' || c == '+' || (c >= '0' && c <= '9')))
                {
                    break;
                }
                this.position++;
            }
            String number = this.text.substring(start, this.position);
            try
            {
                if (!isDecimal)
                {
                    try
                    {
                        return Long.valueOf(number);
                    }
                    catch (NumberFormatException tooLarge)
                    {
                        return Double.valueOf(number);
                    }
                }
                return Double.valueOf(number);
            }
            catch (NumberFormatException e)
            {
                throw error("Bad number " + number);
            }
        }
    }
}
