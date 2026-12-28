/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Point2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import javax.swing.JButton;
import javax.swing.JTable;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import com.horstmann.violet.framework.file.persistence.XHTMLPersistenceService;
import com.horstmann.violet.framework.injection.bean.ManiocFramework.BeanInjector;
import com.horstmann.violet.framework.plugin.PluginRegistry;
import com.horstmann.violet.product.diagram.abstracts.IGraph;
import com.horstmann.violet.product.diagram.abstracts.edge.IEdge;
import com.horstmann.violet.product.diagram.common.GenericEdge;
import com.horstmann.violet.product.diagram.common.NoteNode;
import com.horstmann.violet.product.diagram.data.Cardinality;
import com.horstmann.violet.product.diagram.data.DataDiagramGraph;
import com.horstmann.violet.product.diagram.data.DataDiagramPlugin;
import com.horstmann.violet.product.diagram.data.EntityColumn;
import com.horstmann.violet.product.diagram.data.EntityColumns;
import com.horstmann.violet.product.diagram.data.EntityColumnsEditor;
import com.horstmann.violet.product.diagram.data.EntityNode;
import com.horstmann.violet.product.diagram.data.RelationshipEdge;
import com.horstmann.violet.product.diagram.free.FreeDiagramPlugin;
import com.horstmann.violet.workspace.editorpart.EditorPart;
import com.horstmann.violet.workspace.editorpart.behavior.UndoRedoCompoundBehavior;

/**
 * The database diagram: tables linked by relationships only, their cardinalities drawn as crow's feet and saved; the type of a
 * diagram file told by its content, whatever its name
 */
@ExtendWith(OnEventDispatchThread.class)
class DataDiagramTest
{
    @BeforeAll
    static void registerBeans()
    {
        NavigationToolTest.registerBeans();
    }

    @Test
    void shouldOnlyLinkTablesWithRelationships()
    {
        DataDiagramGraph graph = new DataDiagramGraph();
        EntityNode customer = addEntity(graph, "customer", 40, 40);
        EntityNode order = addEntity(graph, "order", 300, 40);
        NoteNode note = new NoteNode();
        assertTrue(graph.addNode(note, new Point2D.Double(40, 300)));

        // The three tools of relationships, one per usual pair of cardinalities
        List<IEdge> offered = graph.getEdgePrototypes(customer, order);
        assertEquals(3, offered.size());
        assertTrue(offered.stream().allMatch(e -> e instanceof RelationshipEdge));
        // A table to itself too
        assertEquals(3, graph.getEdgePrototypes(customer, customer).size());
        // A note only takes the generic links
        assertTrue(graph.getEdgePrototypes(customer, note).stream().allMatch(e -> e instanceof GenericEdge));
        assertFalse(graph.canStartEdge(new RelationshipEdge(), note));
        assertTrue(graph.isEdgeAllowed(new RelationshipEdge(), customer, order));
        assertFalse(graph.isEdgeAllowed(new RelationshipEdge(), customer, note));
    }

    @Test
    void shouldSaveAndReloadTheCardinalitiesAndTheColumns() throws Exception
    {
        DataDiagramGraph graph = new DataDiagramGraph();
        EntityNode customer = addEntity(graph, "customer", 40, 40);
        customer.setColumns(columns(column("c1", "id", "INTEGER", true), column("c2", "name; full | display", "VARCHAR(80)", false)));
        EntityNode order = addEntity(graph, "order", 300, 40);
        RelationshipEdge edge = new RelationshipEdge();
        edge.setStartCardinality(Cardinality.ZERO_OR_ONE);
        edge.setEndCardinality(Cardinality.ONE_OR_MANY);
        assertTrue(graph.connect(edge, customer, customer.getLocationOnGraph(), order, order.getLocationOnGraph()));

        XHTMLPersistenceService persistenceService = new XHTMLPersistenceService(false);
        BeanInjector.getInjector().inject(persistenceService);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        persistenceService.write(graph, out);
        String html = out.toString(StandardCharsets.UTF_8);
        IGraph reloaded = persistenceService.read(new ByteArrayInputStream(out.toByteArray()));

        RelationshipEdge reloadedEdge = (RelationshipEdge) reloaded.getAllEdges().iterator().next();
        assertEquals(Cardinality.ZERO_OR_ONE, reloadedEdge.getStartCardinality());
        assertEquals(Cardinality.ONE_OR_MANY, reloadedEdge.getEndCardinality());
        EntityNode reloadedCustomer = (EntityNode) reloadedEdge.getStartNode();
        assertEquals("customer", reloadedCustomer.getName().getPlainText());
        // Every field of the columns, separators in a name included
        assertEquals(customer.getColumns(), reloadedCustomer.getColumns());

        // The type of the file is the root element of its content: the name may be anything ending with ".violet.html"
        Matcher matcher = Pattern.compile("<!\\[CDATA\\[\\s*(?:<\\?xml[^>]*\\?>\\s*)?<([A-Za-z_][\\w.\\-]*)").matcher(html);
        assertTrue(matcher.find());
        PluginRegistry registry = new PluginRegistry();
        DataDiagramPlugin plugin = new DataDiagramPlugin();
        registry.register(new FreeDiagramPlugin());
        registry.register(plugin);
        assertSame(plugin, registry.findDiagramPlugin(matcher.group(1)));
        assertNull(registry.findDiagramPlugin("unknownDiagramGraph"));
    }

