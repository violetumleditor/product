package com.horstmann.violet.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.event.MouseEvent;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.lang.reflect.Proxy;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import com.horstmann.violet.framework.file.GraphFile;
import com.horstmann.violet.framework.file.persistence.IFilePersistenceService;
import com.horstmann.violet.framework.file.persistence.XMLPersistenceService;
import com.horstmann.violet.framework.plugin.IDiagramPlugin;
import com.horstmann.violet.product.diagram.abstracts.IGraph;
import com.horstmann.violet.product.diagram.abstracts.ToolCategory;
import com.horstmann.violet.product.diagram.abstracts.edge.IEdge;
import com.horstmann.violet.product.diagram.abstracts.node.INode;
import com.horstmann.violet.product.diagram.abstracts.property.BentStyle;
import com.horstmann.violet.product.diagram.common.GenericEdge;
import com.horstmann.violet.product.diagram.free.FreeDiagramGraph;
import com.horstmann.violet.product.diagram.free.FreeDiagramPlugin;
import com.horstmann.violet.product.diagram.electrical.ElectricalDiagramGraph;
import com.horstmann.violet.product.diagram.electronic.ElectronicDiagramGraph;
import com.horstmann.violet.product.diagram.electronic.ElectronicDiagramPlugin;
import com.horstmann.violet.product.diagram.flowchart.FlowchartDiagramGraph;
import com.horstmann.violet.product.diagram.flowchart.FlowchartDiagramPlugin;
import com.horstmann.violet.product.diagram.infrastructure.InfrastructureDiagramGraph;
import com.horstmann.violet.product.diagram.infrastructure.InfrastructureDiagramPlugin;
import com.horstmann.violet.product.diagram.infrastructure.datacenter.EquipmentKind;
import com.horstmann.violet.product.diagram.infrastructure.datacenter.PduOrientation;
import com.horstmann.violet.product.diagram.infrastructure.datacenter.PortType;
import com.horstmann.violet.product.diagram.infrastructure.datacenter.RackEquipmentNode;
import com.horstmann.violet.product.diagram.infrastructure.datacenter.RackNode;
import com.horstmann.violet.product.diagram.mockup.MockupDiagramGraph;
import com.horstmann.violet.product.diagram.mockup.MockupDiagramPlugin;
import com.horstmann.violet.product.diagram.orgchart.OrgChartDiagramGraph;
import com.horstmann.violet.product.diagram.floorplan.FloorPlanDiagramGraph;
import com.horstmann.violet.workspace.sidebar.colortools.ColorChoice;
import com.horstmann.violet.framework.shape.ShapeDefinition;
import com.horstmann.violet.framework.shape.ShapeGeometry;
import com.horstmann.violet.framework.shape.ShapeLibrary;
import com.horstmann.violet.framework.shape.ShapeLibraryFactory;
import com.horstmann.violet.product.diagram.common.ShapeNode;
import com.horstmann.violet.workspace.Workspace;
import com.horstmann.violet.workspace.editorpart.EditorPart;
import com.horstmann.violet.workspace.editorpart.behavior.DragLinkFromPinBehavior;
import com.horstmann.violet.workspace.editorpart.behavior.DragSelectedBehavior;
import com.horstmann.violet.workspace.editorpart.behavior.MoveSegmentBehavior;
import com.horstmann.violet.workspace.editorpart.behavior.ReconnectEdgeBehavior;
import com.horstmann.violet.workspace.editorpart.behavior.RotateNodeBehavior;
import com.horstmann.violet.workspace.editorpart.behavior.UndoRedoCompoundBehavior;
import com.horstmann.violet.workspace.sidebar.graphtools.GraphTool;
import com.horstmann.violet.workspace.sidebar.graphtools.IGraphToolsBar;

/**
 * The shape diagrams (free diagram, infrastructure, mockup, flowchart, electronic schematic): shapes drawn in ASCII in libraries, the libraries a diagram loads, pins and wires
 */
@ExtendWith(OnEventDispatchThread.class)
class ShapeDiagramTest
{
    @BeforeAll
    static void registerBeans()
    {
        NavigationToolTest.registerBeans();
    }

    @Test
    void shouldReadEveryLibraryOfEachKindOfShapeDiagramWithoutError()
    {
        Map<Class<? extends IGraph>, List<String>> expected = Map.of(
                FreeDiagramGraph.class, List.of("Basic shapes"),
                InfrastructureDiagramGraph.class, List.of("Servers and devices", "Network", "Datacenter", "Audiovisual and telephony", "Cloud", "Applications"),
                MockupDiagramGraph.class, List.of("Windows", "Controls"),
                OrgChartDiagramGraph.class, List.of("Organization chart"),
                FloorPlanDiagramGraph.class, List.of("Walls and openings", "Furniture", "Kitchen and bathroom"),
                FlowchartDiagramGraph.class, List.of("Flowchart"),
                ElectricalDiagramGraph.class, List.of("Electrical installation"),
                ElectronicDiagramGraph.class, List.of("Passive components", "Semiconductors", "Integrated circuits", "Sources"));
        for (Map.Entry<Class<? extends IGraph>, List<String>> anEntry : expected.entrySet())
        {
            IGraph graph = newGraph(anEntry.getKey());
            List<String> names = graph.getToolCategories().stream().map(ToolCategory::name).collect(Collectors.toList());
            // The side bar shows them in the language of the user interface
            List<String> expectedNames = anEntry.getValue().stream().map(this::localizedLibraryName).collect(Collectors.toList());
            assertEquals(expectedNames, names, anEntry.getKey().getSimpleName());
            for (ToolCategory aCategory : graph.getToolCategories())
            {
                assertFalse(aCategory.prototypes().isEmpty(), aCategory.name());
                assertTrue(graph.getNodePrototypes().containsAll(aCategory.prototypes()), aCategory.name());
            }
        }
        for (URL aResource : RESOURCES)
        {
            ShapeLibrary aLibrary = ShapeLibraryFactory.load(aResource).get(0);
            assertTrue(aLibrary.getErrors().isEmpty(), aResource + ": " + aLibrary.getErrors());
            assertFalse(aLibrary.getShapes().isEmpty(), aResource.toString());
        }
    }

    @Test
    void shouldShowTheLibrariesInTheLanguageOfTheUserInterface()
    {
        Locale former = Locale.getDefault();
        try
        {
            ShapeLibrary windows = library("Windows");
            ShapeDefinition dialog = windows.getShape("Dialog box");
            ShapeNode card = ShapeNode.createPrototype(library("Organization chart").getShape("Person"));
            Locale.setDefault(Locale.FRENCH);
            assertEquals("Fenêtres", windows.getLocalizedName());
            assertEquals("Boîte de dialogue", dialog.getLocalizedName());
            assertEquals("Annuler", dialog.getLocalizedLabel("Cancel"));
            assertEquals("OK", dialog.getLocalizedLabel("OK"));
            assertEquals("Boîte de dialogue", ShapeNode.createPrototype(dialog).getToolTip());
            assertEquals("Nom", card.getPropertyTitle("text"));
            assertEquals("Fonction", card.getPropertyTitle("text2"));
            Locale.setDefault(Locale.GERMAN);
            assertEquals("Fenster", windows.getLocalizedName());
            assertEquals("Dialogfeld", dialog.getLocalizedName());
            assertEquals("Abbrechen", dialog.getLocalizedLabel("Cancel"));
            assertEquals("Funktion", card.getPropertyTitle("text2"));
            Locale.setDefault(Locale.ENGLISH);
            assertEquals("Dialog box", dialog.getLocalizedName());
            assertEquals("Cancel", dialog.getLocalizedLabel("Cancel"));
            assertEquals("Job title", card.getPropertyTitle("text2"));
            // A language without translation: English
            Locale.setDefault(Locale.ITALIAN);
            assertEquals("Rounded rectangle", library("Basic shapes").getShape("Rounded rectangle").getLocalizedName());
            // The translations are properties, not lines of the drawing: its size and labels are those of the library
            assertEquals(280, dialog.getWidth(), 0.01);
            assertEquals(List.of("Cancel", "OK"), dialog.getLabels().stream().map(ShapeDefinition.Label::text).collect(Collectors.toList()));
            // Every library and shape is named in English, French and German
            for (URL aResource : RESOURCES)
            {
                String text = new String(aResource.openStream().readAllBytes(), StandardCharsets.UTF_8);
                for (String aLanguage : List.of("en", "fr", "de"))
                {
                    assertTrue(text.contains("library_" + aLanguage + ":"), aResource + " library_" + aLanguage);
                }
                for (ShapeDefinition aShape : ShapeLibraryFactory.load(aResource).get(0).getShapes())
                {
                    for (String aLanguage : List.of("en", "fr", "de"))
                    {
                        assertTrue(aShape.getSource().contains("\nname_" + aLanguage + ":"), aShape.getName() + " name_" + aLanguage);
                    }
                }
            }
        }
        catch (java.io.IOException e)
        {
            throw new java.io.UncheckedIOException(e);
        }
        finally
        {
            Locale.setDefault(former);
        }
    }

