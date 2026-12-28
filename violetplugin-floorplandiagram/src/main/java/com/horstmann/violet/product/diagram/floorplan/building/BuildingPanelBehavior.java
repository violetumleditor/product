package com.horstmann.violet.product.diagram.floorplan.building;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.Window;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.event.HierarchyEvent;
import java.awt.event.MouseEvent;
import java.awt.geom.Area;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;
import java.text.MessageFormat;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import javax.swing.JComponent;
import javax.swing.JCheckBoxMenuItem;
import javax.swing.JMenu;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;
import javax.swing.JPopupMenu;
import javax.swing.JScrollPane;
import javax.swing.SwingUtilities;
import javax.swing.undo.AbstractUndoableEdit;

import com.horstmann.violet.framework.dialog.DialogFactory;
import com.horstmann.violet.framework.injection.bean.ManiocFramework.BeanInjector;
import com.horstmann.violet.framework.injection.bean.ManiocFramework.InjectedBean;
import com.horstmann.violet.framework.propertyeditor.CustomPropertyEditor;
import com.horstmann.violet.product.diagram.abstracts.ISelectable;
import com.horstmann.violet.product.diagram.abstracts.edge.IEdge;
import com.horstmann.violet.product.diagram.abstracts.node.INode;
import com.horstmann.violet.workspace.editorpart.EditorPart;
import com.horstmann.violet.workspace.editorpart.IEditorPart;
import com.horstmann.violet.workspace.editorpart.IEditorPartSelectionHandler;
import com.horstmann.violet.workspace.editorpart.behavior.AbstractEditorPartBehavior;
import com.horstmann.violet.workspace.editorpart.behavior.AutoSaveBehavior;
import com.horstmann.violet.workspace.editorpart.behavior.BehaviorUtils;
import com.horstmann.violet.workspace.editorpart.behavior.EditSelectedBehavior;
import com.horstmann.violet.workspace.editorpart.behavior.EditTextInPlaceBehavior;
import com.horstmann.violet.workspace.editorpart.behavior.TypeTextOnSelectedNodeBehavior;
import com.horstmann.violet.workspace.sidebar.graphtools.GraphTool;
import com.horstmann.violet.workspace.sidebar.graphtools.IGraphToolsBar;
import com.horstmann.violet.workspace.sidebar.graphtools.IGraphToolsBarListener;

/**
 * Puts the building beside its plan ({@link BuildingPanel}) and shows what is chosen there: the plan of a level or the roofs in the
 * large view, the volume, the section and a facade in the small pictures. The volume and the plan exchange their places, the section
 * and the facades are enlarged from theirs, which they keep, and leave the large view the same way. The section
 * is turned or looked at from the other side, the levels are added, changed or removed; each change is undoable.
 */
public class BuildingPanelBehavior extends AbstractEditorPartBehavior
{
    public BuildingPanelBehavior(IEditorPart editorPart, IGraphToolsBar graphToolsBar, IBuilding building, DrawPlanBehavior drawPlanBehavior)
    {
        BeanInjector.getInjector().inject(this);
        this.editorPart = editorPart;
        this.graphToolsBar = graphToolsBar;
        this.building = building;
        this.drawPlanBehavior = drawPlanBehavior;
        graphToolsBar.addListener(new IGraphToolsBarListener()
        {
            @Override
            public void toolSelectionChanged(GraphTool selectedTool)
            {
                showLevelFor(selectedTool);
            }
        });
        this.surfacesCard = new SurfacesCard(building, this::showRoom, this::selectRoom, this::updateContent);
        this.volumeCard = createCard();
        this.sectionCard = createCard();
        this.facadeCard = createCard();
        this.panel = new BuildingPanel(this.surfacesCard, this.volumeCard, this.sectionCard, this.facadeCard);
        refresh();
        install();
        editorPart.getSwingComponent().addHierarchyListener(e -> {
            if ((e.getChangeFlags() & HierarchyEvent.PARENT_CHANGED) != 0)
            {
                install();
            }
        });
    }

    private PictureCard createCard()
    {
        // The plans lie in front of the storeys drawn
        return new PictureCard(new BuildingPicture(this.building, this::choosePlan, this::enlarge, this::updateContent));
    }

