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
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.Stroke;
import java.awt.geom.Line2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.event.ComponentListener;
import java.awt.event.ComponentEvent;
import java.awt.event.ComponentAdapter;
import java.awt.Container;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.Toolkit;
import java.awt.event.ActionEvent;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.AffineTransform;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.beans.IntrospectionException;
import java.beans.Introspector;
import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import java.beans.PropertyDescriptor;
import java.util.Objects;

import javax.swing.AbstractAction;
import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.text.JTextComponent;
import javax.swing.undo.UndoManager;

import com.horstmann.violet.framework.injection.bean.ManiocFramework.BeanInjector;
import com.horstmann.violet.framework.injection.bean.ManiocFramework.InjectedBean;
import com.horstmann.violet.framework.userpreferences.LaunchingPreferences;
import com.horstmann.violet.framework.propertyeditor.customeditor.MultiLineStringEditor;
import com.horstmann.violet.framework.propertyeditor.customeditor.ZoomedTextBox;
import com.horstmann.violet.product.diagram.abstracts.IColorable;
import com.horstmann.violet.product.diagram.abstracts.IGraph;
import com.horstmann.violet.product.diagram.abstracts.IMovableLabelElement;
import com.horstmann.violet.product.diagram.abstracts.ISelectable;
import com.horstmann.violet.product.diagram.abstracts.edge.IEdge;
import com.horstmann.violet.product.diagram.abstracts.node.IMovableLabelNode;
import com.horstmann.violet.product.diagram.abstracts.node.INode;
import com.horstmann.violet.product.diagram.abstracts.property.MultiLineString;
import com.horstmann.violet.product.diagram.common.LineNode;
import com.horstmann.violet.workspace.editorpart.IEditorPart;
import com.horstmann.violet.workspace.editorpart.IEditorPartBehaviorManager;
import com.horstmann.violet.workspace.sidebar.colortools.ColorChoice;
import com.horstmann.violet.workspace.sidebar.graphtools.GraphTool;
import com.horstmann.violet.workspace.sidebar.graphtools.IGraphToolsBar;

/**
 * A double click on a text of the diagram edits it in place: a text box opens on it, holding the current text, with a caret that
 * can be moved anywhere. The text under the mouse (the start, middle or end text of an edge, the name of a class, its attributes
 * or its methods, the text of a note...) is typed in the rich text pane of the properties dialog, its toolbar floating above the
 * element, so its formatting is kept and can be changed.
 * <p>
 * The box is transparent and shows the text where and as the diagram draws it, at any zoom (ZoomedTextBox); the diagram doesn't
 * draw this text meanwhile. It is placed again when the text, so the element, changes, and when the diagram is zoomed.
 * <p>
 * The diagram shows the text as it is typed. Enter starts a new line; a click elsewhere on the diagram, a tool change or Ctrl+Enter
 * validates, as one undoable edit; Escape restores the former text. Ctrl+Z / Ctrl+Y undo and redo the typing in the box, not the
 * diagram. A double click elsewhere (no text under the mouse) still opens the properties dialog (EditSelectedBehavior, which comes
 * after this behavior: the double click is consumed when a text is edited).
 */
public class EditTextInPlaceBehavior extends AbstractEditorPartBehavior
{

    public EditTextInPlaceBehavior(IEditorPart editorPart, IGraphToolsBar graphToolsBar)
    {
        BeanInjector.getInjector().inject(this);
        this.editorPart = editorPart;
        this.graphToolsBar = graphToolsBar;
        // No mouse exit event for the behaviors: listen to the component itself
        editorPart.getSwingComponent().addMouseListener(new MouseAdapter()
        {
            @Override
            public void mouseExited(MouseEvent event)
            {
                setHoveredText(null);
            }
        });
    }

    @Override
    public void onMouseClicked(MouseEvent event)
    {
        if (event.getClickCount() != 2 || event.getButton() != MouseEvent.BUTTON1 || !isSelectionTool())
        {
            return;
        }
        Point2D point = this.editorPart.toGraphPoint(event.getPoint());
        if (startEditing(point))
        {
            event.consume();
        }
    }