    @Test
    void shouldNameTheNodesAddedByAToolAfterIt()
    {
        ShapeDefinition dialog = library("Windows").getShape("Dialog box");
        ShapeNode prototype = ShapeNode.createPrototype(dialog);
        ShapeNode added = prototype.clone();
        assertEquals(dialog.getLocalizedName(), added.getText().getPlainText());
        // The tool's icon draws the prototype: no text there
        assertTrue(prototype.getText().isBlank());
        // A copy of a node on the diagram keeps its text as it is, even emptied by the user
        added.getText().setText("");
        assertTrue(added.clone().getText().isBlank());
        // A shape without text zone gets none
        for (URL aResource : RESOURCES)
        {
            for (ShapeDefinition aShape : ShapeLibraryFactory.load(aResource).get(0).getShapes())
            {
                if (aShape.getZones().isEmpty())
                {
                    assertTrue(ShapeNode.createPrototype(aShape).clone().getText().isBlank(), aShape.getName());
                }
            }
        }
    }

    @Test
    void shouldReadTheShapesOlderDiagramsKeptInFrench()
    {
        Locale former = Locale.getDefault();
        try
        {
            Locale.setDefault(Locale.ENGLISH);
            ShapeDefinition room = ShapeLibrary.parseSingleShape("fond: oui\ntextes: droits\n\n=== Pièce ===\ntaille: 200 x 100\narrondi: 4\n"
                    + "+----------------+\n|:               |\n|  [   surface  ]|\n|  [   nom      ]|\n+----------------+\n");
            assertNotNull(room);
            assertTrue(room.isBackground());
            assertTrue(room.isUprightText());
            assertEquals(200, room.getWidth(), 0.01);
            assertEquals(4, room.getCornerRadius(), 0.01);
            // The zone "nom" is still the main text, typed on the node
            assertEquals(List.of("nom", "surface"), room.getZones().stream().map(ShapeDefinition.Zone::name).collect(Collectors.toList()));
            assertEquals("Pièce", room.getLocalizedName());
            ShapeNode node = ShapeNode.createPrototype(room);
            assertEquals("Name", node.getPropertyTitle("text"));
            assertEquals("Area", node.getPropertyTitle("text2"));
        }
        finally
        {
            Locale.setDefault(former);
        }
    }

    @Test
    void shouldNamePinsAfterTheLabelsOfTheDrawing()
    {
        ShapeDefinition timer = library("Integrated circuits").getShape("NE555");
        List<String> pins = timer.getPins().stream().map(p -> p.name() + "/" + p.role()).collect(Collectors.toList());
        assertEquals(List.of("1/GND", "8/VCC", "2/TRIG", "7/DIS", "3/OUT", "6/THR", "4/RESET", "5/CV"), pins);
        // Four pins on the left side, all going out to the left
        assertEquals(4, timer.getPins().stream().filter(p -> p.dx() == -1).count());
        ShapeDefinition battery = library("Sources").getShape("Battery");
        assertEquals("+", battery.getPins().get(0).name());
        assertTrue(battery.isUprightText());
    }

    @Test
    void shouldKeepTheFixedPartsWhenStretched()
    {
        ShapeDefinition subprocess = library("Flowchart").getShape("Subprocess");
        ShapeGeometry normal = new ShapeGeometry(subprocess, 120, 60, Map.of());
        ShapeGeometry wide = new ShapeGeometry(subprocess, 300, 60, Map.of());
        // The side bars keep their width (columns between two "="), the middle gets wider
        Rectangle2D normalBars = normal.getInnerLines().getBounds2D();
        Rectangle2D wideBars = wide.getInnerLines().getBounds2D();
        assertEquals(normalBars.getX(), wideBars.getX(), 0.001);
        assertEquals(120 - normalBars.getMaxX(), 300 - wideBars.getMaxX(), 0.001);
        assertTrue(wide.getZones().get(0).getWidth() > normal.getZones().get(0).getWidth() + 100);
        // The pins stay at the ends of the legs
        ShapeDefinition resistor = library("Passive components").getShape("Resistor");
        ShapeGeometry resistorGeometry = new ShapeGeometry(resistor, 200, 20, Map.of());
        assertEquals(0, resistorGeometry.getPins().get(0).location().getX(), 0.001);
        assertEquals(200, resistorGeometry.getPins().get(1).location().getX(), 0.001);
        assertEquals(10, resistorGeometry.getPins().get(1).location().getY(), 0.001);
    }

    @Test
    void shouldDrawItsNameOutsideWhenTheZoneLiesOutsideTheDrawing()
    {
        ShapeDefinition server = library("Servers and devices").getShape("Server");
        assertEquals(ShapeDefinition.BELOW, server.getZones().get(0).side());
        ShapeNode node = shape("Servers and devices", "Server");
        FreeDiagramGraph graph = new FreeDiagramGraph();
        graph.addNode(node, new Point2D.Double(100, 100));
        // The node is the icon only, its size at creation
        assertEquals(40, node.getBounds().getWidth(), 0.001);
        assertEquals(60, node.getBounds().getHeight(), 0.001);
        node.getText().setText("");
        assertNull(node.getOutsideLabelBounds());
        node.getText().setText("Serveur web");
        Rectangle2D label = node.getOutsideLabelBounds();
        assertNotNull(label);
        assertTrue(label.getMinY() >= 160, label.toString());
        assertEquals(120, label.getCenterX(), 0.5);
        // The name belongs to the node for the mouse
        assertSame(node, graph.findNode(new Point2D.Double(label.getCenterX(), label.getCenterY())));
    }

    @Test
    void shouldReadFillsDotsArrowsAndEllipses()
    {
        ShapeDefinition switchShape = library("Network").getShape("Switch");
        assertEquals(1, switchShape.getFills().size());
        assertEquals(ShapeDefinition.FillKind.LIGHT, switchShape.getFills().get(0).kind());
        assertEquals(40, switchShape.getBlocks().size());
        assertEquals(4, switchShape.getDots().size());
        ShapeDefinition balancer = library("Network").getShape("Load balancer");
        assertEquals(3, balancer.getArrows().size());
        assertTrue(balancer.getArrows().stream().allMatch(a -> a.dx() == 1 && a.dy() == 0));
        ShapeDefinition lamp = library("Sources").getShape("Lamp");
        // The circle with its leads: the leads are not part of the contour, which is drawn as an ellipse
        assertTrue(lamp.isEllipse(lamp.getContour()));
        ShapeGeometry geometry = new ShapeGeometry(lamp, 40, 20, Map.of());
        Rectangle2D circle = geometry.getOutline().getBounds2D();
        assertEquals(10, circle.getX(), 0.01);
        assertEquals(20, circle.getWidth(), 0.01);
        assertEquals(20, circle.getHeight(), 0.01);
    }