    /**
     * Puts the panel beside the editor, once this one is in its scroll pane
     */
    private void install()
    {
        JScrollPane scrollPane = (JScrollPane) SwingUtilities.getAncestorOfClass(JScrollPane.class,
                this.editorPart.getSwingComponent());
        if (scrollPane == null || SwingUtilities.isDescendingFrom(this.panel, scrollPane))
        {
            return;
        }
        this.panel.install(scrollPane);
        scrollPane.addComponentListener(new ComponentAdapter()
        {
            @Override
            public void componentResized(ComponentEvent e)
            {
                followWidth(scrollPane.getParent() == null ? scrollPane.getWidth() : scrollPane.getParent().getWidth());
            }
        });
    }

    /**
     * Folds the panel when the window becomes narrow, unfolds it when it becomes wide enough, as the side bar does; in between, it
     * stays as the user left it
     */
    private void followWidth(int width)
    {
        boolean isNarrowNow = width < NARROW_WIDTH;
        if (width > 0 && (this.isNarrow == null || this.isNarrow != isNarrowNow))
        {
            this.isNarrow = isNarrowNow;
            this.panel.setOpen(!isNarrowNow);
        }
    }

    BuildingPanel getPanel()
    {
        return this.panel;
    }

    /**
     * Whatever changed the sheets (a level added, an undo), the panel is brought up to date once the plan is painted
     */
    @Override
    public void onPaint(Graphics2D g2)
    {
        paintShownRoom(g2);
        paintTitle(g2);
        paintHint(g2);
        this.surfacesCard.update();
        this.panel.getCards().forEach(aCard -> aCard.getPicture().update());
        if (!getSignature().equals(this.shownSignature) && !this.isRefreshAsked)
        {
            this.isRefreshAsked = true;
            SwingUtilities.invokeLater(() -> {
                this.isRefreshAsked = false;
                refresh();
            });
        }
    }

    private List<Object> getSignature()
    {
        List<Object> signature = new ArrayList<Object>();
        signature.add(this.building.getActiveSheet());
        signature.add(this.building.getLastPlan());
        signature.add(this.building.getSelectedPlan());
        signature.add(getPitch());
        signature.add(this.building.getRoofs().isRoomUnder());
        signature.add(this.building.getSite() != null);
        signature.add(this.building.getSection().getChoice());
        signature.add(this.building.getSection().getSide());
        for (PlanLevel aLevel : this.building.getLevels())
        {
            signature.add(aLevel);
            signature.add(aLevel.getTitle());
            signature.add(aLevel.getElevation());
            signature.add(aLevel.getAltitude());
            signature.add(aLevel.getCeilingHeight());
            signature.add(this.building.isSilhouette(aLevel, this.building.getLastLevel()));
        }
        return signature;
    }

    /**
     * @return the figures of the building shown below its views
     */
    public BuildingSurfaces getSurfaces()
    {
        return this.surfacesCard.getSurfaces();
    }

    private void updateContent()
    {
        this.panel.updateContent();
    }

    /**
     * Lights up a room of the plan while the mouse is over its line in the list
     *
     * @param room its place, null for none
     */
    private void showRoom(Area room)
    {
        this.shownRoom = room;
        ((EditorPart) this.editorPart).repaintView(); // nothing changes on the plan
    }

    private void paintShownRoom(Graphics2D g2)
    {
        if (this.shownRoom == null || isPictureEnlarged())
        {
            return;
        }
        Color oldColor = g2.getColor();
        g2.setColor(new Color(PlanDrawing.VIOLET.getRed(), PlanDrawing.VIOLET.getGreen(), PlanDrawing.VIOLET.getBlue(), 60));
        g2.fill(this.shownRoom);
        g2.setColor(oldColor);
    }

    /**
     * Selects a room on its plan, brought into view: its properties are at hand
     */
    private void selectRoom(RoomNode room)
    {
        if (room.getGraph() != this.building.getActiveSheet())
        {
            show((PlanSheet) room.getGraph());
        }
        this.editorPart.getSelectionHandler().clearSelection();
        this.editorPart.getSelectionHandler().addSelectedElement(room);
        Rectangle2D bounds = room.getBounds();
        this.editorPart.ensureVisible(new Rectangle2D.Double(room.getLocationOnGraph().getX(), room.getLocationOnGraph().getY(),
                bounds.getWidth(), bounds.getHeight()));
        ((EditorPart) this.editorPart).repaintView();
    }

    /**
     * @return the names of the views of the building, from the top to the bottom: the volume, the section, the facades
     */
    public List<String> getPictureTitles()
    {
        return this.panel.getCards().stream().map(PictureCard::getTitle).toList();
    }

    /**
     * @return what is shown in each of these places: the plan in the one of the volume while this one is enlarged
     */
    public List<PlanSheet> getPicturedSheets()
    {
        return this.panel.getCards().stream().map(aCard -> aCard.getPicture().getSheet()).toList();
    }

