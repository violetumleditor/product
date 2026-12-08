package com.horstmann.violet.workspace.sidebar.graphtools;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.event.KeyEvent;
import java.awt.event.MouseEvent;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Collections;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import com.horstmann.violet.application.OnEventDispatchThread;
import com.horstmann.violet.framework.file.GraphFile;
import com.horstmann.violet.framework.file.chooser.IFileChooserService;
import com.horstmann.violet.framework.file.chooser.JFileChooserService;
import com.horstmann.violet.framework.file.persistence.IFilePersistenceService;
import com.horstmann.violet.framework.file.persistence.XHTMLPersistenceService;
import com.horstmann.violet.framework.injection.bean.ManiocFramework.BeanFactory;
import com.horstmann.violet.framework.shape.DiagramShapeCapture;
import com.horstmann.violet.framework.shape.ImportedShapeLibraries;
import com.horstmann.violet.framework.shape.ImportedShapeLibraries.ImportedLibrary;
import com.horstmann.violet.framework.shape.ShapeDefinition;
import com.horstmann.violet.framework.shape.ShapeLibrary;
import com.horstmann.violet.framework.theme.FlatLightTheme;
import com.horstmann.violet.framework.theme.ITheme;
import com.horstmann.violet.framework.theme.ThemeManager;
import com.horstmann.violet.framework.userpreferences.DefaultUserPreferencesDao;
import com.horstmann.violet.framework.userpreferences.IUserPreferencesDao;
import com.horstmann.violet.product.diagram.abstracts.IGraph;
import com.horstmann.violet.product.diagram.abstracts.node.INode;
import com.horstmann.violet.product.diagram.classes.ClassDiagramGraph;
import com.horstmann.violet.product.diagram.classes.nodes.ClassNode;
import com.horstmann.violet.product.diagram.common.GenericEdge;
import com.horstmann.violet.product.diagram.common.NoteNode;
import com.horstmann.violet.product.diagram.common.ShapeNode;
import com.horstmann.violet.workspace.Workspace;
import com.horstmann.violet.workspace.editorpart.IEditorPart;
import com.horstmann.violet.workspace.editorpart.behavior.AddToLibraryBehavior;
import com.horstmann.violet.workspace.sidebar.SideBar;

/**
 * Elements of a diagram added to a custom library by the button of its section (the selection, else the element the user then
 * clicks) become a vector shape of it (one element: named after its text; several:
 * one part each, split again by "Ungroup"), the diagram unchanged; the shapes of a library are renamed and
 * removed; a library is created empty
 */
@ExtendWith(OnEventDispatchThread.class)
class AddToLibraryTest
{
    private File directory;

    @BeforeAll
    static void registerBeans()
    {
        final ITheme theme = new FlatLightTheme();
        new ThemeManager()
        {
            @Override
            public ITheme getTheme()
            {
                return theme;
            }
        };
        if (BeanFactory.getFactory().contains(IFileChooserService.class))
        {
            return;
        }
        BeanFactory.getFactory().register(IUserPreferencesDao.class, new DefaultUserPreferencesDao());
        BeanFactory.getFactory().register(IFileChooserService.class, new JFileChooserService());
        BeanFactory.getFactory().register(IFilePersistenceService.class, new XHTMLPersistenceService());
    }

    @BeforeEach
    void useAFolderOfTheirOwn() throws IOException
    {
        this.directory = Files.createTempDirectory("violet-libraries").toFile();
        ImportedShapeLibraries.getInstance().setStorageDirectory(this.directory);
    }

    @AfterEach
    void forgetThem()
    {
        ImportedShapeLibraries.getInstance().setStorageDirectory(null);
        ImportedShapeLibraries.getInstance().setShownInTools(true);
    }

    @Test
    void shouldCreateAnEmptyLibraryKeptInItsFolderAndShownInTheSideBar() throws IOException
    {
        Workspace workspace = new Workspace(new GraphFile(ClassDiagramGraph.class));
        ImportedShapesPanel panel = getPanel(workspace);
        assertFalse(panel.isShownInTools());

        ImportedLibrary library = ImportedShapeLibraries.getInstance().create("Mine");

        assertEquals(0, library.getShapes().size());
        assertTrue(new File(this.directory, library.getFileName()).isFile());
        assertTrue(panel.isShownInTools(), "an empty library is offered, to be filled");
        assertEquals("Mine", panel.getChosenLibrary().getName());
        // Read again, as at the next start
        ImportedShapeLibraries.getInstance().setStorageDirectory(this.directory);
        assertNotNull(ImportedShapeLibraries.getInstance().findLibrary("Mine"));
        assertThrows(IllegalArgumentException.class, () -> ImportedShapeLibraries.getInstance().create("mine"));
        assertThrows(IllegalArgumentException.class, () -> ImportedShapeLibraries.getInstance().create("  "));
    }

