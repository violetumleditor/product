/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.application;

import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.beans.BeanInfo;
import java.beans.Introspector;
import java.beans.PropertyDescriptor;
import java.io.ByteArrayOutputStream;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.ServiceLoader;

import org.junit.jupiter.api.Test;

import com.horstmann.violet.framework.file.persistence.XMLPersistenceService;
import com.horstmann.violet.framework.plugin.IDiagramPlugin;
import com.horstmann.violet.framework.util.SerializableEnumeration;
import com.horstmann.violet.product.diagram.abstracts.IGraph;
import com.horstmann.violet.product.diagram.abstracts.ToolCategory;
import com.horstmann.violet.product.diagram.abstracts.edge.IEdge;
import com.horstmann.violet.product.diagram.abstracts.node.INode;

/** Temporary: dumps the catalog of every diagram type for the violet skill. */
class SkillCatalogDumpTest
{
    @Test
    void dump() throws Exception
    {
        String dir = System.getProperty("skill.out");
        if (dir == null)
        {
            return;
        }
        Locale.setDefault(Locale.forLanguageTag(System.getProperty("skill.lang", "en")));
        Path out = Path.of(dir);
        Files.createDirectories(out);
        StringBuilder all = new StringBuilder("[\n");
        boolean first = true;
        for (IDiagramPlugin plugin : ServiceLoader.load(IDiagramPlugin.class))
        {
            if (!first)
            {
                all.append(",\n");
            }
            first = false;
            all.append(dumpPlugin(plugin, out));
        }
        all.append("\n]\n");
        Files.writeString(out.resolve("catalog-" + Locale.getDefault().getLanguage() + ".json"), all.toString());
        Files.writeString(out.resolve("sample-sequence.xml"), sequenceSample());
        Files.writeString(out.resolve("sample-data.xml"), dataSample());
    }

    private String sequenceSample()
    {
        com.horstmann.violet.product.diagram.sequence.SequenceDiagramGraph g = new com.horstmann.violet.product.diagram.sequence.SequenceDiagramGraph();
        com.horstmann.violet.product.diagram.sequence.LifelineNode user = new com.horstmann.violet.product.diagram.sequence.UserLifelineNode();
        com.horstmann.violet.product.diagram.sequence.LifelineNode a = new com.horstmann.violet.product.diagram.sequence.LifelineNode();
        com.horstmann.violet.product.diagram.sequence.LifelineNode b = new com.horstmann.violet.product.diagram.sequence.LifelineNode();
        com.horstmann.violet.product.diagram.sequence.LifelineNode c = new com.horstmann.violet.product.diagram.sequence.LifelineNode();
        g.addNode(user, new Point2D.Double(40, 0));
        g.addNode(a, new Point2D.Double(240, 0));
        g.addNode(b, new Point2D.Double(440, 0));
        g.addNode(c, new Point2D.Double(640, 120));
        setText(user, "name", "Customer");
        setText(a, "name", "shop : Shop");
        setText(b, "name", "db : Database");
        setText(c, "name", "order : Order");
        com.horstmann.violet.product.diagram.sequence.ActivationBarNode ua = new com.horstmann.violet.product.diagram.sequence.ActivationBarNode();
        user.addChild(ua, new Point2D.Double(0, 80));
        com.horstmann.violet.product.diagram.sequence.CallEdge call1 = new com.horstmann.violet.product.diagram.sequence.CallEdge();
        // call to the lifeline below its head: creates the called bar
        g.connect(call1, ua, new Point2D.Double(0, 10), a, new Point2D.Double(0, 100));
        setText(call1, "middleLabel", "buy(item)");
        INode barA = call1.getEndNode();
        com.horstmann.violet.product.diagram.sequence.CallEdge call2 = new com.horstmann.violet.product.diagram.sequence.CallEdge();
        g.connect(call2, barA, new Point2D.Double(0, 20), b, new Point2D.Double(0, 130));
        setText(call2, "middleLabel", "check(item)");
        com.horstmann.violet.product.diagram.sequence.ReturnEdge ret = new com.horstmann.violet.product.diagram.sequence.ReturnEdge();
        g.connect(ret, call2.getEndNode(), new Point2D.Double(0, 20), barA, new Point2D.Double(0, 40));
        setText(ret, "middleLabel", "ok");
        com.horstmann.violet.product.diagram.sequence.CallEdge create = new com.horstmann.violet.product.diagram.sequence.CallEdge();
        g.connect(create, barA, new Point2D.Double(0, 80), c, new Point2D.Double(10, 10));
        setText(create, "middleLabel", "«create»");
        g.draw(new java.awt.image.BufferedImage(900, 700, java.awt.image.BufferedImage.TYPE_INT_ARGB).createGraphics());
        return xmlOf(g);
    }

