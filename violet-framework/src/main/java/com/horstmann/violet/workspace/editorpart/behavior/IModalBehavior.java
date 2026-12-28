/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.workspace.editorpart.behavior;

/**
 * A behavior that, while it is active, takes every mouse event for a mode of its own (picking an element to add to a library):
 * a mouse move it consumes isn't given to the next behaviors, so that they show no hover, cursor nor handle meanwhile. The other
 * behaviors consume a move only to keep their cursor, and the next ones still get it.
 */
public interface IModalBehavior extends IEditorPartBehavior
{
}
