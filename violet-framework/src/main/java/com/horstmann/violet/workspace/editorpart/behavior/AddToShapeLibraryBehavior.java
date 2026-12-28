/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.workspace.editorpart.behavior;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.KeyEventDispatcher;
import java.awt.KeyboardFocusManager;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.Stroke;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.font.FontRenderContext;
import java.awt.font.GlyphVector;
import java.awt.geom.AffineTransform;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;
import java.text.MessageFormat;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import javax.swing.SwingUtilities;

import com.horstmann.violet.framework.injection.resources.ResourceBundleInjector;
import com.horstmann.violet.framework.injection.resources.annotation.ResourceBundleBean;
import com.horstmann.violet.framework.shape.library.vector.VectorShapeCapture;
import com.horstmann.violet.framework.shape.library.common.UserLibraries.UserLibrary;
import com.horstmann.violet.product.diagram.abstracts.IGraph;
import com.horstmann.violet.product.diagram.abstracts.ISelectable;
import com.horstmann.violet.product.diagram.abstracts.edge.IEdge;
import com.horstmann.violet.product.diagram.abstracts.edge.ShapeEdge;
import com.horstmann.violet.product.diagram.abstracts.node.IContainingNode;
import com.horstmann.violet.product.diagram.abstracts.node.INode;
import com.horstmann.violet.product.diagram.common.LineNode;
import com.horstmann.violet.workspace.editorpart.IEditorPart;
import com.horstmann.violet.workspace.sidebar.graphtools.GraphTool;
import com.horstmann.violet.workspace.sidebar.graphtools.GraphToolsBar;
import com.horstmann.violet.workspace.sidebar.graphtools.IGraphToolsBar;
import com.horstmann.violet.workspace.sidebar.graphtools.UserLibraryPanel;

/**
 * Adds elements of the diagram to the custom library shown in the side bar, from the button "Add the selection" of its section
 * (user's choice among the mockups, 2026-12-08: a button, no drag, which was mistaken for a move extending the diagram):
 * <ul>
 * <li>with a selection, what it draws (the selection, the content of the selected grouping areas, the edges between them and the
 * selected edges) becomes a vector shape of the library at once ({@link VectorShapeCapture});</li>
 * <li>without selection, the diagram goes into a picking mode: the element under the mouse (edge first, else node) is
 * highlighted in teal, a click on it adds it (a grouping area with its content) and ends the mode; a click on an empty spot, a
 * right click, Escape, a tool change or the button again end it without adding anything.</li>
 * </ul>
 * The diagram never changes: nothing to undo, nothing to save. First of the behaviors that take the mouse (right after the pinch),
 * as it consumes every mouse event while picking.
 */
public class AddToShapeLibraryBehavior extends AbstractEditorPartBehavior implements KeyEventDispatcher, IModalBehavior
{
    /** Teal of the crop handles (GrabberUtils): another color than the violet of the selection, as a click here selects nothing */
    private static final Color PICK_COLOR = new Color(0, 153, 128);

    private static final Color PICK_HALO = new Color(0, 153, 128, 60);

    private static final Stroke EDGE_HALO_STROKE = new BasicStroke(10, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND);

    /** Gap between a node and its frame, on screen */
    private static final double NODE_GAP = 4;

    public AddToShapeLibraryBehavior(IEditorPart editorPart, IGraphToolsBar graphToolsBar)
    {
        ResourceBundleInjector.getInjector().inject(this);
        this.editorPart = editorPart;
        this.graphToolsBar = graphToolsBar;
        // No mouse exit event for the behaviors: listen to the component itself
        editorPart.getSwingComponent().addMouseListener(new MouseAdapter()
        {
            @Override
            public void mouseExited(MouseEvent event)
            {
                setHoveredElement(null);
            }
        });
    }

    /**
     * The action of the button of the section: adds the selection to the library shown, or, without selection, lets the user
     * pick an element of the diagram; while picking, gives up
     */
    public void addSelectionOrPick()
    {
        if (this.isPicking)
        {
            setPicking(false);
            return;
        }
        List<INode> nodes = new ArrayList<INode>();
        List<IEdge> edges = new ArrayList<IEdge>();
        for (ISelectable anElement : this.editorPart.getSelectionHandler().getSelectedElements())
        {
            if (anElement instanceof INode)
            {
                nodes.add((INode) anElement);
            }
            else if (anElement instanceof IEdge)
            {
                edges.add((IEdge) anElement);
            }
        }
        if (nodes.isEmpty() && edges.isEmpty())
        {
            setPicking(true);
            return;
        }
        addToLibrary(nodes, edges);
    }

    /**
     * @return true while the user is asked to click the element to add
     */
    public boolean isPicking()
    {
        return this.isPicking;
    }

    @Override
    public void onMouseMoved(MouseEvent event)
    {
        if (!this.isPicking)
        {
            return;
        }
        setHoveredElement(findElement(event));
        this.editorPart.getSwingComponent().setCursor(Cursor.getPredefinedCursor(this.hoveredElement != null ? Cursor.HAND_CURSOR
                : Cursor.DEFAULT_CURSOR));
        event.consume(); // no other hover (halo, pins, texts, handles) meanwhile
    }

