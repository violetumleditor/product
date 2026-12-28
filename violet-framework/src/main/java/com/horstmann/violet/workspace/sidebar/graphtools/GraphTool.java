/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.workspace.sidebar.graphtools;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.Stroke;
import java.awt.geom.AffineTransform;
import java.awt.geom.Area;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.ResourceBundle;
import java.util.function.Supplier;

import javax.swing.Icon;

import com.horstmann.violet.framework.injection.resources.ResourceBundleConstant;
import com.horstmann.violet.framework.theme.ThemeManager;
import com.horstmann.violet.product.diagram.abstracts.IColorable;
import com.horstmann.violet.product.diagram.abstracts.edge.AbstractEdge;
import com.horstmann.violet.product.diagram.abstracts.edge.IEdge;
import com.horstmann.violet.product.diagram.abstracts.node.AbstractNode;
import com.horstmann.violet.product.diagram.abstracts.node.INode;
import com.horstmann.violet.product.diagram.common.PointNode;

public class GraphTool
{

    /**
     * A tool that adds edges
     *
     * @param e the prototype, copied for each new edge
     * @param label its name
     */
    public GraphTool(IEdge e, String label)
    {
        this.nodeOrEdge = e;
        this.label = label;
        this.icon = new CachedIcon(new EdgeIcon(e), () -> getState(e));
    }

    /**
     * A tool that adds nodes, named and with a small icon
     */
    public GraphTool(INode n, String label)
    {
        this(n, label, null, false);
    }

    /**
     * A tool that adds nodes
     *
     * @param n the prototype, copied for each new node
     * @param label its name
     * @param description what it is for, shown as its tool tip; null for its name
     * @param isLarge true for a larger icon
     */
    public GraphTool(INode n, String label, String description, boolean isLarge)
    {
        this.nodeOrEdge = n;
        this.label = label;
        this.description = description;
        this.icon = new CachedIcon(new NodeIcon(n, isLarge ? LARGE_ICON_SIZE : ICON_SIZE), () -> getState(n));
    }

    /**
     * A tool without element (selection, navigation)
     *
     * @param iconShape filled in the accent color of the theme, centered, a little smaller than the other icons
     */
    private GraphTool(Shape iconShape, String labelKey)
    {
        this.nodeOrEdge = null;
        this.label = ResourceBundle.getBundle(ResourceBundleConstant.OTHER_STRINGS, Locale.getDefault()).getString(labelKey);
        this.icon = new ShapeIcon(iconShape);
    }

    /** A square drawing, from its top left corner */
    private abstract static class SquareIcon implements Icon
    {
        private final int side;

        SquareIcon(int side)
        {
            this.side = side;
        }

        @Override
        public final int getIconWidth()
        {
            return this.side;
        }

        @Override
        public final int getIconHeight()
        {
            return this.side;
        }

        @Override
        public final void paintIcon(Component owner, Graphics g, int left, int top)
        {
            Graphics2D canvas = (Graphics2D) g.create();
            canvas.translate(left, top);
            canvas.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            draw(canvas, this.side);
            canvas.dispose();
        }

        abstract void draw(Graphics2D canvas, int side);
    }

    private static final class ShapeIcon extends SquareIcon
    {
        private final Shape shape;

        ShapeIcon(Shape shape)
        {
            super(ICON_SIZE);
            this.shape = shape;
        }

        @Override
        void draw(Graphics2D canvas, int side)
        {
            Rectangle2D bounds = this.shape.getBounds2D();
            canvas.translate(side / 2.0, side / 2.0);
            canvas.scale(SELECTION_ICON_SCALE, SELECTION_ICON_SCALE);
            canvas.translate(-bounds.getCenterX(), -bounds.getCenterY());
            canvas.setColor(ThemeManager.getInstance().getTheme().getToggleButtonSelectedBorderColor());
            canvas.fill(this.shape);
        }
    }

    /** The node itself, as large as the icon allows, with a margin */
    private static final class NodeIcon extends SquareIcon
    {
        private final INode node;

        NodeIcon(INode node, int side)
        {
            super(side);
            this.node = node;
        }

        @Override
        void draw(Graphics2D canvas, int side)
        {
            Rectangle2D bounds = this.node.getBounds();
            double longest = Math.max(bounds.getWidth(), bounds.getHeight());
            double scale = (side - MARGINS) / longest;
            Graphics2D g2 = ThemeManager.getInstance().getTheme().getDiagramGraphics(canvas);
            g2.translate(MARGINS / 2, MARGINS / 2);
            g2.scale(scale, scale);
            g2.translate((longest - bounds.getWidth()) / 2, (longest - bounds.getHeight()) / 2);
            // Compensates the scale, or the outlines vanish on a white side bar
            g2.setStroke(new BasicStroke((float) (1 / scale)));
            g2.setColor(Color.BLACK);
            this.node.draw(g2);
        }
    }

