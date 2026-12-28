/*
 Violet - A program for editing UML diagrams.

 Copyright (C) 2007 Cay S. Horstmann (http://horstmann.com)
 Alexandre de Pellegrin (http://alexdp.free.fr);

 This program is free software; you can redistribute it and/or modify
 it under the terms of the GNU General Public License as published by
 the Free Software Foundation; either version 2 of the License, or
 (at your option) any later version.

 This program is distributed in the hope that it will be useful,
 but WITHOUT ANY WARRANTY; without even the implied warranty of
 MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 GNU General Public License for more details.

 You should have received a copy of the GNU General Public License
 along with this program; if not, write to the Free Software
 Foundation, Inc., 59 Temple Place, Suite 330, Boston, MA  02111-1307  USA
 */

package com.horstmann.violet.workspace.sidebar.graphtools;

import java.awt.Component;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Iterator;
import java.util.List;

import com.horstmann.violet.framework.injection.bean.ManiocFramework.BeanInjector;
import com.horstmann.violet.framework.injection.bean.ManiocFramework.InjectedBean;
import com.horstmann.violet.framework.injection.resources.ResourceBundleInjector;
import com.horstmann.violet.framework.injection.resources.annotation.ResourceBundleBean;
import com.horstmann.violet.framework.plugin.IDiagramPlugin;
import com.horstmann.violet.framework.plugin.PluginRegistry;
import com.horstmann.violet.framework.swingextension.ShapeIcon;
import com.horstmann.violet.framework.theme.ThemeManager;
import com.horstmann.violet.product.diagram.abstracts.AbstractGraph;
import com.horstmann.violet.product.diagram.abstracts.IGraph;
import com.horstmann.violet.product.diagram.abstracts.ToolCategory;
import com.horstmann.violet.product.diagram.abstracts.edge.IEdge;
import com.horstmann.violet.product.diagram.abstracts.node.INode;
import com.horstmann.violet.product.diagram.common.BasicArrowNode;
import com.horstmann.violet.product.diagram.common.BasicEllipseNode;
import com.horstmann.violet.product.diagram.common.BasicPolygonNode;
import com.horstmann.violet.product.diagram.common.BasicRectangleNode;
import com.horstmann.violet.product.diagram.common.ContainerNode;
import com.horstmann.violet.product.diagram.common.FreeTextNode;
import com.horstmann.violet.product.diagram.common.ImageNode;
import com.horstmann.violet.product.diagram.common.GenericEdge;
import com.horstmann.violet.product.diagram.common.LineNode;
import com.horstmann.violet.product.diagram.common.MarkerNode;
import com.horstmann.violet.product.diagram.common.NoteNode;
import com.horstmann.violet.workspace.IWorkspace;
import com.horstmann.violet.workspace.editorpart.IEditorPart;
import com.horstmann.violet.workspace.editorpart.behavior.AddToShapeLibraryBehavior;
import com.horstmann.violet.workspace.editorpart.behavior.GroupBehavior;
import com.horstmann.violet.workspace.editorpart.behavior.IEditorPartBehavior;
import com.horstmann.violet.workspace.editorpart.behavior.SendToBackBehavior;
import com.horstmann.violet.workspace.sidebar.SideBar;

/**
 * Node and edge prototypes of a graph, shown in two parts: the tools of the diagram type, and the tools common to all diagrams
 * (selection, notes, free text, images, grouping areas). Exactly one tool is selected at any time.
 */
@ResourceBundleBean(resourceReference = SideBar.class)
public class GraphToolsBar implements IGraphToolsBar
{

    /**
     * Common tools, in display order
     */
    private static final List<Class<? extends INode>> COMMON_NODE_CLASSES = AbstractGraph.COMMON_NODE_CLASSES;