    private String dataSample()
    {
        com.horstmann.violet.product.diagram.data.DataDiagramGraph g = new com.horstmann.violet.product.diagram.data.DataDiagramGraph();
        com.horstmann.violet.product.diagram.data.EntityNode customer = new com.horstmann.violet.product.diagram.data.EntityNode();
        com.horstmann.violet.product.diagram.data.EntityNode order = new com.horstmann.violet.product.diagram.data.EntityNode();
        g.addNode(customer, new Point2D.Double(40, 40));
        g.addNode(order, new Point2D.Double(400, 40));
        setText(customer, "name", "customer");
        setText(order, "name", "order");
        customer.setColumns(new com.horstmann.violet.product.diagram.data.EntityColumns(List.of(
                new com.horstmann.violet.product.diagram.data.EntityColumn("c1", "id", "INTEGER", true, false, true, false),
                new com.horstmann.violet.product.diagram.data.EntityColumn("c2", "name", "VARCHAR(100)", false, false, true, false))));
        order.setColumns(new com.horstmann.violet.product.diagram.data.EntityColumns(List.of(
                new com.horstmann.violet.product.diagram.data.EntityColumn("o1", "id", "INTEGER", true, false, true, false),
                new com.horstmann.violet.product.diagram.data.EntityColumn("o2", "customer_id", "INTEGER", false, true, true, false),
                new com.horstmann.violet.product.diagram.data.EntityColumn("o3", "date", "DATE", false, false, false, false))));
        IEdge rel = g.getEdgePrototypes().get(0).clone();
        g.connect(rel, customer, new Point2D.Double(200, 40), order, new Point2D.Double(0, 60));
        g.draw(new java.awt.image.BufferedImage(900, 700, java.awt.image.BufferedImage.TYPE_INT_ARGB).createGraphics());
        return xmlOf(g);
    }

    private void setText(Object element, String property, String value)
    {
        try
        {
            String getter = "get" + Character.toUpperCase(property.charAt(0)) + property.substring(1);
            Object text = element.getClass().getMethod(getter).invoke(element);
            text.getClass().getMethod("setText", String.class).invoke(text, value);
        }
        catch (Exception e)
        {
            throw new RuntimeException(e);
        }
    }

    /** The HTML a text property gets once the user typed "Sample" in it: its default style */
    private String texts(Object prototype)
    {
        StringBuilder j = new StringBuilder("{");
        boolean f = true;
        Object element = prototype instanceof INode ? ((INode) prototype).clone() : ((IEdge) prototype).clone();
        for (Class<?> k = element.getClass(); k != null && k != Object.class; k = k.getSuperclass())
        {
            for (Field fl : k.getDeclaredFields())
            {
                if (Modifier.isStatic(fl.getModifiers()) || Modifier.isTransient(fl.getModifiers())
                        || !fl.getType().getSimpleName().equals("MultiLineString"))
                {
                    continue;
                }
                String value;
                try
                {
                    String getter = "get" + Character.toUpperCase(fl.getName().charAt(0)) + fl.getName().substring(1);
                    Object text;
                    try
                    {
                        text = element.getClass().getMethod(getter).invoke(element);
                    }
                    catch (NoSuchMethodException e)
                    {
                        fl.setAccessible(true);
                        text = fl.get(element);
                    }
                    if (text == null)
                    {
                        value = "(null)";
                    }
                    else
                    {
                        text.getClass().getMethod("setText", String.class).invoke(text, "Sample");
                        value = (String) text.getClass().getMethod("getText").invoke(text);
                    }
                }
                catch (Exception e)
                {
                    value = "(error " + e + ")";
                }
                if (!f) j.append(',');
                f = false;
                j.append(q(fl.getName())).append(':').append(q(value));
            }
        }
        return j.append('}').toString();
    }