    /** The edge between two points: horizontal, from left to right (or right to left if the edge asks for it), or sloping */
    private static final class EdgeIcon extends SquareIcon
    {
        private final IEdge edge;

        EdgeIcon(IEdge edge)
        {
            super(ICON_SIZE);
            this.edge = edge;
        }

        @Override
        void draw(Graphics2D canvas, int side)
        {
            Rectangle2D bounds = layOut();
            double scale = Math.min(side / bounds.getWidth(), (side - MARGINS) / bounds.getHeight());
            Graphics2D g2 = ThemeManager.getInstance().getTheme().getDiagramGraphics(canvas);
            g2.translate(side / 2.0, side / 2.0);
            g2.scale(scale, scale);
            g2.translate(-bounds.getCenterX(), -bounds.getCenterY());
            g2.setColor(Color.BLACK);
            this.edge.draw(g2);
        }

        /**
         * @return the bounds of the edge and of its ends
         */
        private Rectangle2D layOut()
        {
            boolean isReversed = this.edge.isToolIconReversed();
            PointNode start = new PointNode();
            PointNode end = new PointNode();
            (isReversed ? start : end).translate(EDGE_ICON_LENGTH, 0);
            end.translate(0, EDGE_ICON_LENGTH * this.edge.getToolIconSlope());
            this.edge.setStartNode(start);
            this.edge.setStartLocation(new Point2D.Double());
            this.edge.setEndNode(end);
            this.edge.setEndLocation(new Point2D.Double());
            return this.edge.getBounds().getBounds2D().createUnion(start.getBounds()).createUnion(end.getBounds());
        }
    }

    /**
     * @return mouse pointer
     */
    private static Shape createArrow()
    {
        Path2D arrow = new Path2D.Double();
        arrow.moveTo(5, 2);
        arrow.lineTo(5, 17);
        arrow.lineTo(8.6, 13.6);
        arrow.lineTo(11.4, 19.4);
        arrow.lineTo(13.8, 18.3);
        arrow.lineTo(11.1, 12.6);
        arrow.lineTo(16, 12.6);
        arrow.closePath();
        return arrow;
    }

    /**
     * @return dashed frame with a small pointer at its bottom right corner
     */
    private static Shape createLasso()
    {
        Stroke dashes = new BasicStroke(1.8f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10f, new float[] { 3.2f, 2.2f }, 0f);
        Area lasso = new Area(dashes.createStrokedShape(new Rectangle2D.Double(2, 2, 14, 12)));
        Shape arrow = createArrow();
        AffineTransform toCorner = new AffineTransform();
        toCorner.translate(11, 9);
        toCorner.scale(0.6, 0.6);
        toCorner.translate(-5, -2);
        Area pointer = new Area(toCorner.createTransformedShape(arrow));
        // Room around the pointer, so that it doesn't merge with the dashes
        lasso.subtract(new Area(new BasicStroke(2.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND).createStrokedShape(pointer)));
        lasso.subtract(pointer);
        lasso.add(pointer);
        return lasso;
    }

    /**
     * @return open hand
     */
    private static Shape createHand()
    {
        Area hand = new Area(new RoundRectangle2D.Double(5, 9.5, 14.2, 11, 8, 8));
        hand.add(new Area(new Rectangle2D.Double(5, 10, 14.2, 4)));
        double[] fingerTops = { 3.5, 1, 1.5, 4 };
        for (int i = 0; i < fingerTops.length; i++)
        {
            hand.add(new Area(new RoundRectangle2D.Double(5 + i * 3.8, fingerTops[i], 2.8, 14 - fingerTops[i], 2.8, 2.8)));
        }
        Shape thumb = new BasicStroke(2.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND)
                .createStrokedShape(new Line2D.Double(2, 12.5, 7.5, 17.8));
        hand.add(new Area(thumb));
        return hand;
    }

