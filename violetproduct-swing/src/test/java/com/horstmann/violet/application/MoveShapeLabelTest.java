/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.event.MouseEvent;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.lang.reflect.Proxy;
import java.net.URL;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import com.horstmann.violet.framework.shape.library.ascii.AsciiLibraryImporter;
import com.horstmann.violet.framework.file.GraphFile;
import com.horstmann.violet.framework.file.chooser.IFileChooserService;
import com.horstmann.violet.framework.file.chooser.JFileChooserService;
import com.horstmann.violet.framework.file.persistence.IFilePersistenceService;
import com.horstmann.violet.framework.file.persistence.XHTMLPersistenceService;
import com.horstmann.violet.framework.injection.bean.ManiocFramework.BeanFactory;
import com.horstmann.violet.framework.injection.bean.ManiocFramework.BeanInjector;
import com.horstmann.violet.framework.shape.IShape;
import com.horstmann.violet.framework.shape.library.ShapeLibrary;
import com.horstmann.violet.framework.userpreferences.DefaultUserPreferencesDao;
import com.horstmann.violet.framework.userpreferences.IUserPreferencesDao;
import com.horstmann.violet.product.diagram.abstracts.IGraph;
import com.horstmann.violet.product.diagram.abstracts.node.INode;
import com.horstmann.violet.product.diagram.common.BasicRectangleNode;
import com.horstmann.violet.product.diagram.common.ShapeNode;
import com.horstmann.violet.product.diagram.free.FreeDiagramGraph;
import com.horstmann.violet.workspace.editorpart.EditorPart;
import com.horstmann.violet.workspace.editorpart.behavior.DragSelectedBehavior;
import com.horstmann.violet.workspace.editorpart.behavior.MoveLabelBehavior;
import com.horstmann.violet.workspace.editorpart.behavior.SelectByClickBehavior;
import com.horstmann.violet.workspace.editorpart.behavior.UndoRedoCompoundBehavior;
import com.horstmann.violet.workspace.sidebar.graphtools.GraphTool;
import com.horstmann.violet.workspace.sidebar.graphtools.IGraphToolsBar;

/**
 * The texts of the zones of a shape are dragged like the texts of the links: at once when drawn outside the shape (the name below
 * a server), once the shape is selected when drawn upon it (the name of a process); the shape itself stays
 */
@ExtendWith(OnEventDispatchThread.class)
class MoveShapeLabelTest
{

    private IGraph graph;

    private EditorPart editorPart;

    private UndoRedoCompoundBehavior undoRedo;

    /** Its name lies below it */
    private ShapeNode server;

    /** Its name lies inside it */
    private ShapeNode process;

    @BeforeAll
    static void registerBeans()
    {
        if (BeanFactory.getFactory().contains(IFileChooserService.class))
        {
            return;
        }
        BeanFactory.getFactory().register(IUserPreferencesDao.class, new DefaultUserPreferencesDao());
        BeanFactory.getFactory().register(IFileChooserService.class, new JFileChooserService());
        BeanFactory.getFactory().register(IFilePersistenceService.class, new XHTMLPersistenceService());
    }

    @BeforeEach
    void createDiagram()
    {
        this.graph = new GraphFile(FreeDiagramGraph.class).getGraph();
        this.server = shape("/shapes/infrastructure/servers.ascii-shapes.txt", "Server");
        assertTrue(this.graph.addNode(this.server, new Point2D.Double(100, 100)));
        this.server.getText().setText("Web server");
        this.process = shape("/shapes/flowchart/flowchart.ascii-shapes.txt", "Process");
        assertTrue(this.graph.addNode(this.process, new Point2D.Double(400, 100)));
        this.process.getText().setText("Check");
        this.editorPart = new EditorPart(this.graph);
        this.editorPart.setSize(900, 600);
        this.editorPart.getSelectionHandler().setSelectedTool(GraphTool.SELECTION_TOOL);
        this.undoRedo = new UndoRedoCompoundBehavior(this.editorPart);
        IGraphToolsBar toolsBar = (IGraphToolsBar) Proxy.newProxyInstance(getClass().getClassLoader(),
                new Class<?>[] { IGraphToolsBar.class },
                (proxy, method, args) -> "getSelectedTool".equals(method.getName()) ? GraphTool.SELECTION_TOOL : null);
        // Same order as in the workspace
        this.editorPart.getBehaviorManager().addBehavior(new SelectByClickBehavior(this.editorPart, toolsBar));
        this.editorPart.getBehaviorManager().addBehavior(new MoveLabelBehavior(this.editorPart, toolsBar));
        this.editorPart.getBehaviorManager().addBehavior(new DragSelectedBehavior(this.editorPart, toolsBar));
        this.editorPart.getBehaviorManager().addBehavior(this.undoRedo);
        paint();
    }

