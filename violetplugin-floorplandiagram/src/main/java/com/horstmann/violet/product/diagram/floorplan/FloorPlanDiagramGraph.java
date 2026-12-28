package com.horstmann.violet.product.diagram.floorplan;

import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.ResourceBundle;
import java.util.function.Predicate;

import com.horstmann.violet.framework.file.export.IExportChoice;
import com.horstmann.violet.framework.file.export.IFileViews;
import com.horstmann.violet.framework.file.export.IPagedGraph;
import com.horstmann.violet.framework.shape.ShapeToolFactory;
import com.horstmann.violet.product.diagram.abstracts.IGridSticker;
import com.horstmann.violet.product.diagram.abstracts.Id;
import com.horstmann.violet.product.diagram.abstracts.ToolCategory;
import com.horstmann.violet.product.diagram.abstracts.edge.IEdge;
import com.horstmann.violet.product.diagram.abstracts.node.AbstractNode;
import com.horstmann.violet.product.diagram.abstracts.node.INode;
import com.horstmann.violet.product.diagram.common.FreeTextNode;
import com.horstmann.violet.product.diagram.common.ImageNode;
import com.horstmann.violet.product.diagram.common.LineNode;
import com.horstmann.violet.product.diagram.common.NoteNode;
import com.horstmann.violet.product.diagram.common.ShapeNode;
import com.horstmann.violet.product.diagram.floorplan.building.BuildingPanelBehavior;
import com.horstmann.violet.product.diagram.floorplan.building.DimensionNode;
import com.horstmann.violet.product.diagram.floorplan.building.DormerKind;
import com.horstmann.violet.product.diagram.floorplan.building.DrawPlanBehavior;
import com.horstmann.violet.product.diagram.floorplan.building.DrivewayNode;
import com.horstmann.violet.product.diagram.floorplan.building.FenceNode;
import com.horstmann.violet.product.diagram.floorplan.building.GroundLevelNode;
import com.horstmann.violet.product.diagram.floorplan.building.SoakawayNode;
import com.horstmann.violet.product.diagram.floorplan.building.EditPlacedBehavior;
import com.horstmann.violet.product.diagram.floorplan.building.EditPlanPointsBehavior;
import com.horstmann.violet.product.diagram.floorplan.building.EditRoofBehavior;
import com.horstmann.violet.product.diagram.floorplan.building.EditSectionBehavior;
import com.horstmann.violet.product.diagram.floorplan.building.IBuilding;
import com.horstmann.violet.product.diagram.floorplan.building.MoveOpeningBehavior;
import com.horstmann.violet.product.diagram.floorplan.building.MoveRoomDimensionBehavior;
import com.horstmann.violet.product.diagram.floorplan.building.MoveWallsBehavior;
import com.horstmann.violet.product.diagram.floorplan.building.OpeningKind;
import com.horstmann.violet.product.diagram.floorplan.building.OpeningNode;
import com.horstmann.violet.product.diagram.floorplan.building.PlacedNode;
import com.horstmann.violet.product.diagram.floorplan.building.FacadeSide;
import com.horstmann.violet.product.diagram.floorplan.building.PlanFacade;
import com.horstmann.violet.product.diagram.floorplan.building.PlanFacades;
import com.horstmann.violet.product.diagram.floorplan.building.LevelPicture;
import com.horstmann.violet.product.diagram.floorplan.building.PlanLevel;
import com.horstmann.violet.product.diagram.floorplan.building.PlanOtherSection;
import com.horstmann.violet.product.diagram.floorplan.building.PlanPages;
import com.horstmann.violet.product.diagram.floorplan.building.PlanOverview;
import com.horstmann.violet.product.diagram.floorplan.building.PlanRoofs;
import com.horstmann.violet.product.diagram.floorplan.building.ParkingNode;
import com.horstmann.violet.product.diagram.floorplan.building.PlanSection;
import com.horstmann.violet.product.diagram.floorplan.building.PlanSite;
import com.horstmann.violet.product.diagram.floorplan.building.CompassNode;
import com.horstmann.violet.product.diagram.floorplan.building.PlotNode;
import com.horstmann.violet.product.diagram.floorplan.building.PlanSheet;
import com.horstmann.violet.product.diagram.floorplan.building.PlanVolume;
import com.horstmann.violet.product.diagram.floorplan.building.PlatformNode;
import com.horstmann.violet.product.diagram.floorplan.building.RoofElementKind;
import com.horstmann.violet.product.diagram.floorplan.building.RoofElementNode;
import com.horstmann.violet.product.diagram.floorplan.building.RoofKind;
import com.horstmann.violet.product.diagram.floorplan.building.RoofNode;
import com.horstmann.violet.product.diagram.floorplan.building.RoomNode;
import com.horstmann.violet.product.diagram.floorplan.building.StairsNode;
import com.horstmann.violet.product.diagram.floorplan.building.CanopyNode;
import com.horstmann.violet.product.diagram.floorplan.building.BeamNode;
import com.horstmann.violet.product.diagram.floorplan.building.PostNode;
import com.horstmann.violet.product.diagram.floorplan.building.ClosetNode;
import com.horstmann.violet.product.diagram.floorplan.building.FurnitureKind;
import com.horstmann.violet.product.diagram.floorplan.building.FurnitureNode;
import com.horstmann.violet.product.diagram.floorplan.building.VoidNode;
import com.horstmann.violet.product.diagram.floorplan.building.SurfaceTableNode;
import com.horstmann.violet.product.diagram.floorplan.building.TurnVolumeBehavior;
import com.horstmann.violet.product.diagram.floorplan.building.WallKind;
import com.horstmann.violet.product.diagram.floorplan.building.WallNode;
import com.horstmann.violet.workspace.editorpart.IEditorPart;
import com.horstmann.violet.workspace.editorpart.behavior.IBehaviorProvider;
import com.horstmann.violet.workspace.editorpart.behavior.IEditorPartBehavior;
import com.horstmann.violet.workspace.sidebar.graphtools.IGraphToolsBar;

