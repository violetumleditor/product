/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.application;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Graphics2D;
import java.awt.event.MouseEvent;
import java.awt.geom.Point2D;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.OutputStream;
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import javax.swing.JComponent;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;

import com.horstmann.violet.framework.file.GraphFile;
import com.horstmann.violet.framework.file.IGraphFile;
import com.horstmann.violet.framework.file.chooser.IFileChooserService;
import com.horstmann.violet.framework.file.chooser.JFileChooserService;
import com.horstmann.violet.framework.file.persistence.IFilePersistenceService;
import com.horstmann.violet.framework.file.persistence.XHTMLPersistenceService;
import com.horstmann.violet.framework.injection.bean.ManiocFramework.BeanFactory;
import com.horstmann.violet.framework.theme.FlatLightTheme;
import com.horstmann.violet.framework.theme.ITheme;
import com.horstmann.violet.framework.theme.ThemeManager;
import com.horstmann.violet.framework.userpreferences.DefaultUserPreferencesDao;
import com.horstmann.violet.framework.userpreferences.IUserPreferencesDao;
import com.horstmann.violet.framework.userpreferences.PreferredFile;
import com.horstmann.violet.framework.util.ErrorRecovery;
import com.horstmann.violet.product.diagram.abstracts.IGraph;
import com.horstmann.violet.product.diagram.classes.ClassDiagramGraph;
import com.horstmann.violet.product.diagram.classes.nodes.ClassNode;
import com.horstmann.violet.workspace.Workspace;
import com.horstmann.violet.workspace.editorpart.EditorPart;
import com.horstmann.violet.workspace.editorpart.behavior.AbstractEditorPartBehavior;

/**
 * An unexpected exception (a bug) in a behavior, a paint or a save must neither leave the diagram frozen until the web page is
 * reloaded, nor damage the file: the gesture is ended, the undo capture closed, the drawings kept between paints forgotten, and the
 * former file left as it was.
 */
@ExtendWith(OnEventDispatchThread.class)
class ErrorRecoveryTest
{
    private Workspace workspace;
    private IGraphFile graphFile;
    private EditorPart editorPart;
    private JComponent diagram;
    private IGraph graph;
    private ClassNode node;
    private boolean formerRethrown;

    @TempDir
    Path directory;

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
    void createDiagram()
    {
        this.formerRethrown = ErrorRecovery.setErrorsRethrown(false);
        this.graphFile = new GraphFile(ClassDiagramGraph.class);
        this.workspace = new Workspace(this.graphFile);
        this.editorPart = (EditorPart) this.workspace.getEditorPart();
        this.diagram = this.editorPart.getSwingComponent();
        this.graph = this.editorPart.getGraph();
        this.node = new ClassNode();
        assertTrue(this.graph.addNode(this.node, new Point2D.Double(100, 100)));
        javax.swing.JScrollPane scrollPane = this.workspace.getAWTComponent().getScrollableEditorPart();
        scrollPane.setSize(1000, 700);
        for (int i = 0; i < 3; i++)
        {
            scrollPane.doLayout();
            scrollPane.getViewport().doLayout();
            this.editorPart.ensureVisible(new java.awt.geom.Rectangle2D.Double(0, 0, 10, 10));
        }
    }

    @AfterEach
    void restore()
    {
        ErrorRecovery.setErrorsRethrown(this.formerRethrown);
    }

    @Test
    void shouldEndTheGestureAndKeepItsUndoWhenABehaviorFailsOnTheRelease() throws Exception
    {
        this.editorPart.getBehaviorManager().addBehavior(new AbstractEditorPartBehavior()
        {
            @Override
            public void onMouseReleased(MouseEvent event)
            {
                throw new IllegalStateException("bug in a behavior");
            }
        });
        Point2D start = new Point2D.Double(this.node.getBounds().getCenterX(), this.node.getBounds().getCenterY());

        fire(MouseEvent.MOUSE_PRESSED, start, MouseEvent.BUTTON1_DOWN_MASK);
        fire(MouseEvent.MOUSE_DRAGGED, new Point2D.Double(start.getX() + 60, start.getY()), MouseEvent.BUTTON1_DOWN_MASK);
        fire(MouseEvent.MOUSE_DRAGGED, new Point2D.Double(start.getX() + 120, start.getY()), MouseEvent.BUTTON1_DOWN_MASK);
        assertTrue(isTrue("isMoving"), "a drag draws in layers");
        assertDoesNotThrow(() -> fire(MouseEvent.MOUSE_RELEASED, new Point2D.Double(start.getX() + 120, start.getY()), 0));
        ErrorRecovery.recoverNow();

        assertFalse(isTrue("isMousePressed"), "the mouse is no longer believed pressed");
        assertFalse(isTrue("isMoving"), "the drawing in layers is over");
        assertTrue(this.node.getLocation().getX() > 150, "the node was moved");
        assertTrue(this.graphFile.isSaveRequired(), "the move is to be saved");
        double movedX = this.node.getLocation().getX();
        findUndo().undo();
        assertNotEquals(movedX, this.node.getLocation().getX(), "the move is in the history");
    }

