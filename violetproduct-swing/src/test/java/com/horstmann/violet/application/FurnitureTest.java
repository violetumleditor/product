package com.horstmann.violet.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.util.List;

import javax.imageio.ImageIO;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import com.horstmann.violet.framework.file.persistence.XHTMLPersistenceService;
import com.horstmann.violet.framework.injection.bean.ManiocFramework.BeanInjector;
import com.horstmann.violet.product.diagram.floorplan.FloorPlanDiagramGraph;
import com.horstmann.violet.product.diagram.floorplan.building.FurnitureKind;
import com.horstmann.violet.product.diagram.floorplan.building.FurnitureNode;
import com.horstmann.violet.product.diagram.floorplan.building.FurnitureStyle;
import com.horstmann.violet.product.diagram.floorplan.building.WallKind;
import com.horstmann.violet.product.diagram.floorplan.building.WallLinks;
import com.horstmann.violet.product.diagram.floorplan.building.WallNode;

/**
 * The furniture of a building plan arranges itself: chairs, corners, walls
 */
@ExtendWith(OnEventDispatchThread.class)
class FurnitureTest
{
    @BeforeAll
    static void registerBeans()
    {
        NavigationToolTest.registerBeans();
    }

    @Test
    void shouldSpreadAsManyChairsAsATableHolds()
    {
        FurnitureNode table = new FurnitureNode(FurnitureKind.TABLE);
        int usual = table.getSeats();
        assertTrue(usual >= 4 && usual <= 8, "chairs: " + usual);
        table.setWidth(300);
        assertTrue(table.getSeats() > usual, "a longer table holds more of them");
        table.setSeats(4);
        assertEquals(4, table.getSeats());
        table.setWidth(400);
        assertEquals(4, table.getSeats(), "chosen by the user");
        table.setSeats(null);
        assertTrue(table.getSeats() > 4);
        assertEquals(0, new FurnitureNode(FurnitureKind.BED).getSeats());
    }

    @Test
    void shouldStandAgainstTheWallNearItAndFollowIt() throws Exception
    {
        FloorPlanDiagramGraph graph = createHouse();
        FurnitureNode bed = lay(graph, FurnitureKind.BED, null, 300, 120);
        assertEquals(new Rectangle2D.Double(230, 32, 140, 200), bed.getBounds());
        FurnitureNode sofa = lay(graph, FurnitureKind.SOFA, null, 120, 500);
        assertEquals(32, sofa.getBounds().getX(), 0.01);
        assertEquals(95, sofa.getBounds().getWidth(), 0.01, "turned by the wall");
        FurnitureNode table = lay(graph, FurnitureKind.TABLE, null, 600, 500);
        Rectangle2D tableBounds = table.getBounds();
        assertEquals(600, tableBounds.getCenterX(), 0.5);
        WallNode top = (WallNode) graph.getLevels().get(0).getAllNodes().stream()
                .filter(aNode -> aNode instanceof WallNode && ((WallNode) aNode).getEndOnGraph().equals(new Point2D.Double(1000, 0))).findFirst().orElseThrow();
        WallLinks links = new WallLinks(graph.getLevels().get(0), List.of(top));
        links.moveEnds(top, new Point2D.Double(0, -100), new Point2D.Double(1000, -100));
        links.follow();
        assertEquals(-68, bed.getBounds().getY(), 0.01);
        assertEquals(tableBounds, table.getBounds());
    }

    @Test
    void shouldReadTheFurnitureAgainAsItWas() throws Exception
    {
        FloorPlanDiagramGraph graph = createHouse();
        FurnitureNode kitchen = lay(graph, FurnitureKind.KITCHEN, FurnitureStyle.CORNER_LEFT, 250, 100);
        FurnitureNode table = lay(graph, FurnitureKind.TABLE, FurnitureStyle.ROUND, 600, 500);
        table.setSeats(3);
        XHTMLPersistenceService persistenceService = new XHTMLPersistenceService(false);
        BeanInjector.getInjector().inject(persistenceService);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        persistenceService.write(graph, out);
        String text = out.toString("UTF-8");
        assertFalse(text.contains("<width>"), "nothing written for the usual sizes");
        FloorPlanDiagramGraph read = (FloorPlanDiagramGraph) persistenceService.read(new ByteArrayInputStream(out.toByteArray()));
        List<FurnitureNode> furniture = read.getLevels().get(0).getAllNodes().stream().filter(FurnitureNode.class::isInstance)
                .map(FurnitureNode.class::cast)
                .sorted(java.util.Comparator.comparing(FurnitureNode::getKind).reversed()).toList();
        assertEquals(2, furniture.size());
        assertEquals(kitchen.getStyle(), furniture.get(0).getStyle());
        assertEquals(kitchen.getBounds(), furniture.get(0).getBounds());
        assertEquals(FurnitureStyle.ROUND, furniture.get(1).getStyle());
        assertEquals(3, furniture.get(1).getSeats());
        assertEquals(table.getBounds(), furniture.get(1).getBounds());
    }

