package com.horstmann.violet.product.diagram.floorplan.building;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.KeyEventDispatcher;
import java.awt.KeyboardFocusManager;
import java.awt.Stroke;
import java.awt.event.HierarchyEvent;
import java.awt.event.KeyEvent;
import java.awt.event.MouseEvent;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import javax.swing.JComponent;
import javax.swing.SwingUtilities;

import com.horstmann.violet.product.diagram.abstracts.IGraph;
import com.horstmann.violet.product.diagram.abstracts.Id;
import com.horstmann.violet.product.diagram.abstracts.edge.IEdge;
import com.horstmann.violet.product.diagram.abstracts.node.INode;
import com.horstmann.violet.workspace.editorpart.IEditorPart;
import com.horstmann.violet.workspace.editorpart.IEditorPartBehaviorManager;
import com.horstmann.violet.workspace.editorpart.behavior.AbstractEditorPartBehavior;
import com.horstmann.violet.workspace.editorpart.behavior.BehaviorUtils;
import com.horstmann.violet.workspace.sidebar.graphtools.GraphTool;
import com.horstmann.violet.workspace.sidebar.graphtools.IGraphToolsBar;
import com.horstmann.violet.workspace.sidebar.graphtools.IGraphToolsBarListener;

/**
 * Draws the elements of a plan placed by two points, with their tool: walls corner after corner (a click at each corner, the
 * walls following each other; a click on the first corner closes the building, a double click, Enter without length or Escape
 * ends), a dimension by a drag or two clicks. While drawing, the length is shown beside the mouse, and typing a
 * length (digits, then Enter) lays the element at exactly that length toward the mouse. The points go to the centimeter,
 * attracted by the ends of the walls, the angles of 15° and the grid (see {@link PlanSnapper}).
 */
public class DrawPlanBehavior extends AbstractEditorPartBehavior implements KeyEventDispatcher
{
    public DrawPlanBehavior(IEditorPart editorPart, IGraphToolsBar graphToolsBar)
    {
        this.editorPart = editorPart;
        this.graphToolsBar = graphToolsBar;
        graphToolsBar.addListener(new IGraphToolsBarListener()
        {
            @Override
            public void toolSelectionChanged(GraphTool selectedTool)
            {
                finish();
            }
        });
        editorPart.getSwingComponent().addHierarchyListener(e -> {
            if ((e.getChangeFlags() & HierarchyEvent.SHOWING_CHANGED) != 0)
            {
                updateKeyListening();
            }
        });
        updateKeyListening();
    }

    private TwoPointNode getPrototype()
    {
        GraphTool tool = this.graphToolsBar.getSelectedTool();
        IGraph graph = getGraph();
        // On the section, a wall is laid by a click, as any element
        boolean isOnSection = tool != null && tool.getNodeOrEdge() instanceof WallNode && graph instanceof IBuilding
                && ((IBuilding) graph).getActiveSheet() instanceof PlanSection;
        return tool != null && tool.getNodeOrEdge() instanceof TwoPointNode && !isOnSection ? (TwoPointNode) tool.getNodeOrEdge() : null;
    }

    @Override
    public void onMousePressed(MouseEvent event)
    {
        this.isGestureConsumed = false;
        if (getPrototype() == null)
        {
            return;
        }
        if (event.getButton() != MouseEvent.BUTTON1)
        {
            finish();
            return;
        }
        if (event.isControlDown())
        {
            return;
        }
        this.isGestureConsumed = true;
        event.consume();
        Point2D point = snap(event);
        this.mouse = point;
        if (this.lastPoint == null)
        {
            this.chainStart = point;
            this.lastPoint = point;
            this.pressPoint = point;
            this.chain.clear();
            repaint();
            return;
        }
        this.pressPoint = null;
        if (event.getClickCount() >= 2 || point.distance(this.lastPoint) < 1)
        {
            finish();
            return;
        }
        addTo(point);
    }

