/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.framework.shape;

import java.awt.Graphics2D;
import java.awt.geom.AffineTransform;
import java.awt.geom.Area;
import java.awt.geom.Path2D;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.util.List;

/**
 * A shape of a library, drawn by a ShapeNode. Each node has its own instance, sized by {@link #setSize}; what depends on the size
 * (placement, drawing) is given in the coordinates of the shape, from (0, 0). The node keeps its location and rotation.
 */
public interface IShape
{
    // Identity

    /**
     * @return the English name, the one a diagram knows the shape by
     */
    String getName();

    /**
     * @return the name in the language of the user interface (tool, tile)
     */
    String getLocalizedName();

    /**
     * @return the shape as self-contained text, which the node copies into the diagram
     */
    String getSource();

    // Creation and role

    double getDefaultWidth();

    double getDefaultHeight();

    /**
     * @return true if it lies in background and carries what it surrounds
     */
    boolean isBackground();

    /**
     * @return true if its texts stay upright when it turns
     */
    boolean isUprightText();

    /**
     * @return true if links attach anywhere on the drawing, false if only on its connection pins
     */
    boolean isContourLinked();

    /**
     * @return true if its lines take the color of the links while the node keeps the default colors
     */
    boolean isLinkColored();

    /**
     * @return true if the user may make it a container and give its lines a style (imported shapes; the shapes of the
     *         diagrams are drawn as designed)
     */
    boolean isRestylable();

    // Declarations (empty for a shape that has none)

    List<ShapeTextZone> getTextZones();

    List<ShapeLabel> getLabels();

    // Handles (empty for a shape that has none)

    /**
     * @return its handles where they stand, in the order of the library
     */
    List<ShapeHandle> getHandles();

    /**
     * Puts a handle where it stands now (the one of the same letter is replaced)
     */
    void setHandle(ShapeHandle handle);

    // Parts ("Ungroup")

    /**
     * @return the shapes it is made of, one level down, each lying within this shape at its current size (see
     *         {@link #getBounds()}); empty if it can't be split
     */
    List<IShape> getParts();

    // Size and placement

    /**
     * Sizes the shape to its node (width and height before any rotation)
     */
    void setSize(double width, double height);

    /**
     * @return its frame, holding all its parts: (0, 0, width, height) for the shape of a node; for a part given by
     *         {@link #getParts()}, its place within the shape it comes from. Text zones lying outside may go beyond it.
     */
    Rectangle2D getBounds();

    /**
     * @return its contour: what is filled with the background
     */
    Path2D getOutline();

    /**
     * @return what is drawn, as one area (no text): where the links stop
     */
    Area getDrawnArea();

    /**
     * @return {@link #getDrawnArea()} as polygons, finely enough that a link grazing a thin curved line still meets it
     */
    Path2D getDrawnOutline();

    /**
     * @return the convex hull of {@link #getDrawnArea()}: where a link aiming between separate parts stops
     */
    Path2D getDrawnHull();

    /**
     * @return the areas of the text zones, in the order of {@link #getTextZones()}
     */
    List<Rectangle2D> getTextZoneAreas();

    /**
     * @return the areas of the labels, in the order of {@link #getLabels()}
     */
    List<Rectangle2D> getLabelAreas();

    List<ShapeConnectionPin> getConnectionPins();

    /**
     * @return where the handles are drawn, in the order of {@link #getHandles()}
     */
    List<Point2D> getHandlePoints();

    // Drawing

    /**
     * Draws the shape at its size, through the transform of its node, in the colors chosen for the node
     */
    void draw(Graphics2D g2, AffineTransform toGraph, ShapeColors colors);
}
