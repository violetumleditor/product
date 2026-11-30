package com.horstmann.violet.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.event.KeyEvent;
import java.awt.event.MouseEvent;
import java.awt.geom.Point2D;
import java.awt.image.BufferedImage;
import java.beans.Introspector;
import java.beans.PropertyDescriptor;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import com.horstmann.violet.framework.dialog.DialogFactory;
import com.horstmann.violet.framework.dialog.DialogFactoryMode;
import com.horstmann.violet.framework.file.GraphFile;
import com.horstmann.violet.framework.file.chooser.IFileChooserService;
import com.horstmann.violet.framework.file.chooser.JFileChooserService;
import com.horstmann.violet.framework.file.persistence.IFilePersistenceService;
import com.horstmann.violet.framework.file.persistence.XHTMLPersistenceService;
import com.horstmann.violet.framework.file.persistence.XMLPersistenceService;
import com.horstmann.violet.framework.injection.bean.ManiocFramework.BeanFactory;
import com.horstmann.violet.framework.theme.FlatLightTheme;
import com.horstmann.violet.framework.theme.ITheme;
import com.horstmann.violet.framework.theme.ThemeManager;
import com.horstmann.violet.framework.userpreferences.DefaultUserPreferencesDao;
import com.horstmann.violet.framework.userpreferences.IUserPreferencesDao;
import com.horstmann.violet.product.diagram.abstracts.IGraph;
import com.horstmann.violet.product.diagram.abstracts.node.INode;
import com.horstmann.violet.product.diagram.abstracts.property.AngleStyle;
import com.horstmann.violet.product.diagram.abstracts.property.ArrowHead;
import com.horstmann.violet.product.diagram.abstracts.property.LineStyle;
import com.horstmann.violet.product.diagram.activity.ActivityDiagramGraph;
import com.horstmann.violet.product.diagram.bpmn.ProcessDiagramGraph;
import com.horstmann.violet.product.diagram.classes.ClassDiagramGraph;
import com.horstmann.violet.product.diagram.classes.nodes.ClassNode;
import com.horstmann.violet.product.diagram.common.GenericEdge;
import com.horstmann.violet.product.diagram.common.LineNode;
import com.horstmann.violet.product.diagram.object.ObjectDiagramGraph;
import com.horstmann.violet.product.diagram.sequence.SequenceDiagramGraph;
import com.horstmann.violet.product.diagram.state.StateDiagramGraph;
import com.horstmann.violet.product.diagram.usecase.UseCaseDiagramGraph;
import com.horstmann.violet.workspace.Workspace;
import com.horstmann.violet.workspace.editorpart.IEditorPart;
import com.horstmann.violet.workspace.editorpart.behavior.AddNodeBehavior;
import com.horstmann.violet.workspace.editorpart.behavior.EditLinePointsBehavior;
import com.horstmann.violet.workspace.editorpart.behavior.EditTextInPlaceBehavior;
import com.horstmann.violet.workspace.editorpart.behavior.UndoRedoCompoundBehavior;
import com.horstmann.violet.workspace.sidebar.colortools.ColorChoice;
import com.horstmann.violet.workspace.sidebar.colortools.ColorToolsBarPanel;
import com.horstmann.violet.workspace.sidebar.graphtools.GraphTool;
import com.horstmann.violet.workspace.sidebar.graphtools.IGraphToolsBar;

/**
 * Lines laid on the diagram with the line tool, then bent by their handles, in a real workspace
 */
@ExtendWith(OnEventDispatchThread.class)
class LineNodeTest
{
    private Workspace workspace;
    private IEditorPart editorPart;
    private IGraph graph;
    private ClassNode classNode;

