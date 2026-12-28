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
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.geom.Point2D;
import java.util.List;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import com.horstmann.violet.framework.file.GraphFile;
import com.horstmann.violet.framework.file.IGraphFileListener;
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
import com.horstmann.violet.product.diagram.classes.ClassDiagramGraph;
import com.horstmann.violet.product.diagram.classes.nodes.ClassNode;
import com.horstmann.violet.workspace.Workspace;
import com.horstmann.violet.workspace.editorpart.behavior.UndoRedoCompoundBehavior;
import com.horstmann.violet.workspace.sidebar.colortools.ColorChoice;
import com.horstmann.violet.workspace.sidebar.colortools.ColorToolsBarPanel;
import com.horstmann.violet.workspace.sidebar.thicknesstools.ThicknessToolsBarPanel;

/**
 * A color or a thickness chosen in the side bar marks the file to be saved (so the auto-save runs), and is undone in one step
 */
@ExtendWith(OnEventDispatchThread.class)
class StyleChangeSaveAndUndoTest
{
    private Workspace workspace;
    private ClassNode node;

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
        this.workspace = new Workspace(new GraphFile(ClassDiagramGraph.class));
        this.node = new ClassNode();
        assertTrue(this.workspace.getEditorPart().getGraph().addNode(this.node, new Point2D.Double(100, 100)));
        this.workspace.getEditorPart().getSelectionHandler().setSelectedElement(this.node);
        assertFalse(this.workspace.getGraphFile().isSaveRequired());
    }

    @Test
    void shouldMarkTheFileToBeSavedWhenTheColorChanges()
    {
        ColorToolsBarPanel colorBar = (ColorToolsBarPanel) this.workspace.getSideBar().getColorChoiceBar();
        colorBar.fireColorChoiceChanged(ColorChoice.PASTEL_BLUE);

        assertEquals(ColorChoice.PASTEL_BLUE.getBorderColor(), this.node.getBorderColor());
        assertTrue(this.workspace.getGraphFile().isSaveRequired());
    }

    @Test
    void shouldUndoADragOfTheThicknessSliderInOneStepAndMarkTheFileToBeSaved()
    {
        int former = this.node.getBorderWidth();
        ThicknessToolsBarPanel thicknessBar = (ThicknessToolsBarPanel) this.workspace.getSideBar().getThicknessChoiceBar();
        thicknessBar.fireThicknessChanged(3);
        thicknessBar.fireThicknessChanged(5);
        thicknessBar.fireThicknessChanged(7);
        assertEquals(7, this.node.getBorderWidth());
        thicknessBar.fireThicknessChangeEnd();
        assertTrue(this.workspace.getGraphFile().isSaveRequired());

        getUndoRedo().undo();
        assertEquals(former, this.node.getBorderWidth());
        getUndoRedo().redo();
        assertEquals(7, this.node.getBorderWidth());
    }

    @Test
    void shouldMarkTheFileToBeSavedAtEachUndoAndRedo()
    {
        ColorToolsBarPanel colorBar = (ColorToolsBarPanel) this.workspace.getSideBar().getColorChoiceBar();
        colorBar.fireColorChoiceChanged(ColorChoice.PASTEL_BLUE);
        ThicknessToolsBarPanel thicknessBar = (ThicknessToolsBarPanel) this.workspace.getSideBar().getThicknessChoiceBar();
        thicknessBar.fireThicknessChanged(4);
        thicknessBar.fireThicknessChangeEnd();
        int[] modifications = new int[1];
        this.workspace.getGraphFile().addListener(new IGraphFileListener()
        {
            @Override
            public void onFileModified()
            {
                modifications[0]++;
            }

            @Override
            public void onFileSaved()
            {
            }
        });

        getUndoRedo().undo();
        assertEquals(1, modifications[0]);
        getUndoRedo().undo();
        assertEquals(2, modifications[0]);
        getUndoRedo().redo();
        assertEquals(3, modifications[0]);
        assertEquals(ColorChoice.PASTEL_BLUE.getBorderColor(), this.node.getBorderColor());
    }

    @Test
    void shouldRecordNothingWhenTheThicknessIsUnchanged()
    {
        ThicknessToolsBarPanel thicknessBar = (ThicknessToolsBarPanel) this.workspace.getSideBar().getThicknessChoiceBar();
        thicknessBar.fireThicknessChangeEnd();
        assertFalse(this.workspace.getGraphFile().isSaveRequired());
    }

    private UndoRedoCompoundBehavior getUndoRedo()
    {
        List<UndoRedoCompoundBehavior> behaviors = this.workspace.getEditorPart().getBehaviorManager()
                .getBehaviors(UndoRedoCompoundBehavior.class);
        assertSame(1, behaviors.size());
        return behaviors.get(0);
    }
}
