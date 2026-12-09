package com.horstmann.violet.product.diagram.abstracts;

import java.awt.geom.Point2D;
import java.util.ArrayList;
import java.util.List;

import com.horstmann.violet.framework.graphics.Point;

public interface ISelectable {
	
	List<Point2D> getSelectionPoints();

	default List<Point> getSelectionPointList()
	{
		List<Point> points = new ArrayList<Point>();
		for (Point2D point : getSelectionPoints())
		{
			points.add(new Point(point.getX(), point.getY()));
		}
		return points;
	}
	
	ISelectable getSelectableParent();
	
	List<ISelectable> getSelectableChildren();
	
}
