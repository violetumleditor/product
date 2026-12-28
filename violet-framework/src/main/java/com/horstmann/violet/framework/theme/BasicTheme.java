/*
 Violet UML Editor
 Copyright (C) 2002-2008 Cay S. Horstmann
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.framework.theme;

import java.awt.Color;
import java.awt.Font;

import javax.swing.JFrame;
import javax.swing.JMenu;
import javax.swing.JMenuBar;
import javax.swing.JProgressBar;
import javax.swing.JTabbedPane;
import javax.swing.JTextField;
import javax.swing.LookAndFeel;

/**
 * Currently supported JVM theme. This themes fakes swing composants to extract current look and feel theme colors
 * 
 * @author ALexandre de Pellegrin
 */
public class BasicTheme extends AbstractTheme
{

    /**
     * Default constructor
     * 
     * @param className
     */
    public BasicTheme(String className) throws ClassNotFoundException
    {
        // This cast is necessary as Class.forName returns Class<?>.
        // It is assumed that the provided className is a valid LookAndFeel subclass.
        @SuppressWarnings("unchecked")
        Class<? extends LookAndFeel> lnfClass = (Class<? extends LookAndFeel>) Class.forName(className);
        this.lookAndFeelClass = lnfClass;
    }

	@Override
	public ThemeInfo getThemeInfo() {
		return new ThemeInfo("Basic", BasicTheme.class, this.lookAndFeelClass);
	}
    

    @Override
    protected void configure()
    {
        this.defaultGridColor = new Color(250, 250, 250);

        JMenuBar menuBar = new JMenuBar();
        this.basicMenubarBackground = menuBar.getBackground();
        this.basicMenubarForeground = menuBar.getForeground();
        this.basicMenubarFont = menuBar.getFont();

        JMenu menu = new JMenu();
        this.basicMenuBackground = menu.getBackground();
        this.basicMenuForeground = menu.getForeground();
        this.basicMenuFont = menu.getFont();

        JTextField textArea = new JTextField();
        this.basicWhite = textArea.getBackground();
        this.basicBlack = textArea.getForeground();

        JFrame frame = new JFrame();
        this.basicFrameBackground = frame.getBackground();
        frame.dispose();

        JProgressBar progressBar = new JProgressBar();
        this.basicProgressbarForeground = progressBar.getForeground();

        JTabbedPane pane = new JTabbedPane();
        this.basicTabbedPaneBackground = pane.getBackground();
    }

    public Color getBlackColor()
    {
        return this.basicBlack;
    }

    public Color getWhiteColor()
    {
        return this.basicWhite;
    }

    public Color getGridColor()
    {
        return this.defaultGridColor;
    }

    public Color getBackgroundColor()
    {
        return this.basicMenuBackground;
    }

    public Font getMenubarFont()
    {
        return this.basicMenubarFont;
    }

    public Color getMenubarBackgroundColor()
    {
        return this.basicMenubarBackground;
    }

    public Color getMenubarForegroundColor()
    {
        return this.basicMenubarForeground;
    }

    public Color getRolloverButtonDefaultColor()
    {
        return this.basicMenuBackground;
    }

    public Color getRolloverButtonRolloverBorderColor()
    {
        return this.basicMenuForeground;
    }

    public Color getRolloverButtonRolloverColor()
    {
        return this.basicMenuBackground;
    }

    public Color getSidebarBackgroundEndColor()
    {
        return this.basicTabbedPaneBackground;
    }

    public Color getSidebarBackgroundStartColor()
    {
        return this.basicTabbedPaneBackground;
    }

    public Color getSidebarBorderColor()
    {
        return this.basicMenuBackground;
    }

    public Color getSidebarElementBackgroundColor()
    {
        return this.basicMenuBackground;
    }

    public Color getSidebarElementTitleBackgroundEndColor()
    {
        return this.basicMenuBackground;
    }

    public Color getSidebarElementTitleBackgroundStartColor()
    {
        return this.basicMenuBackground.darker();
    }

    public Color getSidebarElementForegroundColor()
    {
        return this.basicFrameBackground;
    }

    public Color getSidebarElementTitleOverColor()
    {
        return this.basicFrameBackground.brighter();
    }

    public Color getStatusbarBackgroundColor()
    {
        return this.basicMenuBackground;
    }

    public Color getStatusbarBorderColor()
    {
        return this.basicMenuBackground;
    }

    public Font getToggleButtonFont()
    {
        return this.basicMenuFont.deriveFont(Font.PLAIN);
    }

    public Color getToggleButtonSelectedBorderColor()
    {
        return this.basicTabbedPaneBackground.darker();
    }

    public Color getToggleButtonSelectedColor()
    {
        return this.basicTabbedPaneBackground;
    }

    public Color getToggleButtonUnselectedColor()
    {
        return this.basicMenuBackground;
    }

    public Font getWelcomeSmallFont()
    {
        return this.basicMenuFont.deriveFont((float) 12.0).deriveFont(Font.PLAIN);
    }

    public Font getWelcomeBigFont()
    {
        return this.basicMenuFont.deriveFont((float) 28.0);
    }

    public Color getWelcomeBackgroundEndColor()
    {
        return this.basicMenuBackground;
    }

    public Color getWelcomeBackgroundStartColor()
    {
        return this.basicMenuBackground.brighter();
    }

    public Color getWelcomeBigForegroundColor()
    {
        return this.basicProgressbarForeground;
    }

    public Color getWelcomeBigRolloverForegroundColor()
    {
        return getWelcomeBigForegroundColor().darker();
    }

    /** Look and feel class name */
    private Class<? extends LookAndFeel> lookAndFeelClass;

    /** Default grid color */
    private Color defaultGridColor;

    /** Menubar bg color */
    private Color basicMenubarBackground;

    /** Menubar fg color */
    private Color basicMenubarForeground;

    /** Menubar font */
    private Font basicMenubarFont;

    /** Menu bg color */
    private Color basicMenuBackground;

    /** Menu fg color */
    private Color basicMenuForeground;

    /** Menu font */
    private Font basicMenuFont;

    /** Default white */
    private Color basicWhite;

    /** Default black */
    private Color basicBlack;

    /** Frame bg color */
    private Color basicFrameBackground;

    /** Progress bar color */
    private Color basicProgressbarForeground;

    /** Tabbed pane background color */
    private Color basicTabbedPaneBackground;



}
