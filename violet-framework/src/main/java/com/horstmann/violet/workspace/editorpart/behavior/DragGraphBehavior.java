/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.workspace.editorpart.behavior;

import java.awt.Component;
import java.awt.Cursor;
import java.awt.KeyEventDispatcher;
import java.awt.KeyboardFocusManager;
import java.awt.Point;
import java.awt.event.HierarchyEvent;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Point2D;
import java.util.ArrayDeque;
import java.util.Collections;
import java.util.Deque;

import javax.swing.JScrollBar;
import javax.swing.JScrollPane;
import javax.swing.Timer;

import com.horstmann.violet.framework.injection.bean.ManiocFramework.BeanInjector;
import com.horstmann.violet.framework.injection.bean.ManiocFramework.InjectedBean;
import com.horstmann.violet.framework.swingextension.HandCursors;
import com.horstmann.violet.framework.userpreferences.LaunchingPreferences;
import com.horstmann.violet.framework.util.KeyModifierUtil;
import com.horstmann.violet.product.diagram.abstracts.IGraph;
import com.horstmann.violet.product.diagram.abstracts.edge.IEdge;
import com.horstmann.violet.product.diagram.abstracts.node.INode;
import com.horstmann.violet.product.diagram.common.ContainerNode;
import com.horstmann.violet.workspace.Workspace;
import com.horstmann.violet.workspace.editorpart.IEditorPart;
import com.horstmann.violet.workspace.sidebar.graphtools.GraphTool;
import com.horstmann.violet.workspace.sidebar.graphtools.IGraphToolsBarListener;

/**
 * Moves the view of the diagram by holding it on an empty spot: double tap (or double click) and drag without lifting the second
 * tap, with the selection tool, so that a plain drag still draws the lasso. Ctrl + drag does it at once, whatever the tool, on
 * an empty spot or on a grouping area (a background): the whole gesture is then consumed, so the area is neither selected nor
 * moved, and the selection stays. As soon as Ctrl is pressed with the mouse over such a spot, the cursor is an open hand. The same with the finger (the web page gives it as a mouse) and the mouse.
 * <p>
 * On a touch screen (web page on a tablet or a phone, launch argument <code>-touchScreen</code>), there is no lasso: a plain drag
 * on an empty spot with the selection tool moves the view, as the finger does in any other application. So it does with the mouse on a
 * diagram that asks for it ({@link IGraph#isViewMovedByDrag()}).
 * <p>
 * With the navigation tool, a plain drag moves the view wherever it starts, even on an element: its gestures are consumed, so the
 * elements and the selection stay as they are. The cursor is then an open hand until the diagram is held.
 * <p>
 * While the diagram is held, the mouse cursor is a closed hand (a touch screen shows none). Once released on a touch screen,
 * the view keeps going for a while (inertia); with a mouse, it stops at once. A double tap without moving still shows the node choice of AddNodeByTapBehavior. Comes
 * before AddNodeByTapBehavior in the behaviors, as that one consumes the second press, made on its "+".
 */
public class DragGraphBehavior extends AbstractEditorPartBehavior
{

    public DragGraphBehavior(Workspace workspace)
    {
        BeanInjector.getInjector().inject(this);
        this.workspace = workspace;
        this.editorPart = workspace.getEditorPart();
        workspace.getSideBar().getGraphToolsBar().addListener(new IGraphToolsBarListener()
        {
            @Override
            public void toolSelectionChanged(GraphTool selectedTool)
            {
                onToolChanged(selectedTool);
            }
        });
        Component diagram = this.editorPart.getSwingComponent();
        diagram.addHierarchyListener(e -> {
            if ((e.getChangeFlags() & HierarchyEvent.SHOWING_CHANGED) != 0)
            {
                updateKeyListening();
            }
        });
        diagram.addMouseListener(new MouseAdapter()
        {
            @Override
            public void mouseEntered(MouseEvent event)
            {
                lastMouseEvent = event;
                updateCtrlHand(KeyModifierUtil.isCtrl(event));
            }

            @Override
            public void mouseExited(MouseEvent event)
            {
                lastMouseEvent = null;
                updateCtrlHand(false);
            }
        });
        updateKeyListening();
    }

    private void onToolChanged(GraphTool selectedTool)
    {
        updateCtrlHand(false);
        boolean isNavigationTool = GraphTool.NAVIGATION_TOOL.equals(selectedTool);
        if (!isNavigationTool && !this.isOpenHandShown)
        {
            return;
        }
        getInertiaTimer().stop();
        release();
        this.isOpenHandShown = isNavigationTool;
        this.editorPart.getSwingComponent().setCursor(isNavigationTool ? this.handCursors.getOpenHand() : Cursor.getDefaultCursor());
    }

