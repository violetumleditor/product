/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.workspace.editorpart;

import java.awt.event.MouseEvent;
import java.awt.event.MouseWheelEvent;
import java.awt.geom.Point2D;
import java.beans.PropertyChangeEvent;
import java.util.ArrayList;
import java.util.List;

import com.horstmann.violet.framework.util.ErrorRecovery;
import com.horstmann.violet.product.diagram.abstracts.IColorable;
import com.horstmann.violet.product.diagram.abstracts.edge.IEdge;
import com.horstmann.violet.product.diagram.abstracts.node.INode;
import com.horstmann.violet.workspace.editorpart.behavior.IEditorPartBehavior;
import com.horstmann.violet.workspace.editorpart.behavior.IModalBehavior;

public class EditorPartBehaviorManager implements IEditorPartBehaviorManager
{

    private List<IEditorPartBehavior> behaviors = new ArrayList<IEditorPartBehavior>();

    public void addBehavior(IEditorPartBehavior newBehavior)
    {
        this.behaviors.add(newBehavior);
    }

    public List<IEditorPartBehavior> getBehaviors()
    {
        return this.behaviors;
    }

    @Override
    public <T extends IEditorPartBehavior> List<T> getBehaviors(Class<T> type)
    {
        List<T> result = new ArrayList<T>();
        for (IEditorPartBehavior aBehavior : this.behaviors)
        {
            if (type.isInstance(aBehavior))
            {
                // Safe cast to T, type ensured by type.isInstance(aBehavior) check.
                @SuppressWarnings("unchecked")
                T castedBehavior = (T) aBehavior;
                result.add(castedBehavior);
            }
        }
        return result;
    }

    /*
     * A behavior consuming a mouse button event (see EditButtonBehavior) keeps it from the next ones. Only when it consumes it:
     * an event Swing already consumed (for instance the press closing a popup menu) still goes to all of them, as before.
     */

    @Override
    public void fireOnMousePressed(MouseEvent event)
    {
        boolean wasConsumed = event.isConsumed();
        for (IEditorPartBehavior aBehavior : this.behaviors)
        {
            try
            {
                aBehavior.onMousePressed(event);
            }
            catch (RuntimeException e)
            {
                failed(aBehavior, "onMousePressed", e);
            }
            if (!wasConsumed && event.isConsumed()) break;
        }
    }

    @Override
    public void fireOnMouseDragged(MouseEvent event)
    {
        boolean wasConsumed = event.isConsumed();
        for (IEditorPartBehavior aBehavior : this.behaviors)
        {
            try
            {
                aBehavior.onMouseDragged(event);
            }
            catch (RuntimeException e)
            {
                failed(aBehavior, "onMouseDragged", e);
            }
            if (!wasConsumed && event.isConsumed()) break;
        }
    }

    @Override
    public void fireOnMouseReleased(MouseEvent event)
    {
        boolean wasConsumed = event.isConsumed();
        for (IEditorPartBehavior aBehavior : this.behaviors)
        {
            try
            {
                aBehavior.onMouseReleased(event);
            }
            catch (RuntimeException e)
            {
                failed(aBehavior, "onMouseReleased", e);
            }
            if (!wasConsumed && event.isConsumed()) break;
        }
    }

    @Override
    public void fireOnMouseClicked(MouseEvent event)
    {
        boolean wasConsumed = event.isConsumed();
        for (IEditorPartBehavior aBehavior : this.behaviors)
        {
            try
            {
                aBehavior.onMouseClicked(event);
            }
            catch (RuntimeException e)
            {
                failed(aBehavior, "onMouseClicked", e);
            }
            if (!wasConsumed && event.isConsumed()) break;
        }
    }

    @Override
    public void fireOnMouseMoved(MouseEvent event)
    {
        boolean wasConsumed = event.isConsumed();
        for (IEditorPartBehavior aBehavior : this.behaviors)
        {
            try
            {
                aBehavior.onMouseMoved(event);
            }
            catch (RuntimeException e)
            {
                failed(aBehavior, "onMouseMoved", e);
            }
            // Most behaviors consume a move only to keep their cursor, the next ones still follow the mouse; a modal one takes it
            if (!wasConsumed && event.isConsumed() && aBehavior instanceof IModalBehavior) break;
        }
    }

