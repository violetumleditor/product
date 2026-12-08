package com.horstmann.violet.workspace.editorpart;

import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.geom.AffineTransform;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.awt.image.DataBufferInt;
import java.awt.image.WritableRaster;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The drawing of the diagram on the screen, cut into square tiles placed on the diagram itself rather than on the visible part: when
 * the view moves (drag of the view, inertia, scroll bars, wheel), the tiles already drawn are only copied, and only those coming
 * into view are drawn, in one pass. They are kept as long as what they show stays the same (see the key given to
 * {@link #paint(Graphics2D, Rectangle, Point, List, Painter)}), within a memory budget.
 * <p>
 * The tiles are in device pixels, so that they are copied pixel for pixel: a tile is drawn with the transform of the screen up to
 * whole pixels, so it holds exactly the pixels the diagram would have there if drawn directly. With a screen scale that moves the
 * diagram by a fraction of a pixel when the view moves (125 %, phones), the tiles all keep the fraction of pixel they were drawn
 * with and are copied to the nearest whole pixel: the diagram may be shown up to half a pixel of the screen away from its exact
 * place until it changes, which can't be seen.
 */
class DiagramTiles
{
    /**
     * Draws what the tiles show
     */
    interface Painter
    {
        /**
         * @param g2 graphics in the coordinates of the editor, clipped to the part to draw (larger than the visible part)
         */
        void paint(Graphics2D g2);
    }

    /**
     * Paints the visible part of the editor from the tiles, drawing first those it lacks
     *
     * @param g2 the graphics of the editor, in its coordinates, left unchanged
     * @param visible the visible part of the editor, in its coordinates
     * @param whole the whole editor (its drawing area), in its coordinates: where tiles may be drawn ahead, see
     *        {@link #drawAhead(List, Painter, long)}
     * @param origin where the top left corner of the editor is on the diagram, in whole pixels (zoomed graph coordinates)
     * @param contentKey what the drawing depends on besides its place (zoom, theme, graph, its changes...): the tiles drawn for
     *        another key are forgotten
     * @param painter draws a part of the diagram
     * @return false if nothing was painted: the transform of the screen turns or flips the drawing, which tiles can't follow
     */
    boolean paint(Graphics2D g2, Rectangle visible, Rectangle whole, Point origin, List<Object> contentKey, Painter painter)
    {
        return paint(g2, visible, whole, origin, contentKey, painter, null);
    }

    /**
     * Paints as {@link #paint(Graphics2D, Rectangle, Rectangle, Point, List, Painter)}, but the tiles missing in view are not
     * drawn now when a placeholder is given: their places are painted by it (the background and the grid), and the tiles are left
     * to {@link #drawAhead(List, Painter, long)}, the visible ones first. For the drag of a scroll bar's thumb, which moves the
     * view several times faster than the hand: drawing what came into view at each step made the scroll bars jerky in the web
     * version (user's report, 2026-12-08), whereas the view now follows the thumb at once and the diagram fills in a moment later.
     *
     * @param placeholder paints what stands for a missing tile, in the coordinates of the editor; null to draw the missing tiles
     */
    boolean paint(Graphics2D g2, Rectangle visible, Rectangle whole, Point origin, List<Object> contentKey, Painter painter,
            Painter placeholder)
    {
        AffineTransform screen = g2.getTransform();
        int otherThanScale = screen.getType()
                & ~(AffineTransform.TYPE_TRANSLATION | AffineTransform.TYPE_UNIFORM_SCALE | AffineTransform.TYPE_GENERAL_SCALE);
        if (otherThanScale != 0 || screen.getScaleX() <= 0 || screen.getScaleY() <= 0)
        {
            clear();
            return false;
        }
        // Device pixel = tile pixel + (shiftX, shiftY), whatever the place of the view: the editor moves in its viewport, the
        // diagram stays where it is on the editor plus its origin
        double offsetX = screen.getTranslateX() - screen.getScaleX() * origin.x;
        double offsetY = screen.getTranslateY() - screen.getScaleY() * origin.y;
        List<Object> key = Arrays.asList(screen.getScaleX(), screen.getScaleY(), contentKey);
        if (!key.equals(this.key))
        {
            clear();
            this.key = key;
            this.fractionX = offsetX - Math.floor(offsetX);
            this.fractionY = offsetY - Math.floor(offsetY);
        }
        int shiftX = (int) Math.round(offsetX - this.fractionX);
        int shiftY = (int) Math.round(offsetY - this.fractionY);
        // Zero unless the screen scale moved the diagram by a fraction of a pixel since the tiles were started
        double residualX = getResidual(offsetX - shiftX - this.fractionX);
        double residualY = getResidual(offsetY - shiftY - this.fractionY);
        Rectangle clip = g2.getClipBounds();
        Rectangle painted = clip == null ? new Rectangle(visible) : clip.intersection(visible);
        if (painted.isEmpty())
        {
            return true;
        }
        Rectangle device = screen.createTransformedShape(painted).getBounds();
        int firstColumn = Math.floorDiv(device.x - shiftX, TILE_SIZE);
        int lastColumn = Math.floorDiv(device.x + device.width - 1 - shiftX, TILE_SIZE);
        int firstRow = Math.floorDiv(device.y - shiftY, TILE_SIZE);
        int lastRow = Math.floorDiv(device.y + device.height - 1 - shiftY, TILE_SIZE);
        if (!this.changes.isEmpty())
        {
            drawChanges(firstColumn, lastColumn, firstRow, lastRow, screen, shiftX + residualX, shiftY + residualY, painter);
        }
        if (placeholder == null)
        {
            drawMissingTiles(firstColumn, lastColumn, firstRow, lastRow, screen, shiftX + residualX, shiftY + residualY, painter);
        }
        Graphics2D copyGraphics = (Graphics2D) g2.create();
        long perfStart = System.nanoTime();
        try
        {
            // In device pixels; the clip stays the one of the editor
            copyGraphics.setTransform(new AffineTransform());
            if (placeholder != null)
            {
                // Once for all the missing tiles, under the tiles copied: one fill instead of one for each missing tile
                Rectangle missing = null;
                for (int row = firstRow; row <= lastRow; row++)
                {
                    for (int column = firstColumn; column <= lastColumn; column++)
                    {
                        if (!this.tiles.containsKey(getTileKey(column, row)))
                        {
                            Rectangle place = new Rectangle(column * TILE_SIZE + shiftX, row * TILE_SIZE + shiftY, TILE_SIZE, TILE_SIZE);
                            missing = missing == null ? place : missing.union(place);
                        }
                    }
                }
                if (missing != null)
                {
                    paintPlaceholder(g2, screen, missing, placeholder);
                }
            }
            for (int row = firstRow; row <= lastRow; row++)
            {
                for (int column = firstColumn; column <= lastColumn; column++)
                {
                    BufferedImage tile = this.tiles.get(getTileKey(column, row));
                    if (tile != null)
                    {
                        copyGraphics.drawImage(tile, column * TILE_SIZE + shiftX, row * TILE_SIZE + shiftY, null);
                    }
                }
            }
        }
        finally
        {
            copyGraphics.dispose();
            com.horstmann.violet.framework.util.PerfOverlay.time(" copy+placeh.", System.nanoTime() - perfStart);
        }
        Rectangle visibleOnDevice = screen.createTransformedShape(visible).getBounds();
        rememberViewForDrawingAhead(visibleOnDevice, screen.createTransformedShape(whole).getBounds(), screen, shiftX + residualX,
                shiftY + residualY, shiftX, shiftY);
        forgetOldest(getKeptTiles(visibleOnDevice));
        return true;
    }

    /**
     * Paints the placeholder of a missing tile, clipped to its place
     *
     * @param device the place of the tile, in device pixels
     */
    private static void paintPlaceholder(Graphics2D g2, AffineTransform screen, Rectangle device, Painter placeholder)
    {
        Graphics2D placeholderGraphics = (Graphics2D) g2.create();
        long start = System.nanoTime();
        try
        {
            AffineTransform toEditor = screen.createInverse();
            // A rectangle (scale and translation only): a clip of any shape made the fill several times slower in the web version
            placeholderGraphics.clip(toEditor.createTransformedShape(device).getBounds2D());
            placeholder.paint(placeholderGraphics);
        }
        catch (java.awt.geom.NoninvertibleTransformException e)
        {
            // Not for a screen: its scale is positive
        }
        finally
        {
            placeholderGraphics.dispose();
            com.horstmann.violet.framework.util.PerfOverlay.time(" placeholder", System.nanoTime() - start);
        }
    }

    /**
     * @return how many tiles are kept: those of the view and a ring around it, with the rows (or columns) drawn ahead in the
     *         direction the view moves, or 1.5 view if more
     */
    private int getKeptTiles(Rectangle visibleOnDevice)
    {
        int columns = visibleOnDevice.width / TILE_SIZE + 2;
        int rows = visibleOnDevice.height / TILE_SIZE + 2;
        int withRing = (columns + 2) * (rows + 2) + AHEAD * Math.max(columns + 2, rows + 2);
        return Math.max(MIN_KEPT_TILES, Math.max(columns * rows * KEPT_VIEWS_PERCENT / 100, withRing));
    }

    /**
     * Remembers where the view is, and where it goes, for {@link #drawAhead(List, Painter, long)}
     */
    private void rememberViewForDrawingAhead(Rectangle visibleOnDevice, Rectangle wholeOnDevice, AffineTransform screen, double shiftX,
            double shiftY, int wholeShiftX, int wholeShiftY)
    {
        int firstColumn = Math.floorDiv(visibleOnDevice.x - wholeShiftX, TILE_SIZE);
        int lastColumn = Math.floorDiv(visibleOnDevice.x + visibleOnDevice.width - 1 - wholeShiftX, TILE_SIZE);
        int firstRow = Math.floorDiv(visibleOnDevice.y - wholeShiftY, TILE_SIZE);
        int lastRow = Math.floorDiv(visibleOnDevice.y + visibleOnDevice.height - 1 - wholeShiftY, TILE_SIZE);
        // In pixels of the tiles, which stay on the diagram: the device place of the view doesn't change when it scrolls
        Point viewOnTiles = new Point(visibleOnDevice.x - wholeShiftX, visibleOnDevice.y - wholeShiftY);
        if (this.viewOnTiles != null)
        {
            // The direction of the last move of the view keeps its value while the view stays still
            int moveX = viewOnTiles.x - this.viewOnTiles.x;
            int moveY = viewOnTiles.y - this.viewOnTiles.y;
            if (moveX != 0 || moveY != 0)
            {
                this.directionX = Math.abs(moveX) >= Math.abs(moveY) / 2 ? Integer.signum(moveX) : 0;
                this.directionY = Math.abs(moveY) >= Math.abs(moveX) / 2 ? Integer.signum(moveY) : 0;
            }
        }
        this.viewOnTiles = viewOnTiles;
        this.viewTiles = new Rectangle(firstColumn, firstRow, lastColumn - firstColumn + 1, lastRow - firstRow + 1);
        this.wholeTiles = new Rectangle(Math.floorDiv(wholeOnDevice.x - wholeShiftX, TILE_SIZE),
                Math.floorDiv(wholeOnDevice.y - wholeShiftY, TILE_SIZE), 0, 0);
        this.wholeTiles.add(new Point(Math.floorDiv(wholeOnDevice.x + wholeOnDevice.width - 1 - wholeShiftX, TILE_SIZE),
                Math.floorDiv(wholeOnDevice.y + wholeOnDevice.height - 1 - wholeShiftY, TILE_SIZE)));
        this.lastScreen = new AffineTransform(screen);
        this.lastShiftX = shiftX;
        this.lastShiftY = shiftY;
    }

    /**
     * Draws, while the editor has nothing else to do, the tiles just outside the view (a ring of one tile, and {@link #AHEAD}
     * rows or columns in the direction the view last moved), so that a move of the view only copies tiles: the scroll bars move
     * the view several times faster than the hand (the thumb covers the whole diagram), and each band of tiles coming into view
     * drawn at that moment was a jolt (user's report, 2026-12-08: scroll bars jerky in the web version on a large diagram, the
     * navigation tool smooth). The same pixels as tiles drawn by a paint: same transform, same painter.
     *
     * @param contentKey the content shown now: nothing is drawn unless the tiles are those of this content
     * @param painter as for {@link #paint(Graphics2D, Rectangle, Rectangle, Point, List, Painter)}
     * @param budgetNanos the time to take (at least one band of tiles is drawn, at most {@link #AHEAD_TILES_AT_ONCE} tiles)
     * @return true while tiles remain to be drawn ahead
     */
    boolean drawAhead(List<Object> contentKey, Painter painter, long budgetNanos)
    {
        if (this.key == null || this.viewTiles == null || !this.key.get(2).equals(contentKey) || !this.changes.isEmpty())
        {
            return false;
        }
        long start = System.nanoTime();
        boolean isDrawn = false;
        for (Rectangle aBand : getTilesAhead())
        {
            // A band is one row or one column: its first missing tiles in a row drawn together, a few at a time
            boolean isRow = aBand.height == 1;
            int length = isRow ? aBand.width : aBand.height;
            int first = -1;
            int count = 0;
            for (int i = 0; i < length && count < AHEAD_TILES_AT_ONCE; i++)
            {
                int column = isRow ? aBand.x + i : aBand.x;
                int row = isRow ? aBand.y : aBand.y + i;
                if (this.tiles.containsKey(getTileKey(column, row)))
                {
                    if (count > 0)
                    {
                        break;
                    }
                    continue;
                }
                if (count == 0)
                {
                    first = i;
                }
                count++;
            }
            if (count == 0)
            {
                continue;
            }
            int left = isRow ? aBand.x + first : aBand.x;
            int top = isRow ? aBand.y : aBand.y + first;
            drawTiles(left, top, isRow ? count : 1, isRow ? 1 : count, this.lastScreen, this.lastShiftX, this.lastShiftY, painter);
            isDrawn = true;
            Rectangle drawn = new Rectangle(left, top, isRow ? count : 1, isRow ? 1 : count);
            if (this.viewTiles.intersects(drawn))
            {
                this.isViewDrawnAhead = true;
                Rectangle drawnPixels = new Rectangle(drawn.x * TILE_SIZE, drawn.y * TILE_SIZE, drawn.width * TILE_SIZE,
                        drawn.height * TILE_SIZE);
                this.viewDrawnAhead = this.viewDrawnAhead == null ? drawnPixels : this.viewDrawnAhead.union(drawnPixels);
            }
            if (System.nanoTime() - start >= budgetNanos)
            {
                return true;
            }
            // The same band may still miss tiles: looked at again from the nearest one
            return drawAhead(contentKey, painter, Math.max(0, budgetNanos - (System.nanoTime() - start)));
        }
        return isDrawn;
    }

    /**
     * @return true if {@link #drawAhead(List, Painter, long)} drew tiles of the view (left out by a paint with a placeholder) since
     *         the last call: the view is to be painted again
     */
    boolean takeViewDrawnAhead()
    {
        boolean isDrawn = this.isViewDrawnAhead;
        this.isViewDrawnAhead = false;
        this.viewDrawnAhead = null;
        return isDrawn;
    }

    /**
     * @return where the tiles of the view drawn by {@link #drawAhead(List, Painter, long)} since the last call lie, in the
     *         coordinates of the editor (with a pixel around), or null if none: only that part is to be painted again (each tile
     *         drawn while the thumb of a scroll bar is held used to paint the whole view again, copying every tile of it)
     * @param origin the origin of the editor's drawing area
     */
    java.awt.geom.Rectangle2D takeViewDrawnAheadOnEditor(Point origin)
    {
        Rectangle drawn = this.viewDrawnAhead;
        this.isViewDrawnAhead = false;
        this.viewDrawnAhead = null;
        if (drawn == null || this.key == null)
        {
            return null;
        }
        // Tile pixel = scale x (editor point + origin) + fraction (see paint)
        double scaleX = (Double) this.key.get(0);
        double scaleY = (Double) this.key.get(1);
        double x = (drawn.x - this.fractionX) / scaleX - origin.x;
        double y = (drawn.y - this.fractionY) / scaleY - origin.y;
        return new java.awt.geom.Rectangle2D.Double(x - 1, y - 1, drawn.width / scaleX + 2, drawn.height / scaleY + 2);
    }

    /**
     * @return the bands of tiles to draw ahead, nearest first: the missing tiles of the view, the rows (or columns) in the direction the view last moved, then the
     *         ring around the view; only within the editor
     */
    private List<Rectangle> getTilesAhead()
    {
        List<Rectangle> bands = new ArrayList<Rectangle>();
        Rectangle view = this.viewTiles;
        // The tiles of the view left out by a paint with a placeholder first
        for (int row = view.y; row < view.y + view.height; row++)
        {
            bands.add(new Rectangle(view.x, row, view.width, 1));
        }
        int left = view.x - 1;
        int right = view.x + view.width;
        int top = view.y - 1;
        int bottom = view.y + view.height;
        for (int i = 1; i <= AHEAD; i++)
        {
            if (this.directionY > 0)
            {
                bands.add(new Rectangle(left, view.y + view.height - 1 + i, right - left + 1, 1));
            }
            else if (this.directionY < 0)
            {
                bands.add(new Rectangle(left, view.y - i, right - left + 1, 1));
            }
            if (this.directionX > 0)
            {
                bands.add(new Rectangle(view.x + view.width - 1 + i, top, 1, bottom - top + 1));
            }
            else if (this.directionX < 0)
            {
                bands.add(new Rectangle(view.x - i, top, 1, bottom - top + 1));
            }
        }
        bands.add(new Rectangle(left, bottom, right - left + 1, 1));
        bands.add(new Rectangle(left, top, right - left + 1, 1));
        bands.add(new Rectangle(right, top, 1, bottom - top + 1));
        bands.add(new Rectangle(left, top, 1, bottom - top + 1));
        List<Rectangle> inEditor = new ArrayList<Rectangle>();
        Rectangle whole = new Rectangle(this.wholeTiles.x, this.wholeTiles.y, this.wholeTiles.width + 1, this.wholeTiles.height + 1);
        for (Rectangle aBand : bands)
        {
            Rectangle part = aBand.intersection(whole);
            if (!part.isEmpty())
            {
                inEditor.add(part);
            }
        }
        return inEditor;
    }

    /**
     * Takes the tiles drawn for a content as those of another one that differs only in some places: at the next paint, these places
     * are drawn again on the tiles in view (a few elements to draw instead of the whole view), and the other tiles touching them
     * are forgotten. Nothing happens if the tiles are not those of the first content.
     *
     * @param fromContentKey the content the tiles show
     * @param toContentKey the content they show once these places are drawn again
     * @param changes where both contents may differ, in pixels of the diagram (zoomed graph coordinates)
     */
    void reuse(List<Object> fromContentKey, List<Object> toContentKey, List<Rectangle2D> changes)
    {
        if (this.key == null || !this.key.get(2).equals(fromContentKey))
        {
            return;
        }
        this.key = Arrays.asList(this.key.get(0), this.key.get(1), toContentKey);
        this.changes.addAll(changes);
    }

    /**
     * Forgets every tile
     */
    void clear()
    {
        this.tiles.clear();
        this.changes.clear();
        this.key = null;
        this.viewTiles = null;
        this.viewOnTiles = null;
        this.viewDrawnAhead = null;
    }

    /**
     * @return the number of tiles kept, for the tests
     */
    int getTileCount()
    {
        return this.tiles.size();
    }

    /**
     * Draws again the places told by {@link #reuse(List, List, List)} on the tiles of these columns and rows: on each tile, the
     * rectangle around the places it holds; the other tiles touching them are forgotten, and so are all of them if that would be
     * nearly as long as drawing them whole
     */
    private void drawChanges(int firstColumn, int lastColumn, int firstRow, int lastRow, AffineTransform screen, double shiftX,
            double shiftY, Painter painter)
    {
        double scaleX = (Double) this.key.get(0);
        double scaleY = (Double) this.key.get(1);
        Map<Long, Rectangle> parts = new HashMap<Long, Rectangle>();
        for (Rectangle2D aChange : this.changes)
        {
            // In pixels of the tiles, with some more for the antialiasing and the rounding of a fractional screen scale
            int left = (int) Math.floor(aChange.getMinX() * scaleX + this.fractionX) - CHANGE_MARGIN;
            int top = (int) Math.floor(aChange.getMinY() * scaleY + this.fractionY) - CHANGE_MARGIN;
            int right = (int) Math.ceil(aChange.getMaxX() * scaleX + this.fractionX) + CHANGE_MARGIN;
            int bottom = (int) Math.ceil(aChange.getMaxY() * scaleY + this.fractionY) + CHANGE_MARGIN;
            Rectangle change = new Rectangle(left, top, right - left, bottom - top);
            for (int row = Math.floorDiv(top, TILE_SIZE); row <= Math.floorDiv(bottom - 1, TILE_SIZE); row++)
            {
                for (int column = Math.floorDiv(left, TILE_SIZE); column <= Math.floorDiv(right - 1, TILE_SIZE); column++)
                {
                    long tileKey = getTileKey(column, row);
                    if (this.tiles.containsKey(tileKey))
                    {
                        Rectangle part = change.intersection(new Rectangle(column * TILE_SIZE, row * TILE_SIZE, TILE_SIZE, TILE_SIZE));
                        parts.merge(tileKey, part, Rectangle::union);
                    }
                }
            }
        }
        this.changes.clear();
        long changedArea = 0;
        for (Rectangle aPart : parts.values())
        {
            changedArea += (long) aPart.width * aPart.height;
        }
        long viewArea = (long) (lastColumn - firstColumn + 1) * (lastRow - firstRow + 1) * TILE_SIZE * TILE_SIZE;
        boolean isDrawnOnTiles = changedArea * 2 < viewArea;
        for (Map.Entry<Long, Rectangle> anEntry : parts.entrySet())
        {
            long tileKey = anEntry.getKey();
            int column = (int) (tileKey >> 32);
            int row = (int) tileKey;
            if (!isDrawnOnTiles || column < firstColumn || column > lastColumn || row < firstRow || row > lastRow)
            {
                this.tiles.remove(tileKey);
                continue;
            }
            Rectangle part = anEntry.getValue();
            Graphics2D tileGraphics = this.tiles.get(tileKey).createGraphics();
            try
            {
                // Background, grid and elements again in this part: the same pixels as the whole tile drawn again
                tileGraphics.setClip(part.x - column * TILE_SIZE, part.y - row * TILE_SIZE, part.width, part.height);
                tileGraphics.translate(-(column * TILE_SIZE + shiftX), -(row * TILE_SIZE + shiftY));
                tileGraphics.transform(screen);
                painter.paint(tileGraphics);
            }
            finally
            {
                tileGraphics.dispose();
            }
        }
    }

    /**
     * Draws the tiles missing in these columns and rows, together: in one pass over the diagram when they form a rectangle (the
     * whole view, or a band coming into view), else in a few passes, each on a part of them that nearly forms one
     */
    private void drawMissingTiles(int firstColumn, int lastColumn, int firstRow, int lastRow, AffineTransform screen, double shiftX,
            double shiftY, Painter painter)
    {
        int left = Integer.MAX_VALUE;
        int right = Integer.MIN_VALUE;
        int top = Integer.MAX_VALUE;
        int bottom = Integer.MIN_VALUE;
        int missing = 0;
        for (int row = firstRow; row <= lastRow; row++)
        {
            for (int column = firstColumn; column <= lastColumn; column++)
            {
                if (!this.tiles.containsKey(getTileKey(column, row)))
                {
                    left = Math.min(left, column);
                    right = Math.max(right, column);
                    top = Math.min(top, row);
                    bottom = Math.max(bottom, row);
                    missing++;
                }
            }
        }
        if (missing == 0)
        {
            return;
        }
        int columns = right - left + 1;
        int rows = bottom - top + 1;
        if (missing * 4 >= columns * rows * 3 || columns * rows <= 2)
        {
            drawTiles(left, top, columns, rows, screen, shiftX, shiftY, painter);
            return;
        }
        // An L when the view moves diagonally: its two arms apart
        if (columns >= rows)
        {
            int middle = left + columns / 2;
            drawMissingTiles(left, middle - 1, top, bottom, screen, shiftX, shiftY, painter);
            drawMissingTiles(middle, right, top, bottom, screen, shiftX, shiftY, painter);
        }
        else
        {
            int middle = top + rows / 2;
            drawMissingTiles(left, right, top, middle - 1, screen, shiftX, shiftY, painter);
            drawMissingTiles(left, right, middle, bottom, screen, shiftX, shiftY, painter);
        }
    }

    /**
     * Draws a rectangle of tiles in one image, which they then share
     */
    private void drawTiles(int left, int top, int columns, int rows, AffineTransform screen, double shiftX, double shiftY,
            Painter painter)
    {
        long perfStart = System.nanoTime();
        try
        {
            drawTilesNow(left, top, columns, rows, screen, shiftX, shiftY, painter);
        }
        finally
        {
            com.horstmann.violet.framework.util.PerfOverlay.time(" tiles drawn", System.nanoTime() - perfStart);
        }
    }

    private void drawTilesNow(int left, int top, int columns, int rows, AffineTransform screen, double shiftX, double shiftY,
            Painter painter)
    {
        int width = columns * TILE_SIZE;
        int height = rows * TILE_SIZE;
        com.horstmann.violet.framework.util.PerfOverlay.countTiles(columns * rows);
        // Opaque: the background covers what is shown of it, and an opaque image is copied faster
        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        Graphics2D imageGraphics = image.createGraphics();
        try
        {
            // Clip first, in pixels of the image: the elements out of it are skipped
            imageGraphics.setClip(0, 0, width, height);
            imageGraphics.translate(-(left * TILE_SIZE + shiftX), -(top * TILE_SIZE + shiftY));
            imageGraphics.transform(screen);
            painter.paint(imageGraphics);
        }
        finally
        {
            imageGraphics.dispose();
        }
        if (columns * rows == 1)
        {
            this.tiles.put(getTileKey(left, top), image);
            return;
        }
        int[] pixels = ((DataBufferInt) image.getRaster().getDataBuffer()).getData();
        for (int row = 0; row < rows; row++)
        {
            for (int column = 0; column < columns; column++)
            {
                this.tiles.put(getTileKey(left + column, top + row), copyTile(pixels, width, column, row));
            }
        }
    }

    /**
     * Copies a tile out of the image drawn for several: a sub-image would share the whole image, kept in memory as long as any of
     * its tiles is, whatever the budget of {@link #forgetOldest(int)} (in a web browser, several views of images kept for a few
     * tiles each)
     *
     * @param pixels the pixels of the image, one int each (opaque RGB)
     * @param width the width of the image
     */
    private static BufferedImage copyTile(int[] pixels, int width, int column, int row)
    {
        BufferedImage tile = new BufferedImage(TILE_SIZE, TILE_SIZE, BufferedImage.TYPE_INT_RGB);
        // Through the raster, never its array: the tile stays an image the screen pipeline may keep accelerated
        WritableRaster raster = tile.getRaster();
        int[] line = new int[TILE_SIZE];
        int from = row * TILE_SIZE * width + column * TILE_SIZE;
        for (int y = 0; y < TILE_SIZE; y++)
        {
            System.arraycopy(pixels, from + y * width, line, 0, TILE_SIZE);
            raster.setDataElements(0, y, TILE_SIZE, 1, line);
        }
        return tile;
    }

    /**
     * Forgets the tiles used the longest time ago beyond this number
     */
    private void forgetOldest(int maxTiles)
    {
        Iterator<Map.Entry<Long, BufferedImage>> iterator = this.tiles.entrySet().iterator();
        int excess = this.tiles.size() - maxTiles;
        while (excess > 0 && iterator.hasNext())
        {
            iterator.next();
            iterator.remove();
            excess--;
        }
    }

    /**
     * @return this difference, or 0 if it only comes from the rounding of the computations
     */
    private static double getResidual(double difference)
    {
        return Math.abs(difference) < 1e-6 ? 0 : difference;
    }

    private static long getTileKey(int column, int row)
    {
        return ((long) column << 32) | (row & 0xffffffffL);
    }

    /** Side of a tile, in device pixels */
    static final int TILE_SIZE = 256;

    /** Tiles kept, as a part of the view: what was just left stays at hand when the view comes back */
    private static final int KEPT_VIEWS_PERCENT = 150;

    private static final int MIN_KEPT_TILES = 32;

    /** Rows or columns of tiles drawn ahead in the direction the view moves, see {@link #drawAhead(List, Painter, long)} */
    private static final int AHEAD = 2;

    /** Most tiles drawn ahead in one pass over the diagram: a short pause each time */
    private static final int AHEAD_TILES_AT_ONCE = 1;

    /** The tiles of the view at the last paint: column, row, numbers of columns and rows */
    private Rectangle viewTiles;

    /** The top left corner of the view at the last paint, in pixels of the tiles */
    private Point viewOnTiles;

    /** The tiles of the whole editor at the last paint: first and last column, first and last row (width and height = last - first) */
    private Rectangle wholeTiles;

    /** See {@link #takeViewDrawnAhead()} */
    private boolean isViewDrawnAhead;

    /** The tiles of the view drawn ahead since they were last shown, in tile pixels */
    private Rectangle viewDrawnAhead;

    /** Direction of the last move of the view, -1, 0 or 1 on each axis */
    private int directionX;

    private int directionY;

    /** The transform of the screen and the shifts of the last paint, to draw tiles ahead the same way */
    private AffineTransform lastScreen;

    private double lastShiftX;

    private double lastShiftY;

    /** Pixels drawn again around a changed place: antialiasing, rounding of a fractional screen scale */
    private static final int CHANGE_MARGIN = 2;

    /** What the tiles were drawn for: screen scale, then the content key */
    private List<Object> key;

    /** The fraction of pixel of the diagram on the tiles, that of the screen when they were started */
    private double fractionX;

    private double fractionY;

    /** Places to draw again on the tiles at the next paint, see {@link #reuse(List, List, List)} */
    private final List<Rectangle2D> changes = new ArrayList<Rectangle2D>();

    /** By place, the tile used the longest time ago first */
    private final LinkedHashMap<Long, BufferedImage> tiles = new LinkedHashMap<Long, BufferedImage>(64, 0.75f, true);
}