    public void install(IWorkspace workspace)
    {
        BeanInjector.getInjector().inject(this);
        ResourceBundleInjector.getInjector().inject(this);
        IEditorPart editorPart = workspace.getEditorPart();
        this.editorPart = editorPart;
        IGraph graph = editorPart.getGraph();
        this.diagramName = findDiagramName(graph);
        dispatchTools(graph);
        this.categories.addAll(createCategories(graph));
        this.diagramPanel = new GraphToolsBarPanel(this);
        for (GraphToolCategory aCategory : this.categories)
        {
            this.diagramPanel.addCategory(aCategory.getName(), aCategory.getTools());
        }
        this.commonPanel = new GraphToolsBarPanel(this);
        // Select, lasso, navigate and the actions on the selection on top, without a title of their own, then the elements
        List<GraphTool> pointerTools = List.of(GraphTool.SELECTION_TOOL, GraphTool.LASSO_TOOL, GraphTool.NAVIGATION_TOOL);
        this.commonPanel.addToolGrid(pointerTools, getShortLabels(pointerTools), createActionButtons());
        this.commonPanel.addHeader(this.elementsTitle, this.commonNodeTools);
        this.commonPanel.addToolGrid(this.commonNodeTools, getShortLabels(this.commonNodeTools));
        List<GraphTool> gridTools = new ArrayList<GraphTool>(pointerTools);
        gridTools.addAll(this.commonNodeTools);
        this.commonPanel.addHeader(this.linksTitle, this.commonEdgeTools);
        this.commonPanel.addToolGrid(this.commonEdgeTools, getShortLabels(this.commonEdgeTools));
        this.searchPanel = new GraphToolsBarPanel(this);
        this.searchPanel.addTiles(gridTools);
        this.searchPanel.addTiles(this.commonEdgeTools);
        for (GraphToolCategory aCategory : this.categories)
        {
            this.searchPanel.addTiles(aCategory.getTools());
        }
        this.importedShapesPanel = new UserLibraryPanel(this);
        reset();
        editorPart.getSelectionHandler().setSelectedTool(getSelectedTool());
    }

    /**
     * @return the shapes of the libraries the user imported, shown by the side bar in a section of their own
     */
    public UserLibraryPanel getUserLibraryPanel()
    {
        return this.importedShapesPanel;
    }

    /**
     * The action of the button "Add the selection" of the custom library section: adds the selection of the diagram to the
     * library shown, or lets the user pick an element (see AddToShapeLibraryBehavior)
     */
    void addSelectionToLibrary()
    {
        for (AddToShapeLibraryBehavior aBehavior : getBehaviors(AddToShapeLibraryBehavior.class))
        {
            aBehavior.addSelectionOrPick();
        }
    }

    /**
     * @return the tools of the diagram by category: those the graph declares, then its other elements and its other links
     */
    private List<GraphToolCategory> createCategories(IGraph graph)
    {
        List<GraphToolCategory> result = new ArrayList<GraphToolCategory>();
        List<GraphTool> otherNodeTools = new ArrayList<GraphTool>(this.diagramNodeTools);
        List<GraphTool> otherEdgeTools = new ArrayList<GraphTool>(this.diagramEdgeTools);
        for (ToolCategory aCategory : graph.getToolCategories())
        {
            List<GraphTool> tools = new ArrayList<GraphTool>();
            for (Object aPrototype : aCategory.prototypes())
            {
                GraphTool tool = findDiagramTool(aPrototype);
                if (tool != null && (otherNodeTools.remove(tool) || otherEdgeTools.remove(tool)))
                {
                    tools.add(tool);
                }
            }
            if (!tools.isEmpty())
            {
                result.add(new GraphToolCategory(aCategory.name(), tools));
            }
        }
        if (!otherNodeTools.isEmpty())
        {
            result.add(new GraphToolCategory(this.elementsTitle, otherNodeTools));
        }
        if (!otherEdgeTools.isEmpty())
        {
            result.add(new GraphToolCategory(this.relationsTitle, otherEdgeTools));
        }
        return result;
    }

