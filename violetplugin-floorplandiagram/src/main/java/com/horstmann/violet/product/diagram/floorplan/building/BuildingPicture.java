package com.horstmann.violet.product.diagram.floorplan.building;

import java.awt.Cursor;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.AffineTransform;
import java.awt.geom.NoninvertibleTransformException;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import javax.swing.SwingUtilities;
import javax.swing.Timer;

import com.horstmann.violet.framework.theme.ITheme;
import com.horstmann.violet.framework.theme.ThemeManager;
import com.horstmann.violet.framework.util.ScreenDrawing;

/**
 * A small picture in the panel of the building: the volume or the section while a plan is drawn, or the plan while this one is
 * enlarged. It follows the changes of the plan while they are made, as often as its drawing is fast. A double click enlarges what it
 * shows, whatever it is; a click on a storey shows its plan, a drag turns the volume.
 */
final class BuildingPicture extends PanelComponent
{
    /**
     * @param onPlanChosen given the plan of the storey clicked
     * @param onEnlarged given the sheet to show in the large view, on a double click
     * @param onMoved run once the storeys are drawn elsewhere
     */
    BuildingPicture(IBuilding building, Consumer<PlanSheet> onPlanChosen, Consumer<PlanSheet> onEnlarged, Runnable onMoved)
    {
        this.building = building;
        this.onPlanChosen = onPlanChosen;
        this.onEnlarged = onEnlarged;
        this.onMoved = onMoved;
        this.timer = new Timer(MIN_DELAY, e -> repaintIfChanged());
        this.timer.setRepeats(false);
        MouseAdapter mouse = new PictureMouse();
        addMouseListener(mouse);
        addMouseMotionListener(mouse);
    }

    PlanSheet getSheet()
    {
        return this.sheet;
    }

    void setSheet(PlanSheet newValue)
    {
        if (newValue != this.sheet)
        {
            this.sheet = newValue;
            setToolTipText(PlanDrawing.getString(getTooltipKey()));
        }
        repaintIfChanged();
    }

    private String getTooltipKey()
    {
        return this.sheet instanceof PlanVolume ? "plan.panel.volume.tooltip"
                : this.sheet instanceof PlanSection ? "plan.panel.section.tooltip" : "plan.panel.plan.tooltip";
    }

    /**
     * Something may have changed on the plan: the picture is drawn again soon if so, leaving most of the time to the plan itself
     */
    void update()
    {
        if (!this.timer.isRunning() && isShowing())
        {
            this.timer.setInitialDelay((int) Math.max(MIN_DELAY, Math.min(MAX_DELAY, (this.drawingTime + this.computingTime) * 3)));
            this.timer.start();
        }
    }

    private void repaintIfChanged()
    {
        PlanCache.run(() -> {
            long start = System.nanoTime();
            if (!createKey().equals(this.key))
            {
                // What is drawn is computed there first
                this.computingTime = (System.nanoTime() - start) / 1e6;
                repaint();
            }
        });
    }

    private List<Object> createKey()
    {
        List<Object> newKey = new ArrayList<Object>();
        newKey.add(this.sheet);
        newKey.add(this.building.getSelectedPlan());
        newKey.add(this.sheet == this.building.getActiveSheet());
        newKey.add(this.building.getLevels());
        newKey.add(ThemeManager.getInstance().getTheme());
        newKey.add(this.sheet.getDimensionStylesText());
        newKey.addAll(this.sheet.getDrawingKey());
        return newKey;
    }

    @Override
    protected void paintComponent(Graphics g)
    {
        PlanCache.run(() -> paintPicture(g));
    }