    private String dumpPlugin(IDiagramPlugin plugin, Path out) throws Exception
    {
        Class<? extends IGraph> graphClass = plugin.getGraphClass();
        IGraph graph = graphClass.getDeclaredConstructor().newInstance();
        List<INode> nodes = new java.util.ArrayList<>(graph.getNodePrototypes());
        for (Class<? extends INode> aClass : graph.getNodeClassesWithoutTool())
        {
            INode node = aClass.getDeclaredConstructor().newInstance();
            ((com.horstmann.violet.product.diagram.abstracts.node.AbstractNode) node).setToolTip(aClass.getSimpleName().replace("Node", ""));
            nodes.add(node);
        }
        List<IEdge> edges = graph.getEdgePrototypes();
        StringBuilder j = new StringBuilder();
        j.append("{\"plugin\":").append(q(plugin.getName()));
        j.append(",\"path\":").append(q(String.join(" > ", plugin.getPath())));
        j.append(",\"preview\":").append(plugin.isPreview());
        j.append(",\"rootTag\":").append(q(tag(graphClass)));
        j.append(",\"graphClass\":").append(q(graphClass.getName()));
        // categories
        j.append(",\"categories\":[");
        boolean f = true;
        for (ToolCategory c : graph.getToolCategories())
        {
            if (!f) j.append(',');
            f = false;
            j.append("{\"name\":").append(q(c.name())).append(",\"items\":[");
            boolean f2 = true;
            for (Object p : c.prototypes())
            {
                if (!f2) j.append(',');
                f2 = false;
                int ni = nodes.indexOf(p);
                int ei = edges.indexOf(p);
                j.append(q(ni >= 0 ? "N" + ni : ei >= 0 ? "E" + ei : "?"));
            }
            j.append("]}");
        }
        j.append(']');
        // nodes
        j.append(",\"nodes\":[");
        for (int i = 0; i < nodes.size(); i++)
        {
            INode p = nodes.get(i);
            if (i > 0) j.append(',');
            IGraph g = graphClass.getDeclaredConstructor().newInstance();
            INode n = p.clone();
            g.addNode(n, new Point2D.Double(100, 100));
            Rectangle2D b = n.getBounds();
            j.append("{\"i\":").append(i);
            j.append(",\"tag\":").append(q(tag(p.getClass())));
            j.append(",\"class\":").append(q(p.getClass().getName()));
            j.append(",\"tip\":").append(q(p.getToolTip()));
            j.append(",\"w\":").append(b.getWidth()).append(",\"h\":").append(b.getHeight());
            j.append(",\"xml\":").append(q(xmlOf(g)));
            j.append(",\"props\":").append(props(p.getClass()));
            j.append(",\"fields\":").append(fields(p.getClass()));
            j.append(",\"texts\":").append(texts(p));
            j.append(",\"pins\":").append(pins(n));
            // children
            j.append(",\"children\":[");
            boolean fc = true;
            for (int k = 0; k < nodes.size(); k++)
            {
                IGraph g2 = graphClass.getDeclaredConstructor().newInstance();
                INode parent = p.clone();
                g2.addNode(parent, new Point2D.Double(100, 100));
                boolean ok;
                try
                {
                    ok = parent.canAddChild(nodes.get(k).clone());
                }
                catch (RuntimeException e)
                {
                    ok = false;
                }
                if (ok)
                {
                    if (!fc) j.append(',');
                    fc = false;
                    j.append(k);
                }
            }
            j.append("]}");
        }
        j.append(']');
        // edges
        j.append(",\"edges\":[");
        for (int i = 0; i < edges.size(); i++)
        {
            IEdge e = edges.get(i);
            if (i > 0) j.append(',');
            j.append("{\"i\":").append(i);
            j.append(",\"tag\":").append(q(tag(e.getClass())));
            j.append(",\"class\":").append(q(e.getClass().getName()));
            j.append(",\"tip\":").append(q(e.getToolTip()));
            j.append(",\"props\":").append(props(e.getClass()));
            j.append(",\"fields\":").append(fields(e.getClass()));
            j.append(",\"texts\":").append(texts(e));
            j.append(",\"look\":").append(look(e));
            j.append(",\"xml\":").append(q(edgeXml(graphClass, nodes, e)));
            j.append('}');
        }
        j.append(']');
        // matrix: start node, end node -> allowed edges
        j.append(",\"rules\":[");
        boolean fr = true;
        for (int s = 0; s < nodes.size(); s++)
        {
            for (int t = 0; t < nodes.size(); t++)
            {
                for (int self = 0; self < (s == t ? 2 : 1); self++)
                {
                    IGraph g = graphClass.getDeclaredConstructor().newInstance();
                    INode a = nodes.get(s).clone();
                    g.addNode(a, new Point2D.Double(100, 100));
                    INode b;
                    if (self == 1)
                    {
                        b = a;
                    }
                    else
                    {
                        b = nodes.get(t).clone();
                        g.addNode(b, new Point2D.Double(500, 400));
                    }
                    List<Integer> ok = new ArrayList<>();
                    for (int k = 0; k < edges.size(); k++)
                    {
                        try
                        {
                            if (g.isEdgeAllowed(edges.get(k).clone(), a, b))
                            {
                                ok.add(k);
                            }
                        }
                        catch (RuntimeException ex)
                        {
                            // refused
                        }
                    }
                    if (ok.isEmpty())
                    {
                        continue;
                    }
                    if (!fr) j.append(',');
                    fr = false;
                    j.append("{\"s\":").append(s).append(",\"t\":").append(t).append(",\"self\":").append(self == 1)
                            .append(",\"e\":").append(ok).append('}');
                }
            }
        }
        j.append("]}");
        return j.toString();
    }

