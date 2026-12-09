package com.horstmann.violet.product.diagram.abstracts.edge;

import com.horstmann.violet.framework.graphics.Point;
import com.horstmann.violet.product.diagram.abstracts.ISelectable;

public interface ITransitionPoint extends ISelectable {
	
	void setX(double x);
	void setY(double y);
	double getX(); 	
	double getY();
	Point toFrameworkPoint();

	default java.awt.geom.Point2D toPoint2D()
	{
		Point point = toFrameworkPoint();
		return new java.awt.geom.Point2D.Double(point.x(), point.y());
	}
	

}
