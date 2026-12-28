/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.framework.shape;

import java.awt.geom.Point2D;

/**
 * A connection pin of a shape at its size: where links are attached
 *
 * @param location in the coordinates of the shape
 * @param dx direction outwards, -1, 0 or 1
 * @param dy direction outwards, -1, 0 or 1
 * @param name given by a label of the drawing touching it, or null
 * @param role given by a label at the other end of its leg, or null
 * @param id the same for the same pin whatever the size or a new drawing of the shape (its place in the drawing)
 */
public record ShapeConnectionPin(Point2D location, int dx, int dy, String name, String role, String id)
{
}
