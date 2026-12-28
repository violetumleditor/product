/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.workspace.editorpart.behavior;

import java.awt.geom.Point2D;
import java.util.List;

import com.horstmann.violet.product.diagram.abstracts.IColorable;
import com.horstmann.violet.product.diagram.abstracts.ISelectable;
import com.horstmann.violet.product.diagram.abstracts.edge.IEdge;
import com.horstmann.violet.product.diagram.abstracts.node.INode;
import com.horstmann.violet.product.diagram.common.LineNode;
import com.horstmann.violet.workspace.IWorkspace;
import com.horstmann.violet.workspace.editorpart.IEditorPartBehaviorManager;
import com.horstmann.violet.workspace.sidebar.colortools.ColorChoice;
import com.horstmann.violet.workspace.sidebar.colortools.IColorChoiceBar;
import com.horstmann.violet.workspace.sidebar.colortools.IColorChoiceChangeListener;

/**
 * Applies the color chosen in the palette to the selected elements, and to the links and lines created afterwards
 */
public class ColorizeBehavior extends AbstractEditorPartBehavior
{

    public ColorizeBehavior(final IWorkspace workspace, final IColorChoiceBar colorChoiceBar)
    {
        this.behaviorManager = workspace.getEditorPart().getBehaviorManager();
        colorChoiceBar.addColorChoiceChangeListener(new IColorChoiceChangeListener()
        {

            @Override
            public void onColorChoiceChange(ColorChoice newColorChoice)
            {
                chosenColorChoice = ColorChoice.DEFAULT.equals(newColorChoice) ? null : newColorChoice;
                List<ISelectable> selectedElements = workspace.getEditorPart().getSelectionHandler().getSelectedElements();
            	for (ISelectable element : selectedElements) {
            		if (element != null && IColorable.class.isInstance(element)) {
                    	IColorable colorableElement = (IColorable) element;
                    	updateElementColor(colorableElement, newColorChoice);
            		}
            	}
            	workspace.getEditorPart().getSwingComponent().repaint();
            }
        });
    }

    /**
     * A new link takes the color chosen last in the palette, before it is added, so that adding it and its color are one step to
     * undo. The default color, or no choice yet, leaves it with its own default colors. A link whose end is moved keeps its colors.
     */
    @Override
    public void beforeAddingEdgeAtPoints(IEdge edge, Point2D startPoint, Point2D endPoint)
    {
        if (this.chosenColorChoice == null || !(edge instanceof IColorable) || isReplacedEdge(edge))
        {
            return;
        }
        IColorable colorableEdge = (IColorable) edge;
        colorableEdge.setBackgroundColor(this.chosenColorChoice.getBackgroundColor());
        colorableEdge.setBorderColor(this.chosenColorChoice.getBorderColor());
    }

    /**
     * A new line takes the color chosen last too, as a link does
     */
    @Override
    public void beforeAddingNodeAtPoint(INode node, Point2D location)
    {
        if (this.chosenColorChoice == null || !(node instanceof LineNode))
        {
            return;
        }
        LineNode line = (LineNode) node;
        line.setBackgroundColor(this.chosenColorChoice.getBackgroundColor());
        line.setBorderColor(this.chosenColorChoice.getBorderColor());
    }

    /**
     * @param edge an edge being added
     * @return true if it replaces an existing edge whose end was moved
     */
    private boolean isReplacedEdge(IEdge edge)
    {
        for (IEditorPartBehavior aBehavior : this.behaviorManager.getBehaviors())
        {
            if (aBehavior instanceof ReconnectEdgeBehavior && ((ReconnectEdgeBehavior) aBehavior).isReplacing(edge))
            {
                return true;
            }
        }
        return false;
    }

    private void updateElementColor(IColorable colorableElement, ColorChoice currentColorChoice) {
    	this.behaviorManager.fireBeforeChangingColorOnElement(colorableElement);
        colorableElement.setBackgroundColor(currentColorChoice.getBackgroundColor());
        colorableElement.setBorderColor(currentColorChoice.getBorderColor());
        this.behaviorManager.fireAfterChangingColorOnElement(colorableElement);
    }



    private IEditorPartBehaviorManager behaviorManager;

    /** The color chosen last in the palette, null if none or the default one */
    private ColorChoice chosenColorChoice;

}