    @Test
    void shouldAttachEachLinkToThePinFacingItsOtherEnd()
    {
        // A resistor with a link before and after it: the links must not cross
        FreeDiagramGraph graph = new FreeDiagramGraph();
        ShapeNode resistor = shape("Passive components", "Resistor");
        graph.addNode(resistor, new Point2D.Double(300, 200));
        ShapeNode before = shape("Basic shapes", "Rectangle");
        graph.addNode(before, new Point2D.Double(100, 180));
        ShapeNode after = shape("Basic shapes", "Rectangle");
        graph.addNode(after, new Point2D.Double(500, 180));
        // Both dropped on the middle of the resistor, on no pin; the outgoing one first
        GenericEdge outgoing = new GenericEdge();
        assertTrue(graph.connect(outgoing, resistor, new Point2D.Double(30, 10), after, new Point2D.Double(60, 30)));
        GenericEdge incoming = new GenericEdge();
        assertTrue(graph.connect(incoming, before, new Point2D.Double(60, 30), resistor, new Point2D.Double(30, 10)));
        assertPoint(360, 210, resistor.getConnectionPoint(outgoing));
        assertPoint(300, 210, resistor.getConnectionPoint(incoming));
        // An automatic path leaves a pin along its leg
        assertEquals(1, resistor.getConnectionDirection(outgoing).getX(), 0.001);
        assertEquals(-1, resistor.getConnectionDirection(incoming).getX(), 0.001);
        // A pin is fixed: the link keeps it when the other node moves
        after.translate(-450, 0);
        assertPoint(360, 210, resistor.getConnectionPoint(outgoing));
        // A link dropped on a pin takes it, even if another pin faces its other end better
        ShapeNode third = shape("Basic shapes", "Rectangle");
        graph.addNode(third, new Point2D.Double(100, 400));
        GenericEdge dropped = new GenericEdge();
        assertTrue(graph.connect(dropped, resistor, new Point2D.Double(58, 10), third, new Point2D.Double(60, 30)));
        assertPoint(360, 210, resistor.getConnectionPoint(dropped));
    }

    @Test
    void shouldFindTheComponentAroundAPinLyingOnItsBorder()
    {
        FreeDiagramGraph graph = new FreeDiagramGraph();
        ShapeNode resistor = shape("Passive components", "Resistor");
        graph.addNode(resistor, new Point2D.Double(300, 200));
        // Right pin at (360, 210), on the right border: just outside the node, it is still the resistor
        assertEquals(2, resistor.getConnectionPins().size());
        assertSame(resistor, graph.findNode(new Point2D.Double(365, 212)));
        assertSame(resistor, graph.findNodeUnderMarkers(new Point2D.Double(360, 210)));
        assertNull(graph.findNode(new Point2D.Double(380, 210)));
        // A shape without pin has none
        assertTrue(shape("Basic shapes", "Rectangle").getConnectionPins().isEmpty());
    }

    @Test
    void shouldMoveALinkToAnotherPinByDraggingItsEnd()
    {
        GraphFile graphFile = new GraphFile(FreeDiagramGraph.class);
        FreeDiagramGraph graph = (FreeDiagramGraph) graphFile.getGraph();
        ShapeNode resistor = shape("Passive components", "Resistor");
        graph.addNode(resistor, new Point2D.Double(300, 200));
        ShapeNode other = shape("Basic shapes", "Rectangle");
        graph.addNode(other, new Point2D.Double(100, 400));
        IEdge wire = GenericEdge.createToolPrototypes().get(0).clone();
        assertTrue(graph.connect(wire, other, new Point2D.Double(60, 30), resistor, new Point2D.Double(2, 10)));
        assertPoint(300, 210, resistor.getConnectionPoint(wire));
        Point2D otherEnd = other.getConnectionPoint(wire);

        EditorPart editorPart = new EditorPart(graph);
        editorPart.setSize(1200, 900);
        editorPart.getSelectionHandler().setSelectedTool(GraphTool.SELECTION_TOOL);
        IGraphToolsBar toolsBar = (IGraphToolsBar) Proxy.newProxyInstance(getClass().getClassLoader(),
                new Class<?>[] { IGraphToolsBar.class },
                (proxy, method, args) -> "getSelectedTool".equals(method.getName()) ? GraphTool.SELECTION_TOOL : null);
        UndoRedoCompoundBehavior undoRedo = new UndoRedoCompoundBehavior(editorPart);
        editorPart.getBehaviorManager().addBehavior(new ReconnectEdgeBehavior(editorPart, toolsBar));
        editorPart.getBehaviorManager().addBehavior(undoRedo);
        editorPart.getSelectionHandler().setSelectedElement(wire);
        draw(graph);

        // The end dragged from the left pin and released near the right pin of the same resistor
        drag(editorPart, new Point2D.Double(300, 210), new Point2D.Double(364, 213));

        assertEquals(1, graph.getAllEdges().size());
        IEdge moved = graph.getAllEdges().iterator().next();
        assertTrue(moved != wire);
        draw(graph);
        assertPoint(360, 210, resistor.getConnectionPoint(moved));
        // The other end did not move, and the path ends exactly on the pin
        assertPoint(otherEnd.getX(), otherEnd.getY(), other.getConnectionPoint(moved));
        List<Point2D> points = ((com.horstmann.violet.product.diagram.abstracts.edge.SegmentedLineEdge) moved).getPoints();
        assertPoint(360, 210, points.get(points.size() - 1));

        undoRedo.undo();
        assertSame(wire, graph.getAllEdges().iterator().next());
        assertPoint(300, 210, resistor.getConnectionPoint(wire));
    }

    @Test
    void shouldKeepTheEndsOfAPathOnThePins()
    {
        FreeDiagramGraph graph = new FreeDiagramGraph();
        ShapeNode first = shape("Passive components", "Resistor");
        graph.addNode(first, new Point2D.Double(100, 200));
        ShapeNode second = shape("Passive components", "Resistor");
        // Nearly aligned: the bent style would straighten the path by moving its start
        graph.addNode(second, new Point2D.Double(300, 204));
        com.horstmann.violet.product.diagram.abstracts.edge.SegmentedLineEdge wire = (com.horstmann.violet.product.diagram.abstracts.edge.SegmentedLineEdge) GenericEdge
                .createToolPrototypes().get(0).clone();
        assertTrue(graph.connect(wire, first, new Point2D.Double(60, 10), second, new Point2D.Double(0, 10)));
        List<Point2D> points = wire.getPoints();
        assertPoint(160, 210, points.get(0));
        assertPoint(300, 214, points.get(points.size() - 1));
        for (int i = 1; i < points.size(); i++)
        {
            Point2D a = points.get(i - 1);
            Point2D b = points.get(i);
            assertTrue(Math.abs(a.getX() - b.getX()) < 0.01 || Math.abs(a.getY() - b.getY()) < 0.01, points.toString());
        }
        // The link remembers its pins as where it was dropped, so a copy takes the same pins
        assertPoint(60, 10, wire.getStartLocation());
        assertPoint(0, 10, wire.getEndLocation());
    }