    @Test
    void shouldDrawEveryPieceInEachStyleWithinItsBounds() throws Exception
    {
        BufferedImage sheet = new BufferedImage(2300, 2000, BufferedImage.TYPE_INT_RGB);
        Graphics2D g2 = sheet.createGraphics();
        g2.setColor(Color.WHITE);
        g2.fillRect(0, 0, sheet.getWidth(), sheet.getHeight());
        double x = 40;
        double y = 40;
        double height = 0;
        for (FurnitureKind aKind : FurnitureKind.values())
        {
            FurnitureNode sample = new FurnitureNode(aKind);
            List<FurnitureStyle> styles = sample.getStyle() == null ? java.util.Collections.singletonList(null) : List.of(FurnitureStyle.values());
            for (FurnitureStyle aStyle : styles)
            {
                FurnitureNode node = new FurnitureNode(aKind);
                node.setStyle(aStyle);
                if (node.getStyle() != aStyle)
                {
                    continue;
                }
                FloorPlanDiagramGraph graph = new FloorPlanDiagramGraph();
                assertTrue(graph.addNode(node, new Point2D.Double(500, 500)));
                Rectangle2D bounds = node.getBounds();
                if (x + bounds.getWidth() > sheet.getWidth() - 40)
                {
                    x = 40;
                    y += height + 40;
                    height = 0;
                }
                Graphics2D own = (Graphics2D) g2.create();
                own.translate(x - bounds.getX(), y - bounds.getY());
                node.draw(own);
                own.dispose();
                x += bounds.getWidth() + 40;
                height = Math.max(height, bounds.getHeight());
                BufferedImage alone = new BufferedImage((int) bounds.getWidth() + 60, (int) bounds.getHeight() + 60, BufferedImage.TYPE_INT_ARGB);
                Graphics2D aloneGraphics = alone.createGraphics();
                aloneGraphics.translate(30 - bounds.getX(), 30 - bounds.getY());
                node.draw(aloneGraphics);
                aloneGraphics.dispose();
                int inks = 0;
                for (int i = 0; i < alone.getWidth(); i++)
                {
                    for (int j = 0; j < alone.getHeight(); j++)
                    {
                        boolean isInked = alone.getRGB(i, j) >>> 24 > 40;
                        inks += isInked ? 1 : 0;
                        boolean isOutside = i < 26 || j < 26 || i > alone.getWidth() - 26 || j > alone.getHeight() - 26;
                        assertFalse(isInked && isOutside, aKind + " " + aStyle + " drawn out of its bounds at " + (i - 30) + ", " + (j - 30));
                    }
                }
                assertTrue(inks > 100, aKind + " " + aStyle);
            }
        }
        // The tools
        x = 40;
        for (FurnitureKind aKind : FurnitureKind.values())
        {
            FurnitureNode tool = new FurnitureNode(aKind);
            tool.enableToolIcon();
            Graphics2D own = (Graphics2D) g2.create();
            own.translate(x, sheet.getHeight() - 110);
            own.scale(2, 2);
            tool.draw(own);
            own.dispose();
            x += 110;
        }
        g2.dispose();
        String folder = System.getProperty("violet.bench.images");
        if (folder != null)
        {
            ImageIO.write(sheet, "png", new File(folder, "furniture.png"));
        }
    }

    private FloorPlanDiagramGraph createHouse()
    {
        FloorPlanDiagramGraph graph = new FloorPlanDiagramGraph();
        double[][] corners = { { 0, 0 }, { 1000, 0 }, { 1000, 800 }, { 0, 800 }, { 0, 0 } };
        for (int i = 0; i < 4; i++)
        {
            WallNode wall = new WallNode(WallKind.EXTERIOR);
            wall.setEndsOnGraph(new Point2D.Double(corners[i][0], corners[i][1]), new Point2D.Double(corners[i + 1][0], corners[i + 1][1]));
            assertTrue(graph.addNode(wall, wall.getLocation()));
        }
        return graph;
    }

    private FurnitureNode lay(FloorPlanDiagramGraph graph, FurnitureKind kind, FurnitureStyle style, double x, double y)
    {
        FurnitureNode tool = new FurnitureNode(kind);
        tool.setStyle(style);
        tool.enableToolIcon();
        FurnitureNode node = (FurnitureNode) tool.clone();
        assertTrue(graph.addNode(node, new Point2D.Double(x, y)));
        return node;
    }
}
