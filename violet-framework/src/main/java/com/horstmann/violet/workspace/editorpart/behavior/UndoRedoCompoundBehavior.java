/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.workspace.editorpart.behavior;

import java.awt.event.MouseEvent;
import java.awt.geom.Point2D;
import java.beans.PropertyChangeEvent;
import java.util.ArrayList;
import java.util.List;

import javax.swing.undo.CompoundEdit;
import javax.swing.undo.UndoManager;

import com.horstmann.violet.framework.file.IGraphFile;
import com.horstmann.violet.framework.util.ErrorRecovery;
import com.horstmann.violet.product.diagram.abstracts.IColorable;
import com.horstmann.violet.product.diagram.abstracts.IGraph;
import com.horstmann.violet.product.diagram.abstracts.ISelectable;
import com.horstmann.violet.product.diagram.abstracts.edge.IEdge;
import com.horstmann.violet.product.diagram.abstracts.node.INode;
import com.horstmann.violet.workspace.editorpart.IEditorPart;
import com.horstmann.violet.workspace.editorpart.IEditorPartSelectionHandler;

/**
 * This behavior for undo/redo actions is composed of sub-behaviors
 * 
 * @author Alexandre de Pellegrin
 *
 */
public class UndoRedoCompoundBehavior extends AbstractEditorPartBehavior implements ErrorRecovery.Recoverable
{

    /**
     * The concerned workspace
     */
    private IEditorPart editorPart;

    /**
     * The file of the diagram, null if none
     */
    private IGraphFile graphFile;

    /**
     * Current composed undoable edit
     */
    private CompoundEdit currentCapturedEdit;

    /**
     * Undo/redo manager
     */
    private UndoManager undoManager = new UndoManager();
    
    /**
     * List of individual undo/redo behaviors
     */
    private List<IEditorPartBehavior> behaviors = new ArrayList<IEditorPartBehavior>();


    /**
     * Default constructor
     * @param editorPart
     */
    public UndoRedoCompoundBehavior(IEditorPart editorPart)
    {
        this(editorPart, null);
    }

    /**
     * @param editorPart
     * @param graphFile the file of the diagram, marked to be saved by each change recorded in the history, undo and redo (so the
     *            auto-save runs); null for none
     */
    public UndoRedoCompoundBehavior(IEditorPart editorPart, IGraphFile graphFile)
    {
        this.editorPart = editorPart;
        this.graphFile = graphFile;
        behaviors.add(new UndoRedoOnAddBehavior(editorPart, this));
        behaviors.add(new UndoRedoOnDragBehavior(editorPart, this));
        behaviors.add(new UndoRedoOnEditBehavior(this));
        behaviors.add(new UndoRedoOnRemoveBehavior(editorPart, this));
        behaviors.add(new UndoRedoOnTransitionPointChangeBehavior(editorPart, this));
        behaviors.add(new UndoRedoOnColorizeBehavior(this));
        behaviors.add(new UndoRedoOnResizeBehavior(editorPart, this));
        behaviors.add(new UndoRedoOnCropBehavior(editorPart, this));
    }

    
    @Override
    public void onMousePressed(MouseEvent event)
    {
        for (IEditorPartBehavior aBehavior : this.behaviors) {
            aBehavior.onMousePressed(event);
        }
    }



    @Override
    public void onMouseDragged(MouseEvent event)
    {
        for (IEditorPartBehavior aBehavior : this.behaviors) {
            aBehavior.onMouseDragged(event);
        }
    }



    @Override
    public void onMouseReleased(MouseEvent event)
    {
        for (IEditorPartBehavior aBehavior : this.behaviors) {
            aBehavior.onMouseReleased(event);
        }
    }

    
    @Override
    public void beforeRemovingSelectedElements()
    {
        for (IEditorPartBehavior aBehavior : this.behaviors) {
            aBehavior.beforeRemovingSelectedElements();
        }
    }
    
    @Override
    public void afterRemovingSelectedElements() {
        for (IEditorPartBehavior aBehavior : this.behaviors) {
            aBehavior.afterRemovingSelectedElements();
        }
    }
    
    
    @Override
    public void beforeAddingNodeAtPoint(INode node, Point2D location)
    {
        for (IEditorPartBehavior aBehavior : this.behaviors) {
            aBehavior.beforeAddingNodeAtPoint(node, location);
        }
    }

    @Override
    public void afterAddingNodeAtPoint(final INode node, final Point2D location)
    {
        for (IEditorPartBehavior aBehavior : this.behaviors) {
            aBehavior.afterAddingNodeAtPoint(node, location);
        }
    }

    @Override
    public void beforeAddingEdgeAtPoints(IEdge edge, Point2D startPoint, Point2D endPoint)
    {
        for (IEditorPartBehavior aBehavior : this.behaviors) {
            aBehavior.beforeAddingEdgeAtPoints(edge, startPoint, endPoint);
        }
    }
    
    @Override
    public void afterAddingEdgeAtPoints(final IEdge edge, final Point2D startPoint, final Point2D endPoint)
    {
        for (IEditorPartBehavior aBehavior : this.behaviors) {
            aBehavior.afterAddingEdgeAtPoints(edge, startPoint, endPoint);
        }
    }
    
    @Override
    public void beforeChangingTransitionPointsOnEdge(IEdge edge)
    {
        for (IEditorPartBehavior aBehavior : this.behaviors) {
            aBehavior.beforeChangingTransitionPointsOnEdge(edge);
        }
    }
    