    @Test
    void shouldMoveATextLyingOutsideAtOnceAndNotTheShape()
    {
        Rectangle2D before = this.server.getLabelBounds("text");
        Point2D location = this.server.getLocation();

        drag(center(before), 37, 83);

        Rectangle2D after = this.server.getLabelBounds("text");
        assertEquals(location, this.server.getLocation());
        assertEquals(before.getX() + 37, after.getX(), 10);
        assertEquals(before.getY() + 83, after.getY(), 10);
        Point2D corner = new Point2D.Double(after.getX(), after.getY());
        assertEquals(corner, this.graph.getGridSticker().snap(corner));
        // The moved text still belongs to the shape for the mouse
        assertSame(this.server, this.graph.findNode(center(after)));
        assertTrue(this.graph.getClipBounds().contains(after));
    }

    @Test
    void shouldMoveTheShapeFirstThenItsTextOnceSelected()
    {
        Rectangle2D text = this.process.getLabelBounds("text");
        Point2D location = this.process.getLocation();

        drag(center(text), 100, 0);

        // Not selected: the shape moves, its text with it
        assertTrue(this.process.getLocation().getX() > location.getX());
        assertNull(this.process.getTextOffset());
        assertTrue(this.editorPart.getSelectionHandler().isElementAlreadySelected(this.process));
        location = this.process.getLocation();
        text = this.process.getLabelBounds("text");

        drag(center(text), 0, 120);

        assertEquals(location, this.process.getLocation());
        assertNotNull(this.process.getTextOffset());
        assertEquals(text.getY() + 120, this.process.getLabelBounds("text").getY(), 10);
    }

    @Test
    void shouldMoveAtOnceTheTextOfARectangleMovedBelowIt()
    {
        BasicRectangleNode rectangle = new BasicRectangleNode();
        assertTrue(this.graph.addNode(rectangle, new Point2D.Double(100, 300)));
        rectangle.getText().setText("Box");
        Rectangle2D home = rectangle.getLabelBounds(BasicRectangleNode.TEXT);
        rectangle.setTextOffset(new Point2D.Double(0, 100));
        this.editorPart.getSelectionHandler().clearSelection();
        paint();
        Rectangle2D before = rectangle.getLabelBounds(BasicRectangleNode.TEXT);
        assertEquals(home.getY() + 100, before.getY(), 0.01);
        Point2D location = rectangle.getLocation();

        // Off the shape, like the name below a server: dragged without selecting the shape first
        drag(center(before), 50, 30);

        assertEquals(location, rectangle.getLocation());
        assertEquals(before.getX() + 50, rectangle.getLabelBounds(BasicRectangleNode.TEXT).getX(), 10);
    }

    @Test
    void shouldFollowTheShapeDraggedByItsDrawing()
    {
        drag(center(this.server.getLabelBounds("text")), 40, 100);
        Rectangle2D before = this.server.getLabelBounds("text");
        Point2D location = this.server.getLocation();

        drag(center(this.server.getBounds()), 100, 50);

        double dx = this.server.getLocation().getX() - location.getX();
        assertTrue(dx > 0);
        assertEquals(before.getX() + dx, this.server.getLabelBounds("text").getX(), 0.01);
    }

    @Test
    void shouldGoBackHomeWhenReleasedNearIt()
    {
        Rectangle2D before = this.server.getLabelBounds("text");
        drag(center(before), 50, 70);
        Rectangle2D moved = this.server.getLabelBounds("text");

        drag(center(moved), (int) (before.getX() - moved.getX()) + 4, (int) (before.getY() - moved.getY()) + 3);

        assertNull(this.server.getTextOffset());
    }