/**
 * The plan of a building, at 1 px per centimeter, as for a building permit: walls traced by their outside face, merged at their
 * corners, dimensioned by themselves; joinery laid in the walls; rooms with their surface; a table of surfaces; roofs. Then
 * furniture and fittings, drawn in the library files below (see {@link ShapeNode}).
 * <p>
 * The building has a sheet per level, one for its roofs and one for its section, each a graph of its own ({@link PlanSheet}), plus the
 * one of all of them: this graph shows the sheet chosen in the panel at the right ({@link BuildingPanelBehavior}), and hands everything over to it.
 */
public class FloorPlanDiagramGraph implements IBuilding, IBehaviorProvider, IExportChoice, IPagedGraph, IFileViews
{
    @Override
    public List<INode> getNodePrototypes()
    {
        return NODE_PROTOTYPES;
    }

    @Override
    public List<Class<? extends INode>> getNodeClassesWithoutTool()
    {
        return List.of(CompassNode.class);
    }

    @Override
    public List<IEdge> getEdgePrototypes()
    {
        return EDGE_PROTOTYPES;
    }

    @Override
    public List<ToolCategory> getToolCategories()
    {
        return TOOL_CATEGORIES;
    }

    @Override
    public List<IEditorPartBehavior> createBehaviors(IEditorPart editorPart, IGraphToolsBar graphToolsBar)
    {
        List<IEditorPartBehavior> behaviors = new ArrayList<IEditorPartBehavior>();
        behaviors.add(new EditPlanPointsBehavior(editorPart, graphToolsBar));
        EditRoofBehavior editRoofBehavior = new EditRoofBehavior(editorPart, graphToolsBar, this);
        behaviors.add(new MoveRoomDimensionBehavior(editorPart, graphToolsBar)); // the dimensions first: some lie upon the roofs
        behaviors.add(editRoofBehavior);
        behaviors.add(new TurnVolumeBehavior(editorPart, graphToolsBar, this));
        DrawPlanBehavior drawPlanBehavior = new DrawPlanBehavior(editorPart, graphToolsBar);
        BuildingPanelBehavior panelBehavior = new BuildingPanelBehavior(editorPart, graphToolsBar, this, drawPlanBehavior);
        behaviors.add(new MoveWallsBehavior(editorPart, graphToolsBar));
        behaviors.add(new MoveOpeningBehavior(editorPart, graphToolsBar));
        behaviors.add(new EditPlacedBehavior(editorPart, graphToolsBar));
        behaviors.add(new EditSectionBehavior(editorPart, graphToolsBar, this, editRoofBehavior, panelBehavior));
        behaviors.add(drawPlanBehavior);
        behaviors.add(panelBehavior);
        return behaviors;
    }