    @Override
    public void onMouseDragged(MouseEvent event)
    {
        if (!this.isGestureConsumed)
        {
            return;
        }
        event.consume();
        this.editorPart.startMoving(Collections.<INode> emptyList(), Collections.<IEdge> emptyList());
        this.mouse = snap(event);
        repaint();
    }

    @Override
    public void onMouseReleased(MouseEvent event)
    {
        if (!this.isGestureConsumed)
        {
            return;
        }
        event.consume();
        if (this.pressPoint != null && this.lastPoint != null)
        {
            Point2D point = snap(event);
            // Dragged from the first point: the element is laid from the press to the release
            if (point.distance(this.pressPoint) * this.editorPart.getZoomFactor() > DRAG_PIXELS)
            {
                addTo(point);
            }
        }
        this.pressPoint = null;
    }

    @Override
    public void onMouseClicked(MouseEvent event)
    {
        if (this.isGestureConsumed)
        {
            event.consume();
        }
    }

    @Override
    public void onMouseMoved(MouseEvent event)
    {
        if (getPrototype() == null)
        {
            return;
        }
        this.mouse = snap(event);
        repaint();
    }

    /**
     * Lays the element from the last point to a point; walls go on from there
     */
    private void addTo(Point2D point)
    {
        if (getRoofs() != null && getPrototype() instanceof WallNode)
        {
            layDormer(point);
            return;
        }
        TwoPointNode newNode = create(this.lastPoint, point);
        if (!addToGraph(newNode))
        {
            return;
        }
        this.typed.setLength(0);
        if (newNode instanceof WallNode)
        {
            this.chain.add((WallNode) newNode);
            if (point.distance(this.chainStart) < 0.5 && this.chain.size() >= 2)
            {
                // Back to the first corner: the building is closed
                turnClosedChainInside();
                finish();
                return;
            }
            this.lastPoint = point;
            repaint();
            return;
        }
        // A dimension: selected, then back to the selection tool
        this.lastPoint = null;
        this.editorPart.getSelectionHandler().setSelectedElement(newNode);
        this.graphToolsBar.reset();
        repaint();
    }

    /**
     * @return the sheet of the roofs if it is shown
     */
    private PlanRoofs getRoofs()
    {
        IGraph graph = getGraph();
        return graph instanceof IBuilding && ((IBuilding) graph).getActiveSheet() instanceof PlanRoofs
                ? (PlanRoofs) ((IBuilding) graph).getActiveSheet()
                : null;
    }

    /**
     * On a roof, a wall is the front of a dormer, which follows from it; one going up the slope is its side: only a corner more
     */
    private void layDormer(Point2D point)
    {
        RoofElementNode dormer = getRoofs().createDormer(this.lastPoint, point);
        if (dormer == null)
        {
            this.typed.setLength(0);
            this.lastPoint = point;
            repaint();
            return;
        }
        finish();
        if (addToGraph(dormer))
        {
            this.editorPart.getSelectionHandler().setSelectedElement(dormer);
            this.graphToolsBar.reset();
            repaint();
        }
    }

    /**
     * Exterior walls are drawn along their outside face, their thickness to the right of the way they were drawn: a building
     * drawn counterclockwise gets its thickness to the left of its walls, so that it is always inside
     */
    private void turnClosedChainInside()
    {
        List<Point2D> points = new ArrayList<Point2D>();
        for (WallNode aWall : this.chain)
        {
            points.add(aWall.getStartOnGraph());
        }
        if (PlanGeometry.getSignedArea(points) >= 0)
        {
            return; // clockwise on the screen: already inside
        }
        List<Object> before = PlanStateEdit.getStates(this.chain);
        for (WallNode aWall : this.chain)
        {
            aWall.setReversed(!aWall.getReversed());
        }
        BehaviorUtils.recordUndoableEdit(this.editorPart, new PlanStateEdit(this.chain, before));
    }

    private TwoPointNode create(Point2D start, Point2D end)
    {
        TwoPointNode newNode = (TwoPointNode) getPrototype().clone();
        newNode.setId(new Id());
        newNode.setGraph(getGraph());
        newNode.setEndsOnGraph(start, end);
        return newNode;
    }