    @Override
    public void onMousePressed(MouseEvent event)
    {
        this.isConsumingGesture = false;
        if (!this.isPicking)
        {
            return;
        }
        this.isConsumingGesture = true;
        event.consume();
        // Found at the press: a touch screen gives no move before
        ISelectable element = SwingUtilities.isRightMouseButton(event) ? null : findElement(event);
        setPicking(false);
        if (element instanceof IEdge)
        {
            addToLibrary(List.of(), List.of((IEdge) element));
        }
        else if (element instanceof INode)
        {
            addToLibrary(List.of((INode) element), List.of());
        }
    }

    @Override
    public void onMouseDragged(MouseEvent event)
    {
        if (this.isConsumingGesture)
        {
            event.consume();
        }
    }

    @Override
    public void onMouseReleased(MouseEvent event)
    {
        if (this.isConsumingGesture)
        {
            event.consume();
        }
    }

    @Override
    public void onMouseClicked(MouseEvent event)
    {
        if (this.isConsumingGesture)
        {
            event.consume();
            this.isConsumingGesture = false;
        }
    }

    @Override
    public void onToolSelected(GraphTool selectedTool)
    {
        setPicking(false);
    }

    @Override
    public boolean dispatchKeyEvent(KeyEvent event)
    {
        if (this.isPicking && event.getID() == KeyEvent.KEY_PRESSED && event.getKeyCode() == KeyEvent.VK_ESCAPE)
        {
            setPicking(false);
            return true;
        }
        return false;
    }

    @Override
    public void onPaint(Graphics2D g2)
    {
        tellLibraryPanel();
        if (!this.isPicking)
        {
            return;
        }
        Graphics2D g = (Graphics2D) g2.create();
        try
        {
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            ISelectable element = this.hoveredElement;
            if (element instanceof IEdge && getGraph().getAllEdges().contains(element))
            {
                drawEdgeHighlight(g, (IEdge) element);
            }
            else if (element instanceof INode && getGraph().getAllNodes().contains(element))
            {
                for (INode aNode : getNodesOf((INode) element))
                {
                    drawNodeHighlight(g, aNode, aNode == element);
                }
            }
            drawHint(g);
        }
        finally
        {
            g.dispose();
        }
    }

    /**
     * Adds what elements draw to the library shown in the side bar
     *
     * @param nodes the nodes taken (a grouping area brings its content)
     * @param edges the edges taken (those between the nodes taken are added)
     */
    private void addToLibrary(List<INode> nodes, List<IEdge> edges)
    {
        UserLibraryPanel panel = getLibraryPanel();
        if (panel == null || panel.getChosenLibrary() == null)
        {
            return;
        }
        Set<INode> taken = new LinkedHashSet<INode>();
        for (INode aNode : nodes)
        {
            taken.addAll(getNodesOf(aNode));
        }
        VectorShapeCapture.Result shape = new VectorShapeCapture(getGraph()).capture(new ArrayList<INode>(taken), edges);
        if (shape != null)
        {
            panel.addShape(shape.block(), shape.suggestedName());
        }
    }

    /**
     * @return the node and, for a grouping area (or another container), the nodes it holds
     */
    private List<INode> getNodesOf(INode node)
    {
        List<INode> nodes = new ArrayList<INode>();
        nodes.add(node);
        if (IContainingNode.isContaining(node))
        {
            nodes.addAll(((IContainingNode) node).getContainedNodes());
        }
        return nodes;
    }

    /**
     * @return the edge or the node a click at the mouse location would select, or null
     */
    private ISelectable findElement(MouseEvent event)
    {
        Point2D mousePoint = this.editorPart.toGraphPoint(event.getPoint());
        IEdge edge = getGraph().findEdge(mousePoint);
        if (edge != null)
        {
            return edge;
        }
        return getGraph().findNode(mousePoint);
    }

    private void setPicking(boolean isPicking)
    {
        if (this.isPicking == isPicking)
        {
            return;
        }
        this.isPicking = isPicking;
        this.hoveredElement = null;
        KeyboardFocusManager focusManager = KeyboardFocusManager.getCurrentKeyboardFocusManager();
        if (isPicking)
        {
            focusManager.addKeyEventDispatcher(this);
        }
        else
        {
            focusManager.removeKeyEventDispatcher(this);
            this.editorPart.getSwingComponent().setCursor(Cursor.getDefaultCursor());
        }
        tellLibraryPanel();
        repaintDiagram();
    }

    private void setHoveredElement(ISelectable element)
    {
        if (element == this.hoveredElement)
        {
            return;
        }
        this.hoveredElement = element;
        repaintDiagram();
    }

    private void repaintDiagram()
    {
        Component component = this.editorPart.getSwingComponent();
        component.invalidate();
        component.repaint();
    }

