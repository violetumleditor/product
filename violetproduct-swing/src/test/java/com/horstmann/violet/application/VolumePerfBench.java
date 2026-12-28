package com.horstmann.violet.application;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.event.MouseEvent;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.Arrays;
import java.util.Locale;

import javax.imageio.ImageIO;
import javax.swing.JScrollPane;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import com.horstmann.violet.framework.file.GraphFile;
import com.horstmann.violet.product.diagram.floorplan.FloorPlanDiagramGraph;
import com.horstmann.violet.product.diagram.floorplan.building.DormerKind;
import com.horstmann.violet.product.diagram.floorplan.building.OpeningKind;
import com.horstmann.violet.product.diagram.floorplan.building.OpeningNode;
import com.horstmann.violet.product.diagram.floorplan.building.PlanLevel;
import com.horstmann.violet.product.diagram.floorplan.building.PlanSection;
import com.horstmann.violet.product.diagram.floorplan.building.PlanVolume;
import com.horstmann.violet.product.diagram.floorplan.building.RoofElementKind;
import com.horstmann.violet.product.diagram.floorplan.building.RoofElementNode;
import com.horstmann.violet.product.diagram.floorplan.building.RoofKind;
import com.horstmann.violet.product.diagram.floorplan.building.RoofNode;
import com.horstmann.violet.product.diagram.floorplan.building.RoomNode;
import com.horstmann.violet.product.diagram.floorplan.building.WallKind;
import com.horstmann.violet.product.diagram.floorplan.building.WallNode;
import com.horstmann.violet.workspace.Workspace;
import com.horstmann.violet.workspace.editorpart.EditorPart;

/**
 * Not a check: prints how long the building seen in volume takes to turn, on houses larger and larger. Run alone:
 * mvn test -pl violetproduct-swing -am -Dtest=VolumePerfBench -Dsurefire.failIfNoSpecifiedTests=false
 * [-Dviolet.bench.images=folder: writes what is drawn, to compare two versions]
 */
@ExtendWith(OnEventDispatchThread.class)
class VolumePerfBench
{
    @BeforeAll
    static void registerBeans()
    {
        NavigationToolTest.registerBeans();
    }

    @Test
    void printTimes() throws Exception
    {
        for (int bays : new int[] { 2, 5, 10 })
        {
            measure(bays);
        }
    }

    private void measure(int bays) throws Exception
    {
        GraphFile graphFile = new GraphFile(FloorPlanDiagramGraph.class);
        FloorPlanDiagramGraph graph = (FloorPlanDiagramGraph) graphFile.getGraph();
        build(graph, bays);
        Workspace workspace = new Workspace(graphFile);
        workspace.getAWTComponent().setSize(1400, 900);
        EditorPart editorPart = (EditorPart) workspace.getEditorPart();
        PlanVolume volume = graph.getVolume();
        graph.activate(volume);
        long start = System.nanoTime();
        volume.isEmpty();
        print(bays, "faces made and sorted", System.nanoTime() - start);
        String folder = System.getProperty("violet.bench.images");
        for (int azimuth = 0; folder != null && azimuth < 360; azimuth += 45)
        {
            volume.lookFrom(azimuth + 10, 5 + azimuth / 5);
            Rectangle2D bounds = volume.getClipBounds();
            BufferedImage picture = createImage((int) bounds.getWidth() + 1, (int) bounds.getHeight() + 1);
            Graphics2D g2 = picture.createGraphics();
            volume.draw(g2);
            g2.dispose();
            ImageIO.write(picture, "png", new File(folder, "volume-" + bays + "-" + azimuth + ".png"));
        }
        volume.resetDirection();
        JScrollPane scrollPane = workspace.getAWTComponent().getScrollableEditorPart();
        scrollPane.setSize(1400, 900);
        for (int i = 0; i < 3; i++)
        {
            scrollPane.doLayout();
            scrollPane.getViewport().doLayout();
        }
        editorPart.ensureVisible(volume.getClipBounds());
        Rectangle2D shown = volume.getClipBounds();
        Point2D middle = editorPart.toComponentPoint(new Point2D.Double(shown.getCenterX(), shown.getCenterY()));
        scrollPane.getViewport().setViewPosition(new Point(Math.max(0, (int) middle.getX() - 700), Math.max(0, (int) middle.getY() - 450)));
        BufferedImage image = createImage(1400, 900);
        int steps = 30;
        long[] times = new long[steps];
        editorPart.getBehaviorManager().fireOnMousePressed(mouse(editorPart, MouseEvent.MOUSE_PRESSED, 300, 300));
        for (int i = 0; i < steps; i++)
        {
            start = System.nanoTime();
            editorPart.getBehaviorManager().fireOnMouseDragged(mouse(editorPart, MouseEvent.MOUSE_DRAGGED, 300 + 7 * i, 300 + i));
            Graphics2D g2 = image.createGraphics();
            scrollPane.getViewport().paint(g2);
            g2.dispose();
            times[i] = System.nanoTime() - start;
        }
        editorPart.getBehaviorManager().fireOnMouseReleased(mouse(editorPart, MouseEvent.MOUSE_RELEASED, 500, 330));
        if (folder != null)
        {
            ImageIO.write(image, "png", new File(folder, "turned-" + bays + ".png"));
        }
        Arrays.sort(times);
        print(bays, "step of a turn (median)", times[steps / 2]);
        print(bays, "step of a turn (longest)", times[steps - 1]);
        start = System.nanoTime();
        for (int i = 0; i < steps; i++)
        {
            volume.getClipBounds();
        }
        print(bays, "bounds, plans unchanged", (System.nanoTime() - start) / steps);
        start = System.nanoTime();
        for (int i = 0; i < steps; i++)
        {
            Graphics2D g2 = image.createGraphics();
            volume.draw(g2);
            g2.dispose();
        }
        print(bays, "picture alone", (System.nanoTime() - start) / steps);
        measureSection(graph, bays, folder);
    }