    /**
     * @return the tool of the diagram made from this very prototype, or null
     */
    private GraphTool findDiagramTool(Object prototype)
    {
        for (GraphTool aTool : this.diagramNodeTools)
        {
            if (aTool.getNodeOrEdge() == prototype)
            {
                return aTool;
            }
        }
        for (GraphTool aTool : this.diagramEdgeTools)
        {
            if (aTool.getNodeOrEdge() == prototype)
            {
                return aTool;
            }
        }
        return null;
    }

    /**
     * @return the tool of a node, as the category it belongs to wants it
     */
    private GraphTool createNodeTool(IGraph graph, INode prototype)
    {
        for (ToolCategory aCategory : graph.getToolCategories())
        {
            for (Object anElement : aCategory.prototypes())
            {
                if (anElement == prototype)
                {
                    return new GraphTool(prototype, prototype.getToolTip(), aCategory.getDescription(prototype), aCategory.isLarge());
                }
            }
        }
        return new GraphTool(prototype, prototype.getToolTip());
    }

    /**
     * Splits the prototypes of the graph between its own tools and the common ones
     */
    private void dispatchTools(IGraph graph)
    {
        GraphTool[] commonNodes = new GraphTool[COMMON_NODE_CLASSES.size()];
        for (INode aPrototype : graph.getNodePrototypes())
        {
            // The marker of this tool bar keeps its own style, whereas the prototypes are shared by all the diagrams of a type
            INode aNode = aPrototype instanceof MarkerNode ? MarkerNode.createToolPrototype() : aPrototype;
            GraphTool aTool = createNodeTool(graph, aNode);
            int commonIndex = COMMON_NODE_CLASSES.indexOf(aNode.getClass());
            if (commonIndex >= 0 && commonNodes[commonIndex] == null)
            {
                commonNodes[commonIndex] = aTool;
            }
            else
            {
                this.diagramNodeTools.add(aTool);
            }
        }
        for (GraphTool aTool : commonNodes)
        {
            if (aTool != null)
            {
                this.commonNodeTools.add(aTool);
            }
        }
        for (IEdge anEdge : graph.getEdgePrototypes())
        {
            GraphTool aTool = new GraphTool(anEdge, anEdge.getToolTip());
            if (anEdge instanceof GenericEdge)
            {
                this.commonEdgeTools.add(aTool);
            }
            else
            {
                this.diagramEdgeTools.add(aTool);
            }
        }
    }

    /**
     * Shows the button of the imported libraries in the reduced side bar only when there is one
     */
    public void refreshImportedLibrariesButton()
    {
        if (this.importedRailButton != null && this.importedShapesPanel != null)
        {
            this.importedRailButton.setVisible(this.importedShapesPanel.isShownInTools());
        }
    }

    /**
     * @return books on a shelf, the icon of the imported libraries
     */
    public static java.awt.geom.Path2D createLibraryIcon()
    {
        java.awt.geom.Path2D path = new java.awt.geom.Path2D.Double();
        path.append(new java.awt.geom.RoundRectangle2D.Double(3.5, 4, 4, 15, 1.5, 1.5), false);
        path.append(new java.awt.geom.RoundRectangle2D.Double(8.5, 4, 4, 15, 1.5, 1.5), false);
        path.moveTo(14.2, 5.6);
        path.lineTo(17.9, 4.6);
        path.lineTo(21.4, 17.8);
        path.lineTo(17.7, 18.8);
        path.closePath();
        path.moveTo(2, 21);
        path.lineTo(22, 21);
        return path;
    }

