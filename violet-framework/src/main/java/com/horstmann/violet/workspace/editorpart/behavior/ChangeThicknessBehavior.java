/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.workspace.editorpart.behavior;

import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

import javax.swing.undo.AbstractUndoableEdit;
import javax.swing.undo.CannotRedoException;
import javax.swing.undo.CannotUndoException;

import com.horstmann.violet.product.diagram.abstracts.ISelectable;
import com.horstmann.violet.product.diagram.abstracts.edge.AbstractEdge;
import com.horstmann.violet.product.diagram.abstracts.node.AbstractNode;
import com.horstmann.violet.workspace.IWorkspace;
import com.horstmann.violet.workspace.sidebar.thicknesstools.IThicknessChangeListener;
import com.horstmann.violet.workspace.sidebar.thicknesstools.IThicknessChoiceBar;

/**
 * Applies the thickness chosen in the side bar to the selected elements. A drag of the slider is one undoable edit, recorded at its
 * release.
 */
public class ChangeThicknessBehavior extends AbstractEditorPartBehavior
{

    public ChangeThicknessBehavior(final IWorkspace workspace, final IThicknessChoiceBar thicknessChoiceBar)
    {
        this.workspace = workspace;
        thicknessChoiceBar.addThicknessChangeListener(new IThicknessChangeListener()
        {
            @Override
            public void onThicknessChange(int newThickness)
            {
                changeThickness(newThickness);
            }

            @Override
            public void onThicknessChangeEnd()
            {
                recordChange();
            }
        });
    }

    /**
     * Changes the thickness of the selected elements, remembering the one each had before the current change
     *
     * @param newThickness
     */
    private void changeThickness(int newThickness)
    {
        List<ISelectable> selectedElements = this.workspace.getEditorPart().getSelectionHandler().getSelectedElements();
        for (ISelectable element : selectedElements)
        {
            if (element instanceof AbstractNode || element instanceof AbstractEdge)
            {
                this.formerThicknesses.putIfAbsent(element, getThickness(element));
                setThickness(element, newThickness);
            }
        }
        this.workspace.getEditorPart().getSwingComponent().repaint();
    }

    /**
     * Records the change made since the last one recorded as one undoable edit (which marks the file to be saved)
     */
    private void recordChange()
    {
        final Map<ISelectable, int[]> changes = new IdentityHashMap<ISelectable, int[]>();
        for (Map.Entry<ISelectable, Integer> anEntry : this.formerThicknesses.entrySet())
        {
            int former = anEntry.getValue();
            int current = getThickness(anEntry.getKey());
            if (former != current)
            {
                changes.put(anEntry.getKey(), new int[] { former, current });
            }
        }
        this.formerThicknesses.clear();
        if (changes.isEmpty())
        {
            return;
        }
        BehaviorUtils.recordUndoableEdit(this.workspace.getEditorPart(), new AbstractUndoableEdit()
        {
            @Override
            public void undo() throws CannotUndoException
            {
                super.undo();
                changes.forEach((element, thicknesses) -> setThickness(element, thicknesses[0]));
            }

            @Override
            public void redo() throws CannotRedoException
            {
                super.redo();
                changes.forEach((element, thicknesses) -> setThickness(element, thicknesses[1]));
            }
        });
    }

    private int getThickness(ISelectable element)
    {
        if (element instanceof AbstractNode)
        {
            return ((AbstractNode) element).getBorderWidth();
        }
        return ((AbstractEdge) element).getBorderWidth();
    }

    private void setThickness(ISelectable element, int thickness)
    {
        if (element instanceof AbstractNode)
        {
            ((AbstractNode) element).setBorderWidth(thickness);
        }
        else if (element instanceof AbstractEdge)
        {
            ((AbstractEdge) element).setBorderWidth(thickness);
        }
    }

    private IWorkspace workspace;

    /** Thickness of each element before the change not yet recorded */
    private Map<ISelectable, Integer> formerThicknesses = new IdentityHashMap<ISelectable, Integer>();

}
