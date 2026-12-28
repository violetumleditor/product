/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.workspace.editorpart.behavior;

import java.util.Collections;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Graphics2D;
import java.awt.Component;
import java.awt.KeyEventDispatcher;
import java.awt.KeyboardFocusManager;
import java.awt.Stroke;
import java.awt.Window;
import java.awt.event.HierarchyEvent;
import java.awt.event.KeyEvent;
import java.awt.event.MouseEvent;
import java.awt.geom.Line2D;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.beans.PropertyChangeEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import javax.swing.JComponent;
import javax.swing.MenuSelectionManager;
import javax.swing.SwingUtilities;
import javax.swing.text.JTextComponent;

import com.horstmann.violet.product.diagram.abstracts.IGraph;
import com.horstmann.violet.product.diagram.abstracts.IMovableLabelElement;
import com.horstmann.violet.product.diagram.abstracts.ISelectable;
import com.horstmann.violet.product.diagram.abstracts.edge.IEdge;
import com.horstmann.violet.product.diagram.abstracts.node.INode;
import com.horstmann.violet.workspace.editorpart.IEditorPart;
import com.horstmann.violet.workspace.editorpart.IEditorPartBehaviorManager;
import com.horstmann.violet.workspace.editorpart.PlainGrid;
import com.horstmann.violet.workspace.sidebar.graphtools.GraphTool;
import com.horstmann.violet.workspace.sidebar.graphtools.IGraphToolsBar;

/**
 * A text of an edge (start, middle or end, or the one of a state transition), the text a node draws outside (a BPMN event or
 * gateway), or a text zone of a shape, can be dragged anywhere with the selection tool. The element keeps its offset from the automatic place of the text,
 * which follows the element: the text follows when the nodes move. It is placed to the pixel (whole graph units): within
 * {@link BehaviorUtils#GRID_ATTRACTION_PIXELS} px (screen) of the grid its top left corner goes on it, and within
 * {@link NodeMagnets#ATTRACTION_PIXELS} px its box aligns on the edges and centers of the nodes and of the other texts (NodeMagnets, drawn in magenta as
 * for a drag of nodes), which win over the grid; Alt: neither. Released near its automatic place, it goes back there (no offset).
 * One drag is one undoable property edit.
 * <p>
 * The text last pressed stays the active one (dashed frame) while its element is selected: the arrow keys move it by one pixel,
 * Shift + an arrow by a grid step, a press of the key until its release being one undoable edit. A press elsewhere, another key
 * or another tool ends it. Its window key dispatcher is registered before the one of MoveSelectedByKeyboardBehavior (built
 * earlier), which so doesn't move the selected node meanwhile.
 * <p>
 * The move cursor shows over a text; while dragging, a dashed violet line ties the text to the point of the element it belongs to.
 * A text is dragged at once where it lies off its node, whether drawn there by default or moved there; pressed where it lies
 * upon its node, the first drag moves the node and the text is dragged once the node is selected (same rule for every node).
 * Comes before DragSelectedBehavior, which doesn't get the drags of a text.
 */
public class MoveLabelBehavior extends AbstractEditorPartBehavior implements KeyEventDispatcher
{

    public MoveLabelBehavior(IEditorPart editorPart, IGraphToolsBar graphToolsBar)
    {
        this.editorPart = editorPart;
        this.graphToolsBar = graphToolsBar;
        JComponent component = editorPart.getSwingComponent();
        component.addHierarchyListener(e -> {
            if ((e.getChangeFlags() & HierarchyEvent.SHOWING_CHANGED) != 0)
            {
                updateKeyListening();
            }
        });
        updateKeyListening();
    }

    @Override
    public void onMouseMoved(MouseEvent event)
    {
        rememberSelection();
        boolean isOverText = isSelectionTool() && findTextElement(getPointOnGraph(event)) != null;
        JComponent component = this.editorPart.getSwingComponent();
        if (isOverText)
        {
            component.setCursor(Cursor.getPredefinedCursor(Cursor.MOVE_CURSOR));
            this.isCursorShown = true;
        }
        else if (this.isCursorShown)
        {
            component.setCursor(Cursor.getDefaultCursor());
            this.isCursorShown = false;
        }
    }