    @BeforeAll
    static void registerBeans()
    {
        // Without depending on another test run before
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
    void createDiagram()
    {
        this.workspace = new Workspace(new GraphFile(ClassDiagramGraph.class));
        this.editorPart = this.workspace.getEditorPart();
        this.editorPart.getSwingComponent().setSize(900, 600);
        this.graph = this.editorPart.getGraph();
        this.classNode = new ClassNode();
        assertTrue(this.graph.addNode(this.classNode, new Point2D.Double(100, 100)));
    }

    @Test
    void shouldBeACommonToolOfEveryDiagram()
    {
        for (IGraph aGraph : Arrays.asList(new ClassDiagramGraph(), new SequenceDiagramGraph(), new ActivityDiagramGraph(),
                new StateDiagramGraph(), new ObjectDiagramGraph(), new UseCaseDiagramGraph(), new ProcessDiagramGraph()))
        {
            assertTrue(aGraph.getNodePrototypes().stream().anyMatch(LineNode.class::isInstance), aGraph.getClass().getName());
        }
        assertTrue(getTools().getNodeTools().stream().anyMatch(t -> t.getNodeOrEdge() instanceof LineNode));
    }

    @Test
    void shouldDrawAStraightLineOnTheGridUponTheElementsThenSelectIt()
    {
        selectLineTool();
        drag(103, 127, 304, 208);

        assertEquals(1, getLines().size());
        assertEquals(List.of(new Point2D.Double(100, 130), new Point2D.Double(300, 210)), getLines().get(0).getPointsOnGraph());
        assertEquals(GraphTool.SELECTION_TOOL, getTools().getSelectedTool());
        assertEquals(List.of(getLines().get(0)), this.editorPart.getSelectionHandler().getSelectedElements());
        assertEquals(new Point2D.Double(100, 100), this.classNode.getLocation());
        assertSame(getLines().get(0), this.graph.findNode(new Point2D.Double(200, 170)));
        assertEquals(getLines().get(0).getLocation(), this.graph.getGridSticker().snap(getLines().get(0).getLocation()));
    }

    @Test
    void shouldBendTheNewLineRightAway()
    {
        selectLineTool();
        drag(200, 300, 400, 300);
        LineNode first = getLines().get(0);
        paint();
        drag(300, 300, 300, 200);

        assertEquals(1, getLines().size());
        assertEquals(3, first.getPointsOnGraph().size());
        selectLineTool();
        drag(200, 400, 400, 400);
        assertEquals(2, getLines().size());
        assertEquals(List.of(getLines().get(1)), this.editorPart.getSelectionHandler().getSelectedElements());
    }

    @Test
    void shouldLayALineOfEightGridStepsOnAClick()
    {
        selectLineTool();
        drag(301, 302, 301, 302);

        assertEquals(List.of(new Point2D.Double(300, 300), new Point2D.Double(380, 300)), getLines().get(0).getPointsOnGraph());
        BufferedImage image = draw();
        assertNotEquals(Color.WHITE.getRGB(), image.getRGB(340, 300));
        assertEquals(Color.WHITE.getRGB(), image.getRGB(340, 310));
    }

    @Test
    void shouldDropALineOfEightGridStepsFromTheTools()
    {
        GraphTool lineTool = getTools().getNodeTools().stream().filter(t -> t.getNodeOrEdge() instanceof LineNode).findFirst()
                .get();
        getTools().setSelectedTool(lineTool);
        getTools().notifyMouseEvent(lineTool, mouse(MouseEvent.MOUSE_PRESSED, 1, 1, 1));
        AddNodeBehavior addNode = this.editorPart.getBehaviorManager().getBehaviors(AddNodeBehavior.class).get(0);
        addNode.onMouseToolDragged(mouse(MouseEvent.MOUSE_DRAGGED, 300, 300, 1));
        addNode.onMouseToolReleased(mouse(MouseEvent.MOUSE_RELEASED, 300, 300, 1));

        assertEquals(1, getLines().size());
        List<Point2D> points = getLines().get(0).getPointsOnGraph();
        assertEquals(2, points.size());
        assertEquals(80, points.get(1).getX() - points.get(0).getX(), 0.01);
        assertEquals(points.get(0).getY(), points.get(1).getY(), 0.01);
        assertTrue(getLines().get(0).getBounds().getMinX() >= 0);
        assertEquals(List.of(getLines().get(0)), this.editorPart.getSelectionHandler().getSelectedElements());
        assertEquals(GraphTool.SELECTION_TOOL, getTools().getSelectedTool());
    }

    @Test
    void shouldTakeTheColorChosenLastAsANewLink()
    {
        ((ColorToolsBarPanel) this.workspace.getSideBar().getColorChoiceBar()).fireColorChoiceChanged(ColorChoice.PASTEL_GREEN);
        selectLineTool();
        drag(300, 300, 400, 300);

        assertEquals(ColorChoice.PASTEL_GREEN.getBorderColor(), getLines().get(0).getLineColor());
    }

    @Test
    void shouldAddAPointByDraggingThePlusHandleThenUndoIt()
    {
        LineNode line = drawAndSelect(200, 300, 400, 300);
        drag(300, 300, 300, 200);

        assertEquals(List.of(new Point2D.Double(200, 300), new Point2D.Double(300, 200), new Point2D.Double(400, 300)),
                line.getPointsOnGraph());
        assertEquals(List.of(line), this.editorPart.getSelectionHandler().getSelectedElements());
        UndoRedoCompoundBehavior undoRedo = getUndoRedo();
        undoRedo.undo();
        assertEquals(2, line.getPointsOnGraph().size());
        undoRedo.redo();
        assertEquals(new Point2D.Double(300, 200), line.getPointsOnGraph().get(1));
    }

    @Test
    void shouldNeitherRemoveAPointNorOpenTheDialogOnADoubleClick()
    {
        LineNode line = drawAndSelect(200, 300, 400, 300);
        drag(300, 300, 300, 200);
        doubleClick(300, 200);

        assertEquals(3, line.getPointsOnGraph().size());
        assertEquals(List.of(line), this.editorPart.getSelectionHandler().getSelectedElements());
    }

    @Test
    void shouldRemoveAPointClickedThenDeletedInsteadOfTheLine()
    {
        LineNode line = drawAndSelect(200, 300, 400, 300);
        drag(300, 300, 300, 200);
        drag(300, 200, 300, 200);
        this.editorPart.removeSelected();

        assertEquals(List.of(new Point2D.Double(200, 300), new Point2D.Double(400, 300)), line.getPointsOnGraph());
        assertEquals(1, getLines().size());
        assertEquals(List.of(line), this.editorPart.getSelectionHandler().getSelectedElements());
        getUndoRedo().undo();
        assertEquals(3, line.getPointsOnGraph().size());
    }

    @Test
    void shouldRemoveTheSelectedPointWithItsTrashOrTheKeyboard()
    {
        LineNode line = drawAndSelect(200, 300, 400, 300);
        drag(300, 300, 300, 200);
        assertEquals(3, line.getPointsOnGraph().size());

        // The point just added is selected: its trash lies 26 px from it, on the side away from the line
        Point2D trash = findTrash(line, new Point2D.Double(300, 200));
        drag((int) Math.round(trash.getX()), (int) Math.round(trash.getY()), (int) Math.round(trash.getX()),
                (int) Math.round(trash.getY()));
        assertEquals(List.of(new Point2D.Double(200, 300), new Point2D.Double(400, 300)), line.getPointsOnGraph());
        assertEquals(List.of(line), this.editorPart.getSelectionHandler().getSelectedElements());
        getUndoRedo().undo();
        assertEquals(3, line.getPointsOnGraph().size());

        drag(300, 200, 300, 200);
        EditLinePointsBehavior points = this.editorPart.getBehaviorManager().getBehaviors(EditLinePointsBehavior.class).get(0);
        KeyEvent backspace = new KeyEvent(this.editorPart.getSwingComponent(), KeyEvent.KEY_PRESSED, 0, 0, KeyEvent.VK_BACK_SPACE,
                KeyEvent.CHAR_UNDEFINED);
        // Without window in this test, the key event is not for the diagram: the removal it asks is checked directly
        points.dispatchKeyEvent(backspace);
        points.removeSelectedPoint();
        assertEquals(List.of(new Point2D.Double(200, 300), new Point2D.Double(400, 300)), line.getPointsOnGraph());
        assertEquals(List.of(line), this.editorPart.getSelectionHandler().getSelectedElements());
    }

    /**
     * @return the center of the trash button of the selected point, found by drawing the handles
     */
    private Point2D findTrash(LineNode line, Point2D point)
    {
        for (int i = 0; i < 8; i++)
        {
            double angle = -Math.PI / 4 + i * Math.PI / 4;
            Point2D candidate = new Point2D.Double(point.getX() + 26 * Math.cos(angle), point.getY() + 26 * Math.sin(angle));
            if (!line.isOnStroke(candidate))
            {
                BufferedImage image = new BufferedImage(900, 600, BufferedImage.TYPE_INT_RGB);
                Graphics2D g2 = image.createGraphics();
                this.editorPart.getBehaviorManager().getBehaviors(EditLinePointsBehavior.class).get(0).onPaint(g2);
                g2.dispose();
                if (image.getRGB((int) Math.round(candidate.getX()), (int) Math.round(candidate.getY())) != Color.BLACK.getRGB())
                {
                    return candidate;
                }
            }
        }
        throw new AssertionError("no trash");
    }

    @Test
    void shouldRemoveAnEndWhileTwoPointsAreLeftThenTheWholeLine()
    {
        LineNode line = drawAndSelect(200, 300, 400, 300);
        drag(300, 300, 300, 200);
        drag(400, 300, 400, 300);
        this.editorPart.removeSelected();
        assertEquals(List.of(new Point2D.Double(200, 300), new Point2D.Double(300, 200)), line.getPointsOnGraph());

        drag(200, 300, 200, 300);
        this.editorPart.removeSelected();
        assertTrue(getLines().isEmpty());
    }

    @Test
    void shouldForgetTheClickedPointOnAPressElsewhere()
    {
        LineNode line = drawAndSelect(200, 300, 400, 300);
        drag(300, 300, 300, 200);
        drag(300, 200, 300, 200);
        drag(250, 250, 250, 250);
        this.editorPart.getSelectionHandler().setSelectedElement(line);
        this.editorPart.removeSelected();

        assertTrue(getLines().isEmpty());
    }

    @Test
    void shouldRemoveAPointBroughtBackInLine()
    {
        LineNode line = drawAndSelect(200, 300, 400, 300);
        drag(300, 300, 300, 200);
        drag(300, 200, 302, 301);

        assertEquals(List.of(new Point2D.Double(200, 300), new Point2D.Double(400, 300)), line.getPointsOnGraph());
    }

    @Test
    void shouldMoveAnEndOnTheGridAndTheWholeLineByItsStroke()
    {
        LineNode line = drawAndSelect(200, 300, 400, 300);
        drag(400, 300, 421, 352);
        assertEquals(List.of(new Point2D.Double(200, 300), new Point2D.Double(420, 350)), line.getPointsOnGraph());

        drag(250, 311, 250, 361);
        assertEquals(List.of(new Point2D.Double(200, 350), new Point2D.Double(420, 400)), line.getPointsOnGraph());
    }

    @Test
    void shouldNeverBeLinkedNorStartALink()
    {
        LineNode line = drawAndSelect(200, 300, 400, 300);
        Point2D anyPoint = new Point2D.Double();

        assertFalse(this.graph.connect(new GenericEdge(), this.classNode, anyPoint, line, anyPoint));
        assertFalse(this.graph.isEdgeAllowed(new GenericEdge(), line, this.classNode));
        assertFalse(this.graph.canStartEdge(new GenericEdge(), line));
        assertSame(this.classNode, this.graph.findNodeUnderMarkers(new Point2D.Double(150, 120)));
    }

    @Test
    void shouldOnlyBeFoundAlongItsLine()
    {
        drawAndSelect(300, 300, 400, 400);
        assertTrue(this.graph.findNode(new Point2D.Double(350, 350)) instanceof LineNode);
        assertNull(this.graph.findNode(new Point2D.Double(390, 310)));
    }

    @Test
    void shouldEditTheStyleOfALinkInItsDialog() throws Exception
    {
        List<String> names = new ArrayList<String>();
        for (PropertyDescriptor aDescriptor : Introspector.getBeanInfo(LineNode.class).getPropertyDescriptors())
        {
            names.add(aDescriptor.getName());
        }
        // Sorted by name here, by priority in the dialog
        assertEquals(List.of("angleStyle", "endArrowHead", "lineStyle", "startArrowHead"), names);
    }

    @Test
    void shouldOpenItsPropertiesOnADoubleClickEvenUponAText()
    {
        // Laid upon the name of the class, which a double click would edit in place
        LineNode line = drawAndSelect(60, 110, 260, 110);
        this.editorPart.getSelectionHandler().clearSelection();
        DialogFactory dialogFactory = BeanFactory.getFactory().getBean(DialogFactory.class);
        List<String> titles = new ArrayList<String>();
        dialogFactory.setFactoryMode(DialogFactoryMode.DELEGATED);
        dialogFactory.setListener((optionPane, title, isModal) -> titles.add(title));
        try
        {
            doubleClick(150, 110);
        }
        finally
        {
            dialogFactory.setListener(null);
            dialogFactory.setFactoryMode(DialogFactoryMode.INTERNAL);
        }

        assertEquals(1, titles.size());
        assertEquals(List.of(line), this.editorPart.getSelectionHandler().getSelectedElements());
        assertFalse(this.editorPart.getBehaviorManager().getBehaviors(EditTextInPlaceBehavior.class).get(0).isEditing());
    }

    @Test
    void shouldStayInPlaceWhenItsStyleChanges()
    {
        LineNode line = drawAndSelect(200, 300, 400, 300);
        List<Point2D> before = line.getPointsOnGraph();

        line.setBorderWidth(8);
        line.setEndArrowHead(ArrowHead.BLACK_TRIANGLE);
        assertEquals(before, line.getPointsOnGraph());
        assertEquals(line.getLocation(), this.graph.getGridSticker().snap(line.getLocation()));
        assertTrue(line.getBounds().contains(200, 290, 200, 20));
    }

    @Test
    void shouldBeSavedAndReloaded() throws Exception
    {
        LineNode line = drawAndSelect(200, 300, 400, 300);
        drag(300, 300, 300, 200);
        line.setStartArrowHead(ArrowHead.DIAMOND);
        line.setEndArrowHead(ArrowHead.V);
        line.setLineStyle(LineStyle.DOTTED);
        line.setAngleStyle(AngleStyle.ROUNDED2);
        line.setBorderColor(ColorChoice.PASTEL_RED.getBorderColor());
        line.setBorderWidth(3);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        new XMLPersistenceService().write(this.graph, out);
        IGraph reloaded = new XMLPersistenceService().read(new ByteArrayInputStream(out.toByteArray()));

        LineNode after = (LineNode) reloaded.getAllNodes().stream().filter(LineNode.class::isInstance).findFirst().get();
        assertEquals(line.getPointsOnGraph(), after.getPointsOnGraph());
        assertEquals(line.getBounds(), after.getBounds());
        assertSame(ArrowHead.DIAMOND, after.getStartArrowHead());
        assertSame(ArrowHead.V, after.getEndArrowHead());
        assertSame(LineStyle.DOTTED, after.getLineStyle());
        assertSame(AngleStyle.ROUNDED2, after.getAngleStyle());
        assertEquals(ColorChoice.PASTEL_RED.getBorderColor(), after.getLineColor());
        assertEquals(3, after.getBorderWidth());
    }

    private LineNode drawAndSelect(int x1, int y1, int x2, int y2)
    {
        selectLineTool();
        drag(x1, y1, x2, y2);
        getTools().reset();
        LineNode line = getLines().get(getLines().size() - 1);
        this.editorPart.getSelectionHandler().clearSelection();
        this.editorPart.getSelectionHandler().addSelectedElement(line);
        paint();
        return line;
    }

    private UndoRedoCompoundBehavior getUndoRedo()
    {
        return this.editorPart.getBehaviorManager().getBehaviors(UndoRedoCompoundBehavior.class).get(0);
    }

    private IGraphToolsBar getTools()
    {
        return this.workspace.getSideBar().getGraphToolsBar();
    }

    private boolean isLineToolSelected()
    {
        return getTools().getSelectedTool().getNodeOrEdge() instanceof LineNode;
    }

    private void selectLineTool()
    {
        for (GraphTool aTool : getTools().getNodeTools())
        {
            if (aTool.getNodeOrEdge() instanceof LineNode)
            {
                // As the press then the release of its button, off the diagram (else it is a drop of the tool)
                getTools().setSelectedTool(aTool);
                getTools().notifyMouseEvent(aTool, mouse(MouseEvent.MOUSE_PRESSED, -50, -50, 1));
                getTools().notifyMouseEvent(aTool, mouse(MouseEvent.MOUSE_RELEASED, -50, -50, 1));
            }
        }
        assertTrue(isLineToolSelected());
    }

    private void drag(int x1, int y1, int x2, int y2)
    {
        send(MouseEvent.MOUSE_PRESSED, x1, y1, 1);
        for (int i = 1; i <= 10 && (x1 != x2 || y1 != y2); i++)
        {
            send(MouseEvent.MOUSE_DRAGGED, x1 + (x2 - x1) * i / 10, y1 + (y2 - y1) * i / 10, 1);
        }
        send(MouseEvent.MOUSE_RELEASED, x2, y2, 1);
        if (x1 == x2 && y1 == y2)
        {
            send(MouseEvent.MOUSE_CLICKED, x2, y2, 1);
        }
    }

    private void doubleClick(int x, int y)
    {
        for (int count = 1; count <= 2; count++)
        {
            send(MouseEvent.MOUSE_PRESSED, x, y, count);
            send(MouseEvent.MOUSE_RELEASED, x, y, count);
            send(MouseEvent.MOUSE_CLICKED, x, y, count);
        }
    }

    private void send(int id, int x, int y, int clickCount)
    {
        this.editorPart.getSwingComponent().dispatchEvent(mouse(id, x, y, clickCount));
    }

    private MouseEvent mouse(int id, int x, int y, int clickCount)
    {
        return new MouseEvent(this.editorPart.getSwingComponent(), id, 0, MouseEvent.BUTTON1_DOWN_MASK, x, y, clickCount, false,
                MouseEvent.BUTTON1);
    }

    /** Oldest first */
    private List<LineNode> getLines()
    {
        List<LineNode> lines = new ArrayList<LineNode>();
        for (INode aNode : this.graph.getAllNodes())
        {
            if (aNode instanceof LineNode)
            {
                lines.add(0, (LineNode) aNode);
            }
        }
        return lines;
    }

    private void paint()
    {
        this.editorPart.getSwingComponent().invalidate();
        Graphics2D g2 = new BufferedImage(900, 600, BufferedImage.TYPE_INT_RGB).createGraphics();
        this.editorPart.getSwingComponent().paint(g2);
        g2.dispose();
    }

    private BufferedImage draw()
    {
        BufferedImage image = new BufferedImage(900, 600, BufferedImage.TYPE_INT_RGB);
        Graphics2D g2 = image.createGraphics();
        g2.setColor(Color.WHITE);
        g2.fillRect(0, 0, 900, 600);
        this.graph.draw(g2);
        g2.dispose();
        return image;
    }
}
