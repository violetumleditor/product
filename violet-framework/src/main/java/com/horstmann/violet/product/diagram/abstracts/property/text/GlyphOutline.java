package com.horstmann.violet.product.diagram.abstracts.property.text;

import java.awt.Shape;
import java.awt.geom.Path2D;

/**
 * The outline of some characters of a text, as {@link StyledTextLayout} fills it. The same object is filled at each drawing as
 * long as the text doesn't change, so a graphics may recognize it and keep its drawing (the editor does it on the screen, see
 * TextSprites); to any other graphics it is a plain shape.
 */
public final class GlyphOutline extends Path2D.Float
{
    /**
     * @param outline the outline of the characters, copied
     */
    GlyphOutline(Shape outline)
    {
        super(outline);
    }

    private static final long serialVersionUID = 1L;
}
