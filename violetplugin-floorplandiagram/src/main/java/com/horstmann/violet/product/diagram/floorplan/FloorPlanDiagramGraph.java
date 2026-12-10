package com.horstmann.violet.product.diagram.floorplan;

import java.util.ArrayList;
import java.util.List;

import com.horstmann.violet.framework.shape.ShapeToolFactory;
import com.horstmann.violet.framework.shape.library.ascii.AsciiLibraryImporter;
import com.horstmann.violet.product.diagram.abstracts.AbstractGraph;
import com.horstmann.violet.product.diagram.abstracts.ToolCategory;
import com.horstmann.violet.product.diagram.abstracts.edge.IEdge;
import com.horstmann.violet.product.diagram.abstracts.node.INode;
import com.horstmann.violet.product.diagram.common.GenericEdge;
import com.horstmann.violet.product.diagram.common.ShapeNode;

/**
 * The building plan: walls, doors, windows, rooms and furniture, at 50 px per meter, drawn in ASCII in the library files below (see {@link ShapeNode}), linked by the generic edges
 */
public class FloorPlanDiagramGraph extends AbstractGraph
{

    /**
     * Its shapes are placed only by the user, and a link only depends on its nodes and the links sharing them (pins included):
     * what doesn't move during a drag can be drawn once
     */
    @Override
    protected LayeredDrawing getLayeredDrawing()
    {
        return LayeredDrawing.NEIGHBORS;
    }

    @Override
    public List<INode> getNodePrototypes()
    {
        return NODE_PROTOTYPES;
    }

    @Override
    public List<IEdge> getEdgePrototypes()
    {
        return EDGE_PROTOTYPES;
    }

    @Override
    public List<ToolCategory> getToolCategories()
    {
        return TOOL_CATEGORIES;
    }

    /** The libraries of shapes, loaded in this order: one section of the side bar each */
    private static final List<ToolCategory> TOOL_CATEGORIES = new ShapeToolFactory().createToolCategories(AsciiLibraryImporter.load(
            FloorPlanDiagramGraph.class.getResource("/shapes/floorplan/walls.ascii-shapes.txt"),
            FloorPlanDiagramGraph.class.getResource("/shapes/floorplan/furniture.ascii-shapes.txt"),
            FloorPlanDiagramGraph.class.getResource("/shapes/floorplan/kitchen.ascii-shapes.txt")));

    private static final List<INode> NODE_PROTOTYPES = new ShapeToolFactory().createNodePrototypes(TOOL_CATEGORIES);

    private static final List<IEdge> EDGE_PROTOTYPES = new ArrayList<IEdge>(GenericEdge.createToolPrototypes());

}