    @Test
    void shouldDrawAWireByDraggingFromAPin()
    {
        GraphFile graphFile = new GraphFile(FreeDiagramGraph.class);
        FreeDiagramGraph graph = (FreeDiagramGraph) graphFile.getGraph();
        ShapeNode first = shape("Passive components", "Resistor");
        graph.addNode(first, new Point2D.Double(100, 200));
        ShapeNode second = shape("Passive components", "Resistor");
        graph.addNode(second, new Point2D.Double(300, 200));
        EditorPart editorPart = new EditorPart(graph);
        editorPart.setSize(1200, 900);
        editorPart.getSelectionHandler().setSelectedTool(GraphTool.SELECTION_TOOL);
        IGraphToolsBar toolsBar = (IGraphToolsBar) Proxy.newProxyInstance(getClass().getClassLoader(),
                new Class<?>[] { IGraphToolsBar.class },
                (proxy, method, args) -> "getSelectedTool".equals(method.getName()) ? GraphTool.SELECTION_TOOL : null);
        DragLinkFromPinBehavior pinDrag = new DragLinkFromPinBehavior(editorPart, toolsBar);
        UndoRedoCompoundBehavior undoRedo = new UndoRedoCompoundBehavior(editorPart);
        editorPart.getBehaviorManager().addBehavior(pinDrag);
        editorPart.getBehaviorManager().addBehavior(undoRedo);
        draw(graph);

        // Over the right pin of the first resistor (just outside it): highlighted
        pinDrag.onMouseMoved(mouse(editorPart, MouseEvent.MOUSE_MOVED, editorPart.toComponentPoint(new Point2D.Double(163, 211))));
        assertSame(first, pinDrag.getHoveredNode());
        // A press and release without a drag selects the component
        Point2D onPin = editorPart.toComponentPoint(new Point2D.Double(160, 210));
        editorPart.getBehaviorManager().fireOnMousePressed(mouse(editorPart, MouseEvent.MOUSE_PRESSED, onPin));
        editorPart.getBehaviorManager().fireOnMouseReleased(mouse(editorPart, MouseEvent.MOUSE_RELEASED, onPin));
        assertEquals(List.of(first), editorPart.getSelectionHandler().getSelectedElements());
        assertTrue(graph.getAllEdges().isEmpty());

        // Dragged from that pin to near the left pin of the second resistor: a wire from pin to pin
        drag(editorPart, new Point2D.Double(160, 210), new Point2D.Double(303, 206));

        assertEquals(1, graph.getAllEdges().size());
        IEdge wire = graph.getAllEdges().iterator().next();
        assertSame(first, wire.getStartNode());
        assertSame(second, wire.getEndNode());
        assertPoint(160, 210, first.getConnectionPoint(wire));
        assertPoint(300, 210, second.getConnectionPoint(wire));
        assertEquals(List.of(wire), editorPart.getSelectionHandler().getSelectedElements());
        // Neither resistor moved
        assertPoint(100, 200, first.getLocation());

        // Released on nothing: no wire
        drag(editorPart, new Point2D.Double(100, 210), new Point2D.Double(100, 500));
        assertEquals(1, graph.getAllEdges().size());

        undoRedo.undo();
        assertTrue(graph.getAllEdges().isEmpty());
    }

    @Test
    void shouldShowThePinsOfTheComponentUnderTheMouse()
    {
        FreeDiagramGraph graph = new FreeDiagramGraph();
        ShapeNode resistor = shape("Passive components", "Resistor");
        graph.addNode(resistor, new Point2D.Double(300, 200));
        EditorPart editorPart = new EditorPart(graph);
        editorPart.setSize(1200, 900);
        IGraphToolsBar toolsBar = (IGraphToolsBar) Proxy.newProxyInstance(getClass().getClassLoader(),
                new Class<?>[] { IGraphToolsBar.class },
                (proxy, method, args) -> "getSelectedTool".equals(method.getName()) ? GraphTool.SELECTION_TOOL : null);
        DragLinkFromPinBehavior hover = new DragLinkFromPinBehavior(editorPart, toolsBar);
        Point2D rightPin = new Point2D.Double(360, 210);

        // Away from the resistor: nothing
        assertEquals(0, countPinPixels(hover, rightPin));
        // Over the resistor: both pins show (white rings bordered in violet)
        hover.onMouseMoved(mouse(editorPart, MouseEvent.MOUSE_MOVED, editorPart.toComponentPoint(new Point2D.Double(330, 210))));
        assertTrue(countPinPixels(hover, rightPin) > 0);
        assertTrue(countPinPixels(hover, new Point2D.Double(300, 210)) > 0);
        // Just outside its right pin, on the border: still shown
        hover.onMouseMoved(mouse(editorPart, MouseEvent.MOUSE_MOVED, editorPart.toComponentPoint(new Point2D.Double(366, 210))));
        assertTrue(countPinPixels(hover, rightPin) > 0);
        // A press hides them
        hover.onMousePressed(mouse(editorPart, MouseEvent.MOUSE_PRESSED, editorPart.toComponentPoint(new Point2D.Double(330, 210))));
        assertEquals(0, countPinPixels(hover, rightPin));
    }

    /**
     * @return the number of violet pixels painted by the behavior around a point (graph coordinates, zoom 1)
     */
    private int countPinPixels(DragLinkFromPinBehavior hover, Point2D pin)
    {
        BufferedImage image = new BufferedImage(1200, 900, BufferedImage.TYPE_INT_ARGB);
        java.awt.Graphics2D g2 = image.createGraphics();
        hover.onPaint(g2);
        g2.dispose();
        int count = 0;
        for (int x = (int) pin.getX() - 6; x <= pin.getX() + 6; x++)
        {
            for (int y = (int) pin.getY() - 6; y <= pin.getY() + 6; y++)
            {
                java.awt.Color c = new java.awt.Color(image.getRGB(x, y), true);
                if (c.getAlpha() > 100 && c.getRed() > 120 && c.getBlue() > 120 && c.getGreen() < c.getRed() - 30)
                {
                    count++;
                }
            }
        }
        return count;
    }

    @Test
    void shouldStopEveryLinkOnTheGeneralContourOfTheDrawingNeverUponIt()
    {
        // Every shape linked by its contour, a link coming from 16 directions, automatic then straight: the last segment never
        // passes over a part of the drawing (not only its largest figure), and it reaches the drawing
        List<String> failures = new ArrayList<String>();
        ShapeNode rectangle = shape("Basic shapes", "Rectangle");
        for (ShapeLibrary aLibrary : ShapeLibraryFactory.load(RESOURCES))
        {
            for (ShapeDefinition aDefinition : aLibrary.getShapes())
            {
                if (!aDefinition.isContourLinked() || aDefinition.isPoint())
                {
                    continue;
                }
                for (int angle = 0; angle < 360; angle += 360 / 16)
                {
                    for (boolean straight : new boolean[] { false, true })
                    {
                        String failure = checkLinkOffDrawing(aDefinition, rectangle.clone(), angle, straight);
                        if (failure != null)
                        {
                            failures.add(aLibrary.getName() + " / " + aDefinition.getName() + " at " + angle + "°"
                                    + (straight ? " straight" : " automatic") + ": " + failure);
                        }
                    }
                }
            }
        }
        assertTrue(failures.isEmpty(), failures.size() + " links upon a drawing:\n" + String.join("\n", failures));
    }

