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
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.ActiveEvent;
import java.awt.AWTEvent;
import java.awt.EventQueue;
import java.awt.Toolkit;
import java.awt.datatransfer.Clipboard;
import java.awt.event.MouseEvent;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import javax.swing.JComponent;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import com.horstmann.violet.framework.file.GraphFile;
import com.horstmann.violet.framework.file.chooser.IFileChooserService;
import com.horstmann.violet.framework.file.chooser.JFileChooserService;
import com.horstmann.violet.framework.file.persistence.IFilePersistenceService;
import com.horstmann.violet.framework.file.persistence.XHTMLPersistenceService;
import com.horstmann.violet.framework.file.persistence.XMLPersistenceService;
import com.horstmann.violet.framework.injection.bean.ManiocFramework.BeanFactory;
import com.horstmann.violet.framework.theme.FlatLightTheme;
import com.horstmann.violet.framework.theme.ITheme;
import com.horstmann.violet.framework.theme.ThemeManager;
import com.horstmann.violet.framework.userpreferences.DefaultUserPreferencesDao;
import com.horstmann.violet.framework.userpreferences.IUserPreferencesDao;
import com.horstmann.violet.product.diagram.abstracts.IGraph;
import com.horstmann.violet.product.diagram.abstracts.node.INode;
import com.horstmann.violet.product.diagram.classes.ClassDiagramGraph;
import com.horstmann.violet.product.diagram.classes.nodes.ClassNode;
import com.horstmann.violet.workspace.Workspace;
import com.horstmann.violet.workspace.editorpart.EditorPart;
import com.horstmann.violet.workspace.editorpart.IEditorPart;
import com.horstmann.violet.workspace.editorpart.behavior.CutCopyPasteBehavior;
import com.horstmann.violet.workspace.editorpart.behavior.GroupBehavior;
import com.horstmann.violet.workspace.editorpart.behavior.SendToBackBehavior;
import com.horstmann.violet.workspace.editorpart.behavior.UndoRedoCompoundBehavior;
import com.horstmann.violet.workspace.sidebar.graphtools.GraphTool;

/**
 * Grouping and ungrouping the selected nodes, sending them to the back, in a real workspace
 */