    /**
     * @return the buttons of the actions on the selection (group or ungroup, send to the back), for one panel; they are told
     *         whether they apply by {@link #setGroupActionState(boolean, boolean)} and
     *         {@link #setSendToBackActionState(boolean)}
     */
    private List<GraphToolsBarActionButton> createActionButtons()
    {
        GraphToolsBarActionButton groupButton = new GraphToolsBarActionButton(SelectionActionIcon.GROUP, () -> {
            for (GroupBehavior aBehavior : getBehaviors(GroupBehavior.class))
            {
                aBehavior.groupOrUngroup();
            }
        });
        GraphToolsBarActionButton sendToBackButton = new GraphToolsBarActionButton(SelectionActionIcon.SEND_TO_BACK, () -> {
            for (SendToBackBehavior aBehavior : getBehaviors(SendToBackBehavior.class))
            {
                aBehavior.sendToBack();
            }
        });
        sendToBackButton.setText(getCutLabel(this.sendToBackShortLabel));
        sendToBackButton.setToolTipText(this.sendToBackToolTip);
        this.groupButtons.add(groupButton);
        this.sendToBackButtons.add(sendToBackButton);
        // The reduced side bar is built on first use: its buttons start with the state told before
        groupButton.setEnabled(this.canGroup);
        sendToBackButton.setEnabled(this.canSendToBack);
        showGroupButton(groupButton);
        return List.of(groupButton, sendToBackButton);
    }

    /**
     * @return the label cut after its hyphens, on several centered lines ("Arrière-plan"), else as it is: on one line, it would
     *         widen the whole grid, hence the side bar
     */
    private String getCutLabel(String label)
    {
        if (label == null || !label.contains("-"))
        {
            return label;
        }
        String text = label.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("-", "-<br>");
        return "<html><div style='text-align:center'>" + text + "</div></html>";
    }

    /**
     * @return the behaviors of this class of the diagram of this tool bar
     */
    private <T extends IEditorPartBehavior> List<T> getBehaviors(Class<T> behaviorClass)
    {
        return this.editorPart == null ? List.of() : this.editorPart.getBehaviorManager().getBehaviors(behaviorClass);
    }

    @Override
    public void setGroupActionState(boolean canGroup, boolean isGroupSelected)
    {
        this.canGroup = canGroup;
        this.isGroupSelected = isGroupSelected;
        for (GraphToolsBarActionButton aButton : this.groupButtons)
        {
            aButton.setEnabled(canGroup);
            showGroupButton(aButton);
        }
    }

    @Override
    public void setSendToBackActionState(boolean canSendToBack)
    {
        this.canSendToBack = canSendToBack;
        for (GraphToolsBarActionButton aButton : this.sendToBackButtons)
        {
            aButton.setEnabled(canSendToBack);
        }
    }

    /**
     * Shows the group button as the action it runs now: ungroup while a group is selected, else group
     */
    private void showGroupButton(GraphToolsBarActionButton button)
    {
        button.setIcon(this.isGroupSelected ? SelectionActionIcon.UNGROUP : SelectionActionIcon.GROUP);
        button.setText(getCutLabel(this.isGroupSelected ? this.ungroupShortLabel : this.groupShortLabel));
        button.setToolTipText(this.isGroupSelected ? this.ungroupToolTip : this.groupToolTip);
    }

    private List<String> getShortLabels(List<GraphTool> tools)
    {
        List<String> labels = new ArrayList<String>();
        for (GraphTool aTool : tools)
        {
            Object prototype = aTool.getNodeOrEdge();
            if (GraphTool.SELECTION_TOOL.equals(aTool))
            {
                labels.add(this.selectShortLabel);
            }
            else if (GraphTool.LASSO_TOOL.equals(aTool))
            {
                labels.add(this.lassoShortLabel);
            }
            else if (GraphTool.NAVIGATION_TOOL.equals(aTool))
            {
                labels.add(this.navigateShortLabel);
            }
            else if (prototype instanceof NoteNode)
            {
                labels.add(this.noteShortLabel);
            }
            else if (prototype instanceof FreeTextNode)
            {
                labels.add(this.freeTextShortLabel);
            }
            else if (prototype instanceof ImageNode)
            {
                labels.add(this.imageShortLabel);
            }
            else if (prototype instanceof ContainerNode)
            {
                labels.add(this.containerShortLabel);
            }
            else if (prototype instanceof MarkerNode)
            {
                labels.add(this.markerShortLabel);
            }
            else if (prototype instanceof LineNode)
            {
                labels.add(this.lineShortLabel);
            }
            else if (prototype instanceof BasicRectangleNode)
            {
                labels.add(this.rectangleShortLabel);
            }
            else if (prototype instanceof BasicPolygonNode)
            {
                labels.add(this.polygonShortLabel);
            }
            else if (prototype instanceof BasicEllipseNode)
            {
                labels.add(this.ellipseShortLabel);
            }
            else if (prototype instanceof BasicArrowNode)
            {
                labels.add(this.arrowShortLabel);
            }
            else if (prototype instanceof GenericEdge && ((GenericEdge) prototype).getShortToolLabel() != null)
            {
                labels.add(((GenericEdge) prototype).getShortToolLabel());
            }
            else
            {
                labels.add(aTool.getLabel());
            }
        }
        return labels;
    }

