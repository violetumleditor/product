package com.horstmann.violet.workspace.editorpart.behavior;

import java.awt.geom.Point2D;
import java.util.ArrayList;
import java.util.List;

import javax.swing.undo.AbstractUndoableEdit;
import javax.swing.undo.CannotRedoException;
import javax.swing.undo.CannotUndoException;
import javax.swing.undo.CompoundEdit;
import javax.swing.undo.UndoableEdit;

import com.horstmann.violet.product.diagram.abstracts.IGraph;
import com.horstmann.violet.product.diagram.abstracts.edge.IEdge;
import com.horstmann.violet.product.diagram.abstracts.node.INode;
import com.horstmann.violet.workspace.editorpart.IEditorPart;

/**
 * Undo/Redo behavior triggered when node and edges are added
 * 
 * @author Alexandre de Pellegrin
 *
 */
public class UndoRedoOnAddBehavior extends AbstractEditorPartBehavior
{

    /**
     * The concerned workspace
     */
    private IEditorPart editorPart;

    /**
     * The global undo/redo behavior which contains all individual undo/redo behaviors
     */
    private UndoRedoCompoundBehavior compoundBehavior;
   
    /**
     * Keeps all the node attached to the graph before the add action
     */
    private List<INode> nodesOnGraphBeforeAdd = new ArrayList<INode>();
    
    /**
     * Keeps all the edges attached to the graph before the add action
     */
    private List<IEdge> edgesOnGraphBeforeAdd = new ArrayList<IEdge>();
    


    /**
     * Default constructor
     * @param editorPart
     * @param compoundBehavior
     */
    public UndoRedoOnAddBehavior(IEditorPart editorPart, UndoRedoCompoundBehavior compoundBehavior)
    {
        this.editorPart = editorPart;
        this.compoundBehavior = compoundBehavior;
    }

  
    
    
    @Override
    public void beforeAddingNodeAtPoint(INode node, Point2D location)
    {
        this.nodesOnGraphBeforeAdd.clear();
        this.edgesOnGraphBeforeAdd.clear();
        this.nodesOnGraphBeforeAdd.addAll(this.editorPart.getGraph().getAllNodes());
        this.edgesOnGraphBeforeAdd.addAll(this.editorPart.getGraph().getAllEdges());
    }

    @Override
    public void afterAddingNodeAtPoint(final INode node, final Point2D location)
    {
        recordChanges();
    }

    @Override
    public void beforeAddingEdgeAtPoints(IEdge edge, Point2D startPoint, Point2D endPoint)
    {
        this.nodesOnGraphBeforeAdd.clear();
        this.edgesOnGraphBeforeAdd.clear();
        this.nodesOnGraphBeforeAdd.addAll(this.editorPart.getGraph().getAllNodes());
        this.edgesOnGraphBeforeAdd.addAll(this.editorPart.getGraph().getAllEdges());
    }
    
    @Override
    public void afterAddingEdgeAtPoints(final IEdge edge, final Point2D startPoint, final Point2D endPoint)
    {
        recordChanges();
    }

    /**
     * Records, as one step to undo, the nodes and edges added since the before event, and the edges removed meanwhile: an edge
     * replaced when one of its ends goes to another node. Nothing if nothing changed.
     */
    private void recordChanges()
    {
        IGraph graph = this.editorPart.getGraph();
        List<IEdge> edgesOnGraphAfterAction = new ArrayList<IEdge>(graph.getAllEdges());
        List<INode> nodesReallyAdded = new ArrayList<INode>(graph.getAllNodes());
        nodesReallyAdded.removeAll(this.nodesOnGraphBeforeAdd);
        List<IEdge> edgesReallyAdded = new ArrayList<IEdge>(edgesOnGraphAfterAction);
        edgesReallyAdded.removeAll(this.edgesOnGraphBeforeAdd);
        List<IEdge> edgesReallyRemoved = new ArrayList<IEdge>(this.edgesOnGraphBeforeAdd);
        edgesReallyRemoved.removeAll(edgesOnGraphAfterAction);
        this.nodesOnGraphBeforeAdd.clear();
        this.edgesOnGraphBeforeAdd.clear();
        if (nodesReallyAdded.isEmpty() && edgesReallyAdded.isEmpty() && edgesReallyRemoved.isEmpty())
        {
            return;
        }

        this.compoundBehavior.startHistoryCapture();
        CompoundEdit capturedEdit = this.compoundBehavior.getCurrentCapturedEdit();
        // Undone in the reverse order: the added elements go first, then the removed edges come back
        for (IEdge anEdge : edgesReallyRemoved)
        {
            capturedEdit.addEdit(createEdgeEdit(anEdge, false));
        }
        for (INode aNode : nodesReallyAdded)
        {
            capturedEdit.addEdit(createAddedNodeEdit(aNode));
        }
        for (IEdge anEdge : edgesReallyAdded)
        {
            capturedEdit.addEdit(createEdgeEdit(anEdge, true));
        }
        this.compoundBehavior.stopHistoryCapture();
    }

    private UndoableEdit createAddedNodeEdit(final INode node)
    {
        return new AbstractUndoableEdit()
        {
            @Override
            public void undo() throws CannotUndoException
            {
                editorPart.getGraph().removeNode(node);
                super.undo();
            }

            @Override
            public void redo() throws CannotRedoException
            {
                super.redo();
                editorPart.getGraph().addNode(node, node.getLocationOnGraph());
            }
        };
    }

    /**
     * @param isAdded true for an edge added by the action, false for an edge it removed
     */
    private UndoableEdit createEdgeEdit(final IEdge edge, final boolean isAdded)
    {
        return new AbstractUndoableEdit()
        {
            @Override
            public void undo() throws CannotUndoException
            {
                if (isAdded)
                {
                    removeEdge(edge);
                }
                else
                {
                    putEdgeBack(edge);
                }
                super.undo();
            }

            @Override
            public void redo() throws CannotRedoException
            {
                super.redo();
                if (isAdded)
                {
                    putEdgeBack(edge);
                }
                else
                {
                    removeEdge(edge);
                }
            }
        };
    }

    private void removeEdge(IEdge edge)
    {
        this.editorPart.getGraph().removeEdge(edge);
    }

    private void putEdgeBack(IEdge edge)
    {
        this.editorPart.getGraph().connect(edge, edge.getStartNode(), edge.getStartLocation(), edge.getEndNode(),
                edge.getEndLocation());
    }

}