    /**
     * @return the names of the plans, from the top to the bottom: the roofs, the levels
     */
    public List<String> getStackTitles()
    {
        return this.sectionCard.getRows().stream().filter(aRow -> aRow.plan() != null).map(aRow -> aRow.button().getText()).toList();
    }

    /**
     * Brings the panel up to date with the sheets of the building
     */
    public void refresh()
    {
        PlanSheet active = this.building.getActiveSheet();
        if (active != this.shownSheet)
        {
            this.shownSheet = active;
            keepSelectionOf(active);
        }
        PlanVolume volume = this.building.getVolume();
        PlanSection section = this.building.getSection();
        if (active == volume)
        {
            this.isVolumeFirst = true;
        }
        else if (active == this.building.getLastPlan())
        {
            this.isVolumeFirst = false;
        }
        // The volume and the plan exchange their places; the other views are enlarged from theirs, which they keep
        PlanSheet exchanged = this.isVolumeFirst ? this.building.getLastPlan() : volume;
        this.volumeCard.setContent(this.isVolumeFirst ? PlanDrawing.getString("plan.panel.plan") : volume.getTitle(),
                this.isVolumeFirst ? exchanged.getTitle() : "", List.of(createEnlargeButton(exchanged)), List.of(), List.of());
        List<PanelButton> choices = List.of(createDirectionButton(false), createDirectionButton(true),
                new PanelButton(PanelButton.Look.FLIP, "", PlanDrawing.getString("plan.panel.otherside.tooltip"), false,
                        (button, event) -> changeSection(() -> section.setFromOtherSide(!section.isFromOtherSide()))));
        this.sectionCard.setContent(section.getTitle(), section.getSideText(),
                List.of(createMenuButton(section), createEnlargeButton(section)), choices, createRows());
        this.shownFacade = active instanceof PlanFacade ? ((PlanFacade) active).getFacadeSide() : this.shownFacade;
        PlanFacade facade = this.building.getFacades().get(this.shownFacade.ordinal());
        this.facadeCard.setContent(PlanDrawing.getString("plan.sheet.facades"), "", List.of(createEnlargeButton(facade)),
                List.of(createFacadeButton(FacadeSide.FRONT), createFacadeButton(FacadeSide.BACK), createFacadeButton(FacadeSide.LEFT),
                        createFacadeButton(FacadeSide.RIGHT)),
                List.of());
        this.facadeCard.getPicture().setSheet(facade);
        this.surfacesCard.refresh();
        this.volumeCard.getPicture().setSheet(exchanged);
        this.sectionCard.getPicture().setSheet(section);
        this.panel.updateContent();
        this.shownSignature = getSignature();
    }

    /**
     * Cuts the building across or along its ridge
     */
    private PanelButton createDirectionButton(boolean isLengthwise)
    {
        String key = "plan.panel." + (isLengthwise ? "lengthwise" : "across");
        return new PanelButton(PanelButton.Look.SWITCH, PlanDrawing.getString(key), PlanDrawing.getString(key + ".tooltip"),
                this.building.getSection().isLengthwise() == isLengthwise,
                (button, event) -> changeSection(() -> this.building.getSection().setLengthwise(isLengthwise)));
    }

    /**
     * Shows another facade: in the large view if one is there
     */
    private PanelButton createFacadeButton(FacadeSide side)
    {
        return new PanelButton(PanelButton.Look.SWITCH, PlanDrawing.getString("plan.panel.facade." + side.name().toLowerCase(Locale.ROOT)),
                PlanDrawing.getString("plan.panel.facade.tooltip"), side == this.shownFacade, (button, event) -> showFacade(side));
    }

    void showFacade(FacadeSide side)
    {
        this.shownFacade = side;
        if (this.building.getActiveSheet() instanceof PlanFacade)
        {
            show(this.building.getFacades().get(side.ordinal()));
        }
        else
        {
            repaintAll();
        }
    }

    private PanelButton createEnlargeButton(PlanSheet sheet)
    {
        boolean isEnlarged = this.building.getActiveSheet() == sheet;
        return new PanelButton(PanelButton.Look.ENLARGE, "",
                PlanDrawing.getString(isEnlarged ? "plan.panel.reduce.tooltip" : "plan.panel.enlarge.tooltip"), isEnlarged,
                (button, event) -> enlarge(sheet));
    }

    /**
     * Shows a view of the panel in the large view or, if it is there already, what was there before it: the plan or the volume
     */
    private void enlarge(PlanSheet sheet)
    {
        boolean isEnlarged = this.building.getActiveSheet() == sheet;
        show(!isEnlarged ? sheet : this.isVolumeFirst ? this.building.getVolume() : this.building.getLastPlan());
    }

