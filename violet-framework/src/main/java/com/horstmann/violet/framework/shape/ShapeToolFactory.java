/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.framework.shape;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.ResourceBundle;

import com.horstmann.violet.framework.shape.library.ShapeLibrary;
import com.horstmann.violet.product.diagram.abstracts.AbstractGraph;
import com.horstmann.violet.product.diagram.abstracts.ToolCategory;
import com.horstmann.violet.product.diagram.abstracts.node.INode;
import com.horstmann.violet.product.diagram.common.AbstractBasicShapeNode;
import com.horstmann.violet.product.diagram.common.ContainerNode;
import com.horstmann.violet.product.diagram.common.FreeTextNode;
import com.horstmann.violet.product.diagram.common.ImageNode;
import com.horstmann.violet.product.diagram.common.LineNode;
import com.horstmann.violet.product.diagram.common.MarkerNode;
import com.horstmann.violet.product.diagram.common.NoteNode;
import com.horstmann.violet.product.diagram.common.ShapeNode;

/**
 * Builds the tools of a diagram of shapes from its libraries, whatever their kind; a graph lists its library files, each one
 * found by {@code getResource}, so it takes them where it wants: its own plugin, the framework (the basic shapes), elsewhere:
 *
 * <pre>
 * private static final List&lt;ToolCategory&gt; TOOL_CATEGORIES = new ShapeToolFactory().createToolCategories(AsciiLibraryImporter.load(
 *         ElectronicDiagramGraph.class.getResource("/shapes/electronic/passives.ascii-shapes.txt"),
 *         ShapeToolFactory.class.getResource("/shapes/base.ascii-shapes.txt")));
 * private static final List&lt;INode&gt; NODE_PROTOTYPES = new ShapeToolFactory().createNodePrototypes(TOOL_CATEGORIES);
 * </pre>
 */
public class ShapeToolFactory
{
    /**
     * @param libraries in the order of the side bar
     * @return one category of the side bar per library, holding the prototypes of its shapes
     */
    public List<ToolCategory> createToolCategories(List<ShapeLibrary> libraries)
    {
        List<ToolCategory> categories = new ArrayList<ToolCategory>();
        for (ShapeLibrary aLibrary : libraries)
        {
            List<Object> prototypes = new ArrayList<Object>();
            for (IShape aShape : aLibrary.getShapes())
            {
                prototypes.add(ShapeNode.createPrototype(aShape));
            }
            categories.add(new ToolCategory(aLibrary.getLocalizedName(), prototypes));
        }
        return categories;
    }

    /**
     * @param categories the categories of the shapes
     * @return the prototypes of their shapes, then of the common elements (note, image, grouping area, free text, marker, line,
     *         basic shapes)
     */
    public List<INode> createNodePrototypes(List<ToolCategory> categories)
    {
        List<INode> prototypes = new ArrayList<INode>();
        for (ToolCategory aCategory : categories)
        {
            for (Object aPrototype : aCategory.prototypes())
            {
                prototypes.add((INode) aPrototype);
            }
        }
        ResourceBundle rs = ResourceBundle.getBundle("properties.ShapeDiagramStrings", Locale.getDefault());
        NoteNode note = new NoteNode();
        note.setToolTip(rs.getString("note.tooltip"));
        prototypes.add(note);
        ImageNode image = new ImageNode();
        image.setToolTip(rs.getString("image.tooltip"));
        prototypes.add(image);
        ContainerNode container = new ContainerNode();
        container.setToolTip(rs.getString("container.tooltip"));
        container.enableToolIcon();
        prototypes.add(container);
        FreeTextNode freeText = new FreeTextNode();
        freeText.setToolTip(rs.getString("freetext.tooltip"));
        freeText.enableToolIcon();
        prototypes.add(freeText);
        prototypes.add(MarkerNode.createToolPrototype());
        prototypes.add(LineNode.createToolPrototype());
        prototypes.addAll(AbstractBasicShapeNode.createToolPrototypes());
        return prototypes;
    }

    /**
     * For a diagram which needs a few of the common elements only
     *
     * @param categories the categories of its own elements
     * @param commonClasses the common elements it offers
     * @return the prototypes of its elements, then of these common elements
     */
    public List<INode> createNodePrototypes(List<ToolCategory> categories, List<Class<? extends INode>> commonClasses)
    {
        List<INode> prototypes = createNodePrototypes(categories);
        prototypes.removeIf(aPrototype -> AbstractGraph.COMMON_NODE_CLASSES.contains(aPrototype.getClass())
                && !commonClasses.contains(aPrototype.getClass()));
        return prototypes;
    }
}