    /**
     * @return the name of the diagram type, without the menu order prefix ("1.Class diagram"), or null if unknown
     */
    private String findDiagramName(IGraph graph)
    {
        if (this.pluginRegistry == null)
        {
            return null;
        }
        for (IDiagramPlugin aPlugin : this.pluginRegistry.getDiagramPlugins())
        {
            if (aPlugin.getGraphClass().equals(graph.getClass()))
            {
                return aPlugin.getName().replaceFirst("^\\d+\\.", "").trim();
            }
        }
        return null;
    }

    /**
     * @return the tools of the diagram type
     */
    public Component getAWTComponent()
    {
        return this.diagramPanel;
    }

    @Override
    public Component getCommonToolsAWTComponent()
    {
        return this.commonPanel;
    }

    @Override
    public Component getCompactAWTComponent()
    {
        return getCompactPanel();
    }

    private GraphToolsBarPanel getCompactPanel()
    {
        if (this.compactPanel == null)
        {
            this.compactPanel = new GraphToolsBarPanel(this);
            List<GraphTool> commonTools = new ArrayList<GraphTool>();
            commonTools.add(GraphTool.SELECTION_TOOL);
            commonTools.add(GraphTool.LASSO_TOOL);
            commonTools.add(GraphTool.NAVIGATION_TOOL);
            this.compactPanel.addIconTools(commonTools);
            this.compactPanel.addIconActions(createActionButtons());
            this.compactPanel.addIconTools(this.commonNodeTools);
            // The common links take one button, as a category: one icon each would make the rail too long
            if (!this.commonEdgeTools.isEmpty())
            {
                this.compactPanel.addCategoryButton(new GraphToolCategory(this.linksTitle, this.commonEdgeTools));
            }
            this.compactPanel.addSeparatorLine();
            // One button per category, which opens its tools beside the rail
            for (GraphToolCategory aCategory : this.categories)
            {
                this.compactPanel.addCategoryButton(aCategory);
            }
            // The imported libraries, too many shapes for a popup: all of them in their dialog
            if (this.importedShapesPanel != null)
            {
                GraphToolsBarActionButton importedButton = new GraphToolsBarActionButton(
                        new ShapeIcon(createLibraryIcon(), 20, ThemeManager.getInstance().getTheme().getToggleButtonSelectedBorderColor()),
                        () -> this.importedShapesPanel.openBrowser(""));
                importedButton.setToolTipText(this.importedToolTip);
                importedButton.setVisible(this.importedShapesPanel.isShownInTools());
                this.importedRailButton = importedButton;
                this.compactPanel.addSeparatorLine();
                this.compactPanel.addIconActions(List.of(importedButton));
            }
        }
        return this.compactPanel;
    }

    @Override
    public Component getSearchResultsAWTComponent()
    {
        return this.searchPanel;
    }

    @Override
    public int setSearchText(String text)
    {
        return this.searchPanel.setFilter(text);
    }

    @Override
    public String getDiagramName()
    {
        return this.diagramName;
    }