    /**
     * Changes how the building is cut, as one undoable edit
     */
    private void changeSection(Runnable change)
    {
        PlanSection section = this.building.getSection();
        List<Object> before = section.getChoice();
        change.run();
        List<Object> after = section.getChoice();
        if (!before.equals(after))
        {
            BehaviorUtils.recordUndoableEdit(this.editorPart, new SectionEdit(section, before, after));
        }
        repaintAll();
    }

    /**
     * Undoes and redoes a change of the way the building is cut
     */
    private static final class SectionEdit extends AbstractUndoableEdit
    {
        SectionEdit(PlanSection section, List<Object> before, List<Object> after)
        {
            this.section = section;
            this.before = before;
            this.after = after;
        }

        @Override
        public void undo()
        {
            super.undo();
            this.section.setChoice(this.before);
        }

        @Override
        public void redo()
        {
            super.redo();
            this.section.setChoice(this.after);
        }

        private final PlanSection section;

        private final List<Object> before;

        private final List<Object> after;
    }

    /**
     * @return true if the volume, a section or a facade is in the large view
     */
    private boolean isPictureEnlarged()
    {
        return this.building.getActiveSheet() != this.building.getLastPlan();
    }

    private PanelButton createMenuButton(PlanSheet sheet)
    {
        return new PanelButton(PanelButton.Look.MORE, "", PlanDrawing.getString(sheet instanceof PlanSection ? "plan.sheet.properties" : "plan.panel.more.tooltip"), false,
                (button, event) -> showSheetMenu(event, sheet));
    }

    /**
     * @return the plans from the top of the building to its bottom, and where levels can be added
     */
    private List<PictureCard.Row> createRows()
    {
        List<PictureCard.Row> rows = new ArrayList<PictureCard.Row>();
        rows.add(new PictureCard.Row(createAddLevelButton(true), null));
        PanelButton roofs = createPlanButton(PanelButton.Look.ROOFS, this.building.getRoofs(),
                PlanDrawing.getString("plan.sheet.roofs.tooltip"));
        roofs.setDetail(getPitch());
        rows.add(new PictureCard.Row(roofs, this.building.getRoofs()));
        if (this.building.getAttic() == null && this.building.getRoofs().isRoomUnder())
        {
            rows.add(new PictureCard.Row(new PanelButton(PanelButton.Look.ADD, "+ " + PlanDrawing.getString("plan.level.attic"),
                    PlanDrawing.getString("plan.sheet.add.attic.tooltip"), false, (button, event) -> changeLevels(this.building::addAttic)), null));
        }
        List<PlanLevel> levels = this.building.getLevels();
        for (int i = levels.size() - 1; i >= 0; i--)
        {
            rows.add(new PictureCard.Row(createLevelButton(levels.get(i)), levels.get(i)));
        }
        rows.add(new PictureCard.Row(createAddLevelButton(false), null));
        PlanSite site = this.building.getSite();
        if (site == null)
        {
            rows.add(new PictureCard.Row(new PanelButton(PanelButton.Look.ADD, "+ " + PlanDrawing.getString("plan.sheet.site"),
                    PlanDrawing.getString("plan.sheet.add.site.tooltip"), false, (button, event) -> changeLevels(this.building::addSite)), null));
        }
        else
        {
            PanelButton button = createPlanButton(PanelButton.Look.LEVEL, site, PlanDrawing.getString("plan.sheet.site.tooltip"));
            if (site == this.building.getLastPlan())
            {
                button.setSideButton(createMenuButton(site));
            }
            rows.add(new PictureCard.Row(button, site));
        }
        return rows;
    }

    private PanelButton createLevelButton(PlanLevel level)
    {
        PanelButton button = createPlanButton(PanelButton.Look.LEVEL, level,
                PlanDrawing.getString("plan.level.hsp") + " " + PlanDrawing.formatCentimeters(level.getCeilingHeight()));
        button.setDetail(PlanDrawing.formatAltitude(level.getAltitude()));
        PlanSheet lastPlan = this.building.getLastPlan();
        if (level == lastPlan)
        {
            button.setSideButton(createMenuButton(level));
        }
        else if (lastPlan instanceof PlanLevel)
        {
            boolean isSeen = this.building.isSilhouette(level, (PlanLevel) lastPlan);
            button.setSideButton(new PanelButton(PanelButton.Look.EYE, "",
                    PlanDrawing.getString(isSeen ? "plan.panel.eye.hide.tooltip" : "plan.panel.eye.show.tooltip"), isSeen, (eye, event) -> {
                        this.building.setSilhouette(level, !isSeen);
                        repaintAll();
                    }));
        }
        return button;
    }

