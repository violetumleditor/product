package com.horstmann.violet.product.diagram.data;

/**
 * How many rows of a table the end of a relationship stands for, drawn in the crow's foot notation: next to the table, a bar
 * for one or a crow's foot for many; further, a bar if at least one row is required, a circle if there may be none
 */
public enum Cardinality
{
    /** One and only one: two bars */
    ONE(false, false),
    /** Zero or one: a bar and a circle */
    ZERO_OR_ONE(true, false),
    /** One or many: the crow's foot and a bar */
    ONE_OR_MANY(false, true),
    /** Zero or many: the crow's foot and a circle */
    ZERO_OR_MANY(true, true);

    private Cardinality(boolean isOptional, boolean isMany)
    {
        this.isOptional = isOptional;
        this.isMany = isMany;
    }

    /**
     * @return true if the end may stand for no row: drawn with a circle
     */
    public boolean isOptional()
    {
        return this.isOptional;
    }

    /**
     * @return true if the end may stand for several rows: drawn with a crow's foot
     */
    public boolean isMany()
    {
        return this.isMany;
    }

    private final boolean isOptional;

    private final boolean isMany;

}