    @Test
    void shouldAddRenameAndRemoveTheShapesOfALibrary() throws IOException
    {
        ImportedShapeLibraries libraries = ImportedShapeLibraries.getInstance();
        ImportedLibrary library = libraries.add("Network", ImportedShapeLibrariesTest.createLibrary("Network"));
        int count = library.getShapes().size();
        String block = "size: 40 x 20\nvector: yes\ntext: none\nfigure fill=#ff0000 line=none weight=1 dash=no : M 0 0 L 1 0 L 1 1 Z\n";

        library = libraries.addShape(library, "Switch", block);
        assertEquals("Switch 2", libraries.getLastAddedShapeName(), "a name not taken");
        assertEquals(count + 1, library.getShapes().size());
        ShapeDefinition added = library.findShape("Switch 2");
        assertTrue(added.isVector());
        assertEquals(40, added.getWidth(), 0.01);
        assertEquals(added, library.getRecentShapes().get(0), "shown first among the tiles");

        // Renamed in every language, in its file too
        String fileText = "=== Router 2 ===\nname_fr: Routeur 2\nname_de: Router 2\n";
        library = libraries.add("Network", ImportedShapeLibrariesTest.createLibrary("Network").replace("=== Router 2 ===\n", fileText));
        library = libraries.renameShape(library, library.findShape("Router 2"), "Edge router");
        assertNull(library.findShape("Router 2"));
        ShapeDefinition renamed = library.findShape("Edge router");
        assertNotNull(renamed);
        assertEquals("Edge router", renamed.getLocalizedName());
        String written = new String(Files.readAllBytes(new File(this.directory, library.getFileName()).toPath()), StandardCharsets.UTF_8);
        assertTrue(written.contains("=== Edge router ==="));
        assertFalse(written.contains("Routeur 2"));
        ShapeDefinition router3 = library.findShape("Router 3");
        assertThrows(IllegalArgumentException.class, () -> ImportedShapeLibraries.getInstance()
                .renameShape(ImportedShapeLibraries.getInstance().findLibrary("Network"), router3, "Router 4"));

        // Removed, the others kept
        int before = library.getShapes().size();
        library = libraries.removeShape(library, library.findShape("Edge router"));
        assertEquals(before - 1, library.getShapes().size());
        assertNull(library.findShape("Edge router"));
        assertNotNull(library.findShape("Router 1"));
        assertNotNull(library.findShape("Router 3"));
        ImportedShapeLibraries.getInstance().setStorageDirectory(this.directory);
        assertEquals(before - 1, ImportedShapeLibraries.getInstance().findLibrary("Network").getShapes().size());
    }

    @Test
    void shouldTurnOneElementIntoAVectorShapeDrawnTheSameAndNamedAfterIt()
    {
        IGraph graph = new ClassDiagramGraph();
        ClassNode node = new ClassNode();
        node.getName().setText("Client");
        node.setBackgroundColor(new Color(0xdde8ff));
        node.setBorderColor(new Color(0x2050a0));
        assertTrue(graph.addNode(node, new Point2D.Double(100, 100)));

        DiagramShapeCapture.Result result = new DiagramShapeCapture(graph).capture(List.of(node), Collections.emptyList());

        assertNotNull(result);
        assertEquals("Client", result.suggestedName());
        ShapeDefinition shape = ShapeLibrary.parseSingleShape("library: Mine\n\n=== Client ===\n" + result.block());
        assertNotNull(shape);
        assertTrue(shape.isVector());
        assertTrue(shape.getZones().isEmpty(), "its text is part of the drawing");
        assertEquals(1, shape.getVectorDrawing().getParts().size());
        Rectangle2D bounds = node.getBounds();
        assertEquals(bounds.getWidth(), shape.getWidth(), 2);
        assertEquals(bounds.getHeight(), shape.getHeight(), 2);

        // Drawn as the class was, in its own colors
        ShapeNode shapeNode = ShapeNode.createPrototype(shape);
        shapeNode.setLocation(new Point2D.Double(100, 100));
        BufferedImage classImage = draw(node);
        BufferedImage shapeImage = draw(shapeNode);
        assertEquals(new Color(0xdde8ff), new Color(classImage.getRGB(10, 10)));
        assertEquals(new Color(classImage.getRGB(10, 10)), new Color(shapeImage.getRGB(10, 10)));
        assertTrue(countDifferentPixels(classImage, shapeImage) < classImage.getWidth() * classImage.getHeight() / 20,
                "nearly the same drawing");
    }

