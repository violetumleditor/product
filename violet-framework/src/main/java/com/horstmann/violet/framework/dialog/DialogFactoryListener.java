/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.framework.dialog;

import javax.swing.JOptionPane;

/**
 * This interface should be implemented if the dialog of this application must be delegate to anoter system (for an Eclipse plugin
 * for example...)
 * 
 * @author Alexandre de Pellegrin
 * 
 */
public interface DialogFactoryListener
{

    /**
     * Invoked when the listener should display this JPanel given in argument
     * 
     */
    void mustDisplayPanel(JOptionPane optionPane, String title, boolean isModal);

}
