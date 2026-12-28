package com.horstmann.violet.application.home;

import java.awt.geom.Point2D;
import java.util.function.UnaryOperator;

import com.horstmann.violet.product.diagram.abstracts.property.MultiLineString;
import com.horstmann.violet.product.diagram.floorplan.FloorPlanDiagramGraph;
import com.horstmann.violet.product.diagram.floorplan.building.OpeningKind;
import com.horstmann.violet.product.diagram.floorplan.building.OpeningNode;
import com.horstmann.violet.product.diagram.floorplan.building.PlanLevel;
import com.horstmann.violet.product.diagram.floorplan.building.RoofKind;
import com.horstmann.violet.product.diagram.floorplan.building.RoofNode;
import com.horstmann.violet.product.diagram.floorplan.building.RoomNode;
import com.horstmann.violet.product.diagram.floorplan.building.StairsKind;
import com.horstmann.violet.product.diagram.floorplan.building.StairsNode;
import com.horstmann.violet.product.diagram.floorplan.building.WallKind;
import com.horstmann.violet.product.diagram.floorplan.building.WallNode;

/**
 * The house built by the getting started guide, step after step: real plans, drawn by the application itself, so that the guide
 * always looks like it
 */
class SampleHouse
{
    /** What the house has at each step of the guide, all that comes before included */
    enum Step
    {
        WALLS, WINDOW, DOOR, OPENINGS, PARTITION, PARTITIONS, ROOMS, STAIRS, STOREY, ROOF
    }

    static final double WIDTH = 1000;

    static final double DEPTH = 700;

    /** Where the elements the cursor lays go, on the ground floor */
    static final Point2D WINDOW = new Point2D.Double(800, 0);
    static final Point2D DOOR = new Point2D.Double(800, DEPTH);
    static final Point2D BAY = new Point2D.Double(290, DEPTH);
    static final Point2D PARTITION_START = new Point2D.Double(600, 0);
    static final Point2D PARTITION_END = new Point2D.Double(600, DEPTH);
    static final Point2D STAIRS = new Point2D.Double(330, 60);

    private final UnaryOperator<String> texts;

    /**
     * @param texts gives the names of the rooms
     */
    SampleHouse(UnaryOperator<String> texts)
    {
        this.texts = texts;
    }

    FloorPlanDiagramGraph build(Step step)
    {
        FloorPlanDiagramGraph graph = new FloorPlanDiagramGraph();
        addWall(graph, WallKind.EXTERIOR, 0, 0, WIDTH, 0);
        addWall(graph, WallKind.EXTERIOR, WIDTH, 0, WIDTH, DEPTH);
        addWall(graph, WallKind.EXTERIOR, WIDTH, DEPTH, 0, DEPTH);
        addWall(graph, WallKind.EXTERIOR, 0, DEPTH, 0, 0);
        if (isDone(step, Step.WINDOW))
        {
            addOpening(graph, OpeningKind.WINDOW, 120, 115, WINDOW);
        }
        if (isDone(step, Step.DOOR))
        {
            graph.addNode(new OpeningNode(OpeningKind.ENTRY_DOOR, 90, 215, 1), DOOR);
        }
        if (isDone(step, Step.OPENINGS))
        {
            addOpening(graph, OpeningKind.SLIDING_BAY, 300, 215, BAY);
        }
        if (isDone(step, Step.PARTITION))
        {
            addWall(graph, WallKind.PARTITION, PARTITION_START.getX(), 32, PARTITION_END.getX(), DEPTH - 32);
        }
        if (isDone(step, Step.PARTITIONS))
        {
            addWall(graph, WallKind.PARTITION, 600, 350, WIDTH - 32, 350);
            graph.addNode(new OpeningNode(OpeningKind.INTERIOR_DOOR, 83, 204, 1), new Point2D.Double(600, 270));
            graph.addNode(new OpeningNode(OpeningKind.INTERIOR_DOOR, 83, 204, 1), new Point2D.Double(600, 560));
        }
        if (isDone(step, Step.ROOMS))
        {
            addRoom(graph, "room.living", 300, 420);
            addRoom(graph, "room.kitchen", 790, 190);
            addRoom(graph, "room.entrance", 790, 500);
        }
        if (isDone(step, Step.STAIRS))
        {
            StairsNode stairs = new StairsNode();
            stairs.setKind(StairsKind.QUARTER_TURN);
            stairs.enableToolIcon();
            graph.addNode(stairs.clone(), STAIRS);
        }
        if (isDone(step, Step.STOREY))
        {
            addStorey(graph);
        }
        if (isDone(step, Step.ROOF))
        {
            graph.activate(graph.getRoofs());
            graph.addNode(new RoofNode(RoofKind.TWO_SLOPES), new Point2D.Double(300, 300));
            graph.getRoofs().settle();
            graph.getRoofs().getRoofNodes().get(0).setOverhang(40);
        }
        graph.activate(graph.getLevels().get(0));
        return graph;
    }

    private boolean isDone(Step now, Step wanted)
    {
        return now.compareTo(wanted) >= 0;
    }

    /**
     * The level above: its walls are those of the ground floor, laid by the application
     */
    private void addStorey(FloorPlanDiagramGraph graph)
    {
        PlanLevel storey = graph.addLevel(true);
        graph.activate(storey);
        addOpening(graph, OpeningKind.WINDOW, 120, 115, new Point2D.Double(290, DEPTH));
        addOpening(graph, OpeningKind.WINDOW, 120, 115, new Point2D.Double(800, DEPTH));
        addOpening(graph, OpeningKind.WINDOW, 80, 115, new Point2D.Double(800, 0));
        addWall(graph, WallKind.PARTITION, 600, 32, 600, DEPTH - 32);
        addWall(graph, WallKind.PARTITION, 32, 330, 600, 330);
        addRoom(graph, "room.bedroom1", 300, 500);
        addRoom(graph, "room.bedroom2", 790, 350);
    }

    private void addWall(FloorPlanDiagramGraph graph, WallKind kind, double x1, double y1, double x2, double y2)
    {
        WallNode wall = new WallNode(kind);
        wall.setEndsOnGraph(new Point2D.Double(x1, y1), new Point2D.Double(x2, y2));
        graph.addNode(wall, wall.getLocation());
    }

    private void addOpening(FloorPlanDiagramGraph graph, OpeningKind kind, int width, int height, Point2D place)
    {
        graph.addNode(new OpeningNode(kind, width, height, 2), place);
    }

    private void addRoom(FloorPlanDiagramGraph graph, String name, double x, double y)
    {
        RoomNode room = new RoomNode();
        MultiLineString text = room.getName();
        text.setText(this.texts.apply(name));
        room.setName(text);
        graph.addNode(room, new Point2D.Double(x, y));
    }
}