    @Override
    public void onMousePressed(MouseEvent event)
    {
        getInertiaTimer().stop();
        release();
        this.isButtonDown = true;
        this.lastMouseEvent = event;
        updateCtrlHand(false);
        this.isGestureConsumed = false;
        if (event.getButton() != MouseEvent.BUTTON1)
        {
            return;
        }
        if (isNavigationTool())
        {
            this.isGestureConsumed = true;
            event.consume();
            hold(event);
            return;
        }
        boolean isCtrl = KeyModifierUtil.isCtrl(event);
        boolean isDoubleTap = event.getClickCount() == 2 && isSelectionTool();
        boolean isPlainDrag = (this.launchingPreferences.isTouchScreen() || this.editorPart.getGraph().isViewMovedByDrag())
                && event.getClickCount() == 1 && isSelectionTool();
        if (!isCtrl && !isDoubleTap && !isPlainDrag)
        {
            return;
        }
        if (isCtrl)
        {
            if (!isOnEmptySpotOrArea(event))
            {
                return;
            }
            // Nothing of it goes to the next behaviors: the area under the mouse is neither selected nor moved
            this.isGestureConsumed = true;
            event.consume();
            hold(event);
            return;
        }
        if (BehaviorUtils.isCursorOnResizePoint(this.editorPart, event))
        {
            return;
        }
        Point2D mousePointOnGraph = this.editorPart.toGraphPoint(event.getPoint());
        IGraph graph = this.editorPart.getGraph();
        if (graph.findNode(mousePointOnGraph) != null || graph.findEdge(mousePointOnGraph) != null)
        {
            return;
        }
        hold(event);
    }

    /**
     * @return true if Ctrl + drag moves the view from this point: an empty spot or a grouping area (only drawn as a background),
     *         neither a resize handle, another node nor an edge
     */
    private boolean isOnEmptySpotOrArea(MouseEvent event)
    {
        if (BehaviorUtils.isCursorOnResizePoint(this.editorPart, event))
        {
            return false;
        }
        Point2D mousePointOnGraph = this.editorPart.toGraphPoint(event.getPoint());
        IGraph graph = this.editorPart.getGraph();
        INode node = graph.findNode(mousePointOnGraph);
        if (node != null && !(node instanceof ContainerNode))
        {
            return false;
        }
        return graph.findEdge(mousePointOnGraph) == null;
    }

    /**
     * Shows the open hand while Ctrl is down with the mouse over a spot where Ctrl + drag moves the view, without waiting for the
     * mouse to move; puts the former cursor back otherwise
     */
    private void updateCtrlHand(boolean isCtrlDown)
    {
        boolean isShown = isCtrlDown && this.lastMouseEvent != null && !this.isButtonDown && this.pressPoint == null
                && !isNavigationTool() && isOnEmptySpotOrArea(this.lastMouseEvent);
        if (isShown == this.isCtrlHandShown)
        {
            return;
        }
        Component diagram = this.editorPart.getSwingComponent();
        if (isShown)
        {
            this.cursorBeforeCtrlHand = diagram.getCursor();
            diagram.setCursor(this.handCursors.getOpenHand());
        }
        else
        {
            diagram.setCursor(this.cursorBeforeCtrlHand != null ? this.cursorBeforeCtrlHand : Cursor.getDefaultCursor());
            this.cursorBeforeCtrlHand = null;
        }
        this.isCtrlHandShown = isShown;
    }

