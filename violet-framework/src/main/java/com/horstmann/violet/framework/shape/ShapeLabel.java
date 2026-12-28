/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.framework.shape;

/**
 * A fixed label of a shape, part of its drawing ("VCC")
 *
 * @param text as written in the library
 * @param localizedText in the language of the user interface
 */
public record ShapeLabel(String text, String localizedText)
{
}
