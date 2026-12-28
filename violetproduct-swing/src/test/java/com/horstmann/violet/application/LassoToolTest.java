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
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.AWTEvent;
import java.awt.ActiveEvent;
import java.awt.EventQueue;
import java.awt.Toolkit;
import java.awt.event.MouseEvent;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.util.List;

import javax.swing.JComponent;
import javax.swing.JScrollPane;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import com.horstmann.violet.framework.file.GraphFile;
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
import com.horstmann.violet.product.diagram.classes.ClassDiagramGraph;
import com.horstmann.violet.product.diagram.classes.nodes.ClassNode;
import com.horstmann.violet.product.diagram.common.ContainerNode;
import com.horstmann.violet.workspace.Workspace;
import com.horstmann.violet.workspace.editorpart.IEditorPart;
import com.horstmann.violet.workspace.sidebar.graphtools.GraphTool;
import com.horstmann.violet.workspace.sidebar.graphtools.IGraphToolsBar;

/**
 * With the lasso tool, a drag draws a lasso wherever it starts, upon an element or inside a grouping area, then goes back to the
 * selection tool, in a real workspace
 */
@ExtendWith(OnEventDispatchThread.class)
class LassoToolTest
{
    private Workspace workspace;
    private IEditorPart editorPart;
    private JComponent diagram;
    private ContainerNode area;
    private ClassNode inside;
    private ClassNode other;

    @BeforeAll
    public static void registerBeans()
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
        this.workspace = new Workspace(new GraphFile(ClassDiagramGraph.class));
        this.editorPart = this.workspace.getEditorPart();
        this.diagram = this.editorPart.getSwingComponent();
        this.area = new ContainerNode();
        this.area.setPreferredSize(new Rectangle2D.Double(0, 0, 500, 300));
        this.inside = new ClassNode();
        this.other = new ClassNode();
        assertTrue(this.editorPart.getGraph().addNode(this.area, new Point2D.Double(50, 50)));
        assertTrue(this.editorPart.getGraph().addNode(this.inside, new Point2D.Double(100, 100)));
        assertTrue(this.editorPart.getGraph().addNode(this.other, new Point2D.Double(350, 200)));
        JScrollPane scrollPane = this.workspace.getAWTComponent().getScrollableEditorPart();
        scrollPane.setSize(800, 600);
        scrollPane.doLayout();
        scrollPane.getViewport().doLayout();
        this.editorPart.ensureVisible(this.area.getBounds()); // first layout of the drawing area
        scrollPane.doLayout();
        scrollPane.getViewport().doLayout();
        this.editorPart.ensureVisible(this.area.getBounds());
    }

    @Test
    void shouldComeRightAfterTheSelectionTool()
    {
        List<GraphTool> tools = getToolsBar().getNodeTools();
        assertSame(GraphTool.SELECTION_TOOL, tools.get(0));
        assertSame(GraphTool.LASSO_TOOL, tools.get(1));
    }

    @Test
    void shouldSelectInsideAGroupingArea() throws Exception
    {
        getToolsBar().setSelectedTool(GraphTool.LASSO_TOOL);
        Rectangle2D bounds = this.inside.getBounds();

        drag(new Point2D.Double(bounds.getMinX() - 20, bounds.getMinY() - 20),
                new Point2D.Double(bounds.getMaxX() + 20, bounds.getMaxY() + 20));

        assertEquals(List.of(this.inside), this.editorPart.getSelectionHandler().getSelectedElements());
        assertEquals(new Point2D.Double(50, 50), this.area.getLocation());
        assertSame(GraphTool.SELECTION_TOOL, getToolsBar().getSelectedTool());
    }

    @Test
    void shouldStartUponAnElementWithoutMovingIt() throws Exception
    {
        getToolsBar().setSelectedTool(GraphTool.LASSO_TOOL);
        Rectangle2D bounds = this.inside.getBounds();
        Rectangle2D otherBounds = this.other.getBounds();

        drag(new Point2D.Double(bounds.getCenterX(), bounds.getCenterY()),
                new Point2D.Double(otherBounds.getMaxX() + 20, otherBounds.getMaxY() + 20));

        // Only the class wholly inside the lasso is selected
        assertEquals(new Point2D.Double(100, 100), this.inside.getLocation());
        assertEquals(List.of(this.other), this.editorPart.getSelectionHandler().getSelectedElements());
    }

    @Test
    void shouldOnlyClearTheSelectionOnASimpleClick() throws Exception
    {
        this.editorPart.getSelectionHandler().setSelectedElement(this.other);
        getToolsBar().setSelectedTool(GraphTool.LASSO_TOOL);
        Point2D point = this.editorPart.toComponentPoint(new Point2D.Double(this.inside.getBounds().getCenterX(),
                this.inside.getBounds().getCenterY()));

        fire(MouseEvent.MOUSE_PRESSED, point);
        fire(MouseEvent.MOUSE_RELEASED, point);
        fire(MouseEvent.MOUSE_CLICKED, point);
        runPostedEvents();

        assertTrue(this.editorPart.getSelectionHandler().getSelectedElements().isEmpty());
        assertSame(GraphTool.LASSO_TOOL, getToolsBar().getSelectedTool());
    }

    private void drag(Point2D fromOnGraph, Point2D toOnGraph) throws Exception
    {
        Point2D press = this.editorPart.toComponentPoint(fromOnGraph);
        Point2D release = this.editorPart.toComponentPoint(toOnGraph);
        fire(MouseEvent.MOUSE_PRESSED, press);
        fire(MouseEvent.MOUSE_DRAGGED, release);
        fire(MouseEvent.MOUSE_RELEASED, release);
        fire(MouseEvent.MOUSE_CLICKED, release);
        runPostedEvents();
    }

    private IGraphToolsBar getToolsBar()
    {
        return this.workspace.getSideBar().getGraphToolsBar();
    }

    /**
     * Runs what invokeLater posted: the tests run on the dispatch thread, which would run it only after them
     */
    private void runPostedEvents() throws Exception
    {
        EventQueue queue = Toolkit.getDefaultToolkit().getSystemEventQueue();
        while (queue.peekEvent() != null)
        {
            AWTEvent event = queue.getNextEvent();
            if (event instanceof ActiveEvent)
            {
                ((ActiveEvent) event).dispatch();
            }
        }
    }

    private void fire(int id, Point2D point)
    {
        int x = (int) Math.round(point.getX());
        int y = (int) Math.round(point.getY());
        this.diagram.dispatchEvent(new MouseEvent(this.diagram, id, System.currentTimeMillis(), MouseEvent.BUTTON1_DOWN_MASK, x, y,
                x, y, 1, false, MouseEvent.BUTTON1));
    }
}