    private PanelButton createPlanButton(PanelButton.Look look, PlanSheet plan, String tooltip)
    {
        return new PanelButton(look, plan.getTitle(), tooltip, plan == this.building.getSelectedPlan(), (button, event) -> {
            if (plan == this.building.getSelectedPlan() || !(this.building.getActiveSheet() instanceof PlanVolume))
            {
                show(plan);
            }
            else
            {
                choosePlan(plan);
            }
            if (SwingUtilities.isRightMouseButton(event))
            {
                showSheetMenu(event, plan);
            }
        });
    }

    /**
     * @return the pitch of the slopes, if they all have the same; null otherwise
     */
    private String getPitch()
    {
        Set<Integer> pitches = new HashSet<Integer>();
        for (RoofNode aRoof : this.building.getRoofs().getRoofNodes())
        {
            for (RoofSide aSide : aRoof.getSides())
            {
                if (aSide.isSloping())
                {
                    pitches.add(aSide.pitch());
                }
            }
        }
        return pitches.size() == 1 ? pitches.iterator().next() + " %" : null;
    }

    /**
     * Makes a plan the one shown: at once in the large view if a plan is there, else as the storey told from the others in the views
     */
    void choosePlan(PlanSheet plan)
    {
        if (isPictureEnlarged())
        {
            this.building.setLastPlan(plan);
            repaintAll();
        }
        else if (plan != this.building.getActiveSheet())
        {
            show(plan);
        }
    }

    /**
     * Shows a sheet: what was being drawn or typed on the former one is ended first
     */
    void show(PlanSheet sheet)
    {
        endWhatIsGoingOn();
        if (!isPictureEnlarged())
        {
            this.planView = PlanDrawing.getVisiblePart(this.editorPart);
        }
        boolean wasPictureEnlarged = isPictureEnlarged();
        this.building.activate(sheet);
        repaintAll();
        if (isPictureEnlarged())
        {
            this.editorPart.ensureVisible(sheet.getClipBounds());
        }
        else if (wasPictureEnlarged && this.planView != null)
        {
            // Back where the plan was being drawn
            this.editorPart.ensureVisible(this.planView);
        }
    }

    private void endWhatIsGoingOn()
    {
        this.drawPlanBehavior.finish();
        for (EditTextInPlaceBehavior aBehavior : this.editorPart.getBehaviorManager().getBehaviors(EditTextInPlaceBehavior.class))
        {
            aBehavior.onToolSelected(null);
        }
        for (TypeTextOnSelectedNodeBehavior aBehavior : this.editorPart.getBehaviorManager()
                .getBehaviors(TypeTextOnSelectedNodeBehavior.class))
        {
            aBehavior.onToolSelected(null);
        }
        // A save draws the pictures of the sheet shown step by step: it begins again with the new one
        for (AutoSaveBehavior aBehavior : this.editorPart.getBehaviorManager().getBehaviors(AutoSaveBehavior.class))
        {
            aBehavior.onMouseDragged(null);
        }
    }

    private void repaintAll()
    {
        refresh();
        JComponent component = this.editorPart.getSwingComponent();
        component.invalidate();
        component.repaint();
    }

    /**
     * Only the elements of the sheet shown may be selected
     */
    private void keepSelectionOf(PlanSheet sheet)
    {
        IEditorPartSelectionHandler selectionHandler = this.editorPart.getSelectionHandler();
        List<ISelectable> selected = new ArrayList<ISelectable>(selectionHandler.getSelectedElements());
        selectionHandler.clearSelection();
        for (ISelectable anElement : selected)
        {
            INode node = anElement instanceof IEdge ? ((IEdge) anElement).getStartNode()
                    : anElement instanceof INode ? (INode) anElement : null;
            if (node != null && node.getGraph() == sheet)
            {
                selectionHandler.addSelectedElement(anElement);
            }
        }
    }

    private PanelButton createAddLevelButton(boolean isAbove)
    {
        List<PlanLevel> levels = this.building.getLevels();
        int number = isAbove ? this.building.getLevelNumber(levels.get(levels.size() - 1)) + (this.building.getAttic() == null ? 1 : 0)
                : this.building.getLevelNumber(levels.get(0)) - 1;
        String name = PlanLevel.getAutomaticName(number);
        String tooltip = MessageFormat.format(PlanDrawing.getString("plan.sheet.add." + (isAbove ? "above" : "below") + ".tooltip"), name);
        return new PanelButton(PanelButton.Look.ADD, "+ " + name, tooltip, false,
                (button, event) -> changeLevels(() -> this.building.addLevel(isAbove)));
    }

