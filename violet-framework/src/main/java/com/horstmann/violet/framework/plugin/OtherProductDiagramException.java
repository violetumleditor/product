package com.horstmann.violet.framework.plugin;

import java.io.IOException;

/**
 * The diagram read is of a kind the running application knows but doesn't offer (see
 * {@link PluginLoader#installPlugins(java.util.function.Predicate)}): it is opened with another application of the family
 */
public class OtherProductDiagramException extends IOException
{
    private static final long serialVersionUID = 1L;

    private final transient IDiagramPlugin plugin;

    public OtherProductDiagramException(IDiagramPlugin plugin)
    {
        super("This application doesn't open this kind of diagram: " + plugin.getName());
        this.plugin = plugin;
    }

    /**
     * @return the kind of the diagram
     */
    public IDiagramPlugin getPlugin()
    {
        return this.plugin;
    }

    /**
     * @return this exception found among the causes of an error, or null
     */
    public static OtherProductDiagramException findIn(Throwable error)
    {
        for (Throwable aCause = error; aCause != null; aCause = aCause.getCause())
        {
            if (aCause instanceof OtherProductDiagramException)
            {
                return (OtherProductDiagramException) aCause;
            }
        }
        return null;
    }
}
