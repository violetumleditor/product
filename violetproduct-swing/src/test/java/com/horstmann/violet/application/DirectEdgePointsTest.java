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
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Graphics2D;
import java.awt.event.MouseEvent;
import java.awt.geom.Line2D;
import java.awt.geom.Point2D;
import java.awt.image.BufferedImage;
import java.util.List;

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
import com.horstmann.violet.product.diagram.abstracts.IGraph;
import com.horstmann.violet.product.diagram.abstracts.property.BentStyle;
import com.horstmann.violet.product.diagram.classes.ClassDiagramGraph;
import com.horstmann.violet.product.diagram.classes.nodes.ClassNode;
import com.horstmann.violet.product.diagram.common.GenericEdge;
import com.horstmann.violet.workspace.Workspace;
import com.horstmann.violet.workspace.editorpart.IEditorPart;
import com.horstmann.violet.workspace.editorpart.behavior.EditPointsBehavior;
import com.horstmann.violet.workspace.editorpart.behavior.UndoRedoCompoundBehavior;

/**
 * The points of a direct link (straight or free bent style) are edited as those of a line: "+" handles add transition points, a
 * click selects one, Delete removes it, in a real workspace
 */
@ExtendWith(OnEventDispatchThread.class)
class DirectEdgePointsTest
{
    private Workspace workspace;
    private IEditorPart editorPart;
    private IGraph graph;
    private GenericEdge edge;

    @BeforeAll
    static void registerBeans()
    {
        // Without depending on another test run before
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
        this.editorPart.getSwingComponent().setSize(900, 600);
        this.graph = this.editorPart.getGraph();
        ClassNode start = new ClassNode();
        ClassNode end = new ClassNode();
        assertTrue(this.graph.addNode(start, new Point2D.Double(100, 300)));
        assertTrue(this.graph.addNode(end, new Point2D.Double(500, 300)));
        this.edge = new GenericEdge();
        this.edge.setBentStyle(BentStyle.STRAIGHT);
        Point2D anyPoint = new Point2D.Double();
        assertTrue(this.graph.connect(this.edge, start, anyPoint, end, anyPoint));
        this.editorPart.getSelectionHandler().setSelectedElement(this.edge);
        paint();
    }

    @Test
    void shouldAddATransitionPointByItsPlusHandleThenUndoIt()
    {
        assertTrue(getPointsBehavior().isShowingPointsOf(this.edge));
        Point2D middle = getMiddle();
        drag(middle, new Point2D.Double(middle.getX(), middle.getY() - 100));

        assertEquals(1, this.edge.getTransitionPoints().length);
        assertEquals(snap(new Point2D.Double(middle.getX(), middle.getY() - 100)), this.edge.getTransitionPoints()[0].toPoint2D());
        assertSame(BentStyle.FREE, this.edge.getBentStyle());
        assertEquals(List.of(this.edge), this.editorPart.getSelectionHandler().getSelectedElements());
        getUndoRedo().undo();
        assertEquals(0, this.edge.getTransitionPoints().length);
    }

    @Test
    void shouldNoLongerAddAPointByDraggingTheLineAnywhere()
    {
        Line2D ends = this.edge.getConnectionPoints();
        Point2D quarter = new Point2D.Double(ends.getX1() + (ends.getX2() - ends.getX1()) / 4,
                ends.getY1() + (ends.getY2() - ends.getY1()) / 4);
        drag(quarter, new Point2D.Double(quarter.getX(), quarter.getY() - 100));

        assertEquals(0, this.edge.getTransitionPoints().length);
        assertSame(BentStyle.STRAIGHT, this.edge.getBentStyle());
    }

    @Test
    void shouldRemoveTheClickedTransitionPointWithDeleteInsteadOfTheLink()
    {
        Point2D point = addPointAboveTheMiddle();
        drag(point, point);
        this.editorPart.removeSelected();

        assertEquals(0, this.edge.getTransitionPoints().length);
        assertTrue(this.graph.getAllEdges().contains(this.edge));
        assertEquals(List.of(this.edge), this.editorPart.getSelectionHandler().getSelectedElements());
        getUndoRedo().undo();
        assertEquals(1, this.edge.getTransitionPoints().length);
    }

    @Test
    void shouldRemoveATransitionPointBroughtBackInLine()
    {
        Point2D point = addPointAboveTheMiddle();
        Line2D ends = this.edge.getConnectionPoints();
        // Back between its ends, on the grid: in line once the ends follow it
        drag(point, snap(new Point2D.Double(point.getX(), (ends.getY1() + ends.getY2()) / 2)));

        assertEquals(0, this.edge.getTransitionPoints().length);
    }

    @Test
    void shouldLeaveTheBentLinksToTheirSegments()
    {
        this.edge.setBentStyle(BentStyle.AUTO);
        assertFalse(getPointsBehavior().isShowingPointsOf(this.edge));
        this.edge.setBentStyle(BentStyle.FREE);
        assertTrue(getPointsBehavior().isShowingPointsOf(this.edge));
    }

    private Point2D addPointAboveTheMiddle()
    {
        Point2D middle = getMiddle();
        Point2D target = snap(new Point2D.Double(middle.getX(), middle.getY() - 100));
        drag(middle, target);
        assertEquals(1, this.edge.getTransitionPoints().length);
        paint();
        return this.edge.getTransitionPoints()[0].toPoint2D();
    }

    private Point2D getMiddle()
    {
        Line2D ends = this.edge.getConnectionPoints();
        return new Point2D.Double((ends.getX1() + ends.getX2()) / 2, (ends.getY1() + ends.getY2()) / 2);
    }

    private Point2D snap(Point2D p)
    {
        return this.graph.getGridSticker().snap(p);
    }

    private EditPointsBehavior getPointsBehavior()
    {
        return this.editorPart.getBehaviorManager().getBehaviors(EditPointsBehavior.class).get(0);
    }

    private UndoRedoCompoundBehavior getUndoRedo()
    {
        return this.editorPart.getBehaviorManager().getBehaviors(UndoRedoCompoundBehavior.class).get(0);
    }

    private void drag(Point2D from, Point2D to)
    {
        int x1 = (int) Math.round(from.getX());
        int y1 = (int) Math.round(from.getY());
        int x2 = (int) Math.round(to.getX());
        int y2 = (int) Math.round(to.getY());
        send(MouseEvent.MOUSE_PRESSED, x1, y1);
        for (int i = 1; i <= 10 && (x1 != x2 || y1 != y2); i++)
        {
            send(MouseEvent.MOUSE_DRAGGED, x1 + (x2 - x1) * i / 10, y1 + (y2 - y1) * i / 10);
        }
        send(MouseEvent.MOUSE_RELEASED, x2, y2);
        if (x1 == x2 && y1 == y2)
        {
            send(MouseEvent.MOUSE_CLICKED, x2, y2);
        }
    }

    private void send(int id, int x, int y)
    {
        this.editorPart.getSwingComponent().dispatchEvent(new MouseEvent(this.editorPart.getSwingComponent(), id, 0,
                MouseEvent.BUTTON1_DOWN_MASK, x, y, 1, false, MouseEvent.BUTTON1));
    }

    private void paint()
    {
        this.editorPart.getSwingComponent().invalidate();
        Graphics2D g2 = new BufferedImage(900, 600, BufferedImage.TYPE_INT_RGB).createGraphics();
        this.editorPart.getSwingComponent().paint(g2);
        g2.dispose();
    }
}