    /**
     * A tool of the plans (a wall, a room) chosen while the volume or a section is enlarged: back to the last level; the
     * tool of a roof, or of what lies on it, shows the sheet of the roofs. Chosen on this one, a tool of the rooms shows those under
     * the roof, where they are drawn, their level being made if there is none.
     */
    private void showLevelFor(GraphTool tool)
    {
        if (tool != null && tool.getNodeOrEdge() instanceof INode && PlanSite.isForSite((INode) tool.getNodeOrEdge()))
        {
            // The plot and the compass come with the first tool of the site
            if (this.building.getSite() == null)
            {
                changeLevels(this.building::addSite);
            }
            else if (this.building.getActiveSheet() != this.building.getSite())
            {
                show(this.building.getSite());
            }
            if (tool.getNodeOrEdge() instanceof PlotNode)
            {
                SwingUtilities.invokeLater(() -> this.graphToolsBar.setSelectedTool(GraphTool.SELECTION_TOOL));
            }
            return;
        }
        if (tool != null && tool.getNodeOrEdge() instanceof INode
                && !this.building.getActiveSheet().isAccepting((INode) tool.getNodeOrEdge()))
        {
            PlanRoofs roofs = this.building.getRoofs();
            boolean isForAttic = this.building.getActiveSheet() == roofs && roofs.isRoomUnder()
                    && !(tool.getNodeOrEdge() instanceof PlatformNode) && !(tool.getNodeOrEdge() instanceof CanopyNode)
                    && !(tool.getNodeOrEdge() instanceof PostNode) && !(tool.getNodeOrEdge() instanceof BeamNode)
                    && !(tool.getNodeOrEdge() instanceof StairsNode)
                    && !(tool.getNodeOrEdge() instanceof OpeningNode && ((OpeningNode) tool.getNodeOrEdge()).getKind() != OpeningKind.INTERIOR_DOOR
                            && ((OpeningNode) tool.getNodeOrEdge()).getKind() != OpeningKind.DOORWAY);
            if (isForAttic && this.building.getAttic() == null)
            {
                changeLevels(this.building::addAttic);
                return;
            }
            if (isForAttic)
            {
                show(this.building.getAttic());
                return;
            }
            show(roofs.isRoofElement((INode) tool.getNodeOrEdge()) ? roofs : this.building.getLastLevel());
        }
    }

    /**
     * Tells what the large view shows, at its top left
     */
    private void paintTitle(Graphics2D g2)
    {
        PlanSheet sheet = this.building.getActiveSheet();
        String detail = "";
        if (sheet instanceof PlanLevel)
        {
            PlanLevel level = (PlanLevel) sheet;
            detail = PlanDrawing.formatAltitude(level.getAltitude()) + " m  \u00b7  " + PlanDrawing.getString("plan.level.hsp") + " "
                    + PlanDrawing.formatCentimeters(level.getCeilingHeight());
        }
        double zoom = this.editorPart.getZoomFactor();
        Rectangle visible = this.editorPart.getSwingComponent().getVisibleRect();
        Point2D corner = this.editorPart.toGraphPoint(new Point(visible.x + TITLE_MARGIN, visible.y + TITLE_MARGIN));
        double nameWidth = PlanDrawing.getTextWidth(sheet.getTitle(), 14 / zoom, true);
        double width = nameWidth + (detail.isEmpty() ? 0 : PlanDrawing.getTextWidth(detail, 11 / zoom, false) + 8 / zoom);
        // The colors of a light diagram, as everything drawn upon it: the graphics of a dark theme changes them
        Color background = Color.WHITE;
        Color foreground = Color.BLACK;
        Color oldColor = g2.getColor();
        // Read upon the plan too, when it goes below
        g2.setColor(new Color(background.getRed(), background.getGreen(), background.getBlue(), 215));
        g2.fill(new RoundRectangle2D.Double(corner.getX() - 6 / zoom, corner.getY() - 4 / zoom, width + 12 / zoom, 24 / zoom, 8 / zoom, 8 / zoom));
        double baseline = corner.getY() + 13 / zoom;
        PlanDrawing.drawTextAt(g2, sheet.getTitle(), 14 / zoom, true, corner.getX(), baseline, foreground);
        PlanDrawing.drawTextAt(g2, detail, 11 / zoom, false, corner.getX() + nameWidth + 8 / zoom, baseline,
                new Color(foreground.getRed(), foreground.getGreen(), foreground.getBlue(), 170));
        g2.setColor(oldColor);
    }

