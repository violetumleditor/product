/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.product.diagram.abstracts.edge;

import java.awt.geom.Point2D;

import com.horstmann.violet.product.diagram.abstracts.ISelectable;

public interface ITransitionPoint extends ISelectable {
	
	void setX(double x);
	void setY(double y);
	double getX(); 	
	double getY();
	Point2D toPoint2D();
	

}