    @Override
    public void onMousePressed(MouseEvent event)
    {
        commitKeyboardMove();
        reset();
        if (event.getButton() == MouseEvent.BUTTON1 && event.getClickCount() == 2 && this.activeElement != null)
        {
            return; // the second press of a double click on the active text (edited in place)
        }
        setActiveText(null, null);
        if (event.getButton() != MouseEvent.BUTTON1 || event.getClickCount() != 1 || !isSelectionTool())
        {
            return;
        }
        Point2D point = getPointOnGraph(event);
        IMovableLabelElement element = findTextElement(point);
        if (element == null || BehaviorUtils.isCursorOnResizePoint(this.editorPart, event)
                || BehaviorUtils.isCursorOnCropPoint(this.editorPart, event))
        {
            return;
        }
        this.element = element;
        this.labelName = element.findLabel(point);
        this.pressPoint = point;
        this.pressScreenPoint = event.getPoint();
        this.originalOffset = element.getLabelOffset(this.labelName);
        setActiveText(element, this.labelName);
    }

    @Override
    public void onMouseDragged(MouseEvent event)
    {
        if (this.element == null)
        {
            return;
        }
        if (!this.isDragging && event.getPoint().distance(this.pressScreenPoint) < DRAG_THRESHOLD)
        {
            event.consume();
            return;
        }
        this.isDragging = true;
        Point2D point = getPointOnGraph(event);
        double dx = point.getX() - this.pressPoint.getX();
        double dy = point.getY() - this.pressPoint.getY();
        // The editor draws the rest of the diagram once, not at each step
        if (this.element instanceof IEdge)
        {
            this.editorPart.startMoving(Collections.<INode> emptyList(),
                    Collections.singletonList((IEdge) this.element));
        }
        else if (this.element instanceof INode)
        {
            this.editorPart.startMoving(
                    Collections.singletonList((INode) this.element), Collections.<IEdge> emptyList());
        }
        this.element.setLabelOffset(this.labelName, getOffset(dx, dy, event.isAltDown()));
        refresh();
        event.consume();
    }

    @Override
    public void onMouseReleased(MouseEvent event)
    {
        if (this.element != null && this.isDragging)
        {
            recordOffsetChange(this.element, this.labelName, this.originalOffset);
        }
        reset();
        refresh();
        rememberSelection();
    }

    /**
     * Tells the change of a text's offset to the undo/redo, auto-save and repainting, which listen to these events
     */
    private void recordOffsetChange(IMovableLabelElement anElement, String aLabelName, Point2D.Double formerOffset)
    {
        Point2D.Double newOffset = anElement.getLabelOffset(aLabelName);
        if (Objects.equals(formerOffset, newOffset))
        {
            return;
        }
        IEditorPartBehaviorManager behaviorManager = this.editorPart.getBehaviorManager();
        PropertyChangeEvent change = new PropertyChangeEvent(anElement, anElement.getLabelOffsetPropertyName(aLabelName),
                formerOffset, newOffset);
        if (anElement instanceof IEdge)
        {
            IEdge edge = (IEdge) anElement;
            behaviorManager.fireBeforeEditingEdge(edge);
            behaviorManager.fireWhileEditingEdge(edge, change);
            behaviorManager.fireAfterEditingEdge(edge);
        }
        if (anElement instanceof INode)
        {
            INode node = (INode) anElement;
            behaviorManager.fireBeforeEditingNode(node);
            behaviorManager.fireWhileEditingNode(node, change);
            behaviorManager.fireAfterEditingNode(node);
        }
    }

    @Override
    public boolean dispatchKeyEvent(KeyEvent event)
    {
        int keyCode = event.getKeyCode();
        if (event.getID() == KeyEvent.KEY_RELEASED)
        {
            if (!isArrowKey(keyCode))
            {
                return false;
            }
            boolean wasMoving = this.keyboardElement != null;
            commitKeyboardMove();
            return wasMoving;
        }
        if (event.getID() != KeyEvent.KEY_PRESSED)
        {
            return false;
        }
        if (!isArrowKey(keyCode))
        {
            if (!isModifierKey(keyCode) && this.activeElement != null)
            {
                // Typing, deleting, a shortcut...: the arrows go back to the selection
                commitKeyboardMove();
                setActiveText(null, null);
                refresh();
            }
            return false;
        }
        if (!isForDiagram(event))
        {
            return false;
        }
        return moveActiveText(keyCode, event.isShiftDown());
    }