    /**
     * Tells how to lay a roof or to change the selected one, at the top of the view
     */
    private void paintHint(Graphics2D g2)
    {
        GraphTool tool = this.graphToolsBar.getSelectedTool();
        String hint = tool == null ? null : tool.getNodeOrEdge() instanceof RoofNode
                ? this.building.getRoofs().getRoofNodes().isEmpty() ? "plan.roof.hint" : "plan.roof.gable.hint"
                : tool.getNodeOrEdge() instanceof RoofElementNode ? "plan.roof.element.hint"
                : tool.getNodeOrEdge() instanceof WallNode && this.building.getActiveSheet() == this.building.getRoofs() ? "plan.roof.wall.hint" : null;
        if (hint == null && this.building.getActiveSheet() == this.building.getVolume())
        {
            hint = this.building.getVolume().isEmpty() ? "plan.volume.empty" : "plan.volume.hint";
        }
        if (hint == null && this.building.getActiveSheet() == this.building.getAttic() && this.building.getAttic() != null)
        {
            hint = getAtticHint();
        }
        if (hint == null && this.building.getActiveSheet() instanceof PlanSection && ((PlanSection) this.building.getActiveSheet()).getLine() != null)
        {
            hint = "plan.section.hint";
        }
        if (hint == null && this.building.getSite() != null && this.building.getActiveSheet() == this.building.getSite())
        {
            hint = "plan.site.hint";
        }
        if (hint == null && (this.editorPart.getSelectionHandler().getSelectedElements().size() != 1
                || !(this.editorPart.getSelectionHandler().getSelectedElements().get(0) instanceof RoofNode)))
        {
            return;
        }
        Rectangle visible = this.editorPart.getSwingComponent().getVisibleRect();
        PlanDrawing.drawPill(g2, PlanDrawing.getString(hint == null ? "plan.roof.side.hint" : hint),
                this.editorPart.toGraphPoint(new Point((int) visible.getCenterX(),
                        "plan.site.hint".equals(hint) ? visible.y + visible.height : visible.y + HINT_TOP)),
                this.editorPart.getZoomFactor(), true);
    }

    /**
     * @return what is wrong with the rooms under the roof, null if nothing
     */
    private String getAtticHint()
    {
        PlanLevel attic = this.building.getAttic();
        if (this.building.getRoofs().getRoofNodes().isEmpty())
        {
            return "plan.attic.hint.roof";
        }
        Area high = attic.getFootprint();
        high.subtract(attic.getLowZone());
        return high.isEmpty() && !attic.getFootprint().isEmpty() ? "plan.attic.hint.low" : null;
    }

    private void showSheetMenu(MouseEvent event, PlanSheet sheet)
    {
        JPopupMenu menu = new JPopupMenu();
        if (sheet instanceof PlanLevel)
        {
            PlanLevel level = (PlanLevel) sheet;
            menu.add(createItem(PlanDrawing.getString("plan.sheet.properties"), () -> editLevel(level)));
            if (this.building.getLevelNumber(level) != 0)
            {
                menu.add(createItem(PlanDrawing.getString("plan.sheet.remove.level"),
                        () -> changeLevels(() -> this.building.removeLevel(level))));
            }
        }
        else if (sheet instanceof PlanSite)
        {
            menu.add(createItem(PlanDrawing.getString("plan.sheet.remove.site"), () -> changeLevels(this.building::removeSite)));
        }
        else if (sheet instanceof PlanSection)
        {
            PlanSection section = (PlanSection) sheet;
            menu.add(createItem(PlanDrawing.getString("plan.sheet.properties"), () -> editSection(section)));
            menu.add(createThroughMenu(section));
        }
        else
        {
            return;
        }
        // The button may have been replaced meanwhile by the refresh of the panel, which stays
        Point point = event.getLocationOnScreen();
        SwingUtilities.convertPointFromScreen(point, this.panel);
        menu.show(this.panel, point.x, point.y);
    }

