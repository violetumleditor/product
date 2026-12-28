package com.horstmann.violet.product.diagram.floorplan.building;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

import javax.swing.undo.AbstractUndoableEdit;
import javax.swing.undo.UndoableEdit;

import com.horstmann.violet.product.diagram.abstracts.edge.IEdge;
import com.horstmann.violet.product.diagram.abstracts.node.INode;
import com.horstmann.violet.product.diagram.abstracts.node.IUndoableStateNode;

/**
 * What all the plans of a building hold at a moment: a gesture on the section changes them without showing them, and is undone by
 * putting back what they held before it
 */
final class BuildingSnapshot
{
    BuildingSnapshot(IBuilding building)
    {
        this.building = building;
        this.sheets = new ArrayList<PlanSheet>(building.getLevels());
        this.sheets.add(building.getRoofs());
        if (building.getSite() != null)
        {
            this.sheets.add(building.getSite());
        }
        for (PlanSheet aSheet : this.sheets)
        {
            List<Place> sheetPlaces = new ArrayList<Place>();
            for (INode aNode : aSheet.getAllNodes())
            {
                sheetPlaces.add(new Place(aNode, aNode.getParent(), aSheet.getRank(aNode), getState(aNode)));
            }
            this.places.add(sheetPlaces);
            List<Link> sheetLinks = new ArrayList<Link>();
            for (IEdge anEdge : aSheet.getAllEdges())
            {
                sheetLinks.add(new Link(anEdge, anEdge.getStartNode(), anEdge.getEndNode()));
            }
            this.links.add(sheetLinks);
        }
    }

    private record Place(INode node, INode parent, int rank, Object state)
    {
    }

    private record Link(IEdge edge, INode start, INode end)
    {
    }

    private Object getState(INode node)
    {
        return node instanceof IUndoableStateNode ? ((IUndoableStateNode) node).getUndoState()
                : node instanceof OpeningNode ? ((OpeningNode) node).getPlaceState() : node.getLocation();
    }

    /**
     * @return the undoable edit of what changed since then, null if nothing did
     */
    UndoableEdit createEdit()
    {
        BuildingSnapshot after = new BuildingSnapshot(this.building);
        return this.places.equals(after.places) && this.links.equals(after.links) ? null : new Edit(this, after);
    }

    /**
     * Puts everything back
     */
    void restore()
    {
        for (int i = 0; i < this.sheets.size(); i++)
        {
            PlanSheet sheet = this.sheets.get(i);
            List<Place> sheetPlaces = this.places.get(i);
            List<INode> added = new ArrayList<INode>(sheet.getAllNodes());
            sheetPlaces.forEach(aPlace -> added.remove(aPlace.node()));
            if (!added.isEmpty())
            {
                sheet.removeNode(added.toArray(new INode[0]));
            }
            // What holds the others first
            sheetPlaces.stream().filter(aPlace -> aPlace.parent() == null).forEach(aPlace -> putBack(sheet, aPlace));
            sheetPlaces.stream().filter(aPlace -> aPlace.parent() != null).forEach(aPlace -> putBack(sheet, aPlace));
            for (Place aPlace : sheetPlaces)
            {
                setState(aPlace.node(), aPlace.state());
            }
            Collection<IEdge> edges = sheet.getAllEdges();
            for (Link aLink : this.links.get(i))
            {
                if (!edges.contains(aLink.edge()))
                {
                    sheet.connect(aLink.edge(), aLink.start(), aLink.edge().getStartLocation(), aLink.end(), aLink.edge().getEndLocation());
                }
            }
        }
    }

    private void putBack(PlanSheet sheet, Place place)
    {
        if (place.node().getParent() != place.parent() || sheet.getRank(place.node()) < 0)
        {
            sheet.changeParent(place.node(), place.parent(), place.rank());
        }
    }

    private void setState(INode node, Object state)
    {
        if (getState(node).equals(state))
        {
            return;
        }
        if (node instanceof IUndoableStateNode)
        {
            ((IUndoableStateNode) node).setUndoState(state);
        }
        else if (node instanceof OpeningNode)
        {
            ((OpeningNode) node).setPlaceState(state);
        }
    }

    private static final class Edit extends AbstractUndoableEdit
    {
        Edit(BuildingSnapshot before, BuildingSnapshot after)
        {
            this.before = before;
            this.after = after;
        }

        @Override
        public void undo()
        {
            super.undo();
            this.before.restore();
        }

        @Override
        public void redo()
        {
            super.redo();
            this.after.restore();
        }

        private final BuildingSnapshot before;

        private final BuildingSnapshot after;
    }

    private final IBuilding building;

    private final List<PlanSheet> sheets;

    private final List<List<Place>> places = new ArrayList<List<Place>>();

    private final List<List<Link>> links = new ArrayList<List<Link>>();
}