    @Override
    public List<GraphTool> getNodeTools()
    {
        List<GraphTool> tools = new ArrayList<GraphTool>();
        tools.add(GraphTool.SELECTION_TOOL);
        tools.add(GraphTool.LASSO_TOOL);
        tools.add(GraphTool.NAVIGATION_TOOL);
        tools.addAll(this.diagramNodeTools);
        tools.addAll(this.commonNodeTools);
        return tools;
    }

    @Override
    public List<GraphTool> getEdgeTools()
    {
        List<GraphTool> tools = new ArrayList<GraphTool>();
        tools.addAll(this.diagramEdgeTools);
        tools.addAll(this.commonEdgeTools);
        return tools;
    }

    /*
     * (non-Javadoc)
     *
     * @see com.horstmann.violet.framework.display.clipboard.sidebar.ISideToolPanel#addCustomTool(com.horstmann.violet.product.diagram.abstracts.Node,
     *      java.lang.String)
     */
    public void addTool(INode nodePrototype, String title)
    {
        GraphTool newTool = new GraphTool(nodePrototype, title);
        // Built before the new tool joins the list, so that it is added only once
        GraphToolsBarPanel compactPanel = getCompactPanel();
        this.diagramNodeTools.add(newTool);
        this.diagramPanel.addTools(Arrays.asList(newTool));
        this.searchPanel.addTiles(Arrays.asList(newTool));
        compactPanel.addIconTools(Arrays.asList(newTool));
    }

    /*
     * (non-Javadoc)
     *
     * @see com.horstmann.violet.framework.display.clipboard.sidebar.ISideToolPanel#getSelectedTool()
     */
    public GraphTool getSelectedTool()
    {
        return this.selectedTool;
    }

    @Override
    public void setSelectedTool(GraphTool t)
    {
        boolean isNewSelection = !t.equals(this.selectedTool);
        this.selectedTool = t;
        if (isNewSelection)
        {
            fireToolChangeEvent(t);
        }
    }

    @Override
    public void notifyMouseEvent(GraphTool t, MouseEvent event)
    {
        fireToolMouseEvent(t, event);
    }

    private void fireToolMouseEvent(GraphTool tool, MouseEvent event)
    {
        Iterator<IGraphToolsBarMouseListener> it = this.clickListeners.iterator();
        while (it.hasNext())
        {
            IGraphToolsBarMouseListener listener = it.next();
            if (event.getID() == MouseEvent.MOUSE_PRESSED)
            {
                listener.onMouseToolClicked(tool);
            }
            else if (event.getID() == MouseEvent.MOUSE_DRAGGED)
            {
                listener.onMouseToolDragged(event);
            }
            else if (event.getID() == MouseEvent.MOUSE_RELEASED)
            {
                listener.onMouseToolReleased(event);
            }
        }
    }

    /**
     * Informs all listeners about a tool change
     *
     * @param tool
     */
    private void fireToolChangeEvent(GraphTool tool)
    {
        for (IGraphToolsBarListener listener : new ArrayList<IGraphToolsBarListener>(this.listeners))
        {
            listener.toolSelectionChanged(tool);
        }
    }

    /**
     * Selects the selection tool
     */
    public void reset()
    {
        setSelectedTool(GraphTool.SELECTION_TOOL);
    }

    public void addListener(IGraphToolsBarListener listener)
    {
        this.listeners.add(listener);
    }

    public void removeListener(IGraphToolsBarListener listener)
    {
        this.listeners.remove(listener);
    }

    public void addMouseListener(IGraphToolsBarMouseListener listener)
    {
        this.clickListeners.add(listener);
    }

    public void removeMouseListener(IGraphToolsBarMouseListener listener)
    {
        this.clickListeners.remove(listener);
    }

