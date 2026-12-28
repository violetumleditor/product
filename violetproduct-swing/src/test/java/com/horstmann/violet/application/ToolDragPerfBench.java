/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.application;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.event.MouseEvent;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;

import javax.swing.JComponent;
import javax.swing.JScrollPane;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import com.horstmann.violet.framework.file.GraphFile;
import com.horstmann.violet.product.diagram.classes.ClassDiagramGraph;
import com.horstmann.violet.product.diagram.classes.nodes.ClassNode;
import com.horstmann.violet.workspace.Workspace;
import com.horstmann.violet.workspace.editorpart.IEditorPart;
import com.horstmann.violet.workspace.editorpart.behavior.AddNodeBehavior;
import com.horstmann.violet.workspace.sidebar.graphtools.GraphTool;
import com.horstmann.violet.workspace.sidebar.graphtools.IGraphToolsBar;

/**
 * Not a check: prints how long the steps of a drag of a class from the tool bar onto a large class diagram take, painting only
 * what the editor asks to repaint, as Swing does. Run alone: mvn test -pl violetproduct-swing -Dtest=ToolDragPerfBench
 */
@ExtendWith(OnEventDispatchThread.class)
class ToolDragPerfBench
{
    private Workspace workspace;
    private IEditorPart editorPart;
    private JComponent diagram;
    private JScrollPane scrollPane;
    private BufferedImage image;
    private Rectangle dirty;

    @BeforeAll
    static void registerBeans()
    {
        NavigationToolTest.registerBeans();
    }

    @Test
    void printToolDragTimes()
    {
        this.workspace = new Workspace(new GraphFile(ClassDiagramGraph.class));
        this.editorPart = this.workspace.getEditorPart();
        this.diagram = this.editorPart.getSwingComponent();
        RenderingOptimizationTest.fillClassDiagram(this.editorPart.getGraph(), 15, 10, true);
        this.scrollPane = this.workspace.getAWTComponent().getScrollableEditorPart();
        this.scrollPane.setSize(1200, 800);
        for (int i = 0; i < 3; i++)
        {
            this.scrollPane.doLayout();
            this.scrollPane.getViewport().doLayout();
            this.editorPart.ensureVisible(new Rectangle2D.Double(0, 0, 10, 10));
        }
        javax.swing.RepaintManager.setCurrentManager(new javax.swing.RepaintManager()
        {
            @Override
            public void addDirtyRegion(JComponent c, int x, int y, int w, int h)
            {
                if (c == diagram)
                {
                    Rectangle r = new Rectangle(x, y, w, h);
                    dirty = dirty == null ? r : dirty.union(r);
                }
            }
        });
        IGraphToolsBar tools = this.workspace.getSideBar().getGraphToolsBar();
        GraphTool classTool = tools.getNodeTools().stream().filter(t -> t.getNodeOrEdge() instanceof ClassNode).findFirst().get();
        AddNodeBehavior addNode = this.editorPart.getBehaviorManager().getBehaviors(AddNodeBehavior.class).get(0);
        paintFull();
        for (int round = 0; round < 6; round++)
        {
            tools.setSelectedTool(classTool);
            tools.notifyMouseEvent(classTool, mouse(MouseEvent.MOUSE_PRESSED, 1, 1));
            paintDirty();
            int steps = 120;
            long events = 0;
            long paints = 0;
            long pixels = 0;
            int painted = 0;
            for (int i = 1; i <= steps; i++)
            {
                this.dirty = null;
                long a = System.nanoTime();
                addNode.onMouseToolDragged(mouse(MouseEvent.MOUSE_DRAGGED, 100 + i * 3, 100 + i * 2));
                long b = System.nanoTime();
                pixels += paintDirty();
                painted += this.dirty != null ? 1 : 0;
                events += b - a;
                paints += System.nanoTime() - b;
            }
            addNode.onMouseToolReleased(mouse(MouseEvent.MOUSE_RELEASED, 100 + steps * 3, 100 + steps * 2));
            Rectangle view = this.scrollPane.getViewport().getViewRect();
            System.out.println(String.format(java.util.Locale.ROOT,
                    "[perf] drag from the tool bar: event %.2f ms, paint %.2f ms per step, %d paints / %d, %.0f %% of the view each",
                    events / 1e6 / steps, paints / 1e6 / steps, painted, steps,
                    painted == 0 ? 0 : 100.0 * pixels / painted / ((double) view.width * view.height)));
            for (Object anElement : new java.util.ArrayList<Object>(this.editorPart.getSelectionHandler().getSelectedElements()))
            {
                if (anElement instanceof ClassNode && ((ClassNode) anElement).getName().getText().isEmpty())
                {
                    this.editorPart.getGraph().removeNode((ClassNode) anElement);
                }
            }
            this.editorPart.getSelectionHandler().clearSelection();
        }
    }

    private void paintFull()
    {
        this.dirty = new Rectangle(this.scrollPane.getViewport().getViewRect());
        paintDirty();
    }

    private long paintDirty()
    {
        Rectangle visible = this.scrollPane.getViewport().getViewRect();
        if (this.image == null)
        {
            this.image = new BufferedImage(visible.width, visible.height, BufferedImage.TYPE_INT_RGB);
        }
        if (this.dirty == null)
        {
            return 0;
        }
        Rectangle region = this.dirty.intersection(visible);
        Graphics2D g2 = this.image.createGraphics();
        g2.setColor(Color.MAGENTA);
        g2.translate(-visible.x, -visible.y);
        g2.setClip(region);
        this.diagram.paint(g2);
        g2.dispose();
        return (long) region.width * region.height;
    }

    private MouseEvent mouse(int id, int x, int y)
    {
        return new MouseEvent(this.diagram, id, 0, MouseEvent.BUTTON1_DOWN_MASK, x, y, 1, false, MouseEvent.BUTTON1);
    }
}