@ExtendWith(OnEventDispatchThread.class)
class GroupAndOrderTest
{
    private Workspace workspace;
    private IEditorPart editorPart;
    private IGraph graph;
    private JComponent diagram;
    private ClassNode first;
    private ClassNode second;
    private ClassNode third;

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
        this.graph = this.editorPart.getGraph();
        this.diagram = this.editorPart.getSwingComponent();
        this.first = new ClassNode();
        this.second = new ClassNode();
        this.third = new ClassNode();
        assertTrue(this.graph.addNode(this.first, new Point2D.Double(100, 100)));
        assertTrue(this.graph.addNode(this.second, new Point2D.Double(300, 100)));
        assertTrue(this.graph.addNode(this.third, new Point2D.Double(500, 100)));
        this.workspace.getAWTComponent().getScrollableEditorPart().setSize(1000, 700);
    }

    @Test
    void shouldGroupNodesThatAreThenSelectedTogether()
    {
        select(this.first, this.second);
        assertTrue(getGroupBehavior().canGroupOrUngroup());
        assertFalse(getGroupBehavior().isGroupSelected());

        getGroupBehavior().groupOrUngroup();

        assertNotNull(this.first.getGroup());
        assertEquals(this.first.getGroup(), this.second.getGroup());
        assertNull(this.third.getGroup());
        assertTrue(getGroupBehavior().isGroupSelected());
        // A click on one selects the group, the clicked node last
        this.editorPart.getSelectionHandler().setSelectedElement(this.second);
        assertEquals(List.of(this.first, this.second), this.editorPart.getSelectionHandler().getSelectedElements());
        this.editorPart.getSelectionHandler().removeElementFromSelection(this.first);
        assertTrue(this.editorPart.getSelectionHandler().getSelectedElements().isEmpty());
    }

    @Test
    void shouldUngroupTheSelectedGroupAndUndoEachStep()
    {
        select(this.first, this.second);
        getGroupBehavior().groupOrUngroup();
        String group = this.first.getGroup();

        getGroupBehavior().groupOrUngroup();
        assertNull(this.first.getGroup());
        assertNull(this.second.getGroup());

        getUndoRedo().undo();
        assertEquals(group, this.first.getGroup());
        assertEquals(group, this.second.getGroup());
        getUndoRedo().undo();
        assertNull(this.first.getGroup());
        getUndoRedo().redo();
        assertEquals(group, this.second.getGroup());
    }

    @Test
    void shouldMergeAGroupAndAnotherNode()
    {
        select(this.first, this.second);
        getGroupBehavior().groupOrUngroup();
        select(this.first, this.third);
        // The group comes with its first node: the whole selection is grouped again
        assertEquals(3, this.editorPart.getSelectionHandler().getSelectedElements().size());
        assertFalse(getGroupBehavior().isGroupSelected());

        getGroupBehavior().groupOrUngroup();

        assertNotNull(this.first.getGroup());
        assertEquals(this.first.getGroup(), this.second.getGroup());
        assertEquals(this.first.getGroup(), this.third.getGroup());
    }

    @Test
    void shouldNotGroupASingleNode()
    {
        select(this.first);
        assertFalse(getGroupBehavior().canGroupOrUngroup());
        getGroupBehavior().groupOrUngroup();
        assertNull(this.first.getGroup());
    }

    @Test
    void shouldLassoAWholeGroupFromOneOfItsNodes() throws Exception
    {
        select(this.first, this.second);
        getGroupBehavior().groupOrUngroup();
        this.editorPart.getSelectionHandler().clearSelection();
        this.workspace.getSideBar().getGraphToolsBar().setSelectedTool(GraphTool.LASSO_TOOL);
        Rectangle2D bounds = this.first.getBounds();

        drag(new Point2D.Double(bounds.getMinX() - 20, bounds.getMinY() - 20),
                new Point2D.Double(bounds.getMaxX() + 20, bounds.getMaxY() + 20));

        Set<Object> selected = Set.copyOf(this.editorPart.getSelectionHandler().getSelectedElements());
        assertEquals(Set.of(this.first, this.second), selected);
    }

    @Test
    void shouldSendTheSelectionToTheBackAndUndoIt()
    {
        select(this.second, this.third);
        assertTrue(getSendToBackBehavior().canSendToBack());

        getSendToBackBehavior().sendToBack();

        assertEquals(List.of(this.second, this.third, this.first), getTopLevelOrder());
        getUndoRedo().undo();
        assertEquals(List.of(this.first, this.second, this.third), getTopLevelOrder());
        getUndoRedo().redo();
        assertEquals(List.of(this.second, this.third, this.first), getTopLevelOrder());
    }

    @Test
    void shouldSaveTheGroupOnlyWhenThereIsOne() throws Exception
    {
        select(this.first, this.second);
        getGroupBehavior().groupOrUngroup();
        XMLPersistenceService persistence = new XMLPersistenceService();
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        persistence.write(this.graph, out);
        String xml = out.toString("UTF-8");
        assertEquals(2, xml.split("<group>", -1).length - 1);

        IGraph read = persistence.read(new ByteArrayInputStream(out.toByteArray()));

        List<String> groups = new ArrayList<String>();
        for (INode aNode : read.getAllNodes())
        {
            groups.add(aNode.getGroup());
        }
        assertEquals(2, groups.stream().filter(this.first.getGroup()::equals).count());
        assertEquals(1, groups.stream().filter(g -> g == null).count());
    }

    @Test
    void shouldPasteACopiedGroupAsANewGroup()
    {
        EditorPart editor = (EditorPart) this.editorPart;
        CutCopyPasteBehavior clipboardBehavior = new CutCopyPasteBehavior(editor)
        {
            private final Clipboard clipboard = new Clipboard("test");

            @Override
            protected Clipboard getClipboard()
            {
                return this.clipboard;
            }
        };
        select(this.first, this.second);
        getGroupBehavior().groupOrUngroup();
        String group = this.first.getGroup();

        clipboardBehavior.copy();
        clipboardBehavior.paste();

        Set<String> groups = this.graph.getAllNodes().stream().map(INode::getGroup).filter(g -> g != null)
                .collect(Collectors.toSet());
        assertEquals(2, groups.size());
        groups.remove(group);
        String pastedGroup = groups.iterator().next();
        assertNotEquals(group, pastedGroup);
        assertEquals(2, this.graph.getAllNodes().stream().filter(n -> pastedGroup.equals(n.getGroup())).count());
    }

    /** An imported group: a frame (the group itself), a square on the left, and a nested group of two squares on the right */
    private static final String GROUP_SHAPE = String.join("\n",
            "library: Imported",
            "vector: yes",
            "",
            "=== Stack ===",
            "size: 200 x 100",
            "text: below",
            "figure fill=none line=#000000 weight=1 dash=no part=0 : M 0 0 L 1 0 L 1 1 L 0 1 Z",
            "figure fill=#ff0000 line=none weight=1 dash=no part=0.0 : M 0.1 0.2 L 0.3 0.2 L 0.3 0.8 L 0.1 0.8 Z",
            "figure fill=#00ff00 line=none weight=1 dash=no part=0.1.0 : M 0.5 0.2 L 0.7 0.2 L 0.7 0.4 L 0.5 0.4 Z",
            "figure fill=#0000ff line=none weight=1 dash=no part=0.1.1 : M 0.7 0.6 L 0.9 0.6 L 0.9 0.8 L 0.7 0.8 Z", "");

    @Test
    void shouldSplitAnImportedGroupIntoItsShapesLevelByLevelAndUndoIt() throws Exception
    {
        com.horstmann.violet.product.diagram.common.ShapeNode stack = com.horstmann.violet.product.diagram.common.ShapeNode
                .createPrototype(com.horstmann.violet.framework.shape.library.common.ShapeReader.read(GROUP_SHAPE)).clone();
        stack.getText().setText("Stack");
        assertTrue(this.graph.addNode(stack, new Point2D.Double(100, 300)));
        com.horstmann.violet.product.diagram.common.GenericEdge link = new com.horstmann.violet.product.diagram.common.GenericEdge();
        // From the class on the right, touching the frame
        assertTrue(this.graph.connect(link, this.third, null, stack, null));

        select(stack);
        assertTrue(getGroupBehavior().canGroupOrUngroup());
        assertTrue(getGroupBehavior().isUngrouping());
        getGroupBehavior().groupOrUngroup();

        List<com.horstmann.violet.product.diagram.common.ShapeNode> parts = new ArrayList<>();
        // Selected in drawing order
        for (Object anElement : this.editorPart.getSelectionHandler().getSelectedElements())
        {
            parts.add((com.horstmann.violet.product.diagram.common.ShapeNode) anElement);
        }
        assertFalse(this.graph.getAllNodes().contains(stack));
        // The frame, the square, the nested group, where they were drawn, all selected
        assertEquals(3, parts.size());
        assertEquals(new Rectangle2D.Double(100, 300, 200, 100), boundsOnGraph(parts.get(0)));
        assertEquals(new Rectangle2D.Double(120, 320, 40, 60), boundsOnGraph(parts.get(1)));
        assertEquals(new Rectangle2D.Double(200, 320, 80, 60), boundsOnGraph(parts.get(2)));
        assertEquals(3, this.editorPart.getSelectionHandler().getSelectedElements().size());
        // The largest takes the text, the link goes to the part nearest it
        assertTrue(parts.get(0).getText().getText().contains("Stack"));
        assertTrue(parts.get(1).getText().isBlank());
        assertSame(parts.get(0), link.getEndNode());
        assertTrue(this.graph.getAllEdges().contains(link));

        // The nested group splits again; its squares can't be split
        select(parts.get(2));
        assertTrue(getGroupBehavior().isUngrouping());
        getGroupBehavior().groupOrUngroup();
        assertEquals(4, this.graph.getAllNodes().stream().filter(n -> n instanceof com.horstmann.violet.product.diagram.common.ShapeNode).count());
        INode greenSquare = this.editorPart.getSelectionHandler().getSelectedElements().stream().map(e -> (INode) e)
                .filter(n -> boundsOnGraph(n).getX() == 200).findFirst().orElseThrow();
        assertEquals(new Rectangle2D.Double(200, 320, 40, 20), boundsOnGraph(greenSquare));
        select(greenSquare);
        assertFalse(getGroupBehavior().isUngrouping());
        assertFalse(getGroupBehavior().canGroupOrUngroup());

        // Saved and read again, the split shapes keep their drawing
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        XMLPersistenceService persistence = new XMLPersistenceService();
        persistence.write(this.graph, out);
        IGraph read = persistence.read(new ByteArrayInputStream(out.toByteArray()));
        assertEquals(4, read.getAllNodes().stream().filter(n -> n instanceof com.horstmann.violet.product.diagram.common.ShapeNode).count());

        getUndoRedo().undo();
        getUndoRedo().undo();
        assertTrue(this.graph.getAllNodes().contains(stack));
        assertEquals(1, this.graph.getAllNodes().stream().filter(n -> n instanceof com.horstmann.violet.product.diagram.common.ShapeNode).count());
        assertSame(stack, link.getEndNode());
        assertEquals(new Rectangle2D.Double(100, 300, 200, 100), boundsOnGraph(stack));
        getUndoRedo().redo();
        assertSame(parts.get(0), link.getEndNode());
        assertEquals(3, this.graph.getAllNodes().stream().filter(n -> n instanceof com.horstmann.violet.product.diagram.common.ShapeNode).count());
    }

    private static Rectangle2D boundsOnGraph(INode node)
    {
        Point2D location = node.getLocationOnGraph();
        Rectangle2D bounds = node.getBounds();
        return new Rectangle2D.Double(location.getX(), location.getY(), bounds.getWidth(), bounds.getHeight());
    }

    private List<INode> getTopLevelOrder()
    {
        List<INode> order = new ArrayList<INode>(List.of(this.first, this.second, this.third));
        order.sort((a, b) -> this.graph.getRank(a) - this.graph.getRank(b));
        return order;
    }

    private void select(INode... nodes)
    {
        this.editorPart.getSelectionHandler().clearSelection();
        for (INode aNode : nodes)
        {
            this.editorPart.getSelectionHandler().addSelectedElement(aNode);
        }
    }

    private GroupBehavior getGroupBehavior()
    {
        List<GroupBehavior> behaviors = this.editorPart.getBehaviorManager().getBehaviors(GroupBehavior.class);
        assertEquals(1, behaviors.size());
        return behaviors.get(0);
    }

    private SendToBackBehavior getSendToBackBehavior()
    {
        List<SendToBackBehavior> behaviors = this.editorPart.getBehaviorManager().getBehaviors(SendToBackBehavior.class);
        assertEquals(1, behaviors.size());
        return behaviors.get(0);
    }

    private UndoRedoCompoundBehavior getUndoRedo()
    {
        List<UndoRedoCompoundBehavior> behaviors = this.editorPart.getBehaviorManager().getBehaviors(UndoRedoCompoundBehavior.class);
        assertSame(1, behaviors.size());
        return behaviors.get(0);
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
