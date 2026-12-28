/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.framework.theme;

import javax.swing.LookAndFeel;

public class ThemeInfo {

	private String name;

	private Class<? extends ITheme> themeClass;
	
	private Class<? extends LookAndFeel> lafClass;

	public ThemeInfo(String name, Class<? extends ITheme> themeClass, Class<? extends LookAndFeel> lafClass) {
		this.name = name;
		this.themeClass = themeClass;
		this.lafClass = lafClass;
	}

	public String getName() {
		return name;
	}

	public Class<? extends ITheme> getThemeClass() {
		return themeClass;
	}
	
	public Class<? extends LookAndFeel> getLookAndFeelClass() {
		return lafClass;
	}

}
