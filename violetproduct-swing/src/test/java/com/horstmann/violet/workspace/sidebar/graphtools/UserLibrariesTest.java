/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.workspace.sidebar.graphtools;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.Graphics2D;
import java.awt.geom.Point2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import com.horstmann.violet.application.OnEventDispatchThread;
import com.horstmann.violet.framework.file.GraphFile;
import com.horstmann.violet.framework.file.chooser.IFileChooserService;
import com.horstmann.violet.framework.file.chooser.JFileChooserService;
import com.horstmann.violet.framework.file.persistence.IFilePersistenceService;
import com.horstmann.violet.framework.file.persistence.XHTMLPersistenceService;
import com.horstmann.violet.framework.injection.bean.ManiocFramework.BeanFactory;
import com.horstmann.violet.framework.injection.bean.ManiocFramework.BeanInjector;
import com.horstmann.violet.framework.shape.library.common.UserLibraries;
import com.horstmann.violet.framework.shape.library.common.UserLibraries.UserLibrary;
import com.horstmann.violet.framework.shape.IShape;
import com.horstmann.violet.framework.theme.FlatLightTheme;
import com.horstmann.violet.framework.theme.ITheme;
import com.horstmann.violet.framework.theme.ThemeManager;
import com.horstmann.violet.framework.userpreferences.DefaultUserPreferencesDao;
import com.horstmann.violet.framework.userpreferences.IUserPreferencesDao;
import com.horstmann.violet.product.diagram.abstracts.IGraph;
import com.horstmann.violet.product.diagram.abstracts.node.INode;
import com.horstmann.violet.product.diagram.classes.ClassDiagramGraph;
import com.horstmann.violet.product.diagram.common.ShapeNode;
import com.horstmann.violet.workspace.Workspace;
import com.horstmann.violet.workspace.sidebar.SideBar;
import com.horstmann.violet.workspace.sidebar.colortools.ColorChoice;

/**
 * The libraries imported by the user: kept in their folder, offered in a section of the side bar of every diagram (a few
 * tiles, the whole library in a dialog, the search of the side bar), their shapes drawn in their own colors or in the colors
 * chosen, and kept by the diagram that uses them
 */
@ExtendWith(OnEventDispatchThread.class)
class UserLibrariesTest
{
    private static final int SHAPE_COUNT = 15;

    private File directory;

    @BeforeAll
    static void registerBeans()
    {
        final ITheme theme = new FlatLightTheme();
        new ThemeManager()
        {
            @Override
            public ITheme getTheme()
            {
                return theme;
            }
        };
        if (BeanFactory.getFactory().contains(IFileChooserService.class))
        {
            return;
        }
        BeanFactory.getFactory().register(IUserPreferencesDao.class, new DefaultUserPreferencesDao());
        BeanFactory.getFactory().register(IFileChooserService.class, new JFileChooserService());
        BeanFactory.getFactory().register(IFilePersistenceService.class, new XHTMLPersistenceService());
    }

    @BeforeEach
    void useAFolderOfTheirOwn() throws IOException
    {
        this.directory = Files.createTempDirectory("violet-libraries").toFile();
        UserLibraries.getInstance().setStorageDirectory(this.directory);
    }

    @AfterEach
    void forgetThem()
    {
        UserLibraries.getInstance().setStorageDirectory(null);
        UserLibraries.getInstance().setShownInTools(true);
    }

    /**
     * @return a library of shapes like the importer writes: blue squares (dark lines) named Router 1, Router 2..., then Switch
     */
    static String createLibrary(String name)
    {
        StringBuilder text = new StringBuilder("library: " + name + "\nlibrary_en: " + name + "\nvector: yes\n");
        for (int i = 1; i <= SHAPE_COUNT; i++)
        {
            text.append("\n=== ").append(i < SHAPE_COUNT ? "Router " + i : "Switch").append(" ===\n");
            text.append("size: 60 x 60\ntext: below\n");
            text.append("figure fill=#3366cc line=#102040 weight=1 dash=no : M 0 0 L 1 0 L 1 1 L 0 1 Z\n");
        }
        return text.toString();
    }

    @Test
    void shouldKeepTheLibrariesInTheirFolder() throws IOException
    {
        UserLibrary library = UserLibraries.getInstance().add("Network", createLibrary("Network"));
        File file = new File(this.directory, library.getFileName());
        assertTrue(file.isFile());
        // Read again from the folder, as at the next start
        UserLibraries.getInstance().setStorageDirectory(this.directory);
        List<UserLibrary> libraries = UserLibraries.getInstance().getLibraries();
        assertEquals(1, libraries.size());
        assertEquals("Network", libraries.get(0).getName());
        assertEquals(SHAPE_COUNT, libraries.get(0).getShapes().size());
        // Imported again: replaced, not doubled
        UserLibraries.getInstance().add("Network", createLibrary("Network"));
        assertEquals(1, UserLibraries.getInstance().getLibraries().size());
        UserLibraries.getInstance().remove(UserLibraries.getInstance().findLibrary("Network"));
        assertFalse(file.exists());
        assertFalse(UserLibraries.getInstance().hasLibraries());
    }

