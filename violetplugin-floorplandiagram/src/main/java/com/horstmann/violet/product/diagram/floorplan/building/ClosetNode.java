package com.horstmann.violet.product.diagram.floorplan.building;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Stroke;
import java.awt.geom.Line2D;
import java.awt.geom.Rectangle2D;

/**
 * A fixed cupboard, its back against a wall: what it covers doesn't count in the habitable surface of its room. Dropped from the
 * tools near a short wall, as in an alcove, it takes all its width.
 */
public class ClosetNode extends StandingNode
{
    @Override
    protected int getDefaultWidth()
    {
        return 120;
    }

    @Override
    protected int getDefaultDepth()
    {
        return 60;
    }

    @Override
    protected boolean isFillingAlcoves()
    {
        return true;
    }

    @Override
    public void draw(Graphics2D g2)
    {
        if (isToolIcon())
        {
            new PlanToolIcons(g2).drawCloset(super.getLocation());
            return;
        }
        Color oldColor = g2.getColor();
        Stroke oldStroke = g2.getStroke();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        double w = getWidth() / 2.0;
        double d = getDepth();
        g2.setColor(FILL);
        g2.fill(getArea());
        g2.setColor(PlanDrawing.INK);
        g2.setStroke(new BasicStroke(1f));
        g2.draw(getArea());
        // Its two sliding doors, one before the other
        g2.setStroke(new BasicStroke(0.8f));
        g2.draw(getToPlan().createTransformedShape(new Rectangle2D.Double(-w, d - DOOR, w + DOOR, DOOR)));
        g2.draw(getToPlan().createTransformedShape(new Rectangle2D.Double(-DOOR, d - 2 * DOOR, w + DOOR, DOOR)));
        g2.setColor(PlanDrawing.THIN);
        g2.setStroke(new BasicStroke(0.8f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10, new float[] { 8, 4 }, 0));
        g2.draw(new Line2D.Double(toPlan(-w, 0), toPlan(w, d - 2 * DOOR)));
        g2.setColor(oldColor);
        g2.setStroke(oldStroke);
        drawLabel(g2, PlanDrawing.getString("plan.tool.closet"), getSizeText(), getWidth(), d, FILL);
    }

    @Override
    protected String getTitlePrefix()
    {
        return "closet";
    }

    @Override
    public ClosetNode clone()
    {
        return (ClosetNode) super.clone();
    }

    private static final Color FILL = new Color(0xF4F1EA);

    /** Thickness of a sliding door */
    private static final double DOOR = 4;
}
