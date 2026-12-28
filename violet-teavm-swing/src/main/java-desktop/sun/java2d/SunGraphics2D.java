package sun.java2d;

import java.awt.Graphics2D;
import java.awt.geom.AffineTransform;

import sun.awt.ConstrainableGraphics;

/**
 * Never made: everything is drawn by sun.awt.canvas.CanvasGraphics2D
 */
public abstract class SunGraphics2D extends Graphics2D implements ConstrainableGraphics
{
    public int constrainX;
    public int constrainY;
    public AffineTransform transform;

    private SunGraphics2D()
    {
    }

    public abstract Object getDestination();

    public abstract SurfaceData getSurfaceData();
}