    @Override
    public void fireOnMouseWheelMoved(MouseWheelEvent event)
    {
        for (IEditorPartBehavior aBehavior : this.behaviors)
        {
            try
            {
                aBehavior.onMouseWheelMoved(event);
            }
            catch (RuntimeException e)
            {
                failed(aBehavior, "onMouseWheelMoved", e);
            }
        }
    }

    @Override
    public void fireBeforeEditingNode(INode node)
    {
        for (IEditorPartBehavior aBehavior : this.behaviors)
        {
            try
            {
                aBehavior.beforeEditingNode(node);
            }
            catch (RuntimeException e)
            {
                failed(aBehavior, "beforeEditingNode", e);
            }
        }
    }

    @Override
    public void fireWhileEditingNode(INode node, PropertyChangeEvent event)
    {
        for (IEditorPartBehavior aBehavior : this.behaviors)
        {
            try
            {
                aBehavior.whileEditingNode(node, event);
            }
            catch (RuntimeException e)
            {
                failed(aBehavior, "whileEditingNode", e);
            }
        }
    }

    @Override
    public void fireAfterEditingNode(INode node)
    {
        for (IEditorPartBehavior aBehavior : this.behaviors)
        {
            try
            {
                aBehavior.afterEditingNode(node);
            }
            catch (RuntimeException e)
            {
                failed(aBehavior, "afterEditingNode", e);
            }
        }
    }

    @Override
    public void fireBeforeEditingEdge(IEdge edge)
    {
        for (IEditorPartBehavior aBehavior : this.behaviors)
        {
            try
            {
                aBehavior.beforeEditingEdge(edge);
            }
            catch (RuntimeException e)
            {
                failed(aBehavior, "beforeEditingEdge", e);
            }
        }
    }

    @Override
    public void fireWhileEditingEdge(IEdge edge, PropertyChangeEvent event)
    {
        for (IEditorPartBehavior aBehavior : this.behaviors)
        {
            try
            {
                aBehavior.whileEditingEdge(edge, event);
            }
            catch (RuntimeException e)
            {
                failed(aBehavior, "whileEditingEdge", e);
            }
        }
    }

    @Override
    public void fireAfterEditingEdge(IEdge edge)
    {
        for (IEditorPartBehavior aBehavior : this.behaviors)
        {
            try
            {
                aBehavior.afterEditingEdge(edge);
            }
            catch (RuntimeException e)
            {
                failed(aBehavior, "afterEditingEdge", e);
            }
        }
    }

    @Override
    public void fireBeforeRemovingSelectedElements()
    {
        for (IEditorPartBehavior aBehavior : this.behaviors)
        {
            try
            {
                aBehavior.beforeRemovingSelectedElements();
            }
            catch (RuntimeException e)
            {
                failed(aBehavior, "beforeRemovingSelectedElements", e);
            }
        }
    }

    @Override
    public void fireAfterRemovingSelectedElements()
    {
        for (IEditorPartBehavior aBehavior : this.behaviors)
        {
            try
            {
                aBehavior.afterRemovingSelectedElements();
            }
            catch (RuntimeException e)
            {
                failed(aBehavior, "afterRemovingSelectedElements", e);
            }
        }
    }

    @Override
    public void fireBeforeAddingNodeAtPoint(INode node, Point2D location)
    {
        for (IEditorPartBehavior aBehavior : this.behaviors)
        {
            try
            {
                aBehavior.beforeAddingNodeAtPoint(node, location);
            }
            catch (RuntimeException e)
            {
                failed(aBehavior, "beforeAddingNodeAtPoint", e);
            }
        }
    }

