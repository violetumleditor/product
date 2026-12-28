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

import java.awt.geom.Point2D;
import java.lang.reflect.Proxy;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import com.horstmann.violet.framework.file.GraphFile;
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
import com.horstmann.violet.product.diagram.abstracts.edge.IEdge;
import com.horstmann.violet.product.diagram.classes.ClassDiagramGraph;
import com.horstmann.violet.product.diagram.classes.edges.InheritanceEdge;
import com.horstmann.violet.product.diagram.common.GenericEdge;
import com.horstmann.violet.workspace.IWorkspace;
import com.horstmann.violet.workspace.editorpart.EditorPart;
import com.horstmann.violet.workspace.editorpart.behavior.ColorizeBehavior;
import com.horstmann.violet.workspace.sidebar.colortools.ColorChoice;
import com.horstmann.violet.workspace.sidebar.colortools.ColorToolsBarPanel;

/**
 * A new link takes the color chosen last in the palette
 */
@ExtendWith(OnEventDispatchThread.class)
class NewEdgeColorTest
{

    private EditorPart editorPart;

    private ColorToolsBarPanel palette;

    @BeforeAll
    static void registerBeans()
    {
        if (BeanFactory.getFactory().contains(IFileChooserService.class))
        {
            return;
        }
        BeanFactory.getFactory().register(IUserPreferencesDao.class, new DefaultUserPreferencesDao());
        BeanFactory.getFactory().register(IFileChooserService.class, new JFileChooserService());
        BeanFactory.getFactory().register(IFilePersistenceService.class, new XHTMLPersistenceService());
    }

    @BeforeAll
    static void installTheme()
    {
        FlatLightTheme theme = new FlatLightTheme();
        new ThemeManager()
        {
            @Override
            public ITheme getTheme()
            {
                return theme;
            }
        };
    }

    @BeforeEach
    void createEditor()
    {
        IGraph graph = new GraphFile(ClassDiagramGraph.class).getGraph();
        this.editorPart = new EditorPart(graph);
        IWorkspace workspace = (IWorkspace) Proxy.newProxyInstance(getClass().getClassLoader(), new Class<?>[] { IWorkspace.class },
                (proxy, method, args) -> "getEditorPart".equals(method.getName()) ? this.editorPart : null);
        this.palette = new ColorToolsBarPanel();
        this.editorPart.getBehaviorManager().addBehavior(new ColorizeBehavior(workspace, this.palette));
    }

    @Test
    void shouldKeepTheDefaultColorsWithoutChoice()
    {
        GenericEdge edge = add(new GenericEdge());
        assertEquals(ColorChoice.DEFAULT_EDGE_COLOR, edge.getBorderColor());
    }

    @Test
    void shouldTakeTheColorChosenInThePalette()
    {
        this.palette.toggleColorChoice(ColorChoice.PASTEL_RED);
        GenericEdge genericEdge = add(new GenericEdge());
        InheritanceEdge inheritance = add(new InheritanceEdge());
        assertEquals(ColorChoice.PASTEL_RED.getBorderColor(), genericEdge.getBorderColor());
        assertEquals(ColorChoice.PASTEL_RED.getBorderColor(), inheritance.getBorderColor());
        assertEquals(ColorChoice.PASTEL_RED.getBackgroundColor(), inheritance.getBackgroundColor());
    }

    @Test
    void shouldGoBackToTheDefaultColorsOnceTheDefaultIsChosen()
    {
        this.palette.toggleColorChoice(ColorChoice.PASTEL_RED);
        this.palette.toggleColorChoice(ColorChoice.DEFAULT);
        GenericEdge edge = add(new GenericEdge());
        assertEquals(ColorChoice.DEFAULT_EDGE_COLOR, edge.getBorderColor());
    }

    private <E extends IEdge> E add(E edge)
    {
        Point2D point = new Point2D.Double();
        this.editorPart.getBehaviorManager().fireBeforeAddingEdgeAtPoints(edge, point, point);
        this.editorPart.getBehaviorManager().fireAfterAddingEdgeAtPoints(edge, point, point);
        return edge;
    }

}
