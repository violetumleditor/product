/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.application.menu;

import java.util.List;
import java.util.function.Consumer;

import javax.swing.JMenu;
import javax.swing.JMenuItem;

import com.horstmann.violet.application.gui.MainFrame;
import com.horstmann.violet.framework.injection.resources.ResourceBundleInjector;
import com.horstmann.violet.framework.injection.resources.annotation.ResourceBundleBean;
import com.horstmann.violet.workspace.editorpart.IEditorPart;
import com.horstmann.violet.workspace.editorpart.behavior.CutCopyPasteBehavior;
import com.horstmann.violet.workspace.editorpart.behavior.EditSelectedBehavior;
import com.horstmann.violet.workspace.editorpart.behavior.IEditorPartBehavior;
import com.horstmann.violet.workspace.editorpart.behavior.SelectAllBehavior;
import com.horstmann.violet.workspace.editorpart.behavior.SelectByDistanceBehavior;
import com.horstmann.violet.workspace.editorpart.behavior.UndoRedoCompoundBehavior;

/**
 * Edit menu
 * 
 * @author Alexandre de Pellegrin
 * 
 */
@ResourceBundleBean(resourceReference = MenuFactory.class)
public class EditMenu extends JMenu
{

    /**
     * Default constructor
     * 
     * @param mainFrame where is attached this menu
     * @param factory for accessing to external resources
     */
    @ResourceBundleBean(key = "edit")
    public EditMenu(final MainFrame mainFrame)
    {
        ResourceBundleInjector.getInjector().inject(this);
        this.mainFrame = mainFrame;
        this.createMenu();
    }

    private void createMenu()
    {
        addItem(this.undo, UndoRedoCompoundBehavior.class, UndoRedoCompoundBehavior::undo);
        addItem(this.redo, UndoRedoCompoundBehavior.class, UndoRedoCompoundBehavior::redo);
        addItem(this.properties, EditSelectedBehavior.class, EditSelectedBehavior::editSelected);
        addItem(this.cut, CutCopyPasteBehavior.class, CutCopyPasteBehavior::cut);
        addItem(this.copy, CutCopyPasteBehavior.class, CutCopyPasteBehavior::copy);
        addItem(this.paste, CutCopyPasteBehavior.class, CutCopyPasteBehavior::paste);
        addItem(this.duplicate, CutCopyPasteBehavior.class, CutCopyPasteBehavior::duplicate);
        addItem(this.delete, IEditorPart::removeSelected);
        addItem(this.selectAll, SelectAllBehavior.class, SelectAllBehavior::selectAllGraphElements);
        addItem(this.selectNext, SelectByDistanceBehavior.class, behavior -> behavior.selectAnotherGraphElement(1));
        addItem(this.selectPrevious, SelectByDistanceBehavior.class, behavior -> behavior.selectAnotherGraphElement(-1));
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
        item.addActionListener(e -> {
            if (!this.mainFrame.getWorkspaceList().isEmpty())
            {
                action.accept(this.mainFrame.getActiveWorkspace().getEditorPart());
            }
        });
        add(item);
    }

    /** Application frame */
    private MainFrame mainFrame;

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

    @ResourceBundleBean(key = "edit.duplicate")
    private JMenuItem duplicate;

    @ResourceBundleBean(key = "edit.delete")
    private JMenuItem delete;

    @ResourceBundleBean(key = "edit.select_all")
    private JMenuItem selectAll;

    @ResourceBundleBean(key = "edit.select_next")
    private JMenuItem selectNext;

    @ResourceBundleBean(key = "edit.select_previous")
    private JMenuItem selectPrevious;
}