    @Test
    void shouldUndoAndRedoTheMoveInOneStep()
    {
        Rectangle2D before = this.server.getLabelBounds("text");
        drag(center(before), 40, 60);
        Rectangle2D after = this.server.getLabelBounds("text");

        this.undoRedo.undo();
        assertEquals(before, this.server.getLabelBounds("text"));

        this.undoRedo.redo();
        assertEquals(after, this.server.getLabelBounds("text"));
    }

    @Test
    void shouldKeepTheMoveWhenSavedAndReloadedAndCopied() throws Exception
    {
        drag(center(this.server.getLabelBounds("text")), 40, 60);
        Point2D.Double offset = this.server.getTextOffset();
        assertNotNull(offset);
        assertEquals(offset, this.server.clone().getTextOffset());

        IFilePersistenceService persistenceService = new XHTMLPersistenceService(false);
        BeanInjector.getInjector().inject(persistenceService);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        persistenceService.write(this.graph, out);
        String written = out.toString("UTF-8");
        assertTrue(written.contains("textOffset"));
        assertTrue(!written.contains("text2Offset"));
        IGraph reloaded = persistenceService.read(new ByteArrayInputStream(out.toByteArray()));

        assertEquals(2, reloaded.getAllNodes().size());
        for (INode node : reloaded.getAllNodes())
        {
            ShapeNode shape = (ShapeNode) node;
            assertEquals("Server".equals(shape.getShapeName()) ? offset : null, shape.getTextOffset());
        }
    }

    @Test
    void shouldDrawTheTextWhereItWasMoved()
    {
        drag(center(this.server.getLabelBounds("text")), 60, 90);
        Rectangle2D bounds = this.server.getLabelBounds("text");
        this.server.getText().forgetDrawnArea();

        paint();

        Rectangle2D drawn = this.server.getText().getDrawnArea();
        assertNotNull(drawn);
        assertTrue(drawn.intersects(bounds), drawn + " " + bounds);
        assertEquals(bounds.getCenterY(), drawn.getCenterY(), 2);
    }

    private ShapeNode shape(String libraryFile, String name)
    {
        URL resource = getClass().getResource(libraryFile);
        for (ShapeLibrary aLibrary : AsciiLibraryImporter.load(new URL[] { resource }))
        {
            IShape definition = aLibrary.getShape(name);
            if (definition != null)
            {
                return ShapeNode.createPrototype(definition).clone();
            }
        }
        throw new AssertionError("No shape " + name);
    }

    private void drag(Point2D from, int dx, int dy)
    {
        Point2D to = new Point2D.Double(from.getX() + dx, from.getY() + dy);
        this.editorPart.getBehaviorManager().fireOnMouseMoved(mouse(MouseEvent.MOUSE_MOVED, from));
        this.editorPart.getBehaviorManager().fireOnMousePressed(mouse(MouseEvent.MOUSE_PRESSED, from));
        this.editorPart.getBehaviorManager().fireOnMouseDragged(mouse(MouseEvent.MOUSE_DRAGGED,
                new Point2D.Double((from.getX() + to.getX()) / 2, (from.getY() + to.getY()) / 2)));
        this.editorPart.getBehaviorManager().fireOnMouseDragged(mouse(MouseEvent.MOUSE_DRAGGED, to));
        this.editorPart.getBehaviorManager().fireOnMouseReleased(mouse(MouseEvent.MOUSE_RELEASED, to));
        paint();
    }

    private MouseEvent mouse(int id, Point2D p)
    {
        return new MouseEvent(this.editorPart, id, 0, MouseEvent.BUTTON1_DOWN_MASK, (int) Math.round(p.getX()), (int) Math.round(p.getY()),
                1, false, MouseEvent.BUTTON1);
    }

    private Point2D center(Rectangle2D bounds)
    {
        assertNotNull(bounds);
        return new Point2D.Double(bounds.getCenterX(), bounds.getCenterY());
    }

    private void paint()
    {
        BufferedImage image = new BufferedImage(900, 600, BufferedImage.TYPE_INT_ARGB);
        this.graph.draw(image.createGraphics());
    }
}