    private String pins(INode n)
    {
        StringBuilder j = new StringBuilder("[");
        List<Point2D> pins = n.getConnectionPins();
        List<?> named = null;
        try
        {
            java.lang.reflect.Method m = n.getClass().getMethod("getConnectionPins");
            java.lang.reflect.Method placed = null;
            for (Class<?> k = n.getClass(); k != null && placed == null; k = k.getSuperclass())
            {
                try
                {
                    placed = k.getDeclaredMethod("getPlacedShape");
                }
                catch (NoSuchMethodException ex)
                {
                    // up
                }
            }
            if (placed != null)
            {
                placed.setAccessible(true);
                Object shape = placed.invoke(n);
                if (shape != null)
                {
                    named = (List<?>) shape.getClass().getMethod("getConnectionPins").invoke(shape);
                }
            }
        }
        catch (Exception ex)
        {
            named = null;
        }
        Point2D loc = n.getLocationOnGraph();
        for (int i = 0; i < pins.size(); i++)
        {
            if (i > 0) j.append(',');
            Point2D p = pins.get(i);
            j.append("{\"x\":").append(p.getX() - loc.getX()).append(",\"y\":").append(p.getY() - loc.getY());
            if (named != null && i < named.size())
            {
                Object pin = named.get(i);
                try
                {
                    j.append(",\"name\":").append(q((String) pin.getClass().getMethod("name").invoke(pin)));
                    j.append(",\"role\":").append(q((String) pin.getClass().getMethod("role").invoke(pin)));
                    j.append(",\"dx\":").append(pin.getClass().getMethod("dx").invoke(pin));
                    j.append(",\"dy\":").append(pin.getClass().getMethod("dy").invoke(pin));
                }
                catch (Exception ex)
                {
                    // none
                }
            }
            j.append('}');
        }
        return j.append(']').toString();
    }

    private String look(IEdge e)
    {
        StringBuilder j = new StringBuilder("{");
        boolean f = true;
        for (String m : new String[] { "getStartArrowHead", "getEndArrowHead", "getLineStyle", "getBentStyle", "getAngleStyle" })
        {
            try
            {
                Object v = e.getClass().getMethod(m).invoke(e);
                if (!f) j.append(',');
                f = false;
                j.append(q(m.substring(3))).append(':').append(q(v == null ? null : name(v)));
            }
            catch (Exception ex)
            {
                // absent
            }
        }
        return j.append('}').toString();
    }

