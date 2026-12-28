package com.horstmann.violet.product.diagram.floorplan.building;

import java.util.function.Supplier;

import com.horstmann.violet.product.diagram.abstracts.GeometryCache;

/**
 * What the elements of a building measure from each other (walls, footprints, stairs, surfaces), remembered during one pass over a
 * plan ({@link GeometryCache}: a paint, a search under the mouse): each of them asks the others again and again, and a table of
 * surfaces measured every room each time its size was asked.
 */
final class PlanCache
{
    private PlanCache()
    {
    }

    /**
     * @param element which measures
     * @param what is measured, a constant of the caller
     * @param measure makes the value; it is shared, so never to be changed (give copies)
     * @return the value of this pass; without one, it is measured again, in a pass of its own: what it asks the others is asked once
     */
    @SuppressWarnings("unchecked")
    static <T> T get(Object element, String what, Supplier<T> measure)
    {
        Object known = GeometryCache.get(element, what);
        if (known != null)
        {
            return (T) known;
        }
        GeometryCache.begin();
        try
        {
            T measured = measure.get();
            GeometryCache.put(element, what, measured);
            return measured;
        }
        finally
        {
            GeometryCache.end();
        }
    }

    /**
     * Runs something as one pass, when nothing it does changes the plans
     */
    static void run(Runnable action)
    {
        GeometryCache.begin();
        try
        {
            action.run();
        }
        finally
        {
            GeometryCache.end();
        }
    }
}