    /**
     * Tells the button of the section how many elements it would add, or that the user is picking one, only when that changes
     */
    private void tellLibraryPanel()
    {
        UserLibraryPanel panel = getLibraryPanel();
        if (panel == null)
        {
            return;
        }
        int count = this.editorPart.getSelectionHandler().getSelectedElements().size();
        if (count == this.toldCount && this.isPicking == this.toldPicking && panel == this.toldPanel)
        {
            return;
        }
        this.toldCount = count;
        this.toldPicking = this.isPicking;
        this.toldPanel = panel;
        panel.setAddState(count, this.isPicking);
    }

    private void drawEdgeHighlight(Graphics2D g2, IEdge edge)
    {
        if (!(edge instanceof ShapeEdge))
        {
            drawFrame(g2, edge.getBounds(), true);
            return;
        }
        double zoom = this.editorPart.getZoomFactor();
        g2.setColor(PICK_HALO);
        g2.setStroke(new BasicStroke((float) (10 / zoom), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.draw(((ShapeEdge) edge).getShape());
    }

    /**
     * @param isMain true for the node under the mouse, false for the content of a grouping area, which goes with it
     */
    private void drawNodeHighlight(Graphics2D g2, INode node, boolean isMain)
    {
        if (node instanceof LineNode)
        {
            g2.setColor(PICK_HALO);
            g2.setStroke(EDGE_HALO_STROKE);
            g2.draw(((LineNode) node).getLinePath());
            return;
        }
        Point2D location = node.getLocationOnGraph();
        Rectangle2D bounds = node.getBounds();
        drawFrame(g2, new Rectangle2D.Double(location.getX(), location.getY(), bounds.getWidth(), bounds.getHeight()), isMain);
    }

    private void drawFrame(Graphics2D g2, Rectangle2D bounds, boolean isMain)
    {
        double zoom = this.editorPart.getZoomFactor();
        double gap = NODE_GAP / zoom;
        double arc = 10 / zoom;
        RoundRectangle2D frame = new RoundRectangle2D.Double(bounds.getX() - gap, bounds.getY() - gap, bounds.getWidth() + 2 * gap,
                bounds.getHeight() + 2 * gap, arc, arc);
        g2.setColor(PICK_HALO);
        if (isMain)
        {
            g2.fill(frame);
        }
        g2.setColor(PICK_COLOR);
        g2.setStroke(new BasicStroke((float) ((isMain ? 2 : 1) / zoom)));
        g2.draw(frame);
    }

    /**
     * Draws, at the top of the visible part of the diagram, a teal pill telling what a click does, the same size on screen at any
     * zoom
     */
    private void drawHint(Graphics2D g2)
    {
        UserLibraryPanel panel = getLibraryPanel();
        UserLibrary library = panel == null ? null : panel.getChosenLibrary();
        String text = MessageFormat.format(this.pickHintText, library == null ? "" : library.getName());
        double zoom = this.editorPart.getZoomFactor();
        Rectangle visible = this.editorPart.getSwingComponent().getVisibleRect();
        Font font = new Font(Font.SANS_SERIF, Font.BOLD, 12);
        GlyphVector glyphs = font.createGlyphVector(new FontRenderContext(null, true, true), text);
        Rectangle2D textBounds = glyphs.getLogicalBounds();
        double padding = 12;
        double width = textBounds.getWidth() + 2 * padding;
        double height = textBounds.getHeight() + 10;
        Point2D topCenter = this.editorPart.toGraphPoint(new java.awt.Point(visible.x + visible.width / 2, visible.y + 12));
        double x = topCenter.getX() - width / 2 / zoom;
        double y = topCenter.getY();
        g2.setColor(PICK_COLOR);
        g2.fill(new RoundRectangle2D.Double(x, y, width / zoom, height / zoom, height / zoom, height / zoom));
        AffineTransform toGraph = AffineTransform.getTranslateInstance(x + padding / zoom, y + (5 - textBounds.getY()) / zoom);
        toGraph.scale(1 / zoom, 1 / zoom);
        Shape outline = toGraph.createTransformedShape(glyphs.getOutline());
        g2.setColor(Color.WHITE);
        g2.fill(outline);
    }

    private IGraph getGraph()
    {
        return this.editorPart.getGraph();
    }

    private UserLibraryPanel getLibraryPanel()
    {
        return this.graphToolsBar instanceof GraphToolsBar ? ((GraphToolsBar) this.graphToolsBar).getUserLibraryPanel() : null;
    }

    private final IEditorPart editorPart;
    private final IGraphToolsBar graphToolsBar;
    private boolean isPicking;
    /** True from a press made while picking until its click: the gesture goes to no other behavior */
    private boolean isConsumingGesture;
    /** The element a click would add, highlighted, or null */
    private ISelectable hoveredElement;
    private int toldCount = -1;
    private boolean toldPicking;
    private UserLibraryPanel toldPanel;

    @ResourceBundleBean(key = "addtolibrary.hint")
    private String pickHintText;
}