    private void measureSection(FloorPlanDiagramGraph graph, int bays, String folder) throws Exception
    {
        PlanSection section = graph.getSection();
        for (boolean isLengthwise : new boolean[] { false, true })
        {
            section.setLengthwise(isLengthwise);
            String name = isLengthwise ? "section along" : "section across";
            long computing = 0;
            for (int i = 0; i < 5; i++)
            {
                // Everything is computed again once an altitude changes
                section.getDrawing().setGround(-70 - i);
                graph.getVolume().isEmpty();
                long start = System.nanoTime();
                section.getClipBounds();
                computing = System.nanoTime() - start;
            }
            print(bays, name + ", computed", computing);
            section.getDrawing().setGround(-70);
            Rectangle2D bounds = section.getClipBounds();
            BufferedImage picture = createImage((int) bounds.getWidth() + 1, (int) bounds.getHeight() + 1);
            Graphics2D g2 = picture.createGraphics();
            g2.translate(-bounds.getX(), -bounds.getY());
            long start = System.nanoTime();
            section.draw(g2);
            print(bays, name + ", drawn", System.nanoTime() - start);
            g2.dispose();
            if (folder != null)
            {
                ImageIO.write(picture, "png", new File(folder, "section-" + bays + (isLengthwise ? "-along.png" : "-across.png")));
            }
        }
    }

    /**
     * Draws three levels of rooms on both sides of a corridor, a roof with its windows, dormers and chimney
     */
    private void build(FloorPlanDiagramGraph graph, int bays)
    {
        double width = bays * 400;
        for (int i = 0; i < 3; i++)
        {
            PlanLevel level = i == 0 ? graph.getLevels().get(0) : graph.addLevel(true);
            graph.activate(level);
            if (i == 0)
            {
                addWall(graph, WallKind.EXTERIOR, 0, 0, width, 0);
                addWall(graph, WallKind.EXTERIOR, width, 0, width, 1000);
                addWall(graph, WallKind.EXTERIOR, width, 1000, 0, 1000);
                addWall(graph, WallKind.EXTERIOR, 0, 1000, 0, 0);
            }
            addWall(graph, WallKind.PARTITION, 32, 450, width - 32, 450);
            addWall(graph, WallKind.PARTITION, 32, 560, width - 32, 560);
            for (int j = 0; j < bays; j++)
            {
                double x = j * 400 + 200;
                if (j > 0)
                {
                    addWall(graph, WallKind.PARTITION, j * 400, 32, j * 400, 450);
                    addWall(graph, WallKind.PARTITION, j * 400, 560, j * 400, 968);
                }
                graph.addNode(new OpeningNode(OpeningKind.WINDOW, 120, 115, 2), new Point2D.Double(x, 10));
                graph.addNode(new OpeningNode(OpeningKind.FRENCH_WINDOW, 120, 215, 2), new Point2D.Double(x, 990));
                graph.addNode(new OpeningNode(OpeningKind.INTERIOR_DOOR, 83, 204, 1), new Point2D.Double(x, 450));
                graph.addNode(new OpeningNode(OpeningKind.INTERIOR_DOOR, 83, 204, 1), new Point2D.Double(x, 560));
                RoomNode room = new RoomNode();
                graph.addNode(room, new Point2D.Double(x, 250));
                room.setFloorOffset(j % 2 == 0 ? 0 : 20);
            }
        }
        graph.activate(graph.getRoofs());
        graph.addNode(new RoofNode(RoofKind.TWO_SLOPES), new Point2D.Double(width / 2, 300));
        graph.getRoofs().settle();
        for (int j = 0; j < bays; j++)
        {
            graph.addNode(j % 2 == 0 ? new RoofElementNode(DormerKind.GABLED) : new RoofElementNode(RoofElementKind.SKYLIGHT),
                    new Point2D.Double(j * 400 + 200, 150));
        }
        graph.addNode(new RoofElementNode(RoofElementKind.CHIMNEY), new Point2D.Double(300, 700));
    }

    private void addWall(FloorPlanDiagramGraph graph, WallKind kind, double x1, double y1, double x2, double y2)
    {
        WallNode wall = new WallNode(kind);
        wall.setEndsOnGraph(new Point2D.Double(x1, y1), new Point2D.Double(x2, y2));
        graph.addNode(wall, wall.getLocation());
    }

    private BufferedImage createImage(int width, int height)
    {
        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        Graphics2D g2 = image.createGraphics();
        g2.setColor(Color.WHITE);
        g2.fillRect(0, 0, width, height);
        g2.dispose();
        return image;
    }

    private MouseEvent mouse(EditorPart editorPart, int id, int x, int y)
    {
        return new MouseEvent(editorPart, id, 0, MouseEvent.BUTTON1_DOWN_MASK, x, y, x, y, 1, false, MouseEvent.BUTTON1);
    }

    private void print(int bays, String what, long nanoseconds)
    {
        System.out.println(String.format(Locale.ROOT, "[volume, %d bays] %s: %.1f ms", bays, what, nanoseconds / 1e6));
    }
}