    @Test
    void shouldDrawACrowFootAtAManyEndAndBarsAtAOneEnd()
    {
        DataDiagramGraph graph = new DataDiagramGraph();
        EntityNode customer = addEntity(graph, "customer", 40, 40);
        EntityNode order = addEntity(graph, "order", 400, 40);
        RelationshipEdge edge = new RelationshipEdge();
        edge.setStartCardinality(Cardinality.ONE);
        edge.setEndCardinality(Cardinality.ZERO_OR_MANY);
        assertTrue(graph.connect(edge, customer, customer.getLocationOnGraph(), order, order.getLocationOnGraph()));
        List<Point2D> points = edge.getPoints();
        Point2D start = points.get(0);
        Point2D end = points.get(points.size() - 1);
        // A horizontal line, from the right side of the customer to the left side of the order
        assertEquals(start.getY(), end.getY(), 0.5);
        assertTrue(start.getX() < end.getX());

        BufferedImage image = new BufferedImage(600, 300, BufferedImage.TYPE_INT_RGB);
        Graphics2D g2 = image.createGraphics();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);
        g2.setColor(Color.WHITE);
        g2.fillRect(0, 0, 600, 300);
        edge.draw(g2);
        g2.dispose();

        int y = (int) Math.round(start.getY());
        // Many: the branches of the crow's foot spread where the line touches the order
        int endX = (int) Math.round(end.getX());
        assertTrue(isDark(image, endX - 1, y - 6) || isDark(image, endX - 2, y - 6), "upper branch");
        assertTrue(isDark(image, endX - 1, y + 6) || isDark(image, endX - 2, y + 6), "lower branch");
        // One: no branch at the customer, but a bar across the line 8 px from it
        int startX = (int) Math.round(start.getX());
        assertFalse(isDark(image, startX + 1, y - 6), "no branch at the one end");
        assertTrue(isDark(image, startX + 8, y - 5), "bar at the one end");
        // The marks are part of the edge
        assertTrue(edge.getBounds().getMinY() <= y - 7);
    }

    @Test
    void shouldAttachARelationshipToAColumnAndFollowIt()
    {
        DataDiagramGraph graph = new DataDiagramGraph();
        EntityNode customer = addEntity(graph, "customer", 40, 40);
        customer.setColumns(columns(column("c1", "id", "INTEGER", true), column("c2", "name", "VARCHAR(80)", false)));
        EntityNode order = addEntity(graph, "order", 400, 40);
        order.setColumns(columns(column("o1", "id", "INTEGER", true), column("o2", "date", "DATE", false),
                column("o3", "customer_id", "INTEGER", false)));
        // Two pins per column, on the grid
        assertEquals(6, order.getConnectionPins().size());
        assertEquals(0, order.getConnectionPins().get(4).getY() % 10, 0.001);

        // Dropped on the row of customer.id and on the row of order.customer_id
        RelationshipEdge edge = new RelationshipEdge();
        assertTrue(graph.connect(edge, customer, rowPoint(customer, 0), order, rowPoint(order, 2)));
        assertEquals("id", customer.getLinkedColumn(edge).name());
        assertEquals("customer_id", order.getLinkedColumn(edge).name());
        // It leaves the right side of the customer, reaches the left side of the order
        assertEquals(customer.getConnectionPins().get(1), edge.getStartLocationOnGraph());
        assertEquals(order.getConnectionPins().get(4), edge.getEndLocationOnGraph());
        // A column a relationship from a primary key ends on is a foreign key
        assertTrue(order.isForeignKey(2));
        assertFalse(order.isForeignKey(1));
        assertFalse(customer.isForeignKey(0));

        // Reordered in the dialog: the relationship follows its column
        List<EntityColumn> reordered = new ArrayList<EntityColumn>(order.getColumns().list());
        reordered.add(1, reordered.remove(2));
        order.setColumns(new EntityColumns(reordered));
        assertEquals("customer_id", order.getLinkedColumn(edge).name());
        assertEquals(order.getConnectionPins().get(2), order.getConnectionPoint(edge));
        // Its column removed: it goes to the first column, nothing breaks
        reordered.remove(1);
        order.setColumns(new EntityColumns(reordered));
        assertEquals(0, order.getLinkedColumnIndex(edge));
    }

    @Test
    void shouldEditTheColumnsInATableOfTheDialog()
    {
        EntityColumnsEditor editor = new EntityColumnsEditor();
        editor.setValue(columns(column("c1", "id", "INTEGER", true)));
        List<EntityColumns> values = new ArrayList<EntityColumns>();
        editor.addPropertyChangeListener(e -> values.add((EntityColumns) editor.getValue()));
        Component panel = editor.getCustomEditor();
        JTable table = find(panel, JTable.class);
        assertEquals(1, table.getRowCount());
        // A cell edited: a new value, the other fields kept
        table.setValueAt("customer_id", 0, 1);
        assertEquals("customer_id", values.get(values.size() - 1).list().get(0).name());
        assertTrue(values.get(values.size() - 1).list().get(0).primaryKey());
        // The add button: a new column with its own identifier
        JButton add = findLabeledButton(panel);
        add.doClick();
        EntityColumns last = values.get(values.size() - 1);
        assertEquals(2, last.list().size());
        assertFalse(last.list().get(0).id().equals(last.list().get(1).id()));
    }

    /**
     * @return the first button with a text (the scroll bars have buttons too): "Add"
     */
    private JButton findLabeledButton(Component component)
    {
        if (component instanceof JButton && !((JButton) component).getText().isEmpty())
        {
            return (JButton) component;
        }
        if (component instanceof Container)
        {
            for (Component aChild : ((Container) component).getComponents())
            {
                JButton found = findLabeledButton(aChild);
                if (found != null)
                {
                    return found;
                }
            }
        }
        return null;
    }

    private <T> T find(Component component, Class<T> type)
    {
        if (type.isInstance(component))
        {
            return type.cast(component);
        }
        if (component instanceof Container)
        {
            for (Component aChild : ((Container) component).getComponents())
            {
                T found = find(aChild, type);
                if (found != null)
                {
                    return found;
                }
            }
        }
        return null;
    }

    @Test
    void shouldGiveTheManyTableAForeignKeyToTheKeyOfTheOtherOne()
    {
        DataDiagramGraph graph = new DataDiagramGraph();
        EntityNode customer = addEntity(graph, "customer", 40, 40);
        customer.setColumns(columns(column("c1", "id", "INTEGER", true), column("c2", "name", "VARCHAR(80)", false)));
        EntityNode order = addEntity(graph, "Order", 400, 40);
        order.setColumns(columns(column("o1", "id", "BIGINT", true), column("o2", "date", "DATE", false)));
        EditorPart editorPart = new EditorPart(graph);
        UndoRedoCompoundBehavior undo = new UndoRedoCompoundBehavior(editorPart);

        // One to many, dropped on the header of the order: a new column customer_id, after the keys, of the type of the key
        RelationshipEdge edge = new RelationshipEdge();
        undo.beforeAddingEdgeAtPoints(edge, null, null);
        assertTrue(graph.connect(edge, customer, headerPoint(customer), order, headerPoint(order)));
        graph.completeNewEdge(edge);
        undo.afterAddingEdgeAtPoints(edge, null, null);
        List<EntityColumn> columns = order.getColumns().list();
        assertEquals(3, columns.size());
        EntityColumn foreignKey = columns.get(1);
        assertEquals("customer_id", foreignKey.name());
        assertEquals("INTEGER", foreignKey.type());
        assertTrue(foreignKey.foreignKey());
        assertTrue(foreignKey.notNull());
        assertFalse(foreignKey.unique());
        assertEquals("id", customer.getLinkedColumn(edge).name());
        assertEquals("customer_id", order.getLinkedColumn(edge).name());

        // One undo step: the relationship and the column go
        undo.undo();
        assertTrue(graph.getAllEdges().isEmpty());
        assertEquals(2, order.getColumns().list().size());
        undo.redo();
        assertEquals(1, graph.getAllEdges().size());
        assertEquals("customer_id", order.getColumns().list().get(1).name());
    }

    @Test
    void shouldUseTheColumnARelationshipIsDroppedOnAsForeignKey()
    {
        DataDiagramGraph graph = new DataDiagramGraph();
        EntityNode person = addEntity(graph, "person", 40, 40);
        EntityNode badge = addEntity(graph, "badge", 400, 40);
        badge.setColumns(columns(column("b1", "number", "VARCHAR(20)", true), column("b2", "owner", "", false)));
        // One to one, dropped on the row "owner"; the person has no key: one is created
        RelationshipEdge edge = new RelationshipEdge();
        edge.setEndCardinality(Cardinality.ZERO_OR_ONE);
        assertTrue(graph.connect(edge, person, headerPoint(person), badge, rowPoint(badge, 1)));
        graph.completeNewEdge(edge);
        assertEquals("id", person.getColumns().list().get(0).name());
        assertTrue(person.getColumns().list().get(0).primaryKey());
        EntityColumn owner = badge.getColumns().list().get(1);
        assertEquals("owner", owner.name());
        assertEquals(2, badge.getColumns().list().size());
        assertTrue(owner.foreignKey());
        assertTrue(owner.unique());
        assertEquals("INTEGER", owner.type());
    }

    @Test
    void shouldReplaceAManyToManyRelationshipByAJunctionTable()
    {
        DataDiagramGraph graph = new DataDiagramGraph();
        EntityNode student = addEntity(graph, "student", 40, 40);
        student.setColumns(columns(column("s1", "id", "INTEGER", true)));
        EntityNode course = addEntity(graph, "course", 400, 40);
        course.setColumns(columns(column("c1", "code", "CHAR(6)", true)));
        RelationshipEdge edge = new RelationshipEdge();
        edge.setStartCardinality(Cardinality.ZERO_OR_MANY);
        assertTrue(graph.connect(edge, student, headerPoint(student), course, headerPoint(course)));
        graph.completeNewEdge(edge);

        EntityNode junction = (EntityNode) graph.getAllNodes().stream()
                .filter(n -> n instanceof EntityNode && "student_course".equals(((EntityNode) n).getName().getPlainText())).findFirst()
                .orElseThrow();
        List<EntityColumn> keys = junction.getColumns().list();
        assertEquals(List.of("student_id", "course_code"), keys.stream().map(EntityColumn::name).toList());
        assertTrue(keys.stream().allMatch(c -> c.primaryKey() && c.foreignKey() && c.notNull()));
        assertEquals("CHAR(6)", keys.get(1).type());
        // Two one to many relationships, from each table to the junction table
        assertEquals(2, graph.getAllEdges().size());
        for (IEdge anEdge : graph.getAllEdges())
        {
            assertSame(junction, anEdge.getEndNode());
            assertEquals(Cardinality.ONE, ((RelationshipEdge) anEdge).getStartCardinality());
            assertEquals(Cardinality.ZERO_OR_MANY, ((RelationshipEdge) anEdge).getEndCardinality());
        }

        // Drawn again: the junction table is reused, nothing added
        RelationshipEdge again = new RelationshipEdge();
        again.setStartCardinality(Cardinality.ONE_OR_MANY);
        assertTrue(graph.connect(again, course, headerPoint(course), student, headerPoint(student)));
        graph.completeNewEdge(again);
        assertEquals(3, graph.getAllNodes().stream().filter(n -> n instanceof EntityNode).count());
        assertEquals(2, graph.getAllEdges().size());
        assertEquals(2, junction.getColumns().list().size());
    }

    private Point2D headerPoint(EntityNode entity)
    {
        return new Point2D.Double(entity.getBounds().getWidth() / 2, 15);
    }

    private Point2D rowPoint(EntityNode entity, int row)
    {
        // The middle of a row, relative to the table (header 30 px, rows 20 px)
        return new Point2D.Double(entity.getBounds().getWidth() / 2, 30 + row * 20 + 10);
    }

    private EntityColumn column(String id, String name, String type, boolean isPrimaryKey)
    {
        return new EntityColumn(id, name, type, isPrimaryKey, false, isPrimaryKey, false);
    }

    private EntityColumns columns(EntityColumn... columns)
    {
        return new EntityColumns(List.of(columns));
    }

    private boolean isDark(BufferedImage image, int x, int y)
    {
        Color color = new Color(image.getRGB(x, y));
        return color.getRed() + color.getGreen() + color.getBlue() < 600;
    }

    private EntityNode addEntity(DataDiagramGraph graph, String name, double x, double y)
    {
        EntityNode entity = new EntityNode();
        entity.getName().setText(name);
        assertTrue(graph.addNode(entity, new Point2D.Double(x, y)));
        return entity;
    }

}
