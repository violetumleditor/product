package sun.util.logging;

import java.util.HashMap;
import java.util.Map;

/**
 * The logger of the JDK: only its warnings are written, in the console of the browser
 */
public class PlatformLogger
{
    public enum Level
    {
        ALL, FINEST, FINER, FINE, CONFIG, INFO, WARNING, SEVERE, OFF
    }

    private PlatformLogger(String name)
    {
        this.name = name;
    }

    public static PlatformLogger getLogger(String name)
    {
        return LOGGERS.computeIfAbsent(name, PlatformLogger::new);
    }

    public String getName()
    {
        return this.name;
    }

    public boolean isEnabled()
    {
        return false;
    }

    public boolean isLoggable(Level level)
    {
        return false;
    }

    private void write(String message)
    {
        System.err.println(this.name + ": " + message);
    }

    public void severe(String msg)
    {
        write(msg);
    }

    public void severe(String msg, Throwable t)
    {
        write(msg + " " + t);
    }

    public void severe(String msg, Object... params)
    {
        write(msg);
    }

    public void warning(String msg)
    {
        write(msg);
    }

    public void warning(String msg, Throwable t)
    {
        write(msg + " " + t);
    }

    public void warning(String msg, Object... params)
    {
        write(msg);
    }

    public void info(String msg)
    {
    }

    public void info(String msg, Throwable t)
    {
    }

    public void info(String msg, Object... params)
    {
    }

    public void config(String msg)
    {
    }

    public void config(String msg, Throwable t)
    {
    }

    public void config(String msg, Object... params)
    {
    }

    public void fine(String msg)
    {
    }

    public void fine(String msg, Throwable t)
    {
    }

    public void fine(String msg, Object... params)
    {
    }

    public void finer(String msg)
    {
    }

    public void finer(String msg, Throwable t)
    {
    }

    public void finer(String msg, Object... params)
    {
    }

    public void finest(String msg)
    {
    }

    public void finest(String msg, Throwable t)
    {
    }

    public void finest(String msg, Object... params)
    {
    }

    private static final Map<String, PlatformLogger> LOGGERS = new HashMap<String, PlatformLogger>();

    private final String name;
}