    @Test
    void shouldMakeOnePartOfEachElementWhenSeveralAreTaken()
    {
        IGraph graph = new ClassDiagramGraph();
        ClassNode node = new ClassNode();
        assertTrue(graph.addNode(node, new Point2D.Double(100, 100)));
        NoteNode note = new NoteNode();
        assertTrue(graph.addNode(note, new Point2D.Double(400, 100)));
        GenericEdge edge = new GenericEdge();
        assertTrue(graph.connect(edge, node, new Point2D.Double(), note, new Point2D.Double()));
        ClassNode other = new ClassNode();
        assertTrue(graph.addNode(other, new Point2D.Double(100, 400)));

        DiagramShapeCapture.Result result = new DiagramShapeCapture(graph).capture(List.of(node, note), Collections.emptyList());

        assertNull(result.suggestedName());
        ShapeDefinition shape = ShapeLibrary.parseSingleShape("library: Mine\n\n=== Group ===\n" + result.block());
        assertEquals(3, shape.getVectorDrawing().getParts().size(), "the class, the note and the edge between them");
        Rectangle2D both = node.getBounds().createUnion(note.getBounds());
        assertEquals(both.getWidth(), shape.getWidth(), 4);
        assertTrue(shape.getHeight() < 300, "the class left out isn't drawn");
    }

    @Test
    void shouldAddTheSelectionWithTheButtonOfTheSection() throws IOException
    {
        Workspace workspace = new Workspace(new GraphFile(ClassDiagramGraph.class));
        IEditorPart editorPart = workspace.getEditorPart();
        IGraph graph = editorPart.getGraph();
        ClassNode node = new ClassNode();
        node.getName().setText("Order");
        assertTrue(graph.addNode(node, new Point2D.Double(200, 200)));
        ClassNode other = new ClassNode();
        assertTrue(graph.addNode(other, new Point2D.Double(500, 200)));
        ImportedShapesPanel panel = getPanel(workspace);
        ImportedShapeLibraries.getInstance().create("Mine");
        editorPart.getSelectionHandler().addSelectedElement(node);
        editorPart.getSelectionHandler().addSelectedElement(other);
        paint(editorPart);
        assertEquals(2, panel.getAddTile().getShownCount(), "tells how many elements it adds");
        assertTrue(panel.getTilesPanel().isAncestorOf(panel.getAddTile()), "last tile of the section");

        panel.getAddTile().tap();

        assertFalse(getBehavior(editorPart).isPicking());
        ImportedLibrary library = ImportedShapeLibraries.getInstance().findLibrary("Mine");
        assertEquals(1, library.getShapes().size());
        assertEquals(2, library.getShapes().get(0).getVectorDrawing().getParts().size(), "one part per element");
        assertEquals(1, panel.getChosenLibrary().getShapes().size(), "shown in the section");
        assertFalse(workspace.getGraphFile().isSaveRequired(), "nothing changed in the diagram");
    }

    @Test
    void shouldLetTheUserPickTheElementToAddWhenNothingIsSelected() throws IOException
    {
        Workspace workspace = new Workspace(new GraphFile(ClassDiagramGraph.class));
        IEditorPart editorPart = workspace.getEditorPart();
        editorPart.getSwingComponent().setSize(900, 600);
        IGraph graph = editorPart.getGraph();
        ClassNode node = new ClassNode();
        node.getName().setText("Order");
        assertTrue(graph.addNode(node, new Point2D.Double(200, 200)));
        ImportedShapesPanel panel = getPanel(workspace);
        ImportedShapeLibraries.getInstance().create("Mine");
        editorPart.getSelectionHandler().setSelectedTool(GraphTool.SELECTION_TOOL);
        AddToLibraryBehavior behavior = getBehavior(editorPart);
        Point2D location = node.getLocation();
        Point2D center = new Point2D.Double(node.getBounds().getCenterX(), node.getBounds().getCenterY());

        panel.getAddTile().tap();

        assertTrue(behavior.isPicking());
        assertTrue(panel.getAddTile().isPicking(), "the tile gives up while picking");
        MouseEvent move = mouse(editorPart, MouseEvent.MOUSE_MOVED, center);
        editorPart.getBehaviorManager().fireOnMouseMoved(move);
        assertTrue(move.isConsumed(), "no other hover meanwhile");
        paint(editorPart);
        MouseEvent press = mouse(editorPart, MouseEvent.MOUSE_PRESSED, center);
        editorPart.getBehaviorManager().fireOnMousePressed(press);
        editorPart.getBehaviorManager().fireOnMouseDragged(mouse(editorPart, MouseEvent.MOUSE_DRAGGED, new Point2D.Double(400, 400)));
        editorPart.getBehaviorManager().fireOnMouseReleased(mouse(editorPart, MouseEvent.MOUSE_RELEASED, new Point2D.Double(400, 400)));

        assertTrue(press.isConsumed());
        assertFalse(behavior.isPicking(), "one element at a time");
        assertFalse(panel.getAddTile().isPicking());
        assertEquals(location, node.getLocation(), "the click moves nothing");
        assertTrue(editorPart.getSelectionHandler().getSelectedElements().isEmpty(), "nor selects it");
        assertFalse(workspace.getGraphFile().isSaveRequired(), "nothing changed in the diagram");
        ImportedLibrary library = ImportedShapeLibraries.getInstance().findLibrary("Mine");
        assertEquals(1, library.getShapes().size());
        assertEquals("Order", library.getShapes().get(0).getName());

        // Given up by Escape, by the tile again, or by a click on an empty spot: nothing added
        panel.getAddTile().tap();
        assertTrue(behavior.isPicking());
        behavior.dispatchKeyEvent(new KeyEvent(editorPart.getSwingComponent(), KeyEvent.KEY_PRESSED, 0, 0, KeyEvent.VK_ESCAPE,
                KeyEvent.CHAR_UNDEFINED));
        assertFalse(behavior.isPicking());
        panel.getAddTile().tap();
        panel.getAddTile().tap();
        assertFalse(behavior.isPicking());
        panel.getAddTile().tap();
        editorPart.getBehaviorManager().fireOnMousePressed(mouse(editorPart, MouseEvent.MOUSE_PRESSED, new Point2D.Double(700, 500)));
        assertFalse(behavior.isPicking());
        assertEquals(1, ImportedShapeLibraries.getInstance().findLibrary("Mine").getShapes().size());
    }

