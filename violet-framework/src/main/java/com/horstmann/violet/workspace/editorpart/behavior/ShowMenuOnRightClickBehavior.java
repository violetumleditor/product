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
import java.util.List;
import java.util.function.Consumer;

import javax.swing.JMenuItem;
import javax.swing.JPopupMenu;
import javax.swing.SwingUtilities;

import com.horstmann.violet.framework.injection.resources.ResourceBundleInjector;
import com.horstmann.violet.framework.injection.resources.annotation.ResourceBundleBean;
import com.horstmann.violet.framework.theme.ITheme;
import com.horstmann.violet.framework.theme.ThemeManager;
import com.horstmann.violet.product.diagram.abstracts.IGraph;
import com.horstmann.violet.product.diagram.abstracts.ISelectable;
import com.horstmann.violet.product.diagram.abstracts.edge.IEdge;
import com.horstmann.violet.product.diagram.abstracts.node.INode;
import com.horstmann.violet.workspace.editorpart.IEditorPart;
import com.horstmann.violet.workspace.editorpart.IEditorPartSelectionHandler;

public class ShowMenuOnRightClickBehavior extends AbstractEditorPartBehavior
{

    public ShowMenuOnRightClickBehavior(IEditorPart editorPart)
    {
        ResourceBundleInjector.getInjector().inject(this);
        this.editorPart = editorPart;
        this.graph = editorPart.getGraph();
        this.selectionHandler = editorPart.getSelectionHandler();
    }
    
    @Override
    public void onMouseClicked(MouseEvent event)
    {
        boolean isButton3Clicked = (event.getButton() == MouseEvent.BUTTON3);
        if (event.getClickCount() == 1 && isButton3Clicked)
        {
            final Point2D mousePoint = editorPart.toGraphPoint(event.getPoint());
            changeSelectedElementIfNeeded(mousePoint);
            getPopupMenu().show(this.editorPart.getSwingComponent(), event.getX(), event.getY());
        }
    }
    
    private void changeSelectedElementIfNeeded(Point2D mouseLocation)
    {
        INode node = this.graph.findNode(mouseLocation);
        IEdge edge = this.graph.findEdge(mouseLocation);
        
        List<ISelectable> selectedElements = this.selectionHandler.getSelectedElements();
        if (node != null && !selectedElements.contains(node))
        {
            this.selectionHandler.clearSelection();
            this.selectionHandler.addSelectedElement(node);
        }
        if (edge != null && !selectedElements.contains(edge))
        {
            this.selectionHandler.clearSelection();
            this.selectionHandler.addSelectedElement(edge);
        }

    }
    
    private JPopupMenu getPopupMenu() {
        if (this.popupMenu == null) {
            fillMenu();
            this.popupMenuTheme = ThemeManager.getInstance().getTheme();
        }
        // This menu stays out of the windows updated when the theme changes
        ITheme currentTheme = ThemeManager.getInstance().getTheme();
        if (currentTheme != this.popupMenuTheme)
        {
            SwingUtilities.updateComponentTreeUI(this.popupMenu);
            this.popupMenuTheme = currentTheme;
        }
        return this.popupMenu;
    }
    
    private void fillMenu()
    {
        this.popupMenu = new JPopupMenu();
        addItem(this.undo, UndoRedoCompoundBehavior.class, UndoRedoCompoundBehavior::undo);
        addItem(this.redo, UndoRedoCompoundBehavior.class, UndoRedoCompoundBehavior::redo);
        addItem(this.properties, EditSelectedBehavior.class, EditSelectedBehavior::editSelected);
        addItem(this.cut, CutCopyPasteBehavior.class, CutCopyPasteBehavior::cut);
        addItem(this.copy, CutCopyPasteBehavior.class, CutCopyPasteBehavior::copy);
        addItem(this.paste, CutCopyPasteBehavior.class, CutCopyPasteBehavior::paste);
        addItem(this.delete, IEditorPart::removeSelected);
        addItem(this.selectAll, SelectAllBehavior.class, SelectAllBehavior::selectAllGraphElements);
    }

    /**
     * Runs an action of the displayed diagram when the item is chosen, and adds the item to this menu
     */
    private <T extends IEditorPartBehavior> void addItem(JMenuItem item, Class<T> behaviorType, Consumer<T> action)
    {
        addItem(item, editorPart -> {
            List<T> behaviors = editorPart.getBehaviorManager().getBehaviors(behaviorType);
            if (behaviors.size() == 1)
            {
                action.accept(behaviors.get(0));
            }
        });
    }

    private void addItem(JMenuItem item, Consumer<IEditorPart> action)
    {
        item.addActionListener(e -> action.accept(this.editorPart));
        this.popupMenu.add(item);
    }
    
    private JPopupMenu popupMenu; 

    private ITheme popupMenuTheme;
    
    private IGraph graph;

    private IEditorPartSelectionHandler selectionHandler;
    
    @ResourceBundleBean(key = "edit.undo")
    private JMenuItem undo;

    @ResourceBundleBean(key = "edit.redo")
    private JMenuItem redo;

    @ResourceBundleBean(key = "edit.properties")
    private JMenuItem properties;

    @ResourceBundleBean(key = "edit.cut")
    private JMenuItem cut;

    @ResourceBundleBean(key = "edit.copy")
    private JMenuItem copy;

    @ResourceBundleBean(key = "edit.paste")
    private JMenuItem paste;

    @ResourceBundleBean(key = "edit.delete")
    private JMenuItem delete;

    @ResourceBundleBean(key = "edit.select_all")
    private JMenuItem selectAll;
    
    private IEditorPart editorPart;

  
}
