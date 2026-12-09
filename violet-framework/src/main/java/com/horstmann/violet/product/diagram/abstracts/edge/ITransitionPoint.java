package com.horstmann.violet.product.diagram.abstracts.edge;

import java.awt.geom.Point2D;

import com.horstmann.violet.framework.graphics.Point;
import com.horstmann.violet.product.diagram.abstracts.ISelectable;

public interface ITransitionPoint extends ISelectable {
	
	void setX(double x);
	void setY(double y);
	double getX(); 	
	double getY();
	Point toFrameworkPoint();

	default Point2D toPoint2D()
	{
		Point point = toFrameworkPoint();
		return new Point2D.Double(point.x(), point.y());
	}
	

}