    @Override
    public void afterChangingTransitionPointsOnEdge(IEdge edge)
    {
        for (IEditorPartBehavior aBehavior : this.behaviors) {
            aBehavior.afterChangingTransitionPointsOnEdge(edge);
        }
    }
    
    @Override
    public void beforeChangingColorOnElement(IColorable element)
    {
        for (IEditorPartBehavior aBehavior : this.behaviors) {
            aBehavior.beforeChangingColorOnElement(element);
        }
    }
    
    @Override
    public void afterChangingColorOnElement(IColorable element)
    {
        for (IEditorPartBehavior aBehavior : this.behaviors) {
            aBehavior.afterChangingColorOnElement(element);
        }
    }
    

    @Override
    public void beforeEditingNode(INode node)
    {
        for (IEditorPartBehavior aBehavior : this.behaviors) {
            aBehavior.beforeEditingNode(node);
        }
    }

    @Override
    public void whileEditingNode(INode node, PropertyChangeEvent event)
    {
        for (IEditorPartBehavior aBehavior : this.behaviors) {
            aBehavior.whileEditingNode(node, event);
        }
    }

    @Override
    public void afterEditingNode(INode node)
    {
        for (IEditorPartBehavior aBehavior : this.behaviors) {
            aBehavior.afterEditingNode(node);
        }
    }

    @Override
    public void beforeEditingEdge(IEdge edge)
    {
        for (IEditorPartBehavior aBehavior : this.behaviors) {
            aBehavior.beforeEditingEdge(edge);
        }
    }

    @Override
    public void whileEditingEdge(IEdge edge, final PropertyChangeEvent event)
    {
        for (IEditorPartBehavior aBehavior : this.behaviors) {
            aBehavior.whileEditingEdge(edge, event);
        }
    }

    @Override
    public void afterEditingEdge(IEdge edge)
    {
        for (IEditorPartBehavior aBehavior : this.behaviors) {
            aBehavior.afterEditingEdge(edge);
        }
    }

    
    /**
     * Restores previous graph action from the history cursor location
     */
    public void undo()
    {
        if (undoManager.canUndo())
        {
            try
            {
                undoManager.undo();
            }
            catch (RuntimeException e)
            {
                // A step that can't be undone (a bug) must not leave the history in the middle of it: it is dropped
                ErrorRecovery.report("UndoRedoCompoundBehavior.undo", e);
                undoManager.discardAllEdits();
            }
            finally
            {
                afterUndoOrRedo();
            }
        }
    }

    /**
     * Restores next graph action from the history cursor location
     */
    public void redo()
    {
        if (undoManager.canRedo())
        {
            try
            {
                undoManager.redo();
            }
            catch (RuntimeException e)
            {
                ErrorRecovery.report("UndoRedoCompoundBehavior.redo", e);
                undoManager.discardAllEdits();
            }
            finally
            {
                afterUndoOrRedo();
            }
        }
    }

    private void afterUndoOrRedo()
    {
        removeDetachedElementsFromSelection();
        markFileToBeSaved();
        editorPart.getSwingComponent().invalidate();
        editorPart.getSwingComponent().repaint();
    }

    /**
     * After an unexpected exception (see {@link ErrorRecovery}), once the mouse is released: a capture left open by a gesture
     * the exception cut short would take every later change in, never recorded nor saved. It is closed, and the file is marked
     * to be saved, as the gesture may have changed the diagram without telling it.
     */
    @Override
    public void recoverAfterError()
    {
        if (this.currentCapturedEdit != null)
        {
            stopHistoryCapture();
        }
        markFileToBeSaved();
    }

    /**
     * A recorded change, an undo or a redo changes the diagram, which must then be saved
     */
    protected void markFileToBeSaved()
    {
        if (this.graphFile != null)
        {
            this.graphFile.setSaveRequired();
        }
    }

    /**
     * Undoing or redoing can take elements out of the graph. They must leave the selection too,
     * otherwise their grabbers are still painted and actions on selection still apply to them.
     */
    private void removeDetachedElementsFromSelection()
    {
        IGraph graph = editorPart.getGraph();
        IEditorPartSelectionHandler selectionHandler = editorPart.getSelectionHandler();
        List<ISelectable> attachedElements = new ArrayList<ISelectable>(graph.getAllNodes());
        for (IEdge anEdge : graph.getAllEdges())
        {
            attachedElements.add(anEdge);
            attachedElements.addAll(anEdge.getSelectableChildren());
        }
        for (ISelectable aSelectedElement : new ArrayList<ISelectable>(selectionHandler.getSelectedElements()))
        {
            if (!attachedElements.contains(aSelectedElement))
            {
                selectionHandler.removeElementFromSelection(aSelectedElement);
            }
        }
    }

    /**
     * Starts capturing actions on graph
     */
    protected void startHistoryCapture()
    {
        if (this.currentCapturedEdit == null)
        {
        	this.currentCapturedEdit = new CompoundEdit();
        }
    }


    /**
     * @return current composed undoable edit
     */
    protected CompoundEdit getCurrentCapturedEdit()
    {
        return this.currentCapturedEdit;
    }

    /**
     * Stops capturing actions on graph and adds an entry to history. Any change recorded in the history is a change of the
     * diagram, so the file is then marked to be saved: the behaviors never need the file for that.
     */
    protected void stopHistoryCapture()
    {
        if (this.currentCapturedEdit == null) return;
        this.currentCapturedEdit.end();
        this.undoManager.addEdit(this.currentCapturedEdit);
        if (this.currentCapturedEdit.isSignificant())
        {
            markFileToBeSaved();
        }
        this.currentCapturedEdit = null;
    }
    
    
}