    private static AddToLibraryBehavior getBehavior(IEditorPart editorPart)
    {
        return editorPart.getBehaviorManager().getBehaviors(AddToLibraryBehavior.class).get(0);
    }

    /**
     * Runs the paint of the behavior, which tells the section what its button does
     */
    private static void paint(IEditorPart editorPart)
    {
        BufferedImage image = new BufferedImage(10, 10, BufferedImage.TYPE_INT_RGB);
        Graphics2D g2 = image.createGraphics();
        getBehavior(editorPart).onPaint(g2);
        g2.dispose();
    }

    private static ImportedShapesPanel getPanel(Workspace workspace)
    {
        return ((GraphToolsBar) ((SideBar) workspace.getSideBar()).getGraphToolsBar()).getImportedShapesPanel();
    }

    private static MouseEvent mouse(IEditorPart editorPart, int id, Point2D pointOnGraph)
    {
        Point2D p = editorPart.toComponentPoint(pointOnGraph);
        int modifiers = id == MouseEvent.MOUSE_RELEASED ? 0 : MouseEvent.BUTTON1_DOWN_MASK;
        return new MouseEvent(editorPart.getSwingComponent(), id, System.currentTimeMillis(), modifiers, (int) Math.round(p.getX()),
                (int) Math.round(p.getY()), 1, false, MouseEvent.BUTTON1);
    }

    /**
     * @return the node drawn alone, its top left corner at (5, 5)
     */
    private static BufferedImage draw(INode node)
    {
        Rectangle2D bounds = node.getBounds();
        BufferedImage image = new BufferedImage((int) bounds.getWidth() + 10, (int) bounds.getHeight() + 10, BufferedImage.TYPE_INT_RGB);
        Graphics2D g2 = image.createGraphics();
        g2.setColor(Color.WHITE);
        g2.fillRect(0, 0, image.getWidth(), image.getHeight());
        g2.setRenderingHint(java.awt.RenderingHints.KEY_ANTIALIASING, java.awt.RenderingHints.VALUE_ANTIALIAS_ON);
        g2.translate(5 - node.getLocationOnGraph().getX(), 5 - node.getLocationOnGraph().getY());
        g2.setColor(Color.BLACK);
        node.draw(g2);
        g2.dispose();
        return image;
    }

    private static int countDifferentPixels(BufferedImage a, BufferedImage b)
    {
        int count = 0;
        for (int y = 0; y < Math.min(a.getHeight(), b.getHeight()); y++)
        {
            for (int x = 0; x < Math.min(a.getWidth(), b.getWidth()); x++)
            {
                Color ca = new Color(a.getRGB(x, y));
                Color cb = new Color(b.getRGB(x, y));
                if (Math.abs(ca.getRed() - cb.getRed()) + Math.abs(ca.getGreen() - cb.getGreen()) + Math.abs(ca.getBlue() - cb.getBlue()) > 90)
                {
                    count++;
                }
            }
        }
        return count;
    }
}
