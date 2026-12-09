package com.horstmann.violet.framework.graphics;

import java.util.ArrayList;
import java.util.List;

public class Path implements Shape
{

    public void moveTo(double x, double y)
    {
        segments.add(new Segment(Command.MOVE_TO, x, y));
        expandBounds(x, y);
    }

    public void lineTo(double x, double y)
    {
        segments.add(new Segment(Command.LINE_TO, x, y));
        expandBounds(x, y);
    }

    public void closePath()
    {
        segments.add(new Segment(Command.CLOSE, 0, 0));
    }

    public List<Segment> getSegments()
    {
        return List.copyOf(segments);
    }

    @Override
    public Rectangle getBounds()
    {
        if (segments.isEmpty() || minX == Double.POSITIVE_INFINITY)
        {
            return new Rectangle(0, 0, 0, 0);
        }
        return new Rectangle(minX, minY, maxX - minX, maxY - minY);
    }

    @Override
    public boolean contains(Point point)
    {
        Rectangle bounds = getBounds();
        return point.x() >= bounds.x()
                && point.y() >= bounds.y()
                && point.x() <= bounds.x() + bounds.width()
                && point.y() <= bounds.y() + bounds.height();
    }

    private void expandBounds(double x, double y)
    {
        minX = Math.min(minX, x);
        minY = Math.min(minY, y);
        maxX = Math.max(maxX, x);
        maxY = Math.max(maxY, y);
    }

    public enum Command
    {
        MOVE_TO,
        LINE_TO,
        CLOSE
    }

    public record Segment(Command command, double x, double y)
    {
    }

    private final List<Segment> segments = new ArrayList<>();
    private double minX = Double.POSITIVE_INFINITY;
    private double minY = Double.POSITIVE_INFINITY;
    private double maxX = Double.NEGATIVE_INFINITY;
    private double maxY = Double.NEGATIVE_INFINITY;
}