    @Test
    void shouldRenameALibraryInItsFileAndKeepItsShapesUsedLast() throws IOException
    {
        UserLibrary library = UserLibraries.getInstance().add("Network", createLibrary("Network"));
        library.markUsed(library.getShapes().get(SHAPE_COUNT - 1));
        UserLibraries.getInstance().add("Office", createLibrary("Office"));

        UserLibrary renamed = UserLibraries.getInstance().rename(library, "Routers & switches");

        assertEquals("Routers & switches", renamed.getName());
        assertEquals(library.getFileName(), renamed.getFileName());
        assertEquals("Switch", renamed.getRecentShapes().get(0).getName());
        assertEquals(SHAPE_COUNT, renamed.getShapes().size());
        // Another name taken is refused
        assertThrows(IllegalArgumentException.class, () -> UserLibraries.getInstance().rename(renamed, "Office"));
        // Read again from the folder, as at the next start
        UserLibraries.getInstance().setStorageDirectory(this.directory);
        assertNotNull(UserLibraries.getInstance().findLibrary("Routers & switches"));
        assertNull(UserLibraries.getInstance().findLibrary("Network"));
        assertEquals(2, UserLibraries.getInstance().getLibraries().size());
    }

    @Test
    void shouldHideTheWholeSectionAndTheRailButtonWhenNotShownInTools() throws IOException
    {
        Workspace workspace = new Workspace(new GraphFile(ClassDiagramGraph.class));
        GraphToolsBar toolsBar = (GraphToolsBar) ((SideBar) workspace.getSideBar()).getGraphToolsBar();
        UserLibraryPanel panel = toolsBar.getUserLibraryPanel();
        UserLibraries.getInstance().add("Network", createLibrary("Network"));
        assertTrue(panel.isShownInTools());

        // Library > Show in tools unchecked: hidden, libraries kept
        UserLibraries.getInstance().setShownInTools(false);
        assertFalse(panel.isShownInTools());
        assertTrue(panel.hasLibraries());

        UserLibraries.getInstance().setShownInTools(true);
        assertTrue(panel.isShownInTools());
    }

    @Test
    void shouldOfferAFewTilesThenAllTheShapesOfTheLibraryInTheSideBar() throws IOException
    {
        Workspace workspace = new Workspace(new GraphFile(ClassDiagramGraph.class));
        GraphToolsBar toolsBar = (GraphToolsBar) ((SideBar) workspace.getSideBar()).getGraphToolsBar();
        UserLibraryPanel panel = toolsBar.getUserLibraryPanel();
        assertFalse(panel.hasLibraries());

        UserLibraries.getInstance().add("Network", createLibrary("Network"));

        assertTrue(panel.hasLibraries());
        assertEquals("Network", panel.getChosenLibrary().getName());
        assertEquals(12, countTiles(panel.getTilesPanel()));
        assertTrue(panel.getBrowseButton().isVisible());

        // The link shows all the shapes as tiles, in the side bar, then a few of them again
        panel.getBrowseButton().doClick();
        assertTrue(panel.isExpanded());
        assertEquals(SHAPE_COUNT, countTiles(panel.getTilesPanel()));
        panel.getBrowseButton().doClick();
        assertFalse(panel.isExpanded());
        assertEquals(12, countTiles(panel.getTilesPanel()));

        // The dialog searches all the shapes
        UserLibraryDialog dialog = new UserLibraryDialog(panel, "");
        assertEquals(SHAPE_COUNT, dialog.getItems().size());
        dialog.getSearchField().setText("swi");
        assertEquals(1, dialog.getItems().size());
        assertEquals("Switch", dialog.getItems().get(0).shape().getName());
    }