    /**
     * Makes the ground floor of a new building, or of a file holding its elements directly (a building of a single level)
     */
    private void prepareLevels()
    {
        if (this.ground != null)
        {
            return;
        }
        if (this.levels == null)
        {
            this.levels = new ArrayList<PlanLevel>();
        }
        if (this.levels.isEmpty())
        {
            this.levels.add(new PlanLevel());
        }
        for (PlanLevel aLevel : this.levels)
        {
            aLevel.setBuilding(this);
        }
        int belowGround = this.basements == null ? 0 : this.basements;
        this.ground = this.levels.get(Math.max(0, Math.min(this.levels.size() - 1, belowGround)));
        this.basements = getLevelsBelow();
        this.lastLevel = this.ground;
        this.activeSheet = this.ground;
        if (this.nodes != null)
        {
            for (INode aNode : this.nodes)
            {
                this.ground.changeParent(aNode, null, -1);
            }
        }
        if (this.edges != null)
        {
            for (IEdge anEdge : this.edges)
            {
                this.ground.connect(anEdge, anEdge.getStartNode(), anEdge.getStartLocation(), anEdge.getEndNode(),
                        anEdge.getEndLocation());
            }
        }
        this.nodes = null;
        this.edges = null;
        activate(this.ground);
    }

    private Integer getLevelsBelow()
    {
        int index = this.levels.indexOf(this.ground);
        return index <= 0 ? null : index;
    }

    @Override
    public List<PlanLevel> getLevels()
    {
        prepareLevels();
        return new ArrayList<PlanLevel>(this.levels);
    }

    @Override
    public int getLevelNumber(PlanLevel level)
    {
        prepareLevels();
        return this.levels.indexOf(level) - this.levels.indexOf(this.ground);
    }

    @Override
    public int getElevation(PlanLevel level)
    {
        prepareLevels();
        int index = this.levels.indexOf(level);
        int groundIndex = this.levels.indexOf(this.ground);
        int elevation = 0;
        for (int i = groundIndex; i < index; i++)
        {
            elevation += this.levels.get(i).getStructureHeight() + this.levels.get(i + 1).getFloorThickness();
        }
        for (int i = groundIndex; i > index && i > 0; i--)
        {
            elevation -= this.levels.get(i).getFloorThickness() + this.levels.get(i - 1).getStructureHeight();
        }
        return elevation;
    }

    @Override
    public PlanLevel addLevel(boolean isAbove)
    {
        prepareLevels();
        int index = !isAbove ? 0 : this.levels.size() - (getAttic() == null ? 0 : 1);
        PlanLevel neighbor = this.levels.get(isAbove ? index - 1 : 0);
        PlanLevel level = new PlanLevel();
        level.setBuilding(this);
        this.levels.add(index, level);
        this.basements = getLevelsBelow();
        if (isAbove)
        {
            level.copyOutsideWalls(neighbor);
        }
        activate(level);
        return level;
    }

    @Override
    public PlanLevel getAttic()
    {
        prepareLevels();
        PlanLevel highest = this.levels.get(this.levels.size() - 1);
        return highest.getAttic() ? highest : null;
    }

    @Override
    public PlanLevel addAttic()
    {
        PlanLevel attic = getAttic();
        if (attic == null)
        {
            attic = addLevel(true);
            attic.setAttic(true);
        }
        return attic;
    }

    @Override
    public void removeLevel(PlanLevel level)
    {
        prepareLevels();
        int index = this.levels.indexOf(level);
        if (index < 0 || level == this.ground)
        {
            return;
        }
        int groundIndex = this.levels.indexOf(this.ground);
        activate(this.levels.get(index > groundIndex ? index - 1 : index + 1));
        this.levels.remove(level);
        this.basements = getLevelsBelow();
    }

    @Override
    public Object getLevelsState()
    {
        Map<PlanLevel, List<Object>> settings = new LinkedHashMap<PlanLevel, List<Object>>();
        for (PlanLevel aLevel : getLevels())
        {
            settings.put(aLevel, aLevel.getSettings());
        }
        return new LevelsState(settings, getActiveSheet(), this.site);
    }

    @Override
    public void setLevelsState(Object state)
    {
        LevelsState levelsState = (LevelsState) state;
        this.levels.clear();
        for (Map.Entry<PlanLevel, List<Object>> anEntry : levelsState.settings().entrySet())
        {
            this.levels.add(anEntry.getKey());
            anEntry.getKey().setSettings(anEntry.getValue());
        }
        this.site = levelsState.site();
        this.basements = getLevelsBelow();
        if (!this.levels.contains(this.lastLevel))
        {
            this.lastLevel = this.ground;
        }
        activate(levelsState.activeSheet());
    }