    /**
     * @return what is wrong with a link to the shape coming from that angle, or null
     */
    private String checkLinkOffDrawing(ShapeDefinition definition, ShapeNode other, int angle, boolean straight)
    {
        FreeDiagramGraph graph = new FreeDiagramGraph();
        ShapeNode node = ShapeNode.createPrototype(definition).clone();
        graph.addNode(node, new Point2D.Double(1000, 1000));
        Rectangle2D bounds = node.getBounds();
        double distance = 200 + Math.max(bounds.getWidth(), bounds.getHeight());
        graph.addNode(other, new Point2D.Double(
                Math.round((1000 + bounds.getWidth() / 2 + distance * Math.cos(Math.toRadians(angle))) / 10) * 10,
                Math.round((1000 + bounds.getHeight() / 2 + distance * Math.sin(Math.toRadians(angle))) / 10) * 10));
        GenericEdge edge = new GenericEdge();
        edge.setBentStyle(straight ? BentStyle.STRAIGHT : BentStyle.AUTO);
        assertTrue(graph.connect(edge, other, null, node, null));
        List<Point2D> points = edge.getPoints();
        Point2D end = points.get(points.size() - 1);
        Point2D next = points.get(points.size() - 2);
        ShapeGeometry geometry = new ShapeGeometry(definition, node.getUnrotatedWidth(), node.getUnrotatedHeight(), Map.of());
        java.awt.Shape drawing = java.awt.geom.AffineTransform.getTranslateInstance(1000, 1000)
                .createTransformedShape(geometry.getDrawnArea());
        double length = end.distance(next);
        for (double t = 0.25; t < Math.min(length, 400); t += 0.5)
        {
            Point2D p = new Point2D.Double(end.getX() + (next.getX() - end.getX()) * t / length,
                    end.getY() + (next.getY() - end.getY()) * t / length);
            if (drawing.contains(p))
            {
                return "the line goes over the drawing at " + p + ", end " + end + ", next " + next + " hit " + node.getDrawingPointFrom(next, end);
            }
        }
        java.awt.Shape hull = java.awt.geom.AffineTransform.getTranslateInstance(1000, 1000)
                .createTransformedShape(geometry.getDrawnHull());
        Rectangle2D near = new Rectangle2D.Double(end.getX() - 3, end.getY() - 3, 6, 6);
        if (!hull.intersects(near))
        {
            return "the end " + end + " doesn't reach the drawing";
        }
        return null;
    }

    private void assertPoint(double x, double y, Point2D point)
    {
        assertEquals(x, point.getX(), 0.01, point.toString());
        assertEquals(y, point.getY(), 0.01, point.toString());
    }

    @Test
    void shouldMoveASalientPointWithItsHandleWithinItsLimits()
    {
        ShapeNode parallelogram = shape("Basic shapes", "Parallelogram");
        Point2D handle = parallelogram.getHandles().get(0);
        parallelogram.moveHandle(0, new Point2D.Double(handle.getX() + 20, handle.getY()));
        assertTrue(parallelogram.getHandles().get(0).getX() > handle.getX());
        // "handle a: 0%..40%"
        parallelogram.moveHandle(0, new Point2D.Double(10000, handle.getY()));
        assertEquals("a=0.4", parallelogram.getHandlePositions());
    }

    @Test
    void shouldTurnAroundItsCenterAndCatchTheMouseOnlyOnItself()
    {
        FreeDiagramGraph graph = new FreeDiagramGraph();
        ShapeNode arrow = shape("Basic shapes", "Arrow");
        graph.addNode(arrow, new Point2D.Double(100, 100));
        Rectangle2D before = arrow.getBounds();
        arrow.setRotation(90.0);
        Rectangle2D after = arrow.getBounds();
        assertEquals(before.getCenterX(), after.getCenterX(), 0.001);
        assertEquals(before.getCenterY(), after.getCenterY(), 0.001);
        assertEquals(before.getWidth(), after.getHeight(), 0.001);
        arrow.setRotation(45.0);
        Rectangle2D turned = arrow.getBounds();
        assertNull(graph.findNode(new Point2D.Double(turned.getX() + 2, turned.getY() + 2)));
        assertSame(arrow, graph.findNode(new Point2D.Double(turned.getCenterX(), turned.getCenterY())));
    }

    @Test
    void shouldSaveAndReadItsShapes() throws Exception
    {
        ElectronicDiagramGraph graph = new ElectronicDiagramGraph();
        ShapeNode timer = shape("Integrated circuits", "NE555");
        timer.getText().setText("NE555");
        timer.setRotation(30.0);
        graph.addNode(timer, new Point2D.Double(200, 100));
        ShapeNode parallelogram = shape("Basic shapes", "Parallelogram");
        parallelogram.setHandlePositions("a=0.3");
        graph.addNode(parallelogram, new Point2D.Double(500, 100));

        ElectronicDiagramGraph reloaded = (ElectronicDiagramGraph) saveAndRead(graph);

        List<ShapeNode> shapes = shapes(reloaded);
        assertEquals(2, shapes.size());
        ShapeNode timerAgain = shapes.stream().filter(s -> "NE555".equals(s.getShapeName())).findFirst().get();
        assertEquals("NE555", timerAgain.getText().getPlainText().trim());
        assertEquals(30.0, timerAgain.getRotation());
        assertEquals(8, timerAgain.getShapeDefinition().getPins().size());
        ShapeNode parallelogramAgain = shapes.stream().filter(s -> "Parallelogram".equals(s.getShapeName())).findFirst().get();
        assertEquals("a=0.3", parallelogramAgain.getHandlePositions());
    }

    @Test
    void shouldTurnAWindowWithTheControlsItContains()
    {
        GraphFile graphFile = new GraphFile(FreeDiagramGraph.class);
        FreeDiagramGraph graph = (FreeDiagramGraph) graphFile.getGraph();
        ShapeNode window = shape("Windows", "Window");
        graph.addNode(window, new Point2D.Double(100, 100));
        ShapeNode button = shape("Controls", "Button");
        graph.addNode(button, new Point2D.Double(200, 300));
        assertTrue(window.isContaining());
        assertEquals(List.of(button), window.getContainedNodes());
        Rectangle2D windowBounds = window.getBounds();
        Point2D center = new Point2D.Double(windowBounds.getCenterX(), windowBounds.getCenterY());
        Rectangle2D buttonBefore = button.getBounds();
        Point2D buttonCenter = new Point2D.Double(buttonBefore.getCenterX(), buttonBefore.getCenterY());

        EditorPart editorPart = new EditorPart(graph);
        editorPart.setSize(1200, 900);
        editorPart.getSelectionHandler().setSelectedTool(GraphTool.SELECTION_TOOL);
        UndoRedoCompoundBehavior undoRedo = new UndoRedoCompoundBehavior(editorPart);
        IGraphToolsBar toolsBar = (IGraphToolsBar) Proxy.newProxyInstance(getClass().getClassLoader(),
                new Class<?>[] { IGraphToolsBar.class },
                (proxy, method, args) -> "getSelectedTool".equals(method.getName()) ? GraphTool.SELECTION_TOOL : null);
        editorPart.getBehaviorManager().addBehavior(new RotateNodeBehavior(editorPart, toolsBar, graphFile));
        editorPart.getBehaviorManager().addBehavior(undoRedo);
        editorPart.getSelectionHandler().setSelectedElement(window);
        draw(graph);

        // A quarter turn clockwise with the handle off the top of the window
        Point2D handle = new Point2D.Double(center.getX(), windowBounds.getMinY() - 26);
        drag(editorPart, handle, new Point2D.Double(center.getX() + 300, center.getY() + 2));

        assertEquals(90.0, window.getRotation());
        assertEquals(90.0, button.getRotation());
        Rectangle2D buttonAfter = button.getBounds();
        // The center of the button turned around the center of the window: (dx, dy) becomes (-dy, dx)
        double dx = buttonCenter.getX() - center.getX();
        double dy = buttonCenter.getY() - center.getY();
        assertEquals(center.getX() - dy, buttonAfter.getCenterX(), 0.01);
        assertEquals(center.getY() + dx, buttonAfter.getCenterY(), 0.01);
        assertEquals(List.of(button), window.getContainedNodes());

        undoRedo.undo();
        assertNull(window.getRotation());
        assertNull(button.getRotation());
        assertEquals(buttonBefore, button.getBounds());
    }

