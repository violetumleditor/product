package com.horstmann.violet.product.diagram.abstracts;

import java.awt.geom.Point2D;
import java.util.ArrayList;
import java.util.List;

import com.horstmann.violet.framework.graphics.Point;

public interface ISelectable {
	
	List<Point> getSelectionPointList();

	default List<Point2D> getSelectionPoints()
	{
		List<Point2D> points = new ArrayList<Point2D>();
		for (Point point : getSelectionPointList())
		{
			points.add(new Point2D.Double(point.x(), point.y()));
		}
		return points;
	}
	
	ISelectable getSelectableParent();
	
	List<ISelectable> getSelectableChildren();
	
}