    /**
     * The levels, lowest first, with their settings, and the sheet shown
     */
    private record LevelsState(Map<PlanLevel, List<Object>> settings, PlanSheet activeSheet, PlanSite site)
    {
    }

    @Override
    public PlanSection getSection()
    {
        if (this.section == null)
        {
            this.section = new PlanSection();
        }
        if (this.section.getBuilding() != this)
        {
            this.section.setBuilding(this);
        }
        return this.section;
    }

    @Override
    public List<PlanFacade> getFacades()
    {
        if (this.facades == null)
        {
            this.facades = new ArrayList<PlanFacade>();
        }
        for (FacadeSide aSide : FacadeSide.values())
        {
            int rank = aSide.ordinal();
            if (rank >= this.facades.size() || this.facades.get(rank).getFacadeSide() != aSide)
            {
                this.facades.add(rank, new PlanFacade(aSide));
            }
            if (this.facades.get(rank).getBuilding() != this)
            {
                this.facades.get(rank).setBuilding(this);
            }
        }
        return this.facades;
    }

    @Override
    public PlanRoofs getRoofs()
    {
        if (this.roofs == null)
        {
            this.roofs = new PlanRoofs();
        }
        if (this.roofs.getBuilding() != this)
        {
            this.roofs.setBuilding(this);
        }
        return this.roofs;
    }

    @Override
    public PlanSite getSite()
    {
        if (this.site != null && this.site.getBuilding() != this)
        {
            this.site.setBuilding(this);
        }
        return this.site;
    }

    @Override
    public PlanSite addSite()
    {
        prepareLevels();
        if (this.site == null)
        {
            this.site = new PlanSite();
            this.site.setBuilding(this);
            this.site.layPlot();
        }
        activate(this.site);
        return this.site;
    }

    @Override
    public void removeSite()
    {
        if (this.site != null)
        {
            boolean isShown = getActiveSheet() == this.site;
            this.site = null;
            this.isSiteLast = false;
            if (isShown)
            {
                activate(getLastLevel());
            }
        }
    }

    @Override
    public PlanOverview getOverview()
    {
        prepareLevels();
        if (this.overview == null)
        {
            this.overview = new PlanOverview();
            this.overview.setBuilding(this);
        }
        return this.overview;
    }

    @Override
    public List<ExportedView> getExportedViews()
    {
        List<PlanSheet> sheets = new ArrayList<PlanSheet>(getLevels());
        sheets.add(getRoofs());
        if (getSite() != null)
        {
            sheets.add(getSite());
        }
        sheets.add(getSection());
        sheets.removeIf(aSheet -> aSheet.getOwnBounds() == null);
        if (sheets.size() > 1)
        {
            sheets.add(0, getOverview());
        }
        if (getFacades().get(0).getOwnBounds() != null)
        {
            if (this.facadesTogether == null)
            {
                this.facadesTogether = new PlanFacades();
                this.facadesTogether.setBuilding(this);
            }
            sheets.add(this.facadesTogether);
        }
        if (!getVolume().isEmpty())
        {
            sheets.add(getVolume());
        }
        sheets.remove(getActiveSheet());
        sheets.add(0, getActiveSheet());
        return sheets.stream().map(aSheet -> new ExportedView(aSheet.getTitle(), aSheet)).toList();
    }

    /**
     * @return the section across the building then the one along it: the one of the panel and the other
     */
    private List<PlanSection> getBothSections()
    {
        if (this.otherSection == null)
        {
            this.otherSection = new PlanOtherSection();
            this.otherSection.setBuilding(this);
        }
        PlanSection main = getSection();
        return main.isLengthwise() ? List.of(this.otherSection, main) : List.of(main, this.otherSection);
    }

    /**
     * The document of a building permit
     */
    @Override
    public List<Page> getPages()
    {
        prepareLevels();
        return new PlanPages(this, getBothSections()).create();
    }

    /**
     * The volume, which the reader of the file turns, the plans, the sections and the facades
     */
    @Override
    public List<FileView> getFileViews()
    {
        List<FileView> views = new ArrayList<FileView>();
        if (getVolume().isEmpty())
        {
            return views;
        }
        views.add(new FileView(getVolume().getTitle(), "volume", getVolume(), getVolume().toViewerData(), false));
        if (getSite() != null)
        {
            views.add(new FileView(getSite().getTitle(), "site", getSite(), null, false));
        }
        for (PlanLevel aLevel : getLevels())
        {
            if (aLevel.getOwnBounds() != null)
            {
                views.add(new FileView(aLevel.getTitle(), "plans", new LevelPicture(aLevel, true), null, true));
            }
        }
        if (!getRoofs().getRoofNodes().isEmpty())
        {
            views.add(new FileView(getRoofs().getTitle(), "plans", getRoofs(), null, true));
        }
        for (PlanSection aSection : getBothSections())
        {
            views.add(new FileView(PlanPages.getTitle(aSection), "sections", aSection, null, false));
        }
        for (PlanFacade aFacade : getFacades())
        {
            views.add(new FileView(aFacade.getTitle(), "facades", aFacade, null, false));
        }
        return views;
    }