    /**
     * @return the choice of the room the section goes through, level by level
     */
    private JMenu createThroughMenu(PlanSection section)
    {
        JMenu menu = new JMenu(PlanDrawing.getString("plan.section.through"));
        RoomNode current = section.getThroughRoom();
        JCheckBoxMenuItem automatic = new JCheckBoxMenuItem(PlanDrawing.getString("plan.section.through.auto"), current == null);
        automatic.addActionListener(e -> changeSection(() -> section.setThroughRoom(null)));
        menu.add(automatic);
        for (PlanLevel aLevel : this.building.getLevels())
        {
            List<RoomNode> rooms = PlacedNode.findAll(aLevel, RoomNode.class);
            rooms.removeIf(aRoom -> aRoom.getPlainName().isEmpty() || aRoom.getEnclosure() == null);
            if (!rooms.isEmpty())
            {
                menu.addSeparator();
            }
            for (RoomNode aRoom : rooms)
            {
                String name = aLevel.getName().isEmpty() ? aRoom.getPlainName() : aLevel.getName() + " \u2013 " + aRoom.getPlainName();
                JCheckBoxMenuItem item = new JCheckBoxMenuItem(name, aRoom == current);
                item.addActionListener(e -> changeSection(() -> section.setThroughRoom(aRoom)));
                menu.add(item);
            }
        }
        return menu;
    }

    private JMenuItem createItem(String text, Runnable action)
    {
        JMenuItem item = new JMenuItem(text);
        item.addActionListener(e -> action.run());
        return item;
    }

    /**
     * Changes the levels as one undoable edit
     */
    private void changeLevels(Runnable change)
    {
        endWhatIsGoingOn();
        Object before = this.building.getLevelsState();
        change.run();
        Object after = this.building.getLevelsState();
        if (!before.equals(after))
        {
            BehaviorUtils.recordUndoableEdit(this.editorPart, new LevelsEdit(this.building, before, after));
        }
        repaintAll();
    }

    /**
     * Undoes and redoes a change of the levels
     */
    private static final class LevelsEdit extends AbstractUndoableEdit
    {
        LevelsEdit(IBuilding building, Object before, Object after)
        {
            this.building = building;
            this.before = before;
            this.after = after;
        }

        @Override
        public void undo()
        {
            super.undo();
            this.building.setLevelsState(this.before);
        }

        @Override
        public void redo()
        {
            super.redo();
            this.building.setLevelsState(this.after);
        }

        private final IBuilding building;

        private final Object before;

        private final Object after;
    }

    void editLevel(PlanLevel level)
    {
        changeLevels(() -> {
            JComponent component = this.editorPart.getSwingComponent();
            Window window = SwingUtilities.getWindowAncestor(component);
            CustomPropertyEditor sheet = new CustomPropertyEditor(level, window == null ? Integer.MAX_VALUE : window.getWidth());
            sheet.addPropertyChangeListener(e -> repaintAll());
            JOptionPane optionPane = new JOptionPane(sheet.getAWTComponent());
            optionPane.setOpaque(true);
            this.dialogFactory.showDialog(optionPane, level.getName(), true);
        });
    }

    /**
     * The section is an element of its sheet: its dialog is the one of any element
     */
    private void editSection(PlanSection section)
    {
        select(section);
        for (EditSelectedBehavior aBehavior : this.editorPart.getBehaviorManager().getBehaviors(EditSelectedBehavior.class))
        {
            aBehavior.editSelected();
        }
    }

    private void select(PlanSection section)
    {
        show(section);
        this.editorPart.getSelectionHandler().clearSelection();
        this.editorPart.getSelectionHandler().addSelectedElement(section.getDrawing());
    }

    private final IEditorPart editorPart;

    private final IGraphToolsBar graphToolsBar;

    private final IBuilding building;

    private final DrawPlanBehavior drawPlanBehavior;

    private final PictureCard volumeCard;

    /** True since the volume was enlarged until a plan is: the plan is then in its place in the panel */
    private boolean isVolumeFirst;

    private final PictureCard sectionCard;

    private final PictureCard facadeCard;

    /** The one in the panel; only for the view */
    private FacadeSide shownFacade = FacadeSide.FRONT;

    private final SurfacesCard surfacesCard;

    private final BuildingPanel panel;

    /** The room lit up, null if none */
    private Area shownRoom;

    /** The part of the plan seen when the picture was enlarged */
    private Rectangle2D planView;

    /** Null until the width is known */
    private Boolean isNarrow;

    private PlanSheet shownSheet;

    private List<Object> shownSignature;

    private boolean isRefreshAsked;

    @InjectedBean
    private DialogFactory dialogFactory;

    /** Distance from the top of the view to the point the hint lies above, on the screen */
    private static final int HINT_TOP = 74;

    private static final int TITLE_MARGIN = 14;

    /** Width of the workspace below which the side bar is reduced, and this panel folded */
    private static final int NARROW_WIDTH = 1000;
}