    /**
     * Moves the active text as an arrow key does; {@link #commitKeyboardMove()} makes the moves done since the first one undoable.
     *
     * @param keyCode an arrow key code (VK_LEFT, VK_KP_LEFT...)
     * @param isLargeStep true for a grid step (Shift), false for one pixel
     * @return false when there is no active text
     */
    public boolean moveActiveText(int keyCode, boolean isLargeStep)
    {
        if (!isActiveTextValid() || !isArrowKey(keyCode))
        {
            return false;
        }
        if (this.keyboardElement == null)
        {
            this.keyboardElement = this.activeElement;
            this.keyboardLabelName = this.activeLabelName;
            this.keyboardOriginalOffset = this.activeElement.getLabelOffset(this.activeLabelName);
        }
        double stepX = isLargeStep ? getGridStep(this.editorPart.getGrid().getSnappingWidth()) : 1;
        double stepY = isLargeStep ? getGridStep(this.editorPart.getGrid().getSnappingHeight()) : 1;
        double dx = keyCode == KeyEvent.VK_LEFT || keyCode == KeyEvent.VK_KP_LEFT ? -stepX
                : keyCode == KeyEvent.VK_RIGHT || keyCode == KeyEvent.VK_KP_RIGHT ? stepX : 0;
        double dy = keyCode == KeyEvent.VK_UP || keyCode == KeyEvent.VK_KP_UP ? -stepY
                : keyCode == KeyEvent.VK_DOWN || keyCode == KeyEvent.VK_KP_DOWN ? stepY : 0;
        Point2D.Double offset = this.activeElement.getLabelOffset(this.activeLabelName);
        double x = (offset != null ? offset.getX() : 0) + dx;
        double y = (offset != null ? offset.getY() : 0) + dy;
        boolean isHome = Math.abs(x) < EPSILON && Math.abs(y) < EPSILON;
        this.activeElement.setLabelOffset(this.activeLabelName, isHome ? null : new Point2D.Double(x, y));
        refresh();
        Rectangle2D bounds = this.activeElement.getLabelBounds(this.activeLabelName);
        if (bounds != null)
        {
            this.editorPart.ensureVisible(bounds);
        }
        return true;
    }

    /**
     * Records the move of the active text done since the arrow key was pressed as one undoable edit
     */
    public void commitKeyboardMove()
    {
        if (this.keyboardElement == null)
        {
            return;
        }
        IMovableLabelElement movedElement = this.keyboardElement;
        this.keyboardElement = null;
        recordOffsetChange(movedElement, this.keyboardLabelName, this.keyboardOriginalOffset);
        this.keyboardLabelName = null;
        this.keyboardOriginalOffset = null;
    }

    /**
     * @return the element whose text the arrow keys move, or null
     */
    public IMovableLabelElement getActiveElement()
    {
        return isActiveTextValid() ? this.activeElement : null;
    }

    /**
     * @return the name of the text the arrow keys move, or null
     */
    public String getActiveLabelName()
    {
        return isActiveTextValid() ? this.activeLabelName : null;
    }

    /**
     * The active text stays so while its element is selected, the selection tool chosen, and the text not empty
     */
    private boolean isActiveTextValid()
    {
        return this.activeElement != null && isSelectionTool()
                && this.editorPart.getSelectionHandler().getSelectedElements().contains(this.activeElement)
                && this.activeElement.getLabelBounds(this.activeLabelName) != null;
    }

    private void setActiveText(IMovableLabelElement anElement, String aLabelName)
    {
        this.activeElement = anElement;
        this.activeLabelName = aLabelName;
    }

    /**
     * Arrows without Ctrl, Alt nor Meta, pressed in this diagram's window, outside of text fields and open menus
     */
    private boolean isForDiagram(KeyEvent event)
    {
        if (event.isControlDown() || event.isAltDown() || event.isMetaDown() || event.isAltGraphDown())
        {
            return false;
        }
        Component component = event.getComponent();
        if (component == null || component instanceof JTextComponent)
        {
            return false;
        }
        if (MenuSelectionManager.defaultManager().getSelectedPath().length > 0)
        {
            return false;
        }
        Window window = component instanceof Window ? (Window) component : SwingUtilities.getWindowAncestor(component);
        return window != null && window == SwingUtilities.getWindowAncestor(this.editorPart.getSwingComponent());
    }

    private boolean isArrowKey(int keyCode)
    {
        return keyCode == KeyEvent.VK_LEFT || keyCode == KeyEvent.VK_RIGHT || keyCode == KeyEvent.VK_UP || keyCode == KeyEvent.VK_DOWN
                || keyCode == KeyEvent.VK_KP_LEFT || keyCode == KeyEvent.VK_KP_RIGHT || keyCode == KeyEvent.VK_KP_UP
                || keyCode == KeyEvent.VK_KP_DOWN;
    }

    private boolean isModifierKey(int keyCode)
    {
        return keyCode == KeyEvent.VK_SHIFT || keyCode == KeyEvent.VK_CONTROL || keyCode == KeyEvent.VK_ALT
                || keyCode == KeyEvent.VK_META || keyCode == KeyEvent.VK_ALT_GRAPH || keyCode == KeyEvent.VK_UNDEFINED;
    }