    private List<IGraphToolsBarListener> listeners = new ArrayList<IGraphToolsBarListener>();
    private List<IGraphToolsBarMouseListener> clickListeners = new ArrayList<IGraphToolsBarMouseListener>();
    private List<GraphTool> diagramNodeTools = new ArrayList<GraphTool>();
    private List<GraphTool> diagramEdgeTools = new ArrayList<GraphTool>();
    private List<GraphTool> commonNodeTools = new ArrayList<GraphTool>();
    private List<GraphTool> commonEdgeTools = new ArrayList<GraphTool>();
    private GraphTool selectedTool;
    private String diagramName;
    private GraphToolsBarPanel diagramPanel;
    private GraphToolsBarPanel commonPanel;
    /** Every tool as a tile, filtered by the text searched */
    private GraphToolsBarPanel searchPanel;
    private List<GraphToolCategory> categories = new ArrayList<GraphToolCategory>();
    /** Diagram tools the reduced side bar shows one by one; beyond, it shows one button per category */
    /** All the tools as icons only, for the reduced side bar; built on first use */
    private GraphToolsBarPanel compactPanel;
    private IEditorPart editorPart;
    /** Group buttons of the panels (the side bar and the reduced one), which show the same state */
    private List<GraphToolsBarActionButton> groupButtons = new ArrayList<GraphToolsBarActionButton>();
    private List<GraphToolsBarActionButton> sendToBackButtons = new ArrayList<GraphToolsBarActionButton>();
    /** Whether the actions on the selection apply, as told last */
    private boolean canGroup;
    /** True while the selection is a group: the group buttons ungroup it */
    private boolean isGroupSelected;
    private boolean canSendToBack;

    @InjectedBean
    private PluginRegistry pluginRegistry;

    /** Shapes of the libraries the user imported */
    private UserLibraryPanel importedShapesPanel;

    /** Button of the imported libraries in the reduced side bar, null until it is built */
    private GraphToolsBarActionButton importedRailButton;

    @ResourceBundleBean(key = "imported.rail.tooltip")
    private String importedToolTip;

    @ResourceBundleBean(key = "graphtools.elements.text")
    private String elementsTitle;

    /** Title of the common links */
    @ResourceBundleBean(key = "graphtools.links.text")
    private String linksTitle;

    /** Title of the links of the diagram, apart from the common ones */
    @ResourceBundleBean(key = "graphtools.relations.text")
    private String relationsTitle;

    @ResourceBundleBean(key = "graphtools.note.short")
    private String noteShortLabel;

    @ResourceBundleBean(key = "graphtools.freetext.short")
    private String freeTextShortLabel;

    @ResourceBundleBean(key = "graphtools.image.short")
    private String imageShortLabel;

    @ResourceBundleBean(key = "graphtools.container.short")
    private String containerShortLabel;

    @ResourceBundleBean(key = "graphtools.marker.short")
    private String markerShortLabel;

    @ResourceBundleBean(key = "graphtools.line.short")
    private String lineShortLabel;

    @ResourceBundleBean(key = "graphtools.rectangle.short")
    private String rectangleShortLabel;

    @ResourceBundleBean(key = "graphtools.polygon.short")
    private String polygonShortLabel;

    @ResourceBundleBean(key = "graphtools.ellipse.short")
    private String ellipseShortLabel;

    @ResourceBundleBean(key = "graphtools.arrow.short")
    private String arrowShortLabel;

    @ResourceBundleBean(key = "graphtools.select.short")
    private String selectShortLabel;

    @ResourceBundleBean(key = "graphtools.lasso.short")
    private String lassoShortLabel;

    @ResourceBundleBean(key = "graphtools.navigate.short")
    private String navigateShortLabel;

    @ResourceBundleBean(key = "graphtools.group.short")
    private String groupShortLabel;

    @ResourceBundleBean(key = "graphtools.group.tooltip")
    private String groupToolTip;

    @ResourceBundleBean(key = "graphtools.ungroup.short")
    private String ungroupShortLabel;

    @ResourceBundleBean(key = "graphtools.ungroup.tooltip")
    private String ungroupToolTip;

    @ResourceBundleBean(key = "graphtools.sendtoback.short")
    private String sendToBackShortLabel;

    @ResourceBundleBean(key = "graphtools.sendtoback.tooltip")
    private String sendToBackToolTip;

}