    /**
     * @return what the icon of a prototype depends on beside its class: its colors and thickness (the marker's tool shows the
     *         pen chosen)
     */
    private static List<Object> getState(Object element)
    {
        List<Object> state = new ArrayList<Object>();
        if (element instanceof IColorable)
        {
            IColorable colorable = (IColorable) element;
            state.add(colorable.getBorderColor());
            state.add(colorable.getBackgroundColor());
            state.add(colorable.getTextColor());
        }
        if (element instanceof AbstractNode)
        {
            state.add(((AbstractNode) element).getBorderWidth());
        }
        if (element instanceof AbstractEdge)
        {
            state.add(((AbstractEdge) element).getBorderWidth());
        }
        return state;
    }

    /**
     * Keeps the drawing of a prototype in an image, at the scale of the screen, drawn again only when the theme, the scale or
     * the prototype's style change: a side bar redraws its icons at each hover of a button, and drawing a prototype (its texts,
     * an edge's path) is slow in the browser
     */
    private static final class CachedIcon implements Icon
    {
        private final Icon drawnIcon;
        private final Supplier<List<Object>> state;
        private BufferedImage image;
        private List<Object> imageKey;

        CachedIcon(Icon drawnIcon, Supplier<List<Object>> state)
        {
            this.drawnIcon = drawnIcon;
            this.state = state;
        }

        @Override
        public int getIconWidth()
        {
            return this.drawnIcon.getIconWidth();
        }

        @Override
        public int getIconHeight()
        {
            return this.drawnIcon.getIconHeight();
        }

        @Override
        public void paintIcon(Component c, Graphics screen, int x, int y)
        {
            Graphics2D g2 = (Graphics2D) screen.create();
            try
            {
                AffineTransform transform = g2.getTransform();
                if (transform.getShearX() != 0 || transform.getShearY() != 0 || transform.getScaleX() <= 0
                        || transform.getScaleY() <= 0)
                {
                    this.drawnIcon.paintIcon(c, g2, x, y);
                    return;
                }
                double scaleX = transform.getScaleX();
                double scaleY = transform.getScaleY();
                List<Object> key = Arrays.asList(ThemeManager.getInstance().getTheme(), scaleX, scaleY, this.state.get());
                if (this.image == null || !key.equals(this.imageKey))
                {
                    int width = (int) Math.ceil(getIconWidth() * scaleX);
                    int height = (int) Math.ceil(getIconHeight() * scaleY);
                    BufferedImage newImage = new BufferedImage(Math.max(1, width), Math.max(1, height), BufferedImage.TYPE_INT_ARGB);
                    Graphics2D imageGraphics = newImage.createGraphics();
                    try
                    {
                        imageGraphics.scale(scaleX, scaleY);
                        this.drawnIcon.paintIcon(c, imageGraphics, 0, 0);
                    }
                    finally
                    {
                        imageGraphics.dispose();
                    }
                    this.image = newImage;
                    this.imageKey = key;
                }
                Point2D origin = transform.transform(new Point2D.Double(x, y), null);
                g2.setTransform(new AffineTransform());
                g2.drawImage(this.image, (int) Math.round(origin.getX()), (int) Math.round(origin.getY()), null);
            }
            finally
            {
                g2.dispose();
            }
        }
    }

    /**
     * @return tool's icon
     */
    public Icon getIcon()
    {
        return icon;
    }

    /**
     * @return tool's label
     */
    public String getLabel()
    {
        return label;
    }

    /**
     * @return what it is for, shown as its tool tip: its name unless the diagram tells more
     */
    public String getDescription()
    {
        return this.description == null ? this.label : this.description;
    }

    /**
     * @return node_old or edge associated with this tool
     */
    public Object getNodeOrEdge()
    {
        return nodeOrEdge;
    }

    private Object nodeOrEdge;
    private Icon icon;
    private String label;
    private String description;
    private static final int ICON_SIZE = 20;
    private static final int LARGE_ICON_SIZE = 32;
    /** Left around a node in its icon, both sides together */
    private static final int MARGINS = 4;
    private static final double SELECTION_ICON_SCALE = 0.75;
    /** Length of the edge drawn in a tool icon, before scaling: arrow heads stay readable */
    private static final int EDGE_ICON_LENGTH = 34;
    public static final GraphTool SELECTION_TOOL = new GraphTool(createArrow(), "grabber.tooltip");
    /** Selects by lasso wherever the drag starts, upon the elements too (see SelectByLassoBehavior) */
    public static final GraphTool LASSO_TOOL = new GraphTool(createLasso(), "lasso.tooltip");
    /** Moves the view (see DragGraphBehavior) */
    public static final GraphTool NAVIGATION_TOOL = new GraphTool(createHand(), "navigation.tooltip");
}