    private void paintPicture(Graphics g)
    {
        Graphics2D g2 = createGraphics(g);
        double pixels = Math.max(1, g2.getTransform().getScaleX());
        int width = (int) Math.ceil(getWidth() * pixels);
        int height = (int) Math.ceil(getHeight() * pixels);
        List<Object> newKey = createKey();
        if (this.image == null || this.image.getWidth() != width || this.image.getHeight() != height || !newKey.equals(this.key))
        {
            long start = System.nanoTime();
            this.image = drawSheet(width, height, pixels);
            this.key = newKey;
            if (!getStoreysPlace().equals(this.laidStoreys))
            {
                this.laidStoreys = getStoreysPlace();
                SwingUtilities.invokeLater(this.onMoved);
            }
            this.drawingTime = (System.nanoTime() - start) / 1e6;
        }
        g2.drawImage(this.image, 0, 0, getWidth(), getHeight(), null);
        if (this.sheet instanceof PlanVolume && ((PlanVolume) this.sheet).isEmpty())
        {
            paintEmptyText(g2, PlanDrawing.getString("plan.volume.empty"));
        }
        else if (this.sheet instanceof PlanSection && ((PlanSection) this.sheet).getLine() == null)
        {
            paintEmptyText(g2, ((PlanSection) this.sheet).getEmptyText());
        }
        g2.setColor(getLineColor());
        g2.drawRect(0, 0, getWidth() - 1, getHeight() - 1);
        if (this.sheet == this.building.getActiveSheet())
        {
            // This one is in the large view too
            g2.setColor(getAccent());
            g2.drawRect(0, 0, getWidth() - 1, getHeight() - 1);
            g2.drawRect(1, 1, getWidth() - 3, getHeight() - 3);
        }
        g2.dispose();
    }

    private void paintEmptyText(Graphics2D g2, String text)
    {
        g2.setFont(getTextFont(false, 12f));
        g2.setColor(getSoftTextColor());
        FontMetrics metrics = g2.getFontMetrics();
        List<String> lines = new ArrayList<String>();
        for (String aWord : text.split(" "))
        {
            int last = lines.size() - 1;
            if (last >= 0 && metrics.stringWidth(lines.get(last) + " " + aWord) < getWidth() - 40)
            {
                lines.set(last, lines.get(last) + " " + aWord);
            }
            else
            {
                lines.add(aWord);
            }
        }
        int y = (getHeight() - lines.size() * metrics.getHeight()) / 2 + metrics.getAscent();
        for (String aLine : lines)
        {
            g2.drawString(aLine, (getWidth() - metrics.stringWidth(aLine)) / 2, y);
            y += metrics.getHeight();
        }
    }

    private BufferedImage drawSheet(int width, int height, double pixels)
    {
        BufferedImage newImage = new BufferedImage(Math.max(1, width), Math.max(1, height), BufferedImage.TYPE_INT_RGB);
        ITheme theme = ThemeManager.getInstance().getTheme();
        Graphics2D g2 = newImage.createGraphics();
        g2.setColor(theme.getDiagramBackgroundColor());
        g2.fillRect(0, 0, width, height);
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        ScreenDrawing.mark(g2);
        this.toFrame = computeFrame();
        double scale = this.toFrame.getScaleX();
        g2.scale(pixels, pixels);
        g2.transform(this.toFrame);
        g2.setColor(java.awt.Color.BLACK);
        this.sheet.drawInFrame(theme.getDiagramGraphics(g2), scale);
        g2.dispose();
        return newImage;
    }

    /**
     * @return where the sheet is drawn in this component
     */
    private AffineTransform computeFrame()
    {
        Rectangle2D bounds = this.sheet.getFrameBounds();
        double scale = Math.min((getWidth() - 2.0 * MARGIN) / Math.max(200, bounds.getWidth()),
                (getHeight() - 2.0 * MARGIN) / Math.max(200, bounds.getHeight()));
        scale = Math.max(1e-3, scale);
        AffineTransform frame = AffineTransform.getTranslateInstance(getWidth() / 2.0, getHeight() / 2.0);
        frame.scale(scale, scale);
        frame.translate(-bounds.getCenterX(), -bounds.getCenterY());
        return frame;
    }

