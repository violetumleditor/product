/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.framework.dialog;

/**
 * Indicates if dialog boxes are managed by the program or are delegated to a container
 * 
 * To understand it, consider that dialogs could be created internally or could be delegated to external
 * code. For example, it will be delegated if the program is embedded into an Eclipse plugin that uses the SWT API.
 * 
 * @author Alexandre de Pellegrin
 *
 */
public enum DialogFactoryMode
{
    INTERNAL, DELEGATED
}
