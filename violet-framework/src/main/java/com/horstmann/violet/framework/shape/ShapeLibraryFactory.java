package com.horstmann.violet.framework.shape;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.ResourceBundle;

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
 * Builds the tools of a diagram of shapes drawn in ASCII from its library files, listed by its graph; each one found by
 * {@code getResource}, so a graph takes them where it wants: its own plugin, the framework (the basic shapes), elsewhere:
 *
 * <pre>
 * private static final List&lt;ToolCategory&gt; TOOL_CATEGORIES = ShapeLibraryFactory.createToolCategories(
 *         ElectronicDiagramGraph.class.getResource("/shapes/electronic/passives.shapes.txt"),
 *         ShapeLibraryFactory.class.getResource("/shapes/base.shapes.txt"));
 * private static final List&lt;INode&gt; NODE_PROTOTYPES = ShapeLibraryFactory.createNodePrototypes(TOOL_CATEGORIES);
 * </pre>
 */
public class ShapeLibraryFactory
{
    /**
     * @param resources the library files, in the order of the side bar
     * @return one category of the side bar per library, holding the prototypes of its shapes
     */
    public static List<ToolCategory> createToolCategories(URL... resources)
    {
        List<ToolCategory> categories = new ArrayList<ToolCategory>();
        for (ShapeLibrary aLibrary : load(resources))
        {
            List<Object> prototypes = new ArrayList<Object>();
            for (ShapeDefinition aShape : aLibrary.getShapes())
            {
                prototypes.add(ShapeNode.createPrototype(aShape));
            }
            categories.add(new ToolCategory(aLibrary.getLocalizedName(), prototypes));
        }
        return categories;
    }

    /**
     * @param categories the categories of the shapes
     * @return the prototypes of their shapes, then of the common elements (note, image, grouping area, free text, marker, line)
     */
    public static List<INode> createNodePrototypes(List<ToolCategory> categories)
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
     * @param resources the library files (getResource gives null for a missing one, refused)
     * @return their libraries, in the same order
     */
    public static List<ShapeLibrary> load(URL... resources)
    {
        List<ShapeLibrary> libraries = new ArrayList<ShapeLibrary>();
        for (URL aResource : resources)
        {
            Objects.requireNonNull(aResource, "A library file of the shapes is missing");
            String path = aResource.getPath();
            libraries.add(new ShapeLibrary(read(aResource), path.substring(path.lastIndexOf('/') + 1)));
        }
        return libraries;
    }

    private static String read(URL resource)
    {
        try (InputStream in = resource.openStream())
        {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
        catch (IOException e)
        {
            throw new UncheckedIOException(e);
        }
    }
}
