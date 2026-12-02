package com.horstmann.violet.product.diagram.object;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.ResourceBundle;

import com.horstmann.violet.framework.plugin.IDiagramPlugin;
import com.horstmann.violet.framework.plugin.extensionpoint.Violet016FileFilterExtensionPoint;
import com.horstmann.violet.product.diagram.abstracts.IGraph;

/**
 * Describes object diagram graph type
 * 
 * @author Alexandre de Pellegrin
 * 
 */
public class ObjectDiagramPlugin implements IDiagramPlugin, Violet016FileFilterExtensionPoint
{

    @Override
    public String getDescription()
    {
        return "Object UML diagram";
    }

    @Override
    public String getProvider()
    {
        return "Alexandre de Pellegrin / Cays S. Horstmann";
    }

    @Override
    public String getVersion()
    {
        return "1.0.0";
    }

    @Override
    public String getName()
    {
        return this.rs.getString("menu.object_diagram.name");
    }

    @Override
    public List<String> getPath()
    {
        return List.of("1.UML", this.rs.getString("menu.object_diagram.category"));
    }

    @Override
    public String getFileExtension()
    {
        return this.rs.getString("files.object.extension");
    }

    @Override
    public String getFileExtensionName()
    {
        return this.rs.getString("files.object.name");
    }

    @Override
    public Class<? extends IGraph> getGraphClass()
    {
        return ObjectDiagramGraph.class;
    }

    public Map<String, String> getMappingToKeepViolet016Compatibility()
    {
        Map<String, String> replaceMap = new HashMap<String, String>();
        replaceMap.put("com.horstmann.violet.ObjectDiagramGraph", ObjectDiagramGraph.class.getName());
        replaceMap.put("com.horstmann.violet.FieldNode", FieldNode.class.getName());
        replaceMap.put("com.horstmann.violet.ObjectNode", ObjectNode.class.getName());
        replaceMap.put("com.horstmann.violet.ObjectReferenceEdge", ObjectReferenceEdge.class.getName());
        replaceMap.put("com.horstmann.violet.ObjectRelationshipEdge", ObjectRelationshipEdge.class.getName());
        return replaceMap;
    }

    ResourceBundle rs = ResourceBundle.getBundle(ObjectDiagramConstant.OBJECT_DIAGRAM_STRINGS, Locale.getDefault());

}