    private double getGridStep(double snapping)
    {
        return snapping > 0 ? snapping : PlainGrid.DEFAULT_GRID_SIZE;
    }

    private void updateKeyListening()
    {
        boolean isShowing = this.editorPart.getSwingComponent().isShowing();
        if (isShowing == this.isListeningToKeys)
        {
            return;
        }
        KeyboardFocusManager focusManager = KeyboardFocusManager.getCurrentKeyboardFocusManager();
        if (isShowing)
        {
            focusManager.addKeyEventDispatcher(this);
        }
        else
        {
            focusManager.removeKeyEventDispatcher(this);
            commitKeyboardMove();
        }
        this.isListeningToKeys = isShowing;
    }

    @Override
    public void onPaint(Graphics2D g2)
    {
        IMovableLabelElement shown = this.element != null && this.isDragging ? this.element : getActiveElement();
        String shownLabel = shown == this.element && this.isDragging ? this.labelName : this.activeLabelName;
        if (shown == null)
        {
            return;
        }
        if (this.isDragging && this.magnetResult != null)
        {
            this.magnetResult.draw(g2, this.editorPart.getZoomFactor());
        }
        Rectangle2D bounds = shown.getLabelBounds(shownLabel);
        if (bounds == null)
        {
            return;
        }
        Point2D anchor = shown.getLabelAnchor(shownLabel);
        Point2D closest = new Point2D.Double(Math.max(bounds.getMinX(), Math.min(anchor.getX(), bounds.getMaxX())),
                Math.max(bounds.getMinY(), Math.min(anchor.getY(), bounds.getMaxY())));
        Color oldColor = g2.getColor();
        Stroke oldStroke = g2.getStroke();
        double zoom = this.editorPart.getZoomFactor();
        g2.setColor(TIE_COLOR);
        g2.setStroke(new BasicStroke((float) (1 / zoom), BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10,
                new float[] { (float) (4 / zoom), (float) (3 / zoom) }, 0));
        g2.draw(new Line2D.Double(anchor, closest));
        g2.draw(bounds);
        g2.setStroke(oldStroke);
        g2.setColor(oldColor);
    }

    /**
     * @param dx move of the mouse since the press, on the graph
     * @param dy idem
     * @param isFree true to place the text exactly at the mouse (Alt): neither magnet nor grid
     * @return the offset of the text from its automatic place, or null near that place
     */
    private Point2D.Double getOffset(double dx, double dy, boolean isFree)
    {
        this.magnetResult = null;
        Rectangle2D defaultBounds = this.element.getDefaultLabelBounds(this.labelName);
        double zoom = this.editorPart.getZoomFactor();
        double ox = this.originalOffset != null ? this.originalOffset.getX() : 0;
        double oy = this.originalOffset != null ? this.originalOffset.getY() : 0;
        if (defaultBounds == null || Math.hypot(ox + dx, oy + dy) < BACK_HOME_PIXELS / zoom)
        {
            return null;
        }
        // Top left corner of the text where the mouse takes it, to the pixel (whole graph units)
        double x = Math.round(defaultBounds.getX() + ox + dx);
        double y = Math.round(defaultBounds.getY() + oy + dy);
        if (!isFree)
        {
            if (this.magnets == null)
            {
                this.magnets = new NodeMagnets(getGraph(), new Rectangle2D.Double(defaultBounds.getX() + ox,
                        defaultBounds.getY() + oy, defaultBounds.getWidth(), defaultBounds.getHeight()), getOtherTexts());
            }
            NodeMagnets.Result result = this.magnets.find(dx, dy, NodeMagnets.ATTRACTION_PIXELS / zoom);
            Point2D attracted = BehaviorUtils.attractToGrid(getGraph(), new Point2D.Double(x, y), zoom);
            x = result.getCorrectionX() != null ? defaultBounds.getX() + ox + dx + result.getCorrectionX() : attracted.getX();
            y = result.getCorrectionY() != null ? defaultBounds.getY() + oy + dy + result.getCorrectionY() : attracted.getY();
            this.magnetResult = result.isEmpty() ? null : result;
        }
        double offsetX = x - defaultBounds.getX();
        double offsetY = y - defaultBounds.getY();
        if (Math.abs(offsetX) < EPSILON && Math.abs(offsetY) < EPSILON)
        {
            this.magnetResult = null;
            return null;
        }
        return new Point2D.Double(offsetX, offsetY);
    }

