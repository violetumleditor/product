package com.horstmann.violet.workspace.editorpart.behavior;

import java.awt.Point;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.List;

import javax.swing.SwingUtilities;

import com.horstmann.violet.framework.shape.DiagramShapeCapture;
import com.horstmann.violet.product.diagram.abstracts.edge.IEdge;
import com.horstmann.violet.product.diagram.abstracts.node.INode;
import com.horstmann.violet.workspace.editorpart.IEditorPart;
import com.horstmann.violet.product.diagram.abstracts.ISelectable;
import com.horstmann.violet.workspace.sidebar.graphtools.GraphToolsBar;
import com.horstmann.violet.workspace.sidebar.graphtools.IGraphToolsBar;
import com.horstmann.violet.workspace.sidebar.graphtools.ImportedShapesPanel;

/**
 * Elements of the diagram dragged onto the section of the custom libraries of the side bar are added to the library it shows
 * (user's request): while nodes are dragged (see {@link DragSelectedBehavior}) and the mouse is over that section, the section is
 * outlined and the nodes stop following the mouse; released there, the nodes go back where they were (nothing changes in the
 * diagram, nothing to undo) and what the dragged elements draw (the selection, the content of the selected grouping areas, the
 * edges between them and the selected edges) becomes a vector shape of the library ({@link DiagramShapeCapture}). One element
 * gives a shape named after its main text, several give a shape of several parts, split again by "Ungroup".
 * <p>
 * Placed before {@link AutoScrollOnDragBehavior}, so that the view doesn't scroll while the mouse is over the section; it consumes
 * the drags made there.
 * </p>
 */
public class DragToLibraryBehavior extends AbstractEditorPartBehavior
{
    public DragToLibraryBehavior(IEditorPart editorPart, IGraphToolsBar graphToolsBar)
    {
        this.editorPart = editorPart;
        this.graphToolsBar = graphToolsBar;
    }

    @Override
    public void onMousePressed(MouseEvent event)
    {
        setOverLibrary(false);
    }

    @Override
    public void onMouseDragged(MouseEvent event)
    {
        DragSelectedBehavior dragBehavior = getDragBehavior();
        ImportedShapesPanel panel = getLibraryPanel();
        if (dragBehavior == null || panel == null || !dragBehavior.isDraggingNodes())
        {
            setOverLibrary(false);
            return;
        }
        setOverLibrary(isOverLibrary(panel, event));
        if (this.isOverLibrary)
        {
            // The nodes wait where they are, and the view doesn't scroll
            event.consume();
        }
    }

    @Override
    public void onMouseReleased(MouseEvent event)
    {
        DragSelectedBehavior dragBehavior = getDragBehavior();
        ImportedShapesPanel panel = getLibraryPanel();
        boolean isDropped = this.isOverLibrary && dragBehavior != null && panel != null && dragBehavior.isDraggingNodes()
                && isOverLibrary(panel, event);
        setOverLibrary(false);
        if (!isDropped)
        {
            return;
        }
        List<INode> nodes = new ArrayList<INode>(dragBehavior.getDraggedNodes());
        List<IEdge> edges = new ArrayList<IEdge>();
        for (ISelectable anElement : this.editorPart.getSelectionHandler().getSelectedElements())
        {
            if (anElement instanceof IEdge)
            {
                edges.add((IEdge) anElement);
            }
        }
        // Back where they were: the release that follows records nothing
        dragBehavior.cancelDrag();
        DiagramShapeCapture.Result shape = new DiagramShapeCapture(this.editorPart.getGraph()).capture(nodes, edges);
        if (shape != null)
        {
            runAfterGesture(() -> panel.addShape(shape.block(), shape.suggestedName()));
        }
    }

    /**
     * @return true if the mouse of the event is over the section of the custom libraries, which would take the elements
     */
    protected boolean isOverLibrary(ImportedShapesPanel panel, MouseEvent event)
    {
        return panel.isDropPoint(getScreenPoint(event));
    }

    /**
     * Runs the addition to the library once the gesture is over (it may show a message)
     */
    protected void runAfterGesture(Runnable addition)
    {
        SwingUtilities.invokeLater(addition);
    }

    private void setOverLibrary(boolean isOver)
    {
        this.isOverLibrary = isOver;
        ImportedShapesPanel panel = getLibraryPanel();
        if (panel != null)
        {
            panel.setDropHighlighted(isOver);
        }
    }

    private Point getScreenPoint(MouseEvent event)
    {
        Point p = new Point(event.getPoint());
        SwingUtilities.convertPointToScreen(p, event.getComponent());
        return p;
    }

    private DragSelectedBehavior getDragBehavior()
    {
        List<DragSelectedBehavior> behaviors = this.editorPart.getBehaviorManager().getBehaviors(DragSelectedBehavior.class);
        return behaviors.isEmpty() ? null : behaviors.get(0);
    }

    private ImportedShapesPanel getLibraryPanel()
    {
        return this.graphToolsBar instanceof GraphToolsBar ? ((GraphToolsBar) this.graphToolsBar).getImportedShapesPanel() : null;
    }

    private final IEditorPart editorPart;
    private final IGraphToolsBar graphToolsBar;
    private boolean isOverLibrary;
}
