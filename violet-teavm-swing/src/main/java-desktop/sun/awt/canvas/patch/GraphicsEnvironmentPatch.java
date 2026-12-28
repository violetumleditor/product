package sun.awt.canvas.patch;

import java.awt.GraphicsEnvironment;

import sun.awt.canvas.CanvasGraphicsEnvironment;
import sun.awt.canvas.Patch;

@Patch("java.awt.GraphicsEnvironment")
final class GraphicsEnvironmentPatch
{
    static GraphicsEnvironment getLocalGraphicsEnvironment()
    {
        if (environment == null)
        {
            environment = new CanvasGraphicsEnvironment();
        }
        return environment;
    }

    static boolean isHeadless()
    {
        return false;
    }

    static boolean getHeadlessProperty()
    {
        return false;
    }

    static void checkHeadless()
    {
    }

    private static GraphicsEnvironment environment;
}