    @Override
    public void onMousePressed(MouseEvent event)
    {
        setHoveredText(null);
        commit();
    }

    @Override
    public void onToolSelected(GraphTool selectedTool)
    {
        setHoveredText(null);
        commit();
    }

    @Override
    public void beforeRemovingSelectedElements()
    {
        commit();
    }

    @Override
    public void onMouseMoved(MouseEvent event)
    {
        // A behavior before this one consumes the move over its own handle (an amber handle upon the text, a pin...): a double
        // click there wouldn't edit the text, so its frame isn't shown
        setHoveredText(event.isConsumed() ? null : findHoveredText(event));
    }

    @Override
    public void onMouseDragged(MouseEvent event)
    {
        setHoveredText(null);
    }

    @Override
    public void onPaint(Graphics2D g2)
    {
        if (this.hoveredText == null || isEditing())
        {
            return;
        }
        double zoom = this.editorPart.getZoomFactor();
        Shape frame = getHoveredTextFrame();
        Color oldColor = g2.getColor();
        Stroke oldStroke = g2.getStroke();
        Object oldAntialiasing = g2.getRenderingHint(RenderingHints.KEY_ANTIALIASING);
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setColor(HOVER_FRAME_COLOR);
        // Thin and dashed on screen, whatever the zoom
        g2.setStroke(new BasicStroke((float) (1 / zoom), BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND, 10,
                new float[] { (float) (3 / zoom), (float) (3 / zoom) }, 0));
        g2.draw(frame);
        Line2D tie = getHoveredTextTie();
        if (tie != null)
        {
            g2.draw(tie);
        }
        g2.setStroke(oldStroke);
        g2.setColor(oldColor);
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, oldAntialiasing);
    }

    /**
     * Opens the text box on the text at the given point, if there is one
     *
     * @param point on the graph (unzoomed)
     * @return true if a text is being edited
     */
    public boolean startEditing(Point2D point)
    {
        commit();
        setHoveredText(null);
        TextTarget target = findText(point, false);
        if (target == null)
        {
            return false;
        }
        startEditingText(target.element, target.property, target.text);
        return true;
    }

    // ------------------------------------------------------------------
    // Hovered text
    // ------------------------------------------------------------------

    /**
     * @return on the graph, the dashed frame shown around the text under the mouse (the size of the box a double click would
     *         open), or null
     */
    public Shape getHoveredTextFrame()
    {
        return this.hoveredText == null || isEditing() ? null : this.hoveredText.getHoverFrame(this.editorPart.getZoomFactor());
    }

    /**
     * A text that can be dragged (MoveLabelBehavior) shows, while hovered, the line tying it to its element, as while dragged
     *
     * @return on the graph, from the anchor of the text to the closest point of its frame, or null (text not movable, or the
     *         anchor inside the frame)
     */
    public Line2D getHoveredTextTie()
    {
        Shape frame = getHoveredTextFrame();
        String labelName = frame == null ? null : this.hoveredText.getMovableLabelName();
        if (labelName == null)
        {
            return null;
        }
        Point2D anchor = ((IMovableLabelElement) this.hoveredText.element).getLabelAnchor(labelName);
        Rectangle2D bounds = frame.getBounds2D();
        if (anchor == null || bounds.contains(anchor))
        {
            return null;
        }
        Point2D closest = new Point2D.Double(Math.max(bounds.getMinX(), Math.min(anchor.getX(), bounds.getMaxX())),
                Math.max(bounds.getMinY(), Math.min(anchor.getY(), bounds.getMaxY())));
        return new Line2D.Double(anchor, closest);
    }

    /**
     * @return the text a double click at the mouse location would edit, or null
     */
    private TextTarget findHoveredText(MouseEvent event)
    {
        if (isEditing() || this.launchingPreferences.isTouchScreen() || !isSelectionTool())
        {
            return null;
        }
        return findText(this.editorPart.toGraphPoint(event.getPoint()), true);
    }

    private void setHoveredText(TextTarget target)
    {
        if (Objects.equals(target, this.hoveredText))
        {
            return;
        }
        this.hoveredText = target;
        JComponent diagram = this.editorPart.getSwingComponent();
        diagram.invalidate();
        diagram.repaint();
    }

    /**
     * @param point on the graph
     * @param isAroundPointOnly true to draw only the elements near the point to find where the texts are (a mouse move: much
     *            faster on a large diagram)
     * @return the text at this point, and where it was drawn, or null
     */
    private TextTarget findText(Point2D point, boolean isAroundPointOnly)
    {
        if (getGraph().findNode(point) instanceof LineNode)
        {
            return null; // a line lies upon the texts there: a double click opens its properties
        }
        Point2D around = isAroundPointOnly ? point : null;
        TextTarget target = findEdgeText(point, around);
        return target != null ? target : findNodeText(point, around);
    }

    public boolean isEditing()
    {
        return this.session != null;
    }

    /**
     * Keeps the typed text, as one undoable property edit, and closes the box
     */
    public void commit()
    {
        Session closed = close();
        if (closed == null || !closed.isModified)
        {
            return;
        }
        Object newValue = readProperty(closed);
        PropertyChangeEvent event = new PropertyChangeEvent(closed.element, closed.property.getName(), closed.originalValue, newValue);
        IEditorPartBehaviorManager behaviorManager = this.editorPart.getBehaviorManager();
        // Undo/redo, auto-save and repainting listen to these
        if (closed.element instanceof INode)
        {
            INode node = (INode) closed.element;
            behaviorManager.fireBeforeEditingNode(node);
            behaviorManager.fireWhileEditingNode(node, event);
            behaviorManager.fireAfterEditingNode(node);
        }
        if (closed.element instanceof IEdge)
        {
            IEdge edge = (IEdge) closed.element;
            behaviorManager.fireBeforeEditingEdge(edge);
            behaviorManager.fireWhileEditingEdge(edge, event);
            behaviorManager.fireAfterEditingEdge(edge);
        }
        refreshDiagram();
    }

    /**
     * Gives the element its former text back and closes the box
     */
    public void cancel()
    {
        Session closed = close();
        if (closed == null)
        {
            return;
        }
        writeProperty(closed, closed.originalValue);
        refreshDiagram();
    }

    // ------------------------------------------------------------------
    // Edges
    // ------------------------------------------------------------------

    /**
     * The texts of the edges are drawn beside their lines, over the nodes: they are looked for first. Each one is a MultiLineString
     * property named after the text (startLabel, middleLabel, endLabel, label), drawn on the graph where the edge places it.
     */
    private TextTarget findEdgeText(Point2D point, Point2D around)
    {
        for (IEdge edge : getGraph().getAllEdges())
        {
            if (!(edge instanceof IMovableLabelElement))
            {
                continue;
            }
            String labelName = ((IMovableLabelElement) edge).findLabel(point);
            PropertyDescriptor property = labelName == null ? null : getProperty(edge, labelName, MultiLineString.class);
            Object text = property == null ? null : readProperty(edge, property);
            if (!(text instanceof MultiLineString))
            {
                continue;
            }
            MultiLineString label = (MultiLineString) text;
            label.forgetDrawnArea();
            drawOffScreen(around);
            if (label.getDrawnTextArea() != null)
            {
                return new TextTarget(edge, property, label);
            }
        }
        return null;
    }

    // ------------------------------------------------------------------
    // Nodes
    // ------------------------------------------------------------------

    /**
     * The text of the node under the point is found by drawing the graph again on an image: each MultiLineString remembers where
     * it was drawn, on the graph since the image has no transform
     */
    private TextTarget findNodeText(Point2D point, Point2D around)
    {
        INode node = getGraph().findNodeUnderMarkers(point);
        if (node == null)
        {
            return null;
        }
        PropertyDescriptor[] properties = getMultiLineStringProperties(node);
        for (PropertyDescriptor property : properties)
        {
            Object text = readProperty(node, property);
            if (text instanceof MultiLineString)
            {
                ((MultiLineString) text).forgetDrawnArea();
            }
        }
        drawOffScreen(around);
        // The smallest area holding the point: a text drawn inside the area of another one is the one aimed at
        PropertyDescriptor found = null;
        Rectangle2D foundArea = null;
        for (PropertyDescriptor property : properties)
        {
            Object text = readProperty(node, property);
            Rectangle2D area = text instanceof MultiLineString ? ((MultiLineString) text).getDrawnArea() : null;
            if (area == null || !area.contains(point))
            {
                continue;
            }
            if (foundArea == null || area.getWidth() * area.getHeight() < foundArea.getWidth() * foundArea.getHeight())
            {
                found = property;
                foundArea = area;
            }
        }
        if (found == null)
        {
            return null;
        }
        return new TextTarget(node, found, (MultiLineString) readProperty(node, found));
    }

    /**
     * The element (node or edge) keeps its MultiLineString, changed in place by the rich text box as typed; a copy of the former
     * one is kept for Escape and undo
     */
    private void startEditingText(ISelectable element, PropertyDescriptor property, MultiLineString text)
    {
        final Session newSession = new Session(element, property, text.clone());
        newSession.textArea = text.getDrawnTextArea();
        newSession.textToGraph = text.getDrawnTransform();
        MultiLineStringEditor textEditor = new MultiLineStringEditor();
        textEditor.setDefaultTextColor(getTextColor(element));
        textEditor.setValue(text);
        textEditor.getCustomEditor();
        newSession.textComponent = textEditor.getTextComponent();
        newSession.textComponent.setCaretColor(getTextColor(element));
        newSession.box = new ZoomedTextBox(textEditor.getTextComponent());
        newSession.textEditor = textEditor;
        newSession.toolbar = createFloatingToolbar(textEditor);
        // Changed by the user only from now on (loading the text into the box may rewrite its HTML)
        newSession.textComponent.getDocument().addDocumentListener(new DocumentListener()
        {
            public void insertUpdate(DocumentEvent e)
            {
                newSession.isModified = true;
            }

            public void removeUpdate(DocumentEvent e)
            {
                newSession.isModified = true;
            }

            public void changedUpdate(DocumentEvent e)
            {
                newSession.isModified = true;
            }
        });
        // Only the box shows the text while it is edited (the element still takes its size)
        text.setHidden(true);
        newSession.text = text;
        open(newSession);
        textEditor.addPropertyChangeListener(e -> onTyped(newSession));
    }

    /**
     * The formatting toolbar of the editor, as a card lying on the diagram
     */
    private JComponent createFloatingToolbar(MultiLineStringEditor textEditor)
    {
        JComponent toolbar = textEditor.getToolbar();
        toolbar.setOpaque(true);
        Color borderColor = UIManager.getColor("Component.borderColor");
        toolbar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(borderColor == null ? Color.GRAY : borderColor), toolbar.getBorder()));
        toolbar.addMouseListener(new MouseAdapter()
        {
            // Else a press between its buttons would go to the diagram, so close the box
        });
        toolbar.setCursor(Cursor.getDefaultCursor());
        return toolbar;
    }

    /**
     * Draws the graph on an image, so that each MultiLineString remembers where it is on the graph
     */
    private void drawOffScreen()
    {
        drawOffScreen(null);
    }

    /**
     * @param around null to draw the whole graph, else only the elements near this point (the graph skips those out of the clip)
     */
    private void drawOffScreen(Point2D around)
    {
        BufferedImage image = new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = image.createGraphics();
        try
        {
            if (around != null)
            {
                g2.clip(new Rectangle2D.Double(around.getX() - 1, around.getY() - 1, 2, 2));
            }
            getGraph().draw(g2);
        }
        finally
        {
            g2.dispose();
        }
    }

    /**
     * @return where the text being edited is now, or null if its element doesn't draw it (an emptied text of an edge)
     */
    private Rectangle2D findTextArea(Session aSession)
    {
        aSession.text.forgetDrawnArea();
        drawOffScreen();
        return aSession.text.getDrawnTextArea();
    }

    /**
     * @return the MultiLineString properties of the node (with a getter and a setter)
     */
    private PropertyDescriptor[] getMultiLineStringProperties(INode node)
    {
        try
        {
            return java.util.Arrays.stream(Introspector.getBeanInfo(node.getClass()).getPropertyDescriptors())
                    .filter(p -> MultiLineString.class.equals(p.getPropertyType()) && p.getReadMethod() != null
                            && p.getWriteMethod() != null)
                    .toArray(PropertyDescriptor[]::new);
        }
        catch (IntrospectionException | RuntimeException e)
        {
            e.printStackTrace();
            return new PropertyDescriptor[0];
        }
    }

    // ------------------------------------------------------------------
    // The box
    // ------------------------------------------------------------------

    private void open(final Session newSession)
    {
        this.session = newSession;
        final JTextComponent textComponent = newSession.textComponent;
        bindKeys(newSession);
        textComponent.addFocusListener(new FocusAdapter()
        {
            @Override
            public void focusLost(FocusEvent e)
            {
                // A popup of the toolbar (text color) or another window takes it for a while; a component of the window keeps it
                Component opposite = e.getOppositeComponent();
                if (e.isTemporary() || opposite == null || SwingUtilities.isDescendingFrom(opposite, newSession.box)
                        || SwingUtilities.isDescendingFrom(opposite, newSession.toolbar))
                {
                    return;
                }
                if (session == newSession)
                {
                    commit();
                }
            }
        });
        JComponent diagram = this.editorPart.getSwingComponent();
        diagram.add(newSession.box);
        diagram.add(newSession.toolbar, 0);
        newSession.zoomListener = e -> placeBox(newSession);
        diagram.addPropertyChangeListener(IEditorPart.ZOOM_PROPERTY, newSession.zoomListener);
        diagram.addPropertyChangeListener(IEditorPart.DRAWING_AREA_PROPERTY, newSession.zoomListener);
        newSession.resizeListener = new ComponentAdapter()
        {
            @Override
            public void componentResized(ComponentEvent e)
            {
                // Rotation of the screen, on-screen keyboard
                placeBox(newSession);
                refreshDiagram();
            }
        };
        newSession.viewport = diagram.getParent();
        if (newSession.viewport != null)
        {
            newSession.viewport.addComponentListener(newSession.resizeListener);
        }
        textComponent.setCaretPosition(textComponent.getDocument().getLength());
        placeBox(newSession);
        refreshDiagram();
        SwingUtilities.invokeLater(() -> textComponent.requestFocusInWindow());
    }

    /**
     * Escape cancels, Ctrl+Enter validates, Ctrl+Z / Ctrl+Y undo and redo the typing (the menu would undo the diagram)
     */
    private void bindKeys(final Session newSession)
    {
        JTextComponent textComponent = newSession.textComponent;
        final UndoManager undoManager = new UndoManager();
        textComponent.getDocument().addUndoableEditListener(undoManager);
        int menuModifier = getMenuShortcutModifier();
        bind(textComponent, KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), "violet-inplace-cancel", () -> cancel());
        bind(textComponent, KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, menuModifier), "violet-inplace-commit", () -> commit());
        bind(textComponent, KeyStroke.getKeyStroke(KeyEvent.VK_Z, menuModifier), "violet-inplace-undo", () -> {
            if (undoManager.canUndo()) undoManager.undo();
        });
        Runnable redo = () -> {
            if (undoManager.canRedo()) undoManager.redo();
        };
        bind(textComponent, KeyStroke.getKeyStroke(KeyEvent.VK_Y, menuModifier), "violet-inplace-redo", redo);
        bind(textComponent, KeyStroke.getKeyStroke(KeyEvent.VK_Z, menuModifier | InputEvent.SHIFT_DOWN_MASK), "violet-inplace-redo",
                redo);
    }

    private void bind(JComponent component, KeyStroke keyStroke, String actionKey, final Runnable action)
    {
        component.getInputMap(JComponent.WHEN_FOCUSED).put(keyStroke, actionKey);
        component.getActionMap().put(actionKey, new AbstractAction()
        {
            @Override
            public void actionPerformed(ActionEvent e)
            {
                action.run();
            }
        });
    }

    private int getMenuShortcutModifier()
    {
        try
        {
            return Toolkit.getDefaultToolkit().getMenuShortcutKeyMaskEx();
        }
        catch (RuntimeException e)
        {
            return InputEvent.CTRL_DOWN_MASK; // no screen
        }
    }

    /**
     * The element may have moved its text, and the box doesn't have its new size yet: this is called while its document tells its
     * change
     */
    private void onTyped(final Session aSession)
    {
        SwingUtilities.invokeLater(() -> {
            if (this.session == aSession)
            {
                placeBox(aSession);
                refreshDiagram();
            }
        });
        refreshDiagram();
    }

    /**
     * Puts the text of the box exactly where the diagram would draw it, at the current zoom
     */
    private void placeBox(Session aSession)
    {
        Rectangle2D area = findTextArea(aSession);
        if (area == null)
        {
            area = aSession.textArea; // emptied: where it was
        }
        else
        {
            aSession.textToGraph = aSession.text.getDrawnTransform();
        }
        aSession.textArea = area;
        int justification = aSession.text.getJustification();
        Dimension textSize = aSession.box.getTextSize();
        int width = (int) Math.ceil(Math.max(textSize.width, area.getWidth()));
        double x = area.getX();
        if (justification == MultiLineString.Justification.CENTER)
        {
            x = area.getCenterX() - width / 2.0;
        }
        else if (justification == MultiLineString.Justification.RIGHT)
        {
            x = area.getMaxX() - width;
        }
        aSession.box.place(x, area.getY(), width, textSize.height, aSession.textToGraph, this.editorPart.getZoomFactor(),
                this.editorPart.toComponentPoint(new Point2D.Double()));
        placeToolbar(aSession);
    }

    /**
     * The toolbar lies above the node (or the text of an edge), or below it when there is no room, inside the visible part of the
     * diagram
     */
    private void placeToolbar(Session aSession)
    {
        Rectangle box = aSession.box.getBounds();
        Rectangle onScreen = box;
        if (aSession.element instanceof INode)
        {
            INode node = (INode) aSession.element;
            double zoom = this.editorPart.getZoomFactor();
            Rectangle2D bounds = node.getBounds();
            Point2D onDiagram = this.editorPart.toComponentPoint(node.getLocationOnGraph());
            onScreen = new Rectangle2D.Double(onDiagram.getX(), onDiagram.getY(), bounds.getWidth() * zoom,
                    bounds.getHeight() * zoom).getBounds().union(box);
        }
        JComponent diagram = this.editorPart.getSwingComponent();
        Rectangle visible = diagram.getVisibleRect();
        if (visible.isEmpty())
        {
            visible = new Rectangle(diagram.getSize());
        }
        if (visible.width > 0)
        {
            // On several lines when the diagram is too narrow (phone)
            aSession.textEditor.setMaxWidth(visible.width);
        }
        Dimension size = aSession.toolbar.getPreferredSize();
        int x = (int) box.getCenterX() - size.width / 2;
        int y = onScreen.y - size.height - TOOLBAR_GAP;
        if (y < visible.y)
        {
            y = onScreen.y + onScreen.height + TOOLBAR_GAP;
        }
        y = Math.max(visible.y, Math.min(y, visible.y + visible.height - size.height));
        x = Math.max(visible.x, Math.min(x, visible.x + visible.width - size.width));
        aSession.toolbar.setBounds(x, y, size.width, size.height);
        aSession.toolbar.doLayout();
    }

    private Color getTextColor(ISelectable element)
    {
        return element instanceof IColorable ? ((IColorable) element).getTextColor() : ColorChoice.DEFAULT_TEXT_COLOR;
    }

    /**
     * @return the session that was open, or null
     */
    private Session close()
    {
        Session closed = this.session;
        if (closed == null)
        {
            return null;
        }
        this.session = null;
        closed.text.setHidden(false);
        JComponent diagram = this.editorPart.getSwingComponent();
        diagram.removePropertyChangeListener(IEditorPart.ZOOM_PROPERTY, closed.zoomListener);
        diagram.removePropertyChangeListener(IEditorPart.DRAWING_AREA_PROPERTY, closed.zoomListener);
        if (closed.viewport != null)
        {
            closed.viewport.removeComponentListener(closed.resizeListener);
        }
        diagram.remove(closed.box);
        diagram.remove(closed.toolbar);
        // The diagram paints only when invalid: else the box would stay on screen
        refreshDiagram();
        return closed;
    }

    // ------------------------------------------------------------------
    // Helpers
    // ------------------------------------------------------------------

    private PropertyDescriptor getProperty(Object element, String name, Class<?> type)
    {
        try
        {
            for (PropertyDescriptor property : Introspector.getBeanInfo(element.getClass()).getPropertyDescriptors())
            {
                if (property.getName().equals(name) && type.equals(property.getPropertyType()) && property.getReadMethod() != null
                        && property.getWriteMethod() != null)
                {
                    return property;
                }
            }
        }
        catch (IntrospectionException | RuntimeException e)
        {
            e.printStackTrace();
        }
        return null;
    }

    private Object readProperty(Session aSession)
    {
        return readProperty(aSession.element, aSession.property);
    }

    private Object readProperty(Object element, PropertyDescriptor property)
    {
        try
        {
            return property.getReadMethod().invoke(element);
        }
        catch (ReflectiveOperationException | RuntimeException e)
        {
            e.printStackTrace();
            return null;
        }
    }

    private void writeProperty(Session aSession, Object value)
    {
        if (Objects.equals(readProperty(aSession), value) && !(value instanceof MultiLineString))
        {
            return;
        }
        try
        {
            aSession.property.getWriteMethod().invoke(aSession.element, value);
        }
        catch (ReflectiveOperationException | RuntimeException e)
        {
            e.printStackTrace();
        }
    }

    private void refreshDiagram()
    {
        JComponent diagram = this.editorPart.getSwingComponent();
        diagram.invalidate();
        diagram.repaint();
    }

    private boolean isSelectionTool()
    {
        return this.graphToolsBar == null || GraphTool.SELECTION_TOOL.equals(this.graphToolsBar.getSelectedTool());
    }

    private IGraph getGraph()
    {
        return this.editorPart.getGraph();
    }

    /**
     * The text being edited: in which element, which property, its former value, the box shown
     */
    private static class Session
    {
        Session(ISelectable element, PropertyDescriptor property, Object originalValue)
        {
            this.element = element;
            this.property = property;
            this.originalValue = originalValue;
        }

        final ISelectable element;

        final PropertyDescriptor property;

        final Object originalValue;

        ZoomedTextBox box;

        /** The formatting toolbar of the text */
        JComponent toolbar;

        /** The editor the toolbar belongs to */
        MultiLineStringEditor textEditor;

        PropertyChangeListener zoomListener;

        /** The visible part of the diagram, and what follows its size */
        Container viewport;

        ComponentListener resizeListener;

        /** Where the text was last found, before textToGraph */
        Rectangle2D textArea;

        /** From textArea to the graph: the place of the node, and a rotation for a vertical text */
        AffineTransform textToGraph = new AffineTransform();

        JTextComponent textComponent;

        /** The text of the element, not drawn while edited */
        MultiLineString text;

        boolean isModified;
    }

    /**
     * A text that a double click would edit, and where it was found: the frame shown while the mouse is over it has the size of the
     * box that would open
     */
    private static final class TextTarget
    {
        TextTarget(ISelectable element, PropertyDescriptor property, MultiLineString text)
        {
            this.element = element;
            this.property = property;
            this.text = text;
            this.textArea = text.getDrawnTextArea() == null ? null : (Rectangle2D) text.getDrawnTextArea().clone();
            this.textToGraph = text.getDrawnTransform() == null ? new AffineTransform()
                    : new AffineTransform(text.getDrawnTransform());
            this.textWidth = text.getBounds().getWidth();
            this.justification = text.getJustification();
        }

        /**
         * @param zoom of the diagram
         * @return on the graph, the outline of the box placed as EditTextInPlaceBehavior.placeBox and ZoomedTextBox.place do
         */
        Shape getHoverFrame(double zoom)
        {
            Rectangle2D area = this.textArea;
            double width = Math.ceil(Math.max(this.textWidth + BOX_CARET_ROOM, area.getWidth()));
            double x = area.getX();
            if (this.justification == MultiLineString.Justification.CENTER)
            {
                x = area.getCenterX() - width / 2.0;
            }
            else if (this.justification == MultiLineString.Justification.RIGHT)
            {
                x = area.getMaxX() - width;
            }
            double arc = BOX_ARC / zoom;
            Shape box = new RoundRectangle2D.Double(x - BOX_MARGIN, area.getY() - BOX_MARGIN, width + 2 * BOX_MARGIN,
                    area.getHeight() + 2 * BOX_MARGIN, arc, arc);
            return this.textToGraph.createTransformedShape(box);
        }

        /**
         * @return the name the element gives this text if it can be dragged (IMovableLabelElement: the texts of an edge, the name a
         *         node draws outside), else null
         */
        String getMovableLabelName()
        {
            if (this.element instanceof IEdge && this.element instanceof IMovableLabelElement)
            {
                return this.property.getName(); // found by its label name
            }
            if (this.element instanceof IMovableLabelNode && IMovableLabelNode.NAME.equals(this.property.getName()))
            {
                return IMovableLabelNode.NAME;
            }
            if (this.element instanceof INode && this.element instanceof IMovableLabelElement)
            {
                // A text of a node named after its property (a zone of a shape), tied to its element once moved
                String name = this.property.getName();
                IMovableLabelElement movable = (IMovableLabelElement) this.element;
                if (movable.getLabelOffset(name) != null && movable.getDefaultLabelBounds(name) != null)
                {
                    return name;
                }
            }
            return null;
        }

        @Override
        public boolean equals(Object other)
        {
            if (!(other instanceof TextTarget))
            {
                return false;
            }
            TextTarget target = (TextTarget) other;
            return this.element == target.element && this.text == target.text && Objects.equals(this.textArea, target.textArea)
                    && Objects.equals(this.textToGraph, target.textToGraph) && this.textWidth == target.textWidth
                    && this.justification == target.justification;
        }

        @Override
        public int hashCode()
        {
            return Objects.hash(System.identityHashCode(this.element), this.textArea);
        }

        final ISelectable element;

        final PropertyDescriptor property;

        final MultiLineString text;

        /** Where its lines were drawn, before textToGraph */
        private final Rectangle2D textArea;

        private final AffineTransform textToGraph;

        private final double textWidth;

        private final int justification;
    }

    private final IEditorPart editorPart;

    private final IGraphToolsBar graphToolsBar;

    @InjectedBean
    private LaunchingPreferences launchingPreferences;

    /** The text being edited, or null */
    private Session session;

    /** The text under the mouse, framed, or null */
    private TextTarget hoveredText;

    /** Between a node and the toolbar, on screen */
    private static final int TOOLBAR_GAP = 8;

    /** As ZoomedTextBox: around the text, on the graph */
    private static final double BOX_MARGIN = 3;

    /** As ZoomedTextBox: room for the caret after the text */
    private static final double BOX_CARET_ROOM = 2;

    /** As ZoomedTextBox: arc of its corners, on screen */
    private static final double BOX_ARC = 4;

    /** The outline of ZoomedTextBox, translucent: discreet */
    private static final Color HOVER_FRAME_COLOR = new Color(124, 92, 220, 130);
}