    private boolean addToGraph(INode newNode)
    {
        IEditorPartBehaviorManager behaviorManager = this.editorPart.getBehaviorManager();
        Point2D location = newNode.getLocation();
        behaviorManager.fireBeforeAddingNodeAtPoint(newNode, location);
        try
        {
            if (getGraph().addNode(newNode, location))
            {
                newNode.incrementRevision();
                return true;
            }
            return false;
        }
        finally
        {
            behaviorManager.fireAfterAddingNodeAtPoint(newNode, location);
            repaint();
        }
    }

    /**
     * Ends what is being drawn: what is already laid stays
     */
    void finish()
    {
        boolean wasDrawing = this.lastPoint != null;
        this.lastPoint = null;
        this.chainStart = null;
        this.pressPoint = null;
        this.chain.clear();
        this.typed.setLength(0);
        if (wasDrawing)
        {
            repaint();
        }
    }

    /**
     * Typed lengths while drawing: digits and a comma, Backspace, Enter lays the element, Escape ends
     */
    @Override
    public boolean dispatchKeyEvent(KeyEvent e)
    {
        if (this.lastPoint == null || getPrototype() == null || !isInEditorWindow(e))
        {
            return false;
        }
        if (e.getID() == KeyEvent.KEY_PRESSED)
        {
            int code = e.getKeyCode();
            if (code == KeyEvent.VK_ESCAPE)
            {
                finish();
                e.consume();
                return true;
            }
            if (code == KeyEvent.VK_ENTER)
            {
                Double length = getTypedLength();
                if (length == null)
                {
                    finish();
                }
                else
                {
                    addTo(getPointAtLength(length));
                }
                e.consume();
                return true;
            }
            if (code == KeyEvent.VK_BACK_SPACE && this.typed.length() > 0)
            {
                this.typed.setLength(this.typed.length() - 1);
                repaint();
                e.consume();
                return true;
            }
            return false;
        }
        if (e.getID() == KeyEvent.KEY_TYPED)
        {
            char c = e.getKeyChar();
            if (Character.isDigit(c) || ((c == ',' || c == '.') && this.typed.indexOf(",") < 0))
            {
                this.typed.append(c == '.' ? ',' : c);
                repaint();
                e.consume();
                return true;
            }
            if (c == '\n' || c == '\b' || c == 27)
            {
                e.consume();
                return true;
            }
        }
        return false;
    }

    private boolean isInEditorWindow(KeyEvent e)
    {
        java.awt.Component component = e.getComponent();
        if (component == null)
        {
            return false;
        }
        java.awt.Window window = component instanceof java.awt.Window ? (java.awt.Window) component
                : SwingUtilities.getWindowAncestor(component);
        return window != null && window == SwingUtilities.getWindowAncestor(this.editorPart.getSwingComponent());
    }

    private Double getTypedLength()
    {
        if (this.typed.length() == 0)
        {
            return null;
        }
        try
        {
            double value = Double.parseDouble(this.typed.toString().replace(',', '.'));
            return value >= 1 ? value : null;
        }
        catch (NumberFormatException e)
        {
            return null;
        }
    }

    /**
     * @return the point at a length from the last point, toward the mouse
     */
    private Point2D getPointAtLength(double length)
    {
        Point2D toward = this.mouse == null || this.mouse.distance(this.lastPoint) < 1
                ? new Point2D.Double(this.lastPoint.getX() + 1, this.lastPoint.getY())
                : this.mouse;
        double distance = toward.distance(this.lastPoint);
        double dx = (toward.getX() - this.lastPoint.getX()) / distance;
        double dy = (toward.getY() - this.lastPoint.getY()) / distance;
        return new Point2D.Double(clean(this.lastPoint.getX() + dx * length), clean(this.lastPoint.getY() + dy * length));
    }