    /**
     * Listens to the Ctrl key only while the diagram is showing
     */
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
            focusManager.addKeyEventDispatcher(getCtrlKeyDispatcher());
        }
        else
        {
            focusManager.removeKeyEventDispatcher(getCtrlKeyDispatcher());
            updateCtrlHand(false);
        }
        this.isListeningToKeys = isShowing;
    }

    /**
     * Shows or hides the open hand as soon as Ctrl is pressed or released, even if the mouse doesn't move
     */
    private KeyEventDispatcher getCtrlKeyDispatcher()
    {
        if (this.ctrlKeyDispatcher == null)
        {
            this.ctrlKeyDispatcher = event -> {
                if (event.getKeyCode() == KeyEvent.VK_CONTROL && event.getID() != KeyEvent.KEY_TYPED)
                {
                    updateCtrlHand(event.getID() == KeyEvent.KEY_PRESSED);
                }
                return false; // the key goes on as usual
            };
        }
        return this.ctrlKeyDispatcher;
    }

    /**
     * Moves the view for the rest of a gesture another behavior took first, the element pressed being none that moves
     */
    public void takeOver(MouseEvent event)
    {
        this.isGestureConsumed = true;
        hold(event);
    }

    private void hold(MouseEvent event)
    {
        JScrollPane scrollPane = getScrollPane();
        this.pressPoint = event.getLocationOnScreen();
        this.pressScrollPosition = new Point(scrollPane.getHorizontalScrollBar().getValue(), scrollPane.getVerticalScrollBar().getValue());
        // On the diagram itself: its own cursor (set by the resize behaviors...) hides the one of the scroll pane
        Component diagram = this.editorPart.getSwingComponent();
        this.initialCursor = diagram.getCursor();
        diagram.setCursor(this.handCursors.getClosedHand());
        getSamples().clear();
        addSample(event);
    }

    @Override
    public void onMouseMoved(MouseEvent event)
    {
        this.lastMouseEvent = event;
        this.isButtonDown = false;
        if (!isNavigationTool())
        {
            updateCtrlHand(KeyModifierUtil.isCtrl(event));
            if (this.isCtrlHandShown)
            {
                // So that the next behaviors leave the open hand, and highlight nothing: Ctrl + drag won't select it
                event.consume();
            }
            return;
        }
        // So that the next behaviors leave the cursor as it is, whatever is selected
        event.consume();
        Component diagram = this.editorPart.getSwingComponent();
        if (this.pressPoint == null && diagram.getCursor() != this.handCursors.getOpenHand())
        {
            diagram.setCursor(this.handCursors.getOpenHand());
        }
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
    public void onMouseDragged(MouseEvent event)
    {
        if (this.isGestureConsumed)
        {
            event.consume();
        }
        if (this.pressPoint == null)
        {
            return;
        }
        // Nothing changes in the graph: the editor keeps its drawing and only draws what comes into view
        this.editorPart.startMoving(Collections.<INode> emptyList(), Collections.<IEdge> emptyList());
        // On screen: the view moves under the finger, so the point stays still in the editor's coordinates
        Point point = event.getLocationOnScreen();
        JScrollPane scrollPane = getScrollPane();
        scrollPane.getHorizontalScrollBar().setValue(this.pressScrollPosition.x - (point.x - this.pressPoint.x));
        scrollPane.getVerticalScrollBar().setValue(this.pressScrollPosition.y - (point.y - this.pressPoint.y));
        addSample(event);
    }

    @Override
    public void onMouseReleased(MouseEvent event)
    {
        if (this.isGestureConsumed)
        {
            event.consume();
        }
        if (this.pressPoint != null)
        {
            startInertia(event);
            release();
        }
        this.isButtonDown = false;
        this.lastMouseEvent = event;
        updateCtrlHand(KeyModifierUtil.isCtrl(event));
    }

    /**
     * Lets the diagram go: former cursor back
     */
    private void release()
    {
        if (this.pressPoint == null)
        {
            return;
        }
        this.editorPart.getSwingComponent().setCursor(this.initialCursor);
        this.pressPoint = null;
        this.initialCursor = null;
    }

    /**
     * Lets the diagram go at once, without inertia, whatever the mouse does next (another gesture takes over)
     */
    public void cancel()
    {
        getInertiaTimer().stop();
        release();
    }

    /**
     * @return true while the diagram is held
     */
    public boolean isHoldingDiagram()
    {
        return this.pressPoint != null;
    }

    private boolean isNavigationTool()
    {
        return GraphTool.NAVIGATION_TOOL.equals(this.workspace.getSideBar().getGraphToolsBar().getSelectedTool());
    }

    private boolean isSelectionTool()
    {
        return GraphTool.SELECTION_TOOL.equals(this.workspace.getSideBar().getGraphToolsBar().getSelectedTool());
    }

    private JScrollPane getScrollPane()
    {
        return this.workspace.getAWTComponent().getScrollableEditorPart();
    }

    /**
     * Keeps the positions of the last 100 ms, to know the speed of the finger when it leaves the screen
     */
    private void addSample(MouseEvent event)
    {
        Deque<long[]> samples = getSamples();
        Point point = event.getLocationOnScreen();
        samples.addLast(new long[] { event.getWhen(), point.x, point.y });
        while (samples.size() > 2 && event.getWhen() - samples.getFirst()[0] > SAMPLE_DURATION)
        {
            samples.removeFirst();
        }
    }

    private void startInertia(MouseEvent event)
    {
        if (!this.launchingPreferences.isTouchScreen())
        {
            return; // with a mouse, the view stops where it is released: going on would only look slow
        }
        Deque<long[]> samples = getSamples();
        if (samples.size() < 2 || event.getWhen() - samples.getLast()[0] > INERTIA_MAX_PAUSE)
        {
            return; // the finger stopped before leaving the screen
        }
        long[] first = samples.getFirst();
        long[] last = samples.getLast();
        long duration = last[0] - first[0];
        if (duration <= 0)
        {
            return;
        }
        double velocityX = -(double) (last[1] - first[1]) / duration;
        double velocityY = -(double) (last[2] - first[2]) / duration;
        double speed = Math.hypot(velocityX, velocityY);
        if (speed < MIN_VELOCITY)
        {
            return;
        }
        if (speed > MAX_VELOCITY)
        {
            velocityX = velocityX * MAX_VELOCITY / speed;
            velocityY = velocityY * MAX_VELOCITY / speed;
        }
        JScrollPane scrollPane = getScrollPane();
        this.inertiaVelocityX = velocityX;
        this.inertiaVelocityY = velocityY;
        this.inertiaX = scrollPane.getHorizontalScrollBar().getValue();
        this.inertiaY = scrollPane.getVerticalScrollBar().getValue();
        this.inertiaLastTime = System.nanoTime();
        getInertiaTimer().start();
    }

    private void onInertiaTick()
    {
        long now = System.nanoTime();
        double elapsed = Math.min(MAX_TICK, (now - this.inertiaLastTime) / 1e6);
        this.inertiaLastTime = now;
        double slowDown = Math.exp(-elapsed / INERTIA_TIME_CONSTANT);
        this.inertiaVelocityX *= slowDown;
        this.inertiaVelocityY *= slowDown;
        this.inertiaX += this.inertiaVelocityX * elapsed;
        this.inertiaY += this.inertiaVelocityY * elapsed;
        JScrollPane scrollPane = getScrollPane();
        boolean isMoving = moveScrollBar(scrollPane.getHorizontalScrollBar(), this.inertiaX);
        isMoving |= moveScrollBar(scrollPane.getVerticalScrollBar(), this.inertiaY);
        if (!isMoving || Math.hypot(this.inertiaVelocityX, this.inertiaVelocityY) < MIN_VELOCITY)
        {
            getInertiaTimer().stop();
        }
    }

    /**
     * @return false once the scroll bar is at an end it can't go beyond
     */
    private boolean moveScrollBar(JScrollBar scrollBar, double value)
    {
        int newValue = (int) Math.round(value);
        int max = scrollBar.getMaximum() - scrollBar.getVisibleAmount();
        scrollBar.setValue(newValue);
        return newValue > scrollBar.getMinimum() && newValue < max;
    }

    private Timer getInertiaTimer()
    {
        if (this.inertiaTimer == null)
        {
            this.inertiaTimer = new Timer(INERTIA_TICK, e -> onInertiaTick());
        }
        return this.inertiaTimer;
    }

    private Deque<long[]> getSamples()
    {
        if (this.samples == null)
        {
            this.samples = new ArrayDeque<long[]>();
        }
        return this.samples;
    }

    /** Positions kept to measure the speed of the finger, in ms */
    private static final long SAMPLE_DURATION = 100;

    /** Pause before release, in ms, after which the view doesn't keep going */
    private static final long INERTIA_MAX_PAUSE = 80;

    /** Speeds in pixels per ms */
    private static final double MIN_VELOCITY = 0.05;
    private static final double MAX_VELOCITY = 5;

    /** Slowing down of the inertia, in ms (the speed is divided by e every 325 ms, as on phones) */
    private static final double INERTIA_TIME_CONSTANT = 325;

    private static final int INERTIA_TICK = 15;
    private static final double MAX_TICK = 50;

    private final Workspace workspace;

    private final IEditorPart editorPart;

    @InjectedBean
    private LaunchingPreferences launchingPreferences;

    private Timer inertiaTimer;

    private Deque<long[]> samples;

    /** Where the press holding the diagram was, on screen, or null if the diagram isn't held */
    private Point pressPoint;

    private Point pressScrollPosition;

    private final HandCursors handCursors = new HandCursors();

    private boolean isOpenHandShown;

    /** True if the last press was made with the navigation tool: nothing of it goes to the next behaviors */
    private boolean isGestureConsumed;

    private Cursor initialCursor;

    /** Last mouse event over the diagram, or null once the mouse has left it */
    private MouseEvent lastMouseEvent;

    private boolean isButtonDown;

    /** True while the open hand is shown because Ctrl is down over a spot where Ctrl + drag moves the view */
    private boolean isCtrlHandShown;

    private Cursor cursorBeforeCtrlHand;

    private boolean isListeningToKeys;

    private KeyEventDispatcher ctrlKeyDispatcher;

    private double inertiaVelocityX;

    private double inertiaVelocityY;

    private double inertiaX;

    private double inertiaY;

    private long inertiaLastTime;

}
