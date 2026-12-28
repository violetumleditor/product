/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.framework.shape;

import java.awt.Color;

import com.horstmann.violet.product.diagram.abstracts.property.LineStyle;

/**
 * The colors chosen for the node of a shape, which it is drawn in
 *
 * @param background of the shape (already lighter for a container)
 * @param line color of its lines
 * @param defaultColors true while the node keeps the default colors: a shape having colors of its own keeps them then
 * @param lineStyle the style of every line, chosen by the user; null to keep the shape's own
 */
public record ShapeColors(Color background, Color line, boolean defaultColors, LineStyle lineStyle)
{
}