    @Override
    public PlanVolume getVolume()
    {
        prepareLevels();
        if (this.volume == null)
        {
            this.volume = new PlanVolume();
            this.volume.setBuilding(this);
        }
        return this.volume;
    }

    @Override
    public PlanSheet getActiveSheet()
    {
        prepareLevels();
        if (!isShowable(this.activeSheet))
        {
            this.activeSheet = getLastPlan();
        }
        return this.activeSheet;
    }

    @Override
    public PlanLevel getLastLevel()
    {
        prepareLevels();
        return this.lastLevel;
    }

    @Override
    public PlanSheet getLastPlan()
    {
        prepareLevels();
        return this.isRoofsLast ? getRoofs() : this.isSiteLast && this.site != null ? getSite() : this.lastLevel;
    }

    @Override
    public void setLastPlan(PlanSheet plan)
    {
        PlanSheet shown = getActiveSheet();
        activate(plan);
        if (!(shown instanceof PlanLevel) && shown != this.roofs && shown != this.site)
        {
            activate(shown);
        }
    }

    @Override
    public PlanSheet getSelectedPlan()
    {
        return this.isPlanUnselected ? null : getLastPlan();
    }

    @Override
    public void unselectPlan()
    {
        this.isPlanUnselected = true;
    }

    private boolean isShowable(PlanSheet sheet)
    {
        return sheet != null && (sheet == this.volume || sheet == this.roofs
                || sheet == this.site || sheet == this.section || this.levels.contains(sheet) || sheet instanceof PlanFacade && getFacades().contains(sheet));
    }

    @Override
    public void activate(PlanSheet sheet)
    {
        if (!isShowable(sheet))
        {
            return;
        }
        this.activeSheet = sheet;
        boolean isPlan = sheet instanceof PlanLevel || sheet == this.roofs || sheet == this.site;
        this.isRoofsLast = sheet == this.roofs || this.isRoofsLast && !isPlan;
        this.isSiteLast = sheet == this.site || this.isSiteLast && !isPlan;
        this.isPlanUnselected = this.isPlanUnselected && !isPlan;
        if (sheet instanceof PlanLevel)
        {
            this.lastLevel = (PlanLevel) sheet;
        }
    }

    @Override
    public boolean isSilhouette(PlanLevel level, PlanLevel below)
    {
        int number = getLevelNumber(below);
        boolean isUsual = number != 0 && getLevelNumber(level) == (number > 0 ? number - 1 : number + 1);
        return level != below && this.silhouettes.getOrDefault(level, isUsual);
    }

    @Override
    public void setSilhouette(PlanLevel level, boolean isShown)
    {
        this.silhouettes.put(level, isShown);
    }

    @Override
    public List<PlanLevel> getSilhouettes(PlanLevel level)
    {
        List<PlanLevel> shown = getLevels();
        shown.removeIf(aLevel -> !isSilhouette(aLevel, level));
        return shown;
    }

    /**
     * @return the sheet a node belongs to, or belonged to before it was removed; null for a node of none (a new one)
     */
    private PlanSheet findSheet(INode node)
    {
        prepareLevels();
        if (node == null || !(node.getGraph() instanceof PlanSheet))
        {
            return null;
        }
        PlanSheet sheet = (PlanSheet) node.getGraph();
        return isShowable(sheet) ? sheet : null;
    }

    /**
     * @return the sheet a node belongs to, else the one shown
     */
    private PlanSheet getSheetOf(INode node)
    {
        PlanSheet sheet = findSheet(node);
        return sheet == null ? getActiveSheet() : sheet;
    }

    /**
     * An element put back by an undo goes back on its own sheet, which is then shown; a new one goes on the sheet shown
     */
    @Override
    public boolean addNode(INode newNode, Point2D p)
    {
        PlanSheet sheet = getSheetOf(newNode);
        Id formerId = findSheet(newNode) == null ? null : newNode.getId();
        boolean isAdded = sheet.addNode(newNode, p);
        if (formerId != null)
        {
            // Put back, it is the same element: what was chosen for its dimensions is still its own
            newNode.setId(formerId);
        }
        if (isAdded && sheet != getActiveSheet())
        {
            activate(sheet);
        }
        return isAdded;
    }

