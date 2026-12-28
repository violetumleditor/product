/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.workspace.sidebar.graphtools;

import java.awt.Component;
import java.awt.event.MouseEvent;
import java.util.List;

import com.horstmann.violet.product.diagram.abstracts.node.INode;
import com.horstmann.violet.workspace.sidebar.ISideBarElement;

/**
 * Side tool panel interface
 * 
 * @author Alexandre de Pellegrin
 * 
 */
public interface IGraphToolsBar extends ISideBarElement
{

    /**
     * Registers a new node_old tool to this panel.<br>
     * <br>
     * Example :<br>
     * ImageIcon imageIcon = new ImageIcon(this.getClass().getResource("/icons/72x72/welcome_create.png"));<br>
     * final ImageNode imageNode = new ImageNode(imageIcon.getImage());<br>
     * addCustomTool(imageNode, "test");<br>
     * 
     * @param nodePrototype
     * @param title
     */
    public void addTool(INode nodePrototype, String title);

    /**
     * Resets tool selection by selecting the first of the list
     */
    public void reset();

    /**
     * Declares a new listener
     * 
     * @param listener
     */
    public void addListener(IGraphToolsBarListener listener);

    /**
     * Removes a declared listener
     * 
     * @param listener
     */
    public void removeListener(IGraphToolsBarListener listener);

    /**
     * Declares a new mouse listener
     * 
     * @param listener
     */
    public void addMouseListener(IGraphToolsBarMouseListener listener);

    /**
     * Removes a declared mouse listener
     * 
     * @param listener
     */
    public void removeMouseListener(IGraphToolsBarMouseListener listener);
    
    /**
     * @return currently selected tool
     */
    public GraphTool getSelectedTool();
    
    /**
     * Sets selected tool
     * 
     * @param tool
     */
    public void setSelectedTool(GraphTool t);

    /**
     * Notifies bar of tool click
     * 
     * @param tool
     */
    public void notifyMouseEvent(GraphTool t, MouseEvent event);
    
    /**
     * @return current graph node_old tools
     */
    public List<GraphTool> getNodeTools();
    
    /**
     * @return  current graph edge tools
     */
    public List<GraphTool> getEdgeTools();

    /**
     * @return the component holding the tools common to all diagrams (selection, notes, free text, images, grouping areas)
     */
    public Component getCommonToolsAWTComponent();

    /**
     * @return a narrow column holding all the tools as icons only, shown instead of the side bar when it is reduced
     */
    public Component getCompactAWTComponent();

    /**
     * @return the component holding the tools found by {@link #setSearchText(String)}
     */
    public Component getSearchResultsAWTComponent();

    /**
     * Searches the tools by name
     *
     * @param text typed by the user
     * @return the number of tools found
     */
    public int setSearchText(String text);

    /**
     * @return the name of the diagram type, or null if unknown
     */
    public String getDiagramName();

    /**
     * Shows whether the group action applies to the selected nodes (see GroupBehavior)
     *
     * @param canGroup true if the selection can be grouped, or ungrouped
     * @param isGroupSelected true if the selection is a group: the action ungroups it
     */
    public default void setGroupActionState(boolean canGroup, boolean isGroupSelected)
    {
        // No such action by default
    }

    /**
     * Shows whether the "send to the back" action applies to the selected nodes (see SendToBackBehavior)
     *
     * @param canSendToBack true if the selection can be sent to the back
     */
    public default void setSendToBackActionState(boolean canSendToBack)
    {
        // No such action by default
    }

}