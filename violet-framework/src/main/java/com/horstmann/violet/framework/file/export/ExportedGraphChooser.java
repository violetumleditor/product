/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.framework.file.export;

import java.awt.GridLayout;
import java.text.MessageFormat;
import java.util.ArrayList;
import java.util.List;

import javax.swing.ButtonGroup;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JRadioButton;

import com.horstmann.violet.framework.dialog.DialogFactory;
import com.horstmann.violet.framework.file.export.IExportChoice.ExportedView;
import com.horstmann.violet.framework.injection.bean.ManiocFramework.BeanInjector;
import com.horstmann.violet.framework.injection.bean.ManiocFramework.InjectedBean;
import com.horstmann.violet.framework.injection.resources.ResourceBundleInjector;
import com.horstmann.violet.framework.injection.resources.annotation.ResourceBundleBean;
import com.horstmann.violet.product.diagram.abstracts.IGraph;

/**
 * Asks what to print or export of a graph made of several drawings ({@link IExportChoice}); any other graph is taken without
 * question
 */
public class ExportedGraphChooser
{
    public ExportedGraphChooser()
    {
        ResourceBundleInjector.getInjector().inject(this);
        BeanInjector.getInjector().inject(this);
    }

    /**
     * @return what to print or export, null if the user gave up
     */
    public IGraph choose(IGraph graph)
    {
        List<ExportedView> views = graph instanceof IExportChoice ? ((IExportChoice) graph).getExportedViews() : new ArrayList<ExportedView>();
        if (views.size() < 2)
        {
            return graph;
        }
        JPanel choices = new JPanel(new GridLayout(0, 1, 0, 4));
        choices.setOpaque(false);
        ButtonGroup group = new ButtonGroup();
        List<JRadioButton> buttons = new ArrayList<JRadioButton>();
        for (ExportedView aView : views)
        {
            String name = buttons.isEmpty() ? MessageFormat.format(this.shownText, aView.name()) : aView.name();
            JRadioButton button = new JRadioButton(name, buttons.isEmpty());
            button.setOpaque(false);
            group.add(button);
            buttons.add(button);
            choices.add(button);
        }
        JOptionPane optionPane = new JOptionPane(choices, JOptionPane.QUESTION_MESSAGE, JOptionPane.OK_CANCEL_OPTION);
        this.dialogFactory.showDialog(optionPane, this.titleText, true);
        if (!Integer.valueOf(JOptionPane.OK_OPTION).equals(optionPane.getValue()))
        {
            return null;
        }
        for (int i = 0; i < buttons.size(); i++)
        {
            if (buttons.get(i).isSelected())
            {
                return views.get(i).graph();
            }
        }
        return graph;
    }

    @InjectedBean
    private DialogFactory dialogFactory;

    @ResourceBundleBean(key = "export.choice.title")
    private String titleText;

    @ResourceBundleBean(key = "export.choice.shown")
    private String shownText;
}
