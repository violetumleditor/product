package java.lang;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Starts nothing in a page
 */
public final class ProcessBuilder
{
    public ProcessBuilder(String... command)
    {
        this(List.of(command));
    }

    public ProcessBuilder(List<String> command)
    {
        this.command = new ArrayList<String>(command);
    }

    public List<String> command()
    {
        return this.command;
    }

    public Map<String, String> environment()
    {
        return this.environment;
    }

    public ProcessBuilder directory(File directory)
    {
        return this;
    }

    public ProcessBuilder redirectErrorStream(boolean isRedirected)
    {
        return this;
    }

    public Process start() throws IOException
    {
        throw new IOException("Cannot run program \"" + this.command.get(0) + "\" in a web page");
    }

    private final List<String> command;
    private final Map<String, String> environment = new HashMap<String, String>();
}