    @Test
    void shouldOpenTheDialogOnAllTheLibrariesAndDragAShapeTowardTheDiagram() throws IOException
    {
        Workspace workspace = new Workspace(new GraphFile(ClassDiagramGraph.class));
        workspace.getEditorPart(); // first: its behaviors then listen to the tool bar of the side bar it creates
        GraphToolsBar toolsBar = (GraphToolsBar) ((SideBar) workspace.getSideBar()).getGraphToolsBar();
        UserLibraryPanel panel = toolsBar.getUserLibraryPanel();
        UserLibraries.getInstance().add("Network", createLibrary("Network"));
        UserLibraries.getInstance().add("Other", createLibrary("Other"));
        assertTrue(panel.getChosenLibrary() != null);

        // All the libraries, whatever the one the side bar shows
        UserLibraryDialog dialog = new UserLibraryDialog(panel, "");
        assertEquals(2 * SHAPE_COUNT, dialog.getItems().size());

        javax.swing.JList<UserLibraryDialog.Item> list = dialog.getList();
        list.setSize(600, 400);
        list.doLayout();
        java.awt.Rectangle cell = list.getCellBounds(0, 0);
        int x = (int) cell.getCenterX();
        int y = (int) cell.getCenterY();
        int nodeCount = workspace.getEditorPart().getGraph().getAllNodes().size();
        // The list's own UI asks the toolkit for the shortcut key on a press, which a headless one refuses: selected beforehand
        for (java.awt.event.MouseListener aListener : list.getMouseListeners())
        {
            if (aListener.getClass().getName().startsWith("javax.swing.plaf"))
            {
                list.removeMouseListener(aListener);
            }
        }
        list.setSelectedIndex(0);
        list.dispatchEvent(mouse(list, java.awt.event.MouseEvent.MOUSE_PRESSED, x, y));
        list.dispatchEvent(mouse(list, java.awt.event.MouseEvent.MOUSE_DRAGGED, x + 2, y));
        assertFalse(dialog.isDraggingShape(), "a press that barely moves is still a click");
        list.dispatchEvent(mouse(list, java.awt.event.MouseEvent.MOUSE_DRAGGED, x + 40, y + 30));

        // The shape follows the mouse as when dragged from a tile of the side bar: its tool selected, its node on the graph
        assertTrue(dialog.isDraggingShape());
        UserLibraryDialog.Item dragged = dialog.getItems().get(0);
        assertSame(panel.getTool(dragged.library(), dragged.shape()), toolsBar.getSelectedTool());
        assertEquals(nodeCount + 1, workspace.getEditorPart().getGraph().getAllNodes().size());
        assertEquals(0, list.getSelectedIndex(), "the drag doesn't select the cells under the mouse");

        list.dispatchEvent(mouse(list, java.awt.event.MouseEvent.MOUSE_RELEASED, x + 40, y + 30));
        assertFalse(dialog.isDraggingShape());
    }

    private static java.awt.event.MouseEvent mouse(Component source, int id, int x, int y)
    {
        int modifiers = id == java.awt.event.MouseEvent.MOUSE_RELEASED ? 0 : java.awt.event.InputEvent.BUTTON1_DOWN_MASK;
        return new java.awt.event.MouseEvent(source, id, System.currentTimeMillis(), modifiers, x, y, 1, false,
                java.awt.event.MouseEvent.BUTTON1);
    }

    @Test
    void shouldFindTheImportedShapesWithTheSearchOfTheSideBar() throws IOException
    {
        Workspace workspace = new Workspace(new GraphFile(ClassDiagramGraph.class));
        UserLibraryPanel panel = ((GraphToolsBar) ((SideBar) workspace.getSideBar()).getGraphToolsBar()).getUserLibraryPanel();
        UserLibraries.getInstance().add("Network", createLibrary("Network"));

        assertEquals(SHAPE_COUNT - 1, panel.setSearchText("router"));
        assertEquals(12, countTiles(panel.getTilesPanel()));
        assertEquals(1, panel.setSearchText("SWITCH"));
        assertEquals(0, panel.setSearchText("firewall"));
        assertEquals(0, panel.getFoundCount());
        panel.setSearchText("");
        assertEquals(12, countTiles(panel.getTilesPanel()));
    }

    @Test
    void shouldDrawTheShapesInTheirOwnColorsUntilAColorIsChosen() throws IOException
    {
        UserLibrary library = UserLibraries.getInstance().add("Network", createLibrary("Network"));
        ShapeNode node = (ShapeNode) library.getPrototype(library.getShapes().get(0)).clone();
        assertEquals(new Color(0x3366cc), centerColor(node));

        ColorChoice red = ColorChoice.PALETTE.stream().filter(aChoice -> !aChoice.equals(ColorChoice.DEFAULT)).findFirst().get();
        node.setBackgroundColor(red.getBackgroundColor());
        node.setBorderColor(red.getBorderColor());
        node.setTextColor(red.getBorderColor());
        Color tinted = centerColor(node);
        assertFalse(tinted.equals(new Color(0x3366cc)));
        // Between the background and the border chosen, after the lightness of the original fill
        assertTrue(tinted.getRed() <= Math.max(red.getBackgroundColor().getRed(), red.getBorderColor().getRed()));
    }