    @Test
    void shouldEndTheGestureWhenItsReleaseIsLost() throws Exception
    {
        int[] releases = new int[1];
        this.editorPart.getBehaviorManager().addBehavior(new AbstractEditorPartBehavior()
        {
            @Override
            public void onMouseReleased(MouseEvent event)
            {
                releases[0]++;
            }
        });
        Point2D start = new Point2D.Double(this.node.getBounds().getCenterX(), this.node.getBounds().getCenterY());
        fire(MouseEvent.MOUSE_PRESSED, start, MouseEvent.BUTTON1_DOWN_MASK);
        fire(MouseEvent.MOUSE_DRAGGED, new Point2D.Double(start.getX() + 80, start.getY()), MouseEvent.BUTTON1_DOWN_MASK);

        // Released out of the page: Java only sees the mouse move again, without button
        fire(MouseEvent.MOUSE_MOVED, new Point2D.Double(start.getX() + 200, start.getY() + 50), 0);

        assertEquals(1, releases[0], "the behaviors got a release");
        assertFalse(isTrue("isMousePressed"));
        assertFalse(isTrue("isMoving"));
        assertTrue(this.graphFile.isSaveRequired(), "the move is to be saved");
    }

    @Test
    void shouldGoOnPaintingOnceANodeDrawsAgain() throws Exception
    {
        FailingClass failing = new FailingClass();
        assertTrue(this.graph.addNode(failing, new Point2D.Double(400, 100)));
        failing.isFailing = true;
        assertDoesNotThrow(this::paint);
        assertTrue(failing.failures > 0, "the paint failed");

        failing.isFailing = false;
        paint();
        assertTrue(failing.draws > 0, "drawn again after the failure");
    }

    @Test
    void shouldReportAnErrorToTheTestsUnlessAskedOtherwise()
    {
        ErrorRecovery.setErrorsRethrown(true);
        assertThrows(IllegalStateException.class, () -> ErrorRecovery.handle("test", new IllegalStateException("bug")));
    }

    @Test
    void shouldLeaveTheFormerFileAsItWasWhenTheDiagramCantBeWritten() throws Exception
    {
        String name = "orders.class.violet.html";
        Path file = this.directory.resolve(name);
        GraphFile written = new GraphFile(newDiagramFile(file));
        byte[] before = Files.readAllBytes(file);
        written.getGraph().addNode(new ClassNode(), new Point2D.Double(300, 300));
        written.setSaveRequired();
        IFilePersistenceService working = (IFilePersistenceService) getField(written, "filePersistenceService");
        setField(written, "filePersistenceService", new IFilePersistenceService()
        {
            @Override
            public void write(IGraph graph, OutputStream out)
            {
                try
                {
                    out.write("<html>half a file".getBytes(StandardCharsets.UTF_8));
                }
                catch (IOException e)
                {
                    throw new RuntimeException(e);
                }
                throw new IllegalStateException("bug while writing");
            }

            @Override
            public IGraph read(java.io.InputStream in) throws IOException
            {
                return working.read(in);
            }
        });

        assertThrows(RuntimeException.class, () -> written.save(false));

        assertArrayEquals(before, Files.readAllBytes(file), "the former file is untouched");
        assertTrue(written.isSaveRequired(), "still to be saved");
        setField(written, "filePersistenceService", working);
        written.save(false);
        assertFalse(written.isSaveRequired());
        assertEquals(2, new GraphFile(new PreferredFile(this.directory.toString(), name)).getGraph().getAllNodes().size());
    }

    private PreferredFile newDiagramFile(Path file) throws IOException
    {
        GraphFile first = new GraphFile(ClassDiagramGraph.class);
        first.getGraph().addNode(new ClassNode(), new Point2D.Double(100, 100));
        try (OutputStream out = Files.newOutputStream(file))
        {
            BeanFactory.getFactory().getBean(IFilePersistenceService.class).write(first.getGraph(), out);
        }
        return new PreferredFile(file.getParent().toString(), file.getFileName().toString());
    }

    private com.horstmann.violet.workspace.editorpart.behavior.UndoRedoCompoundBehavior findUndo()
    {
        return this.editorPart.getBehaviorManager()
                .getBehaviors(com.horstmann.violet.workspace.editorpart.behavior.UndoRedoCompoundBehavior.class).get(0);
    }

    private boolean isTrue(String fieldName) throws Exception
    {
        return (Boolean) getField(this.editorPart, fieldName);
    }

    private static Object getField(Object object, String name) throws Exception
    {
        Field field = object.getClass().getDeclaredField(name);
        field.setAccessible(true);
        return field.get(object);
    }

    private static void setField(Object object, String name, Object value) throws Exception
    {
        Field field = object.getClass().getDeclaredField(name);
        field.setAccessible(true);
        field.set(object, value);
    }

    private void paint()
    {
        java.awt.Rectangle visible = this.workspace.getAWTComponent().getScrollableEditorPart().getViewport().getViewRect();
        BufferedImage image = new BufferedImage(Math.max(1, visible.width), Math.max(1, visible.height), BufferedImage.TYPE_INT_RGB);
        Graphics2D g2 = image.createGraphics();
        g2.translate(-visible.x, -visible.y);
        g2.setClip(visible);
        this.diagram.invalidate();
        this.diagram.paint(g2);
        g2.dispose();
    }

    /**
     * @param point on the graph
     */
    private void fire(int id, Point2D graphPoint, int modifiers)
    {
        Point2D point = this.editorPart.toComponentPoint(graphPoint);
        this.diagram.dispatchEvent(new MouseEvent(this.diagram, id, System.currentTimeMillis(), modifiers, (int) point.getX(),
                (int) point.getY(), 500, 400, 1, false, MouseEvent.BUTTON1));
    }

    /**
     * A class whose drawing fails while asked to
     */
    private static class FailingClass extends ClassNode
    {
        boolean isFailing;
        int draws;
        int failures;

        @Override
        public void draw(Graphics2D g2)
        {
            if (this.isFailing)
            {
                this.failures++;
                throw new IllegalStateException("bug in a drawing");
            }
            this.draws++;
            super.draw(g2);
        }
    }
}
