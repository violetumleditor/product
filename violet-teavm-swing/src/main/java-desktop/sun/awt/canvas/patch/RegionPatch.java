package sun.awt.canvas.patch;

import sun.awt.canvas.Patch;

@Patch("sun.java2d.pipe.Region")
final class RegionPatch
{
    /** Only the bounds: the canvas clips the shapes by itself */
    static sun.java2d.pipe.Region getInstance(sun.java2d.pipe.Region devBounds, boolean normalize, java.awt.Shape shape,
            java.awt.geom.AffineTransform transform)
    {
        java.awt.Shape placed = transform == null ? shape : transform.createTransformedShape(shape);
        return sun.java2d.pipe.Region.getInstance(placed.getBounds());
    }
}