    @Test
    void shouldKeepTheLinkOnItsPinWhenTheShapeTurns()
    {
        FreeDiagramGraph graph = new FreeDiagramGraph();
        ShapeNode timer = shape("Integrated circuits", "NE555");
        graph.addNode(timer, new Point2D.Double(200, 200));
        ShapeNode resistor = shape("Passive components", "Resistor");
        graph.addNode(resistor, new Point2D.Double(600, 260));
        // Dropped on the OUT pin (left side of the timer), the 5th in reading order
        Point2D outPin = new Point2D.Double(200, 200 + 30);
        GenericEdge wire = new GenericEdge();
        assertTrue(graph.connect(wire, timer, new Point2D.Double(0, 30), resistor, new Point2D.Double(0, 10)));
        Point2D attached = timer.getConnectionPoint(wire);
        assertEquals(outPin.getX(), attached.getX(), 0.01);
        assertEquals(outPin.getY(), attached.getY(), 0.01);
        assertEquals("3 · OUT", timer.getPinLabel(wire));

        timer.setRotation(180.0);

        // Still the OUT pin, now on the right side
        Rectangle2D bounds = timer.getBounds();
        Point2D turned = timer.getConnectionPoint(wire);
        assertEquals(bounds.getMaxX(), turned.getX(), 0.01);
        assertEquals("3 · OUT", timer.getPinLabel(wire));
    }

    @Test
    void shouldDrawTheShapesOfASchematicInTheColorOfTheLinksUntilAColorIsChosen()
    {
        // Every shape of the electrical and electronic libraries, and only them
        for (String aName : List.of("Electrical installation", "Passive components", "Semiconductors", "Integrated circuits", "Sources"))
        {
            assertTrue(library(aName).getShapes().stream().allMatch(ShapeDefinition::isLinkColored), aName);
        }
        assertFalse(library("Servers and devices").getShapes().stream().anyMatch(ShapeDefinition::isLinkColored));
        ShapeNode breaker = shape("Electrical installation", "Disconnector");
        // The drawing alone: its name's antialiased edges would bring other greys
        breaker.getText().setText("");
        breaker.setLocation(new Point2D.Double(20, 20));
        assertTrue(drawnColors(breaker).contains(ColorChoice.DEFAULT_EDGE_COLOR.getRGB()));
        assertFalse(drawnColors(breaker).contains(ColorChoice.DEFAULT.getBorderColor().getRGB()));
        // A color chosen by the user is kept
        breaker.setBorderColor(Color.RED);
        assertTrue(drawnColors(breaker).contains(Color.RED.getRGB()));
        assertFalse(drawnColors(breaker).contains(ColorChoice.DEFAULT_EDGE_COLOR.getRGB()));
        // The other shapes keep the default border color
        ShapeNode server = shape("Servers and devices", "Server");
        server.setLocation(new Point2D.Double(20, 20));
        assertTrue(drawnColors(server).contains(ColorChoice.DEFAULT.getBorderColor().getRGB()));
    }

    /**
     * @return the colors of the pixels a node draws, without antialiasing
     */
    private java.util.Set<Integer> drawnColors(ShapeNode node)
    {
        BufferedImage image = new BufferedImage(200, 200, BufferedImage.TYPE_INT_RGB);
        Graphics2D g2 = image.createGraphics();
        g2.setColor(Color.WHITE);
        g2.fillRect(0, 0, 200, 200);
        node.draw(g2);
        g2.dispose();
        java.util.Set<Integer> colors = new java.util.HashSet<Integer>();
        for (int x = 0; x < 200; x++)
        {
            for (int y = 0; y < 200; y++)
            {
                colors.add(image.getRGB(x, y));
            }
        }
        return colors;
    }

    @Test
    void shouldDrawRackMountEquipmentFromItsHeightAndItsPorts()
    {
        // A 48 ports switch and its 4 uplinks: one pin per port, on the grid; the upper row leaves upwards, the lower one downwards
        RackEquipmentNode switch48 = new RackEquipmentNode(EquipmentKind.SWITCH);
        assertEquals(52, switch48.getShapeDefinition().getPins().size());
        assertEquals(new Rectangle2D.Double(0, 0, 320, 30), switch48.getBounds());
        assertEquals(-1, switch48.getShapeDefinition().getPins().get(0).dy());
        for (Point2D aPin : switch48.getConnectionPins())
        {
            assertEquals(0, aPin.getX() % 10, 0.001);
            assertEquals(0, aPin.getY() % 10, 0.001);
        }
        // More ports than one unit holds: it grows to two units
        switch48.setPorts(96);
        assertEquals(2, switch48.getUnits().intValue());
        assertEquals(60, switch48.getBounds().getHeight(), 0.001);
        assertEquals(100, switch48.getShapeDefinition().getPins().size());
        // A server of any height, a fiber panel with the number of links wished, a vertical PDU
        RackEquipmentNode server = new RackEquipmentNode(EquipmentKind.SERVER);
        server.setUnits(3);
        assertEquals(90, server.getBounds().getHeight(), 0.001);
        RackEquipmentNode fiber = new RackEquipmentNode(EquipmentKind.PATCH_PANEL);
        fiber.setPortType(PortType.FIBER);
        fiber.setPorts(12);
        assertEquals(12, fiber.getShapeDefinition().getPins().size());
        RackEquipmentNode pdu = new RackEquipmentNode(EquipmentKind.PDU);
        pdu.setOrientation(PduOrientation.VERTICAL);
        pdu.setPorts(10);
        assertEquals(30, pdu.getBounds().getWidth(), 0.001);
        assertEquals(11, pdu.getShapeDefinition().getPins().size());
        assertFalse(pdu.isPropertyShown("units"));
        assertTrue(pdu.isPropertyShown("orientation"));
        assertFalse(server.isPropertyShown("uplinks"));
        // A rack of the height wished, in background, carrying its equipment; never resized by the mouse
        RackNode rack = new RackNode();
        assertEquals((42 + 3) * 30, rack.getBounds().getHeight(), 0.001);
        rack.setUnits(24);
        assertEquals((24 + 3) * 30, rack.getBounds().getHeight(), 0.001);
        assertTrue(rack.isContaining());
        assertTrue(rack.getResizableDragPoints().isEmpty());
    }

    @Test
    void shouldKeepTheCablesOnTheirPortsWhenTheEquipmentChanges()
    {
        InfrastructureDiagramGraph graph = new InfrastructureDiagramGraph();
        RackEquipmentNode switch48 = new RackEquipmentNode(EquipmentKind.SWITCH);
        RackEquipmentNode panel = new RackEquipmentNode(EquipmentKind.PATCH_PANEL);
        assertTrue(graph.addNode(switch48, new Point2D.Double(20, 60)));
        assertTrue(graph.addNode(panel, new Point2D.Double(20, 120)));
        GenericEdge cable = new GenericEdge();
        // connect takes the ends relative to their nodes
        assertTrue(graph.connect(cable, switch48, relative(switch48, switch48.getConnectionPins().get(30)), panel,
                relative(panel, panel.getConnectionPins().get(6))));
        assertEquals(switch48.getConnectionPins().get(30), cable.getStartLocationOnGraph());
        // The switch grows (its pins are numbered otherwise): the cable stays on the same port
        Point2D port = cable.getStartLocationOnGraph();
        switch48.setPorts(96);
        assertEquals(port, cable.getStartLocationOnGraph());
        assertTrue(switch48.getConnectionPins().contains(port));
        // The panel gets fewer ports: the cable goes to the last one
        panel.setPorts(4);
        assertEquals(panel.getConnectionPins().get(3), cable.getEndLocationOnGraph());
    }

