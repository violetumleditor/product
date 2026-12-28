package com.horstmann.violet.product.diagram.floorplan.building;

import java.util.List;

/**
 * A value chosen in a list of named ones (the level a roof lies on, the height it starts at), as its editor needs it
 *
 * @param value the value chosen, null for the automatic one
 * @param values those offered, the first one being null for the automatic one
 * @param names their names, in the same order
 * @param isFree true if any other number can be typed
 */
public record RoofChoice(Integer value, List<Integer> values, List<String> names, boolean isFree)
{
    RoofChoice withValue(Integer newValue)
    {
        return new RoofChoice(newValue, this.values, this.names, this.isFree);
    }
}