    @Override
    public void fireAfterAddingNodeAtPoint(INode node, Point2D location)
    {
        for (IEditorPartBehavior aBehavior : this.behaviors)
        {
            try
            {
                aBehavior.afterAddingNodeAtPoint(node, location);
            }
            catch (RuntimeException e)
            {
                failed(aBehavior, "afterAddingNodeAtPoint", e);
            }
        }
    }

    @Override
    public void fireBeforeAddingEdgeAtPoints(IEdge edge, Point2D startPoint, Point2D endPoint)
    {
        for (IEditorPartBehavior aBehavior : this.behaviors)
        {
            try
            {
                aBehavior.beforeAddingEdgeAtPoints(edge, startPoint, endPoint);
            }
            catch (RuntimeException e)
            {
                failed(aBehavior, "beforeAddingEdgeAtPoints", e);
            }
        }
    }

    @Override
    public void fireAfterAddingEdgeAtPoints(IEdge edge, Point2D startPoint, Point2D endPoint)
    {
        for (IEditorPartBehavior aBehavior : this.behaviors)
        {
            try
            {
                aBehavior.afterAddingEdgeAtPoints(edge, startPoint, endPoint);
            }
            catch (RuntimeException e)
            {
                failed(aBehavior, "afterAddingEdgeAtPoints", e);
            }
        }
    }

    @Override
    public void fireOnEdgeSelected(IEdge edge)
    {
        for (IEditorPartBehavior aBehavior : this.behaviors)
        {
            try
            {
                aBehavior.onEdgeSelected(edge);
            }
            catch (RuntimeException e)
            {
                failed(aBehavior, "onEdgeSelected", e);
            }
        }
    }

    @Override
    public void fireOnNodeSelected(INode node)
    {
        for (IEditorPartBehavior aBehavior : this.behaviors)
        {
            try
            {
                aBehavior.onNodeSelected(node);
            }
            catch (RuntimeException e)
            {
                failed(aBehavior, "onNodeSelected", e);
            }
        }
    }
    
    @Override
    public void fireBeforeChangingTransitionPointsOnEdge(IEdge edge)
    {
        for (IEditorPartBehavior aBehavior : this.behaviors)
        {
            try
            {
                aBehavior.beforeChangingTransitionPointsOnEdge(edge);
            }
            catch (RuntimeException e)
            {
                failed(aBehavior, "beforeChangingTransitionPointsOnEdge", e);
            }
        }
    }
    
    @Override
    public void fireAfterChangingTransitionPointsOnEdge(IEdge edge)
    {
        for (IEditorPartBehavior aBehavior : this.behaviors)
        {
            try
            {
                aBehavior.afterChangingTransitionPointsOnEdge(edge);
            }
            catch (RuntimeException e)
            {
                failed(aBehavior, "afterChangingTransitionPointsOnEdge", e);
            }
        }
    }
    
    
    @Override
    public void fireBeforeChangingColorOnElement(IColorable element)
    {
        for (IEditorPartBehavior aBehavior : this.behaviors)
        {
            try
            {
                aBehavior.beforeChangingColorOnElement(element);
            }
            catch (RuntimeException e)
            {
                failed(aBehavior, "beforeChangingColorOnElement", e);
            }
        }
    }
    
    @Override
    public void fireAfterChangingColorOnElement(IColorable element)
    {
        for (IEditorPartBehavior aBehavior : this.behaviors)
        {
            try
            {
                aBehavior.afterChangingColorOnElement(element);
            }
            catch (RuntimeException e)
            {
                failed(aBehavior, "afterChangingColorOnElement", e);
            }
        }
    }
    


    /**
     * A behavior failing (a bug) must neither keep the next ones from the event, nor leave the editor in the middle of a gesture:
     * the error is reported, the editor recovers once the event is over (see {@link ErrorRecovery}), and the event goes on to the
     * next behaviors
     */
    private static void failed(IEditorPartBehavior behavior, String method, RuntimeException e)
    {
        ErrorRecovery.handle(behavior.getClass().getSimpleName() + "." + method, e);
    }
}
