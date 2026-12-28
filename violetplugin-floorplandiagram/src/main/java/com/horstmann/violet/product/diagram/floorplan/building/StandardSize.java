package com.horstmann.violet.product.diagram.floorplan.building;

/**
 * A size in centimeters with the standard sizes of the market offered for it in the dialog (any other size may be typed)
 */
public final class StandardSize
{
    public StandardSize(int value, int[] standards)
    {
        this.value = value;
        this.standards = standards.clone();
    }

    public int getValue()
    {
        return this.value;
    }

    public int[] getStandards()
    {
        return this.standards.clone();
    }

    @Override
    public boolean equals(Object other)
    {
        return other instanceof StandardSize && ((StandardSize) other).value == this.value;
    }

    @Override
    public int hashCode()
    {
        return this.value;
    }

    @Override
    public String toString()
    {
        return Integer.toString(this.value);
    }

    private final int value;

    private final int[] standards;
}