    /**
     * @return the bounds of the movable texts of the diagram but the dragged one, which attract it as the nodes do
     */
    private List<Rectangle2D> getOtherTexts()
    {
        List<IMovableLabelElement> elements = new ArrayList<IMovableLabelElement>();
        for (IEdge anEdge : getGraph().getAllEdges())
        {
            if (anEdge instanceof IMovableLabelElement)
            {
                elements.add((IMovableLabelElement) anEdge);
            }
        }
        for (INode aNode : getGraph().getAllNodes())
        {
            if (aNode instanceof IMovableLabelElement)
            {
                elements.add((IMovableLabelElement) aNode);
            }
        }
        List<Rectangle2D> texts = new ArrayList<Rectangle2D>();
        for (IMovableLabelElement anElement : elements)
        {
            for (String aName : anElement.getLabelNames())
            {
                Rectangle2D bounds = anElement == this.element && aName.equals(this.labelName) ? null : anElement.getLabelBounds(aName);
                if (bounds != null && !bounds.isEmpty())
                {
                    texts.add(bounds);
                }
            }
        }
        return texts;
    }

    /**
     * @return the element whose text is under the point, or null
     */
    private IMovableLabelElement findTextElement(Point2D point)
    {
        // The element a click selects (an edge first), if its text is there
        Object found = getGraph().findEdge(point);
        if (found == null)
        {
            found = getGraph().findNode(point);
        }
        if (!(found instanceof IMovableLabelElement))
        {
            return null;
        }
        IMovableLabelElement element = (IMovableLabelElement) found;
        if (element.findLabel(point) == null)
        {
            return null;
        }
        if (found instanceof INode && ((INode) found).contains(point) && !this.selectionBeforePress.contains(found))
        {
            // Pressed upon the node itself, whatever text lies there: a first drag moves the node, as anywhere else on it
            return null;
        }
        return element;
    }

    /**
     * Keeps the selection as it is before a press: the selection behaviors, which come first, change it on the press
     */
    private void rememberSelection()
    {
        this.selectionBeforePress = new ArrayList<ISelectable>(this.editorPart.getSelectionHandler().getSelectedElements());
    }

    private void reset()
    {
        this.element = null;
        this.labelName = null;
        this.pressPoint = null;
        this.pressScreenPoint = null;
        this.originalOffset = null;
        this.isDragging = false;
        this.magnets = null;
        this.magnetResult = null;
    }

    private void refresh()
    {
        JComponent component = this.editorPart.getSwingComponent();
        component.invalidate();
        component.repaint();
    }

    private Point2D getPointOnGraph(MouseEvent event)
    {
        return this.editorPart.toGraphPoint(event.getPoint());
    }

    private boolean isSelectionTool()
    {
        return this.graphToolsBar == null || GraphTool.SELECTION_TOOL.equals(this.graphToolsBar.getSelectedTool());
    }

    private IGraph getGraph()
    {
        return this.editorPart.getGraph();
    }

    private final IEditorPart editorPart;

    private final IGraphToolsBar graphToolsBar;

    /** The element whose text is pressed, or null */
    private IMovableLabelElement element;

    /** Which text */
    private String labelName;

    private Point2D pressPoint;

    private java.awt.Point pressScreenPoint;

    private Point2D.Double originalOffset;

    private boolean isDragging;

    /** Magnets of the current drag, made at its first step */
    private NodeMagnets magnets;

    /** What they found at the last step, drawn until the release, or null */
    private NodeMagnets.Result magnetResult;

    /** The text last pressed, which the arrow keys move while its element is selected, or null */
    private IMovableLabelElement activeElement;

    private String activeLabelName;

    /** The text moved by the arrow key held, until its release, or null */
    private IMovableLabelElement keyboardElement;

    private String keyboardLabelName;

    private Point2D.Double keyboardOriginalOffset;

    private boolean isListeningToKeys;

    /** The selection after the last release or mouse move, so before a press */
    private List<ISelectable> selectionBeforePress = new ArrayList<ISelectable>();

    /** True if this behavior set the move cursor */
    private boolean isCursorShown;

    /** Distance on screen before a press on a text becomes a drag (a click selects, a double click edits) */
    private static final double DRAG_THRESHOLD = 3;

    /** Distance on screen from its automatic place under which a released text goes back there */
    private static final double BACK_HOME_PIXELS = 10;

    /** Offsets closer than this to zero are the automatic place */
    private static final double EPSILON = 1e-6;

    private static final Color TIE_COLOR = new Color(179, 102, 179);

}