    private double clean(double value)
    {
        double rounded = Math.rint(value * 10) / 10;
        return Math.abs(rounded - value) < 1e-6 ? rounded : value;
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
        }
        this.isListeningToKeys = isShowing;
    }

    @Override
    public void onPaint(Graphics2D g2)
    {
        if (getPrototype() == null || this.mouse == null)
        {
            return;
        }
        double zoom = this.editorPart.getZoomFactor();
        Color oldColor = g2.getColor();
        Stroke oldStroke = g2.getStroke();
        if (this.lastPoint != null)
        {
            Point2D end = getDrawnEnd();
            if (end.distance(this.lastPoint) >= 1)
            {
                TwoPointNode preview = create(this.lastPoint, end);
                preview.setGraph(null);
                preview.draw(g2);
            }
            String text = this.typed.length() > 0 ? this.typed + " cm" : PlanDrawing.formatCentimeters(end.distance(this.lastPoint));
            showAlignments(g2, end);
            PlanDrawing.drawLengthPill(g2, text, this.lastPoint, end, PlanDrawing.getVisiblePart(this.editorPart), zoom,
                    this.typed.length() > 0);
        }
        else
        {
            showAlignments(g2, this.mouse);
        }
        // Where the next point goes
        double radius = 4 / zoom;
        g2.setColor(PlanDrawing.VIOLET);
        g2.setStroke(new BasicStroke((float) (1.5 / zoom)));
        g2.draw(new Ellipse2D.Double(this.mouse.getX() - radius, this.mouse.getY() - radius, 2 * radius, 2 * radius));
        g2.setColor(oldColor);
        g2.setStroke(oldStroke);
    }

    /**
     * Shows the walls the next point lines up with
     */
    private void showAlignments(Graphics2D g2, Point2D point)
    {
        double zoom = this.editorPart.getZoomFactor();
        PlanGuides guides = new PlanGuides();
        createSnapper().addGuides(guides, point, this.lastPoint);
        guides.draw(g2, zoom);
    }

    private Point2D snap(MouseEvent event)
    {
        Point2D raw = this.editorPart.toGraphPoint(event.getPoint());
        return createSnapper().snap(raw, this.lastPoint, event.isAltDown());
    }

    private PlanSnapper createSnapper()
    {
        PlanSnapper snapper = new PlanSnapper(getGraph(), this.editorPart.getZoomFactor(), Collections.<INode> emptyList());
        if (getPrototype() instanceof WallNode)
        {
            snapper.setPlacedWall((WallNode) getPrototype(), false);
        }
        else if (getPrototype() instanceof BeamNode)
        {
            snapper.setPlacedFaces(((BeamNode) getPrototype()).getFaceOffsets(), false);
        }
        return snapper;
    }

    private IGraph getGraph()
    {
        return this.editorPart.getGraph();
    }

    /**
     * @return where the element being drawn ends: at the mouse, or at the typed length toward it
     */
    private Point2D getDrawnEnd()
    {
        Double length = getTypedLength();
        return length != null ? getPointAtLength(length) : this.mouse;
    }

    private void repaint()
    {
        Rectangle2D bounds = null;
        if (this.lastPoint != null && this.mouse != null)
        {
            bounds = new Rectangle2D.Double();
            bounds.setFrameFromDiagonal(this.lastPoint, getDrawnEnd());
        }
        this.editorPart.setBoundsBeingDrawn(bounds);
        JComponent component = this.editorPart.getSwingComponent();
        component.invalidate();
        component.repaint();
    }

    private final IEditorPart editorPart;

    private final IGraphToolsBar graphToolsBar;

    /** Where the current chain of walls started */
    private Point2D chainStart;

    /** The last point laid, null while nothing is being drawn */
    private Point2D lastPoint;

    /** The point of a press starting a drawing, to tell a drag from a click */
    private Point2D pressPoint;

    private Point2D mouse;

    private final List<WallNode> chain = new ArrayList<WallNode>();

    private final StringBuilder typed = new StringBuilder();

    private boolean isGestureConsumed;

    private boolean isListeningToKeys;

    private static final double DRAG_PIXELS = 6;
}
