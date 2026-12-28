/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.workspace.sidebar.colortools;

import java.awt.Component;
import java.util.ArrayList;
import java.util.List;

import javax.swing.JPanel;

import com.horstmann.violet.framework.injection.resources.ResourceBundleInjector;
import com.horstmann.violet.framework.injection.resources.annotation.ResourceBundleBean;
import com.horstmann.violet.workspace.IWorkspace;
import com.horstmann.violet.workspace.sidebar.SideBar;

@ResourceBundleBean(resourceReference = SideBar.class)
public class ColorToolsBarPanel extends JPanel implements IColorChoiceBar
{

    public ColorToolsBarPanel()
    {
        ResourceBundleInjector.getInjector().inject(this);
        this.ui = new ColorToolsBarPanelUI(this);
        setUI(this.ui);
    }

    /**
     * Keeps the custom UI, and takes the colors of the new theme, when the look and feel changes
     */
    @Override
    public void updateUI()
    {
        if (getUI() instanceof ColorToolsBarPanelUI)
        {
            setUI(this.ui);
            return;
        }
        super.updateUI();
    }

    @Override
    public void install(IWorkspace workspace)
    {
        this.diagramPanel = workspace;
    }

    @Override
    public Component getAWTComponent()
    {
        return this;
    }

    @Override
    public void addColorChoiceChangeListener(IColorChoiceChangeListener listener)
    {
        this.colorChoiceChangeListenersList.add(listener);
    }

    
    @Override
    public void setShownColorChoice(ColorChoice colorChoice)
    {
        ColorChoice newColorChoice = colorChoice != null ? colorChoice : ColorChoice.DEFAULT;
        if (newColorChoice.equals(this.shownColorChoice))
        {
            return;
        }
        this.shownColorChoice = newColorChoice;
        repaint();
        for (Runnable aListener : this.shownColorChoiceListeners)
        {
            aListener.run();
        }
    }

    @Override
    public ColorChoice getShownColorChoice()
    {
        return this.shownColorChoice;
    }

    @Override
    public void addShownColorChoiceListener(Runnable listener)
    {
        this.shownColorChoiceListeners.add(listener);
    }

    private ColorChoice shownColorChoice = ColorChoice.DEFAULT;
    private List<Runnable> shownColorChoiceListeners = new ArrayList<Runnable>();

    /**
     * Applies a color of the palette. Chosen again while it is the current one, it loses its background, then is filled with its
     * border color (the default text of a node turning white), then gets its own colors back, and so on. The default choice has
     * no other state.
     *
     * @param paletteChoice
     */
    public void toggleColorChoice(ColorChoice paletteChoice)
    {
        fireColorChoiceChanged(getNextColorChoice(paletteChoice));
    }

    private ColorChoice getNextColorChoice(ColorChoice paletteChoice)
    {
        if (paletteChoice.equals(this.shownColorChoice))
        {
            return paletteChoice.withoutBackground();
        }
        if (ColorChoice.DEFAULT.equals(paletteChoice))
        {
            return paletteChoice;
        }
        // Own colors, then white background, then no background at all, then filled with the border color, then again
        if (paletteChoice.withoutBackground().equals(this.shownColorChoice))
        {
            return paletteChoice.withTransparentBackground();
        }
        if (paletteChoice.withTransparentBackground().equals(this.shownColorChoice))
        {
            return paletteChoice.filled();
        }
        return paletteChoice;
    }

    public void fireColorChoiceChanged(ColorChoice newColorChoice)
    {
        setShownColorChoice(newColorChoice);
        for (IColorChoiceChangeListener aListener : this.colorChoiceChangeListenersList)
        {
            aListener.onColorChoiceChange(newColorChoice);
        }
    }

    /**
     * @return the title shown above the choices
     */
    public String getTitle()
    {
        return this.title;
    }

    @ResourceBundleBean(key = "title.colortools.text")
    private String title;

    /**
     * @return the tool tip of the crossed square, which gives the default colors back
     */
    public String getDefaultColorToolTip()
    {
        return this.defaultColorToolTip;
    }

    @ResourceBundleBean(key = "colortools.default.tooltip")
    private String defaultColorToolTip;

    /**
     * Current diagram panel
     */
    @SuppressWarnings("unused")
    private IWorkspace diagramPanel;

    private List<IColorChoiceChangeListener> colorChoiceChangeListenersList = new ArrayList<IColorChoiceChangeListener>();
    private ColorToolsBarPanelUI ui;

}
