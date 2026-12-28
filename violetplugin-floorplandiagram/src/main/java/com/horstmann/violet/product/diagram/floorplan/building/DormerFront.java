package com.horstmann.violet.product.diagram.floorplan.building;

import java.awt.geom.Point2D;
import java.beans.Transient;
import java.util.List;

import com.horstmann.violet.product.diagram.abstracts.IGraph;

/**
 * The front wall of a dormer, as the windows laid in it see it. It is no element of the plan: it follows its dormer, which holds
 * these windows.
 */
final class DormerFront extends WallNode
{
    DormerFront(RoofElementNode dormer)
    {
        super(WallKind.EXTERIOR);
        this.dormer = dormer;
        setInsulationThickness(0);
        setBlockThickness((int) SectionNode.DORMER_WALL);
    }

    /**
     * Puts it where the front of its dormer is now, its thickness inside
     */
    void follow()
    {
        List<Point2D> outline = this.dormer.getOutline();
        setEndsOnGraph(outline.get(1), outline.get(0));
    }

    RoofElementNode getDormer()
    {
        return this.dormer;
    }

    @Override
    @Transient
    public IGraph getGraph()
    {
        return this.dormer == null ? super.getGraph() : this.dormer.getGraph();
    }

    private final RoofElementNode dormer;
}