    @Override
    public boolean canAddNode(INode newNode, Point2D p)
    {
        return getActiveSheet().canAddNode(newNode, p);
    }

    @Override
    public Shape getDropShape(INode node, Point2D p)
    {
        return getActiveSheet().getDropShape(node, p);
    }

    @Override
    public void removeNode(INode... nodesToRemove)
    {
        Map<PlanSheet, List<INode>> nodesBySheet = new LinkedHashMap<PlanSheet, List<INode>>();
        for (INode aNode : nodesToRemove)
        {
            nodesBySheet.computeIfAbsent(getSheetOf(aNode), aSheet -> new ArrayList<INode>()).add(aNode);
        }
        for (Map.Entry<PlanSheet, List<INode>> anEntry : nodesBySheet.entrySet())
        {
            anEntry.getKey().removeNode(anEntry.getValue().toArray(new INode[0]));
        }
    }

    @Override
    public void changeParent(INode node, INode newParent, int rank)
    {
        getSheetOf(node).changeParent(node, newParent, rank);
    }

    @Override
    public int getRank(INode node)
    {
        return getSheetOf(node).getRank(node);
    }

    @Override
    public boolean connect(IEdge e, INode start, Point2D startLocation, INode end, Point2D endLocation)
    {
        return getSheetOf(start).connect(e, start, startLocation, end, endLocation);
    }

    @Override
    public void removeEdge(IEdge... edgesToRemove)
    {
        for (IEdge anEdge : edgesToRemove)
        {
            getSheetOf(anEdge.getStartNode()).removeEdge(anEdge);
        }
    }

    @Override
    public Collection<INode> getAllNodes()
    {
        return getActiveSheet().getAllNodes();
    }

    @Override
    public Collection<IEdge> getAllEdges()
    {
        return getActiveSheet().getAllEdges();
    }

    @Override
    public List<IEdge> getEdgePrototypes(INode start, INode end)
    {
        return getActiveSheet().getEdgePrototypes(start, end);
    }

    @Override
    public boolean isEdgeAllowed(IEdge edge, INode start, INode end)
    {
        return getActiveSheet().isEdgeAllowed(edge, start, end);
    }

    @Override
    public boolean canStartEdge(IEdge edge, INode start)
    {
        return getActiveSheet().canStartEdge(edge, start);
    }

    /**
     * But in the volume, which a drag turns
     */
    @Override
    public boolean isViewMovedByDrag()
    {
        return !(getActiveSheet() instanceof PlanVolume);
    }

    @Override
    public boolean isLinkHandleShown(INode node)
    {
        return false;
    }

    @Override
    public INode findNewParentOnDrop(INode draggedNode, Point2D p)
    {
        return getActiveSheet().findNewParentOnDrop(draggedNode, p);
    }

    @Override
    public INode findNode(Id id)
    {
        return getActiveSheet().findNode(id);
    }

    @Override
    public INode findNode(Point2D p)
    {
        return getActiveSheet().findNode(p);
    }

    @Override
    public INode findNodeUnderMarkers(Point2D p)
    {
        return getActiveSheet().findNodeUnderMarkers(p);
    }

    @Override
    public IEdge findEdge(Id id)
    {
        return getActiveSheet().findEdge(id);
    }

    @Override
    public IEdge findEdge(Point2D p)
    {
        return getActiveSheet().findEdge(p);
    }

    @Override
    public void draw(Graphics2D g2)
    {
        draw(g2, null);
    }

    @Override
    public void draw(Graphics2D g2, Predicate<Object> isDrawn)
    {
        getActiveSheet().draw(g2, isDrawn);
    }

    @Override
    public Predicate<Object> getChangingElements(Collection<INode> movingNodes, Collection<IEdge> movingEdges)
    {
        return getActiveSheet().getChangingElements(movingNodes, movingEdges);
    }

    @Override
    public Rectangle2D getClipBounds()
    {
        return getActiveSheet().getClipBounds();
    }

    @Override
    public void setBounds(Rectangle2D newValue)
    {
        getActiveSheet().setBounds(newValue);
    }

    @Override
    public IGridSticker getGridSticker()
    {
        if (this.gridSticker == null)
        {
            this.gridSticker = new IGridSticker()
            {
                @Override
                public Rectangle2D snap(Rectangle2D r)
                {
                    return r;
                }

                @Override
                public Point2D snap(Point2D p)
                {
                    return p;
                }
            };
        }
        return this.gridSticker;
    }

