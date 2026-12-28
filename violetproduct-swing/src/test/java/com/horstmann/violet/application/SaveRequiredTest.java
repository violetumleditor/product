/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.application;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.datatransfer.Clipboard;
import java.awt.datatransfer.DataFlavor;
import java.awt.datatransfer.StringSelection;
import java.awt.geom.Point2D;
import java.util.List;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import com.horstmann.violet.framework.file.GraphFile;
import com.horstmann.violet.framework.file.IGraphFile;
import com.horstmann.violet.framework.file.chooser.IFileChooserService;
import com.horstmann.violet.framework.file.chooser.JFileChooserService;
import com.horstmann.violet.framework.file.persistence.IFilePersistenceService;
import com.horstmann.violet.framework.file.persistence.XHTMLPersistenceService;
import com.horstmann.violet.framework.injection.bean.ManiocFramework.BeanFactory;
import com.horstmann.violet.framework.theme.FlatLightTheme;
import com.horstmann.violet.framework.theme.ITheme;
import com.horstmann.violet.framework.theme.ThemeManager;
import com.horstmann.violet.framework.userpreferences.DefaultUserPreferencesDao;
import com.horstmann.violet.framework.userpreferences.IUserPreferencesDao;
import com.horstmann.violet.product.diagram.abstracts.IGraph;
import com.horstmann.violet.product.diagram.abstracts.ISelectable;
import com.horstmann.violet.product.diagram.abstracts.node.INode;
import com.horstmann.violet.product.diagram.classes.ClassDiagramGraph;
import com.horstmann.violet.product.diagram.classes.nodes.ClassNode;
import com.horstmann.violet.workspace.Workspace;
import com.horstmann.violet.workspace.editorpart.EditorPart;
import com.horstmann.violet.workspace.editorpart.IEditorPart;
import com.horstmann.violet.workspace.editorpart.behavior.CutCopyPasteBehavior;
import com.horstmann.violet.workspace.editorpart.behavior.GroupBehavior;
import com.horstmann.violet.workspace.editorpart.behavior.SendToBackBehavior;
import com.horstmann.violet.workspace.editorpart.behavior.UndoRedoCompoundBehavior;

/**
 * The file is marked to be saved by the changes recorded in the history of the undo, whatever behavior made them, and only by
 * them: no behavior needs the file for that. Actions that make no mouse gesture (paste, group, send to the back) included.
 */
@ExtendWith(OnEventDispatchThread.class)
class SaveRequiredTest
{
    private Workspace workspace;
    private IGraphFile graphFile;
    private IEditorPart editorPart;
    private IGraph graph;
    private ClassNode first;
    private ClassNode second;

    @BeforeAll
    public static void registerBeans()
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
    void createDiagram()
    {
        this.graphFile = new GraphFile(ClassDiagramGraph.class);
        this.workspace = new Workspace(this.graphFile);
        this.editorPart = this.workspace.getEditorPart();
        this.graph = this.editorPart.getGraph();
        this.first = new ClassNode();
        this.second = new ClassNode();
        assertTrue(this.graph.addNode(this.first, new Point2D.Double(100, 100)));
        assertTrue(this.graph.addNode(this.second, new Point2D.Double(300, 100)));
        this.workspace.getAWTComponent().getScrollableEditorPart().setSize(1000, 700);
        assertFalse(this.graphFile.isSaveRequired());
    }

    @Test
    void shouldMarkTheFileToBeSavedWhenPasting()
    {
        CutCopyPasteBehavior clipboardBehavior = new CutCopyPasteBehavior((EditorPart) this.editorPart)
        {
            private final Clipboard clipboard = new Clipboard("test");

            @Override
            protected Clipboard getClipboard()
            {
                return this.clipboard;
            }
        };
        select(this.first);
        clipboardBehavior.copy();
        assertFalse(this.graphFile.isSaveRequired(), "a copy changes nothing");

        clipboardBehavior.paste();

        assertEquals(3, this.graph.getAllNodes().size());
        assertTrue(this.graphFile.isSaveRequired());
    }

    @Test
    void shouldDuplicateTheSelectionBesideItWithoutTouchingTheClipboard()
    {
        Clipboard clipboard = new Clipboard("test");
        clipboard.setContents(new StringSelection("kept"), null);
        CutCopyPasteBehavior clipboardBehavior = new CutCopyPasteBehavior((EditorPart) this.editorPart)
        {
            @Override
            protected Clipboard getClipboard()
            {
                return clipboard;
            }
        };
        select(this.first);

        clipboardBehavior.duplicate();

        assertEquals(3, this.graph.getAllNodes().size());
        assertTrue(this.graphFile.isSaveRequired());
        List<ISelectable> selected = this.editorPart.getSelectionHandler().getSelectedElements();
        assertEquals(1, selected.size());
        INode copy = (INode) selected.get(0);
        assertNotSame(this.first, copy);
        assertTrue(copy.getLocationOnGraph().getX() > this.first.getLocationOnGraph().getX(), "beside the original");
        assertEquals("kept", assertDoesNotThrow(() -> clipboard.getData(DataFlavor.stringFlavor)));

        this.editorPart.getBehaviorManager().getBehaviors(UndoRedoCompoundBehavior.class).get(0).undo();

        assertEquals(2, this.graph.getAllNodes().size());
    }

    @Test
    void shouldMarkTheFileToBeSavedWhenGrouping()
    {
        select(this.first, this.second);

        this.editorPart.getBehaviorManager().getBehaviors(GroupBehavior.class).get(0).groupOrUngroup();

        assertNotNull(this.first.getGroup());
        assertTrue(this.graphFile.isSaveRequired());
    }

    @Test
    void shouldMarkTheFileToBeSavedWhenSendingToTheBack()
    {
        select(this.second);

        this.editorPart.getBehaviorManager().getBehaviors(SendToBackBehavior.class).get(0).sendToBack();

        assertEquals(0, this.graph.getRank(this.second));
        assertTrue(this.graphFile.isSaveRequired());
    }

    @Test
    void shouldNotMarkTheFileToBeSavedWhenNothingChanged()
    {
        // Sending to the back what already is there
        select(this.first);
        this.editorPart.getBehaviorManager().getBehaviors(SendToBackBehavior.class).get(0).sendToBack();
        // A properties dialog closed without any change
        this.editorPart.getBehaviorManager().fireBeforeEditingNode(this.first);
        this.editorPart.getBehaviorManager().fireAfterEditingNode(this.first);

        assertFalse(this.graphFile.isSaveRequired());
    }

    private void select(INode... nodes)
    {
        this.editorPart.getSelectionHandler().clearSelection();
        for (INode aNode : nodes)
        {
            this.editorPart.getSelectionHandler().addSelectedElement(aNode);
        }
    }
}