    @Test
    void shouldLeaveThePinsAlongTheirLegsWhenASegmentIsDragged()
    {
        // As in the user's report: a cable from an uplink of a switch (leg up) to a port of a panel below (leg down)
        InfrastructureDiagramGraph graph = new InfrastructureDiagramGraph();
        RackEquipmentNode switch48 = new RackEquipmentNode(EquipmentKind.SWITCH);
        RackEquipmentNode panel = new RackEquipmentNode(EquipmentKind.PATCH_PANEL);
        assertTrue(graph.addNode(switch48, new Point2D.Double(20, 60)));
        assertTrue(graph.addNode(panel, new Point2D.Double(0, 200)));
        Point2D uplink = switch48.getConnectionPins().get(switch48.getConnectionPins().size() - 1);
        Point2D port = panel.getConnectionPins().get(panel.getConnectionPins().size() - 1);
        com.horstmann.violet.product.diagram.abstracts.edge.SegmentedLineEdge cable = (com.horstmann.violet.product.diagram.abstracts.edge.SegmentedLineEdge) GenericEdge
                .createToolPrototypes().get(0).clone();
        assertTrue(graph.connect(cable, switch48, relative(switch48, uplink), panel, relative(panel, port)));
        assertWireLeavesItsPins(cable);
        // Each segment dragged one way then the other: the ends stay on their pins, which the wire leaves in the direction the user
        // gave it, across the equipment if so (user's choices: no detour, the leg only guides the automatic path), and the
        // handles lie on the line drawn
        com.horstmann.violet.product.diagram.abstracts.edge.SegmentRoute automatic = cable.getRoute();
        assertNotNull(automatic);
        // The user's case: the segment after the uplink, whose leg goes down, dragged above the switch: the wire leaves the pin
        // upwards, straight to it
        cable.setRoute(automatic.move(1, 30));
        List<Point2D> upwards = assertWireOnItsPins(cable);
        assertEquals(uplink.getX(), upwards.get(1).getX(), 0.01, upwards.toString());
        assertEquals(30, upwards.get(1).getY(), 0.01, upwards.toString());
        for (int i = 0; i < automatic.getSegmentCount(); i++)
        {
            for (double shift : new double[] { -150, -80, -30, 30, 80, 150 })
            {
                cable.setMovedSegments(null);
                com.horstmann.violet.product.diagram.abstracts.edge.SegmentRoute route = cable.getRoute();
                double wanted = route.getCoordinate(i) + shift;
                boolean isHorizontal = route.isHorizontal(i);
                cable.setRoute(route.move(i, wanted));
                assertWireOnItsPins(cable);
                // The segment goes where it is dragged, also above or below a pin
                com.horstmann.violet.product.diagram.abstracts.edge.SegmentRoute moved = cable.getRoute();
                boolean isReached = false;
                for (int k = 0; k < moved.getSegmentCount(); k++)
                {
                    isReached |= moved.isHorizontal(k) == isHorizontal && Math.abs(moved.getCoordinate(k) - wanted) < 0.01;
                }
                assertTrue(isReached, "segment " + i + " shifted by " + shift + ": " + cable.getPoints());
                List<Point2D> drawn = cable.getPoints();
                List<Point2D> routePoints = moved.getPoints();
                for (int k = 1; k < routePoints.size(); k++)
                {
                    Point2D aPoint = new Point2D.Double((routePoints.get(k - 1).getX() + routePoints.get(k).getX()) / 2,
                            (routePoints.get(k - 1).getY() + routePoints.get(k).getY()) / 2);
                    boolean isOnLine = false;
                    for (int j = 1; j < drawn.size(); j++)
                    {
                        isOnLine |= new java.awt.geom.Line2D.Double(drawn.get(j - 1), drawn.get(j)).ptSegDist(aPoint) < 0.01;
                    }
                    assertTrue(isOnLine, "segment " + i + " shifted by " + shift + ": " + aPoint + " off " + drawn);
                }
                // Moved up or down, never around the equipment: the wire stays between the sides of both
                for (Point2D aPoint : drawn)
                {
                    assertTrue(!isHorizontal || aPoint.getX() >= 0 && aPoint.getX() <= 340, drawn.toString());
                }
            }
        }
    }

    @Test
    void shouldDragTheHandleOfASegmentLyingInsideTheEquipment()
    {
        GraphFile graphFile = new GraphFile(InfrastructureDiagramGraph.class);
        IGraph graph = graphFile.getGraph();
        RackEquipmentNode switch48 = new RackEquipmentNode(EquipmentKind.SWITCH);
        RackEquipmentNode panel = new RackEquipmentNode(EquipmentKind.PATCH_PANEL);
        assertTrue(graph.addNode(switch48, new Point2D.Double(20, 60)));
        assertTrue(graph.addNode(panel, new Point2D.Double(0, 200)));
        Point2D uplink = switch48.getConnectionPins().get(switch48.getConnectionPins().size() - 1);
        Point2D port = panel.getConnectionPins().get(panel.getConnectionPins().size() - 1);
        com.horstmann.violet.product.diagram.abstracts.edge.SegmentedLineEdge cable = (com.horstmann.violet.product.diagram.abstracts.edge.SegmentedLineEdge) GenericEdge
                .createToolPrototypes().get(0).clone();
        assertTrue(graph.connect(cable, switch48, relative(switch48, uplink), panel, relative(panel, port)));
        // The wire goes up across the switch, above it: its vertical segment, and its handle, lie inside the switch
        com.horstmann.violet.product.diagram.abstracts.edge.SegmentRoute route = cable.getRoute();
        cable.setRoute(route.move(1, 50));
        route = cable.getRoute();
        assertTrue(!route.isHorizontal(0), route.getCoordinates().toString());
        List<Point2D> routePoints = route.getPoints();
        Point2D handle = new Point2D.Double((routePoints.get(0).getX() + routePoints.get(1).getX()) / 2,
                (routePoints.get(0).getY() + routePoints.get(1).getY()) / 2);
        assertTrue(switch48.getBounds().contains(handle), handle.toString());

        EditorPart editorPart = new EditorPart(graph);
        editorPart.setSize(1200, 900);
        editorPart.getSelectionHandler().setSelectedTool(GraphTool.SELECTION_TOOL);
        IGraphToolsBar toolsBar = (IGraphToolsBar) Proxy.newProxyInstance(getClass().getClassLoader(),
                new Class<?>[] { IGraphToolsBar.class },
                (proxy, method, args) -> "getSelectedTool".equals(method.getName()) ? GraphTool.SELECTION_TOOL : null);
        editorPart.getBehaviorManager().addBehavior(new MoveSegmentBehavior(editorPart, toolsBar));
        editorPart.getBehaviorManager().addBehavior(new DragSelectedBehavior(editorPart, toolsBar));
        editorPart.getSelectionHandler().setSelectedElement(cable);
        draw(graph);
        Point2D switchLocation = switch48.getLocation();

        // Dragged by that handle: the segment moves, not the switch
        drag(editorPart, handle, new Point2D.Double(handle.getX() + 20, handle.getY()));

        assertEquals(switchLocation, switch48.getLocation());
        com.horstmann.violet.product.diagram.abstracts.edge.SegmentRoute moved = cable.getRoute();
        boolean isReached = false;
        for (int i = 0; i < moved.getSegmentCount(); i++)
        {
            isReached |= !moved.isHorizontal(i) && Math.abs(moved.getCoordinate(i) - (handle.getX() + 20)) < 0.01;
        }
        assertTrue(isReached, cable.getPoints().toString());
    }