    @Test
    void shouldKeepTheShapeInTheDiagramWithoutItsLibrary() throws IOException
    {
        UserLibrary library = UserLibraries.getInstance().add("Network", createLibrary("Network"));
        IGraph graph = new ClassDiagramGraph();
        ShapeNode node = (ShapeNode) library.getPrototype(library.getShapes().get(2)).clone();
        assertTrue(graph.addNode(node, new Point2D.Double(100, 100)));
        XHTMLPersistenceService persistence = new XHTMLPersistenceService();
        BeanInjector.getInjector().inject(persistence);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        persistence.write(graph, out);
        UserLibraries.getInstance().remove(library);

        IGraph reloaded = persistence.read(new ByteArrayInputStream(out.toByteArray()));
        ShapeNode reloadedNode = null;
        for (INode aNode : reloaded.getAllNodes())
        {
            if (aNode instanceof ShapeNode)
            {
                reloadedNode = (ShapeNode) aNode;
            }
        }
        assertNotNull(reloadedNode);
        IShape shape = reloadedNode.getLibraryShape();
        assertTrue(shape instanceof com.horstmann.violet.framework.shape.library.vector.VectorShape);
        assertEquals("Router 3", shape.getName());
        assertEquals(new Color(0x3366cc), centerColor(reloadedNode));
    }

    private static Color centerColor(ShapeNode node)
    {
        BufferedImage image = new BufferedImage(200, 200, BufferedImage.TYPE_INT_RGB);
        Graphics2D g2 = image.createGraphics();
        g2.setColor(Color.WHITE);
        g2.fillRect(0, 0, 200, 200);
        g2.translate(-node.getLocationOnGraph().getX() + 20, -node.getLocationOnGraph().getY() + 20);
        node.draw(g2);
        g2.dispose();
        return new Color(image.getRGB(50, 50));
    }

    private static int countTiles(Container container)
    {
        int count = 0;
        for (Component aChild : container.getComponents())
        {
            if (aChild instanceof GraphToolsBarButton && aChild.isVisible())
            {
                count++;
            }
            else if (aChild instanceof Container)
            {
                count += countTiles((Container) aChild);
            }
        }
        return count;
    }

    @Test
    void shouldMakeAnImportedShapeAContainerWithItsOwnLineStyle() throws IOException
    {
        UserLibrary library = UserLibraries.getInstance().add("Network", createLibrary("Network"));
        IGraph graph = new ClassDiagramGraph();
        ShapeNode frame = (ShapeNode) library.getPrototype(library.getShapes().get(0)).clone();
        frame.setPreferredSize(new java.awt.geom.Rectangle2D.Double(0, 0, 300, 200));
        assertTrue(graph.addNode(frame, new Point2D.Double(100, 100)));
        assertTrue(frame.isPropertyShown("container"));
        assertTrue(frame.isPropertyShown("lineStyle"));
        assertFalse(frame.getContainer());
        assertTrue(frame.getContainedNodes().isEmpty());

        frame.setContainer(Boolean.TRUE);
        // A class dropped upon a container goes on the graph, the container carrying it
        com.horstmann.violet.product.diagram.classes.nodes.ClassNode inside = new com.horstmann.violet.product.diagram.classes.nodes.ClassNode();
        assertTrue(graph.addNode(inside, new Point2D.Double(150, 150)));
        frame.setLineStyle(com.horstmann.violet.product.diagram.abstracts.property.LineStyle.DOTTED);
        assertTrue(frame.isContaining());
        assertEquals(List.of(inside), frame.getContainedNodes());
        // Found last, like a grouping area: a click in it selects what it carries
        assertSame(inside, graph.findNode(new Point2D.Double(160, 160)));

        XHTMLPersistenceService persistence = new XHTMLPersistenceService();
        BeanInjector.getInjector().inject(persistence);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        persistence.write(graph, out);
        IGraph reloaded = persistence.read(new ByteArrayInputStream(out.toByteArray()));
        ShapeNode reloadedFrame = null;
        for (INode aNode : reloaded.getAllNodes())
        {
            if (aNode instanceof ShapeNode)
            {
                reloadedFrame = (ShapeNode) aNode;
            }
        }
        assertTrue(reloadedFrame.isContaining());
        assertEquals(com.horstmann.violet.product.diagram.abstracts.property.LineStyle.DOTTED, reloadedFrame.getLineStyle());
    }

    @Test
    void shouldLeaveTheRoleOfTheBuiltInShapesAlone()
    {
        IShape builtIn = com.horstmann.violet.framework.shape.library.ascii.AsciiLibraryImporter
                .load(com.horstmann.violet.framework.shape.ShapeToolFactory.class.getResource("/shapes/base.ascii-shapes.txt")).get(0)
                .getShapes().get(0);
        ShapeNode node = ShapeNode.createPrototype(builtIn);
        assertFalse(node.isPropertyShown("container"));
        assertFalse(node.isPropertyShown("lineStyle"));
    }
}