    @Override
    public void setGridSticker(IGridSticker newValue)
    {
        this.gridSticker = newValue;
    }

    private static final List<ToolCategory> TOOL_CATEGORIES = new ArrayList<ToolCategory>();

    static
    {
        ResourceBundle rs = ResourceBundle.getBundle("properties.FloorPlanDiagramGraphStrings", Locale.getDefault());
        // One tool per thing: its variants (one leaf, mansard, one slope...) are chosen in its properties
        Map<String, INode> walls = new LinkedHashMap<String, INode>();
        walls.put("wall.exterior", new WallNode(WallKind.EXTERIOR));
        walls.put("wall.interior", new WallNode(WallKind.INTERIOR));
        walls.put("wall.partition", new WallNode(WallKind.PARTITION));
        walls.values().forEach(aWall -> ((WallNode) aWall).enableToolIcon());
        PostNode post = new PostNode();
        post.enableToolIcon();
        walls.put("post", post);
        BeamNode beam = new BeamNode();
        beam.enableToolIcon();
        walls.put("beam", beam);
        Map<String, INode> openings = new LinkedHashMap<String, INode>();
        openings.put("opening.window", new OpeningNode(OpeningKind.WINDOW, 120, 115, 2));
        openings.put("opening.frenchwindow", new OpeningNode(OpeningKind.FRENCH_WINDOW, 140, 215, 2));
        openings.put("opening.slidingbay", new OpeningNode(OpeningKind.SLIDING_BAY, 240, 215, 2));
        openings.put("opening.entrydoor", new OpeningNode(OpeningKind.ENTRY_DOOR, 90, 215, 1));
        openings.put("opening.interiordoor", new OpeningNode(OpeningKind.INTERIOR_DOOR, 73, 204, 1));
        openings.put("opening.doorway", new OpeningNode(OpeningKind.DOORWAY, 90, 215, 1));
        openings.put("opening.garagedoor", new OpeningNode(OpeningKind.GARAGE_DOOR, 240, 200, 1));
        openings.put("opening.porthole", new OpeningNode(OpeningKind.PORTHOLE, 60, 60, 1));
        openings.values().forEach(anOpening -> ((OpeningNode) anOpening).enableToolIcon());
        Map<String, INode> rooms = new LinkedHashMap<String, INode>();
        RoomNode room = new RoomNode();
        room.enableToolIcon();
        rooms.put("room", room);
        DimensionNode dimension = new DimensionNode();
        dimension.enableToolIcon();
        rooms.put("dimension", dimension);
        SurfaceTableNode table = new SurfaceTableNode();
        table.enableToolIcon();
        rooms.put("table", table);
        Map<String, INode> stairs = new LinkedHashMap<String, INode>();
        stairs.put("stairs", new StairsNode());
        stairs.put("platform", new PlatformNode());
        stairs.put("canopy", new CanopyNode());
        stairs.put("void", new VoidNode());
        stairs.values().forEach(aNode -> ((PlacedNode) aNode).enableToolIcon());
        ClosetNode closet = new ClosetNode();
        closet.enableToolIcon();
        rooms.put("closet", closet);
        Map<String, INode> roofs = new LinkedHashMap<String, INode>();
        roofs.put("roof.twoslopes", new RoofNode(RoofKind.TWO_SLOPES));
        roofs.put("roof.fourslopes", new RoofNode(RoofKind.FOUR_SLOPES));
        roofs.put("roof.flat", new RoofNode(RoofKind.FLAT));
        roofs.values().forEach(aRoof -> ((RoofNode) aRoof).enableToolIcon());
        Map<String, INode> onRoofs = new LinkedHashMap<String, INode>();
        onRoofs.put("roof.skylight", new RoofElementNode(RoofElementKind.SKYLIGHT));
        onRoofs.put("roof.dormer", new RoofElementNode(DormerKind.GABLED));
        onRoofs.put("roof.chimney", new RoofElementNode(RoofElementKind.CHIMNEY));
        onRoofs.put("roof.solar", new RoofElementNode(RoofElementKind.SOLAR_PANELS));
        onRoofs.values().forEach(anElement -> ((RoofElementNode) anElement).enableToolIcon());
        roofs.putAll(onRoofs);
        TOOL_CATEGORIES.add(createCategory(rs, "walls", walls));
        TOOL_CATEGORIES.add(createCategory(rs, "openings", openings));
        TOOL_CATEGORIES.add(createCategory(rs, "stairs", stairs));
        TOOL_CATEGORIES.add(createCategory(rs, "measures", rooms));
        TOOL_CATEGORIES.add(createCategory(rs, "roofs", roofs));
        TOOL_CATEGORIES.add(createCategory(rs, "furniture", createFurniture(FurnitureKind.TABLE, FurnitureKind.SOFA, FurnitureKind.BED,
                FurnitureKind.STORAGE, FurnitureKind.DESK, FurnitureKind.TELEVISION, FurnitureKind.FIREPLACE)));
        TOOL_CATEGORIES.add(createCategory(rs, "kitchen", createFurniture(FurnitureKind.KITCHEN, FurnitureKind.ISLAND,
                FurnitureKind.WASHING_MACHINE, FurnitureKind.BATHTUB, FurnitureKind.SHOWER, FurnitureKind.TOILET,
                FurnitureKind.WASHBASIN)));
        Map<String, INode> outside = new LinkedHashMap<String, INode>();
        outside.put("plot", new PlotNode());
        outside.put("groundlevel", new GroundLevelNode());
        outside.put("driveway", new DrivewayNode());
        outside.put("parking", new ParkingNode());
        outside.put("fence", new FenceNode());
        outside.put("soakaway", new SoakawayNode());
        outside.values().forEach(aNode -> ((PlacedNode) aNode).enableToolIcon());
        outside.putAll(createFurniture(FurnitureKind.TREE, FurnitureKind.CAR, FurnitureKind.POOL));
        TOOL_CATEGORIES.add(createCategory(rs, "outside", outside));
    }