    private void assertWireLeavesItsPins(com.horstmann.violet.product.diagram.abstracts.edge.SegmentedLineEdge wire)
    {
        List<Point2D> points = assertWireOnItsPins(wire);
        int last = points.size() - 1;
        // Out of each pin in the axis of its leg (vertical here)
        assertEquals(0, wire.getStartNode().getConnectionDirection(wire).getX(), 0.01);
        assertEquals(points.get(0).getX(), points.get(1).getX(), 0.01, points.toString());
        assertEquals(points.get(last).getX(), points.get(last - 1).getX(), 0.01, points.toString());
    }

    private List<Point2D> assertWireOnItsPins(com.horstmann.violet.product.diagram.abstracts.edge.SegmentedLineEdge wire)
    {
        List<Point2D> points = wire.getPoints();
        int last = points.size() - 1;
        assertEquals(wire.getStartLocationOnGraph(), points.get(0));
        assertEquals(wire.getEndLocationOnGraph(), points.get(last));
        for (int i = 1; i < points.size(); i++)
        {
            Point2D a = points.get(i - 1);
            Point2D b = points.get(i);
            assertTrue(Math.abs(a.getX() - b.getX()) < 0.01 || Math.abs(a.getY() - b.getY()) < 0.01, points.toString());
        }
        return points;
    }

    private Point2D relative(INode node, Point2D pointOnGraph)
    {
        Point2D location = node.getLocationOnGraph();
        return new Point2D.Double(pointOnGraph.getX() - location.getX(), pointOnGraph.getY() - location.getY());
    }

    @Test
    void shouldGiveEachKindOfShapeDiagramItsPluginInFileNew()
    {
        // The blank diagram: right in File > New, so first
        IDiagramPlugin free = new FreeDiagramPlugin();
        assertEquals(List.of(), free.getPath());
        // The others: a plugin each, in their category, with their own graph
        List<IDiagramPlugin> plugins = List.of(new InfrastructureDiagramPlugin(), new MockupDiagramPlugin(), new FlowchartDiagramPlugin(),
                new ElectronicDiagramPlugin());
        List<Class<?>> graphClasses = new ArrayList<Class<?>>(List.of(free.getGraphClass()));
        for (IDiagramPlugin aPlugin : plugins)
        {
            assertEquals(1, aPlugin.getPath().size(), aPlugin.getName());
            assertFalse(newGraph(aPlugin.getGraphClass()).getToolCategories().isEmpty(), aPlugin.getName());
            assertFalse(graphClasses.contains(aPlugin.getGraphClass()), aPlugin.getName());
            graphClasses.add(aPlugin.getGraphClass());
        }
        // Software & IT: the architecture and the mockup; Process & Organization: the flowchart; Plans & Engineering: electronics
        assertEquals(plugins.get(0).getPath(), plugins.get(1).getPath());
        assertFalse(plugins.get(0).getPath().equals(plugins.get(2).getPath()));
        assertFalse(plugins.get(2).getPath().equals(plugins.get(3).getPath()));
        assertFalse(plugins.get(0).getPath().equals(plugins.get(3).getPath()));
    }

    private ShapeNode shape(String library, String name)
    {
        ShapeDefinition definition = library(library).getShape(name);
        assertNotNull(definition, library + " / " + name);
        return ShapeNode.createPrototype(definition).clone();
    }

    /**
     * @return the library of this name, among the library files of the plugins
     */
    /**
     * @return the name of the library in the language of the user interface; a category that isn't a library file (Datacenter)
     *         as given
     */
    private String localizedLibraryName(String name)
    {
        for (ShapeLibrary aLibrary : ShapeLibraryFactory.load(RESOURCES))
        {
            if (aLibrary.getName().equals(name))
            {
                return aLibrary.getLocalizedName();
            }
        }
        return name;
    }

    private ShapeLibrary library(String name)
    {
        for (ShapeLibrary aLibrary : ShapeLibraryFactory.load(RESOURCES))
        {
            if (aLibrary.getName().equals(name))
            {
                return aLibrary;
            }
        }
        throw new AssertionError("No library " + name);
    }

    private IGraph newGraph(Class<? extends IGraph> graphClass)
    {
        try
        {
            return graphClass.getDeclaredConstructor().newInstance();
        }
        catch (ReflectiveOperationException e)
        {
            throw new AssertionError(e);
        }
    }

    /** Every library file of the plugins and of the framework */
    private static final URL[] RESOURCES = Stream.of("/shapes/base.shapes.txt", "/shapes/infrastructure/servers.shapes.txt",
            "/shapes/infrastructure/network.shapes.txt", "/shapes/infrastructure/audiovisual.shapes.txt",
            "/shapes/infrastructure/cloud.shapes.txt",
            "/shapes/infrastructure/applications.shapes.txt", "/shapes/mockup/windows.shapes.txt", "/shapes/mockup/controls.shapes.txt",
            "/shapes/flowchart/flowchart.shapes.txt", "/shapes/electrical/electrical.shapes.txt", "/shapes/electronic/passives.shapes.txt",
            "/shapes/electronic/semiconductors.shapes.txt", "/shapes/electronic/circuits.shapes.txt",
            "/shapes/electronic/sources.shapes.txt", "/shapes/orgchart/orgchart.shapes.txt",
            "/shapes/floorplan/walls.shapes.txt", "/shapes/floorplan/furniture.shapes.txt",
            "/shapes/floorplan/kitchen.shapes.txt").map(ShapeDiagramTest.class::getResource).toArray(URL[]::new);

    private List<ShapeNode> shapes(IGraph graph)
    {
        List<ShapeNode> result = new ArrayList<ShapeNode>();
        for (INode aNode : graph.getAllNodes())
        {
            if (aNode instanceof ShapeNode)
            {
                result.add((ShapeNode) aNode);
            }
        }
        return result;
    }

    private IGraph saveAndRead(IGraph graph) throws Exception
    {
        IFilePersistenceService persistence = new XMLPersistenceService();
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        persistence.write(graph, out);
        String written = out.toString(StandardCharsets.UTF_8);
        assertTrue(written.contains("shapeNode"), written);
        return persistence.read(new ByteArrayInputStream(out.toByteArray()));
    }

    private void draw(IGraph graph)
    {
        BufferedImage image = new BufferedImage(1200, 900, BufferedImage.TYPE_INT_ARGB);
        graph.draw(image.createGraphics());
    }

    private void drag(EditorPart editorPart, Point2D from, Point2D to)
    {
        Point2D fromOnScreen = editorPart.toComponentPoint(from);
        Point2D toOnScreen = editorPart.toComponentPoint(to);
        editorPart.getBehaviorManager().fireOnMousePressed(mouse(editorPart, MouseEvent.MOUSE_PRESSED, fromOnScreen));
        editorPart.getBehaviorManager().fireOnMouseDragged(mouse(editorPart, MouseEvent.MOUSE_DRAGGED,
                new Point2D.Double((fromOnScreen.getX() + toOnScreen.getX()) / 2, (fromOnScreen.getY() + toOnScreen.getY()) / 2)));
        editorPart.getBehaviorManager().fireOnMouseDragged(mouse(editorPart, MouseEvent.MOUSE_DRAGGED, toOnScreen));
        editorPart.getBehaviorManager().fireOnMouseReleased(mouse(editorPart, MouseEvent.MOUSE_RELEASED, toOnScreen));
    }

    private MouseEvent mouse(EditorPart editorPart, int id, Point2D p)
    {
        return new MouseEvent(editorPart, id, 0, MouseEvent.BUTTON1_DOWN_MASK, (int) Math.round(p.getX()), (int) Math.round(p.getY()), 1,
                false, MouseEvent.BUTTON1);
    }
}