    /**
     * @return how high the storey made from a plan is drawn in this component, not a number if it isn't
     */
    double getStoreyMiddle(PlanSheet plan)
    {
        if (!(this.sheet instanceof PlanSection))
        {
            return Double.NaN;
        }
        double middle = ((PlanSection) this.sheet).getDrawing().getStoreyMiddle(plan);
        return Double.isNaN(middle) ? middle : computeFrame().transform(new Point2D.Double(0, middle), null).getY();
    }

    private List<Double> getStoreysPlace()
    {
        List<Double> places = new ArrayList<Double>();
        places.add(getStoreyMiddle(this.building.getRoofs()));
        this.building.getLevels().forEach(aLevel -> places.add(getStoreyMiddle(aLevel)));
        return places;
    }

    /**
     * @return the plan of what is seen under a point of this component, null if none
     */
    PlanSheet findPlan(Point point)
    {
        try
        {
            return this.toFrame == null ? null : this.sheet.findPlan(this.toFrame.inverseTransform(point, null));
        }
        catch (NoninvertibleTransformException e)
        {
            return null;
        }
    }

    private final class PictureMouse extends MouseAdapter
    {
        @Override
        public void mouseMoved(MouseEvent e)
        {
            boolean isPlan = !(sheet instanceof PlanPictureSheet) && !(sheet instanceof PlanSection);
            boolean isClickable = isPlan || findPlan(e.getPoint()) != null;
            setCursor(Cursor.getPredefinedCursor(
                    isClickable ? Cursor.HAND_CURSOR : sheet instanceof PlanVolume ? Cursor.MOVE_CURSOR : Cursor.DEFAULT_CURSOR));
        }

        @Override
        public void mousePressed(MouseEvent e)
        {
            this.lastPoint = SwingUtilities.isLeftMouseButton(e) ? e.getPoint() : null;
            this.isDragging = false;
        }

        @Override
        public void mouseDragged(MouseEvent e)
        {
            if (this.lastPoint == null)
            {
                return;
            }
            this.isDragging = this.isDragging || this.lastPoint.distance(e.getPoint()) > CLICK_PIXELS;
            if (this.isDragging && sheet instanceof PlanVolume)
            {
                ((PlanVolume) sheet).turn(e.getX() - this.lastPoint.x, e.getY() - this.lastPoint.y);
                this.lastPoint = e.getPoint();
                repaint();
            }
        }

        @Override
        public void mouseReleased(MouseEvent e)
        {
            if (this.lastPoint == null || this.isDragging || !contains(e.getPoint()))
            {
                return;
            }
            if (e.getClickCount() == 1)
            {
                this.formerPlan = building.getLastPlan();
                PlanSheet plan = findPlan(e.getPoint());
                if (plan != null)
                {
                    onPlanChosen.accept(plan);
                }
            }
            else if (e.getClickCount() == 2)
            {
                PlanSheet enlarged = sheet;
                if (this.formerPlan != null && this.formerPlan != building.getLastPlan())
                {
                    // The first click was no choice of a storey: the plan being drawn stays the one to go back to
                    onPlanChosen.accept(this.formerPlan);
                }
                onEnlarged.accept(enlarged);
            }
        }

        private Point lastPoint;

        /** The plan shown before the first click */
        private PlanSheet formerPlan;

        private boolean isDragging;
    }

    private final IBuilding building;

    private final Consumer<PlanSheet> onPlanChosen;

    private final Consumer<PlanSheet> onEnlarged;

    private final Runnable onMoved;

    /** Where the storeys were when the last place was told */
    private List<Double> laidStoreys = List.of();

    private final Timer timer;

    private PlanSheet sheet;

    private BufferedImage image;

    /** What the image was drawn from */
    private List<Object> key;

    /** From the sheet to this component */
    private AffineTransform toFrame;

    /** How long the last drawing took, in ms */
    private double drawingTime;

    /** How long it took to compute what it shows, in ms */
    private double computingTime;

    private static final int MIN_DELAY = 15;

    private static final int MAX_DELAY = 600;

    private static final int MARGIN = 6;

    private static final int CLICK_PIXELS = 4;
}