    private static Map<String, INode> createFurniture(FurnitureKind... kinds)
    {
        Map<String, INode> tools = new LinkedHashMap<String, INode>();
        for (FurnitureKind aKind : kinds)
        {
            FurnitureNode furniture = new FurnitureNode(aKind);
            furniture.enableToolIcon();
            tools.put("furniture." + aKind.name().toLowerCase(Locale.ROOT), furniture);
        }
        return tools;
    }

    /**
     * @param tools the prototypes by the key of their texts: a short name, and what they are for
     */
    private static ToolCategory createCategory(ResourceBundle rs, String key, Map<String, INode> tools)
    {
        List<String> descriptions = new ArrayList<String>();
        tools.forEach((aTool, aPrototype) -> {
            ((AbstractNode) aPrototype).setToolTip(rs.getString("plan.tool." + aTool));
            descriptions.add(rs.getString("plan.tool." + aTool + ".tooltip"));
        });
        return new ToolCategory(rs.getString("plan.category." + key), new ArrayList<Object>(tools.values()), descriptions, true);
    }

    /** What a plan takes among the common elements: writing on it, laying a picture, drawing a line; no box nor link */
    private static final List<INode> NODE_PROTOTYPES = new ShapeToolFactory().createNodePrototypes(TOOL_CATEGORIES,
            List.of(FreeTextNode.class, NoteNode.class, ImageNode.class, LineNode.class));

    /** Nothing is linked on a plan (those of older files are still read) */
    private static final List<IEdge> EDGE_PROTOTYPES = List.of();

    /** The levels, lowest first */
    private List<PlanLevel> levels;

    /** How many of them lie below the ground floor, null for none */
    private Integer basements;

    /** The roofs of all the levels */
    private PlanRoofs roofs;

    private PlanSection section;

    private PlanSite site;

    private List<PlanFacade> facades;

    /** The elements of a file of a single level, written without its levels: read only, they go on the ground floor */
    private List<INode> nodes;

    private List<IEdge> edges;

    private transient PlanLevel ground;

    private transient PlanSheet activeSheet;

    /** The level shown last */
    private transient PlanLevel lastLevel;

    private transient PlanOverview overview;

    private transient PlanVolume volume;

    private transient PlanFacades facadesTogether;

    /** The section the user didn't choose, for the pages and the views of the file */
    private transient PlanOtherSection otherSection;

    /** The levels the user chose to draw in shadow, or not */
    private transient Map<PlanLevel, Boolean> silhouettes = new HashMap<PlanLevel, Boolean>();

    /** True if the roofs were shown after the last level */
    private transient boolean isRoofsLast;

    /** True while the site is the plan shown last */
    private transient boolean isSiteLast;

    /** True once the user has unselected the storey in the volume */
    private transient boolean isPlanUnselected;

    private transient IGridSticker gridSticker;
}
