/*
 Violet UML Editor
 Copyright (C) 2002-2008 Cay S. Horstmann
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.application.menu;

import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.util.List;

import javax.swing.JMenu;
import javax.swing.JMenuItem;

import com.horstmann.violet.application.gui.MainFrame;
import com.horstmann.violet.framework.injection.resources.ResourceBundleInjector;
import com.horstmann.violet.framework.injection.resources.annotation.ResourceBundleBean;
import com.horstmann.violet.workspace.editorpart.IEditorPart;
import com.horstmann.violet.workspace.editorpart.IEditorPartBehaviorManager;
import com.horstmann.violet.workspace.editorpart.behavior.CutCopyPasteBehavior;
import com.horstmann.violet.workspace.editorpart.behavior.EditSelectedBehavior;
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

    /**
     * Initializes menu
     */
    private void createMenu()
    {
        undo.addActionListener(new ActionListener()
        {
            public void actionPerformed(ActionEvent event)
            {
                if (isThereAnyWorkspaceDisplayed()) {
                    IEditorPart activeEditorPart = getActiveEditorPart();
                    IEditorPartBehaviorManager behaviorManager = activeEditorPart.getBehaviorManager();
                    List<UndoRedoCompoundBehavior> found = behaviorManager.getBehaviors(UndoRedoCompoundBehavior.class);
                    if (found.size() != 1) {
                        return;
                    }
                    found.get(0).undo();
                }
            }
        });
        this.add(undo);

        redo.addActionListener(new ActionListener()
        {
            public void actionPerformed(ActionEvent event)
            {
                if (isThereAnyWorkspaceDisplayed()) {
                    IEditorPart activeEditorPart = getActiveEditorPart();
                    IEditorPartBehaviorManager behaviorManager = activeEditorPart.getBehaviorManager();
                    List<UndoRedoCompoundBehavior> found = behaviorManager.getBehaviors(UndoRedoCompoundBehavior.class);
                    if (found.size() != 1) {
                        return;
                    }
                    found.get(0).redo();
                }
            }
        });
        this.add(redo);

        properties.addActionListener(new ActionListener()
        {
            public void actionPerformed(ActionEvent event)
            {
                if (isThereAnyWorkspaceDisplayed()) {
                    IEditorPart activeEditorPart = getActiveEditorPart();
                    IEditorPartBehaviorManager behaviorManager = activeEditorPart.getBehaviorManager();
                    List<EditSelectedBehavior> found = behaviorManager.getBehaviors(EditSelectedBehavior.class);
                    if (found.size() != 1) {
                        return;
                    }
                    found.get(0).editSelected();
                }
            }
        });
        this.add(properties);

        cut.addActionListener(new ActionListener()
        {
            public void actionPerformed(ActionEvent event)
            {
                if (isThereAnyWorkspaceDisplayed()) {
                    IEditorPart activeEditorPart = getActiveEditorPart();
                    IEditorPartBehaviorManager behaviorManager = activeEditorPart.getBehaviorManager();
                    List<CutCopyPasteBehavior> found = behaviorManager.getBehaviors(CutCopyPasteBehavior.class);
                    if (found.size() != 1) {
                        return;
                    }
                    found.get(0).cut();
                }
            }
        });
        this.add(cut);

        copy.addActionListener(new ActionListener()
        {
            public void actionPerformed(ActionEvent event)
            {
                if (isThereAnyWorkspaceDisplayed()) {
                    IEditorPart activeEditorPart = getActiveEditorPart();
                    IEditorPartBehaviorManager behaviorManager = activeEditorPart.getBehaviorManager();
                    List<CutCopyPasteBehavior> found = behaviorManager.getBehaviors(CutCopyPasteBehavior.class);
                    if (found.size() != 1) {
                        return;
                    }
                    found.get(0).copy();
                }
            }
        });
        this.add(copy);

        paste.addActionListener(new ActionListener()
        {
            public void actionPerformed(ActionEvent event)
            {
                if (isThereAnyWorkspaceDisplayed()) {
                    IEditorPart activeEditorPart = getActiveEditorPart();
                    IEditorPartBehaviorManager behaviorManager = activeEditorPart.getBehaviorManager();
                    List<CutCopyPasteBehavior> found = behaviorManager.getBehaviors(CutCopyPasteBehavior.class);
                    if (found.size() != 1) {
                        return;
                    }
                    found.get(0).paste();
                }
            }
        });
        this.add(paste);

        duplicate.addActionListener(new ActionListener()
        {
            public void actionPerformed(ActionEvent event)
            {
                if (isThereAnyWorkspaceDisplayed()) {
                    IEditorPart activeEditorPart = getActiveEditorPart();
                    IEditorPartBehaviorManager behaviorManager = activeEditorPart.getBehaviorManager();
                    List<CutCopyPasteBehavior> found = behaviorManager.getBehaviors(CutCopyPasteBehavior.class);
                    if (found.size() != 1) {
                        return;
                    }
                    found.get(0).duplicate();
                }
            }
        });
        this.add(duplicate);

        delete.addActionListener(new ActionListener()
        {
            public void actionPerformed(ActionEvent event)
            {
                if (isThereAnyWorkspaceDisplayed()) getActiveEditorPart().removeSelected();
            }
        });
        this.add(delete);
        
        selectAll.addActionListener(new ActionListener()
        {
            public void actionPerformed(ActionEvent event)
            {
                if (isThereAnyWorkspaceDisplayed()) {
                    IEditorPart activeEditorPart = getActiveEditorPart();
                    IEditorPartBehaviorManager behaviorManager = activeEditorPart.getBehaviorManager();
                    List<SelectAllBehavior> found = behaviorManager.getBehaviors(SelectAllBehavior.class);
                    if (found.size() != 1) {
                        return;
                    }
                    found.get(0).selectAllGraphElements();
                }
            }
        });
        this.add(selectAll);

        selectNext.addActionListener(new ActionListener()
        {
            public void actionPerformed(ActionEvent event)
            {
                if (isThereAnyWorkspaceDisplayed()) {
                    IEditorPart activeEditorPart = getActiveEditorPart();
                    IEditorPartBehaviorManager behaviorManager = activeEditorPart.getBehaviorManager();
                    List<SelectByDistanceBehavior> found = behaviorManager.getBehaviors(SelectByDistanceBehavior.class);
                    if (found.size() != 1) {
                        return;
                    }
                    found.get(0).selectAnotherGraphElement(1);
                }
            }
        });
        this.add(selectNext);

        selectPrevious.addActionListener(new ActionListener()
        {
            public void actionPerformed(ActionEvent event)
            {
                if (isThereAnyWorkspaceDisplayed()) {
                    IEditorPart activeEditorPart = getActiveEditorPart();
                    IEditorPartBehaviorManager behaviorManager = activeEditorPart.getBehaviorManager();
                    List<SelectByDistanceBehavior> found = behaviorManager.getBehaviors(SelectByDistanceBehavior.class);
                    if (found.size() != 1) {
                        return;
                    }
                    found.get(0).selectAnotherGraphElement(-1);
                }
            }
        });
        this.add(selectPrevious);

    }

    /**
     * @return current editor
     */
    private IEditorPart getActiveEditorPart()
    {
        return this.mainFrame.getActiveWorkspace().getEditorPart();
    }

    /**
     * @return true id at least one workspace is reachable
     */
    private boolean isThereAnyWorkspaceDisplayed()
    {
        return mainFrame.getWorkspaceList().size() > 0;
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