    private String name(Object v)
    {
        if (v instanceof Enum<?>)
        {
            return ((Enum<?>) v).name();
        }
        for (Field fl : v.getClass().getFields())
        {
            try
            {
                if (Modifier.isStatic(fl.getModifiers()) && fl.get(null) == v)
                {
                    return fl.getName();
                }
            }
            catch (Exception ex)
            {
                // next
            }
        }
        return v.toString();
    }

    private String edgeXml(Class<? extends IGraph> graphClass, List<INode> nodes, IEdge proto) throws Exception
    {
        for (int s = 0; s < nodes.size(); s++)
        {
            for (int t = 0; t < nodes.size(); t++)
            {
                IGraph g = graphClass.getDeclaredConstructor().newInstance();
                INode a = nodes.get(s).clone();
                INode b = nodes.get(t).clone();
                g.addNode(a, new Point2D.Double(100, 100));
                g.addNode(b, new Point2D.Double(500, 400));
                IEdge e = proto.clone();
                try
                {
                    if (g.isEdgeAllowed(e, a, b) && g.connect(e, a, new Point2D.Double(10, 10), b, new Point2D.Double(10, 10))
                            && g.getAllEdges().contains(e))
                    {
                        return xmlOf(g);
                    }
                }
                catch (RuntimeException ex)
                {
                    // next pair
                }
            }
        }
        return "";
    }

    private String xmlOf(IGraph g)
    {
        ByteArrayOutputStream o = new ByteArrayOutputStream();
        new XMLPersistenceService().write(g, o);
        return o.toString(StandardCharsets.UTF_8);
    }

    private String props(Class<?> c)
    {
        StringBuilder j = new StringBuilder("[");
        try
        {
            BeanInfo info = Introspector.getBeanInfo(c);
            boolean f = true;
            for (PropertyDescriptor d : info.getPropertyDescriptors())
            {
                if (d.getWriteMethod() == null || d.isHidden())
                {
                    continue;
                }
                if (!f) j.append(',');
                f = false;
                Class<?> t = d.getPropertyType();
                j.append("{\"name\":").append(q(d.getName())).append(",\"label\":").append(q(d.getDisplayName()))
                        .append(",\"type\":").append(q(t == null ? "?" : t.getName()));
                j.append(",\"values\":").append(values(t)).append('}');
            }
        }
        catch (Exception e)
        {
            // none
        }
        return j.append(']').toString();
    }

    private String values(Class<?> t)
    {
        List<String> v = new ArrayList<>();
        if (t != null && t.isEnum())
        {
            for (Object o : t.getEnumConstants())
            {
                v.add(q(((Enum<?>) o).name()));
            }
        }
        else if (t != null && SerializableEnumeration.class.isAssignableFrom(t))
        {
            for (Field fl : t.getFields())
            {
                if (Modifier.isStatic(fl.getModifiers()) && t.isAssignableFrom(fl.getType()))
                {
                    v.add(q(fl.getName()));
                }
            }
        }
        return v.toString();
    }

    private String fields(Class<?> c)
    {
        List<String> v = new ArrayList<>();
        for (Class<?> k = c; k != null && k != Object.class; k = k.getSuperclass())
        {
            for (Field fl : k.getDeclaredFields())
            {
                int m = fl.getModifiers();
                if (Modifier.isStatic(m) || Modifier.isTransient(m) || fl.isSynthetic())
                {
                    continue;
                }
                v.add(q(fl.getName() + ":" + fl.getType().getSimpleName() + "@" + k.getSimpleName()));
            }
        }
        return v.toString();
    }

    private static String tag(Class<?> c)
    {
        String n = c.getSimpleName();
        return Character.toLowerCase(n.charAt(0)) + n.substring(1);
    }

    private static String q(String s)
    {
        if (s == null)
        {
            return "null";
        }
        StringBuilder b = new StringBuilder("\"");
        for (char ch : s.toCharArray())
        {
            switch (ch)
            {
            case '"': b.append("\\\""); break;
            case '\\': b.append("\\\\"); break;
            case '\n': b.append("\\n"); break;
            case '\r': b.append("\\r"); break;
            case '\t': b.append("\\t"); break;
            default:
                if (ch < 0x20) b.append(String.format("\\u%04x", (int) ch)); else b.append(ch);
            }
        }
        return b.append('"').toString();
    }
}
