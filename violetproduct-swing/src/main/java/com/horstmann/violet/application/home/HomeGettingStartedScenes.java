package com.horstmann.violet.application.home;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.geom.AffineTransform;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.ResourceBundle;

import com.horstmann.violet.application.help.GettingStartedPalette;
import com.horstmann.violet.application.help.GettingStartedScenes;
import com.horstmann.violet.application.home.SampleHouse.Step;
import com.horstmann.violet.framework.theme.ThemeManager;
import com.horstmann.violet.product.diagram.abstracts.ToolCategory;
import com.horstmann.violet.product.diagram.abstracts.node.AbstractNode;
import com.horstmann.violet.product.diagram.abstracts.node.INode;
import com.horstmann.violet.product.diagram.floorplan.FloorPlanDiagramGraph;
import com.horstmann.violet.product.diagram.floorplan.building.BuildingSurfaces;
import com.horstmann.violet.product.diagram.floorplan.building.FacadeSide;
import com.horstmann.violet.product.diagram.floorplan.building.PlanFacade;
import com.horstmann.violet.product.diagram.floorplan.building.PlanSheet;
import com.horstmann.violet.product.diagram.floorplan.building.PlanVolume;

/**
 * The course of Violet Home Editor: a house built from its first wall to the documents of the building permit. The plans, the
 * volume, the section and the facades shown are those of a real house ({@link SampleHouse}) drawn by the application, kept as
 * images, and the tools those of its side bar; the cursor and what it draws are mimed.
 */
public class HomeGettingStartedScenes extends GettingStartedScenes
{
    /** Pixels of the stage per centimeter of the plan */
    private static final double SCALE = 0.205;

    /** Where the corner of the house goes on the stage, in the scenes with the side bar and without panel */
    private static final double HOUSE_X = CANVAS_X + 86;
    private static final double HOUSE_Y = CANVAS_Y + 24;

    /** Width of the panel of the building, at the right of the plan */
    private static final double PANEL_WIDTH = 128;
    private static final double PANEL_X = WINDOW_X + WINDOW_WIDTH - 1 - PANEL_WIDTH;

    /** The categories of the side bar, in its order */
    private static final int WALLS = 0;
    private static final int OPENINGS = 1;
    private static final int STAIRS = 2;
    private static final int ROOMS = 3;
    private static final int ROOFS = 4;

    private static final Color ORANGE = new Color(0xD27A2C);

    private final SampleHouse house = new SampleHouse(this::getString);

    /** Each built the first time it is shown */
    private final Map<Step, FloorPlanDiagramGraph> buildings = new EnumMap<Step, FloorPlanDiagramGraph>(Step.class);

    /** Floor surfaces, in square centimeters */
    private final Map<Step, Double> surfaces = new EnumMap<Step, Double>(Step.class);

    /** The drawings of the sheets, by name; forgotten when the scale or the theme changes */
    private final Map<String, BufferedImage> pictures = new HashMap<String, BufferedImage>();

    private String picturesKey = "";

    public HomeGettingStartedScenes()
    {
        super(ResourceBundle.getBundle(HomeGettingStartedScenes.class.getName()));
    }

    /**
     * Introduction, nine steps, then the end
     */
    @Override
    protected int getPageCount()
    {
        return 11;
    }

    @Override
    protected Shape getLogo()
    {
        return HomeLogo.create();
    }

    @Override
    protected void drawScene(Graphics2D g, int page, double t)
    {
        switch (page)
        {
        case 0:
            drawIntroScene(g);
            break;
        case 1:
            drawWorkspaceScene(g, t);
            break;
        case 2:
            drawWallsScene(g, t);
            break;
        case 3:
            drawOpeningsScene(g, t);
            break;
        case 4:
            drawRoomsScene(g, t);
            break;
        case 5:
            drawStoreysScene(g, t);
            break;
        case 6:
            drawRoofScene(g, t);
            break;
        case 7:
            drawViewsScene(g, t);
            break;
        case 8:
            drawFurnitureScene(g, t);
            break;
        case 9:
            drawPermitScene(g, t);
            break;
        default:
            drawFinishScene(g);
            break;
        }
    }

    /**
     * Introduction, still: the plan, a facade and the volume of a house fanned out, and what makes Violet worth it
     */
    private void drawIntroScene(Graphics2D g)
    {
        drawPictureCard(g, 186, 126, 176, 112, -9, "plan", getPlan(Step.ROOF, 0));
        drawPictureCard(g, 250, 140, 176, 112, 7, "front", getFacade(FacadeSide.FRONT));
        drawPictureCard(g, 216, 184, 190, 120, 0, "volume", getBuilding(Step.ROOF).getVolume());
        drawLogo(g, 136, 128, 42);
        drawValues(g);
    }

    /**
     * Step 1: the tools, the plan, the building beside it, the surfaces
     */
    private void drawWorkspaceScene(Graphics2D g, double time)
    {
        double loop = 9.4;
        double t = time % loop;
        Graphics2D scene = alpha(g, loopAlpha(t, loop, time));
        drawWindow(scene, getString("scene.window"));
        Rectangle2D canvas = new Rectangle2D.Double(CANVAS_X, CANVAS_Y, PANEL_X - CANVAS_X, getCanvas().getHeight());
        drawGrid(scene, canvas);
        drawSideBar(scene, WALLS, -1);
        drawSheet(scene, "plan", getPlan(Step.ROOF, 0), inset(canvas, 8));
        drawPanel(scene, Step.ROOF, 2, 0);
        Rectangle2D[] regions =
        {
                new Rectangle2D.Double(SIDE_BAR_X + 3, CANVAS_Y + 3, SIDE_BAR_WIDTH - 6, canvas.getHeight() - 6),
                inset(canvas, 4), new Rectangle2D.Double(PANEL_X + 4, CANVAS_Y + 4, PANEL_WIDTH - 8, 156),
                new Rectangle2D.Double(PANEL_X + 4, CANVAS_Y + 164, PANEL_WIDTH - 8, 44)
        };
        Color[] colors =
        {
                this.p.accent, this.p.textMuted, this.p.common, ORANGE
        };
        double[] starts =
        {
                0.7, 2.7, 4.7, 6.9, loop
        };
        for (int i = 0; i < regions.length; i++)
        {
            double shown = seg(t, starts[i], starts[i] + 0.25) * (1 - seg(t, starts[i + 1] - 0.25, starts[i + 1]));
            if (shown <= 0)
            {
                continue;
            }
            Graphics2D h = alpha(scene, shown);
            Rectangle2D r = regions[i];
            RoundRectangle2D frame = new RoundRectangle2D.Double(r.getX(), r.getY(), r.getWidth(), r.getHeight(), 10, 10);
            h.setColor(GettingStartedPalette.alpha(colors[i], 0.1));
            h.fill(frame);
            h.setColor(colors[i]);
            h.setStroke(new BasicStroke(1.8f));
            h.draw(frame);
            h.dispose();
            drawChip(scene, 320, 248, getString("scene.workspace." + i), shown, colors[i]);
        }
        scene.dispose();
    }

    /**
     * Step 2: a click per corner, the house closed on the first one
     */
    private void drawWallsScene(Graphics2D g, double time)
    {
        double loop = 9;
        double t = time % loop;
        Graphics2D scene = alpha(g, loopAlpha(t, loop, time));
        drawWindow(scene, getString("scene.window"));
        drawGrid(scene, getCanvas());
        Point2D tool = drawSideBar(scene, WALLS, t > 0.9 ? 0 : -1);
        double[][] corners =
        {
                { 0, 0 }, { SampleHouse.WIDTH, 0 }, { SampleHouse.WIDTH, SampleHouse.DEPTH }, { 0, SampleHouse.DEPTH }, { 0, 0 }
        };
        double[] clicks =
        {
                1.7, 2.8, 3.7, 4.8, 5.7
        };
        double done = seg(t, 5.75, 6.1);
        if (done < 1)
        {
            Graphics2D drawn = alpha(scene, 1 - done);
            for (int i = 0; i + 1 < corners.length && t > clicks[i]; i++)
            {
                double way = easeInOut(seg(t, clicks[i] + 0.15, clicks[i + 1]));
                Point2D from = onPlan(corners[i][0], corners[i][1]);
                Point2D to = onPlan(mixValue(corners[i][0], corners[i + 1][0], way), mixValue(corners[i][1], corners[i + 1][1], way));
                drawWallBeingDrawn(drawn, from, to, i, t < clicks[i + 1]);
                if (t < clicks[i + 1] && way > 0.02)
                {
                    double length = way * (i % 2 == 0 ? SampleHouse.WIDTH : SampleHouse.DEPTH) / 100;
                    drawLengthPill(drawn, (from.getX() + to.getX()) / 2, (from.getY() + to.getY()) / 2, length);
                }
            }
            drawn.dispose();
        }
        if (done > 0)
        {
            Graphics2D plan = alpha(scene, done);
            drawHouse(plan, Step.WALLS);
            plan.dispose();
        }
        double[][] way = new double[clicks.length * 2 + 3][];
        way[0] = new double[] { 0, 420, 250 };
        way[1] = new double[] { 0.8, tool.getX(), tool.getY() };
        way[2] = new double[] { 1.05, tool.getX(), tool.getY() };
        for (int i = 0; i < clicks.length; i++)
        {
            Point2D corner = onPlan(corners[i][0], corners[i][1]);
            way[3 + 2 * i] = new double[] { clicks[i], corner.getX(), corner.getY() };
            way[4 + 2 * i] = new double[] { clicks[i] + 0.15, corner.getX(), corner.getY() };
        }
        drawChip(scene, 395, 250, getString(done > 0.5 ? "scene.walls.done" : "scene.walls.click"),
                t < 1.2 ? 0 : done > 0 && done < 1 ? 0 : 1, this.p.accent);
        drawCursor(scene, path(t, way), isPressed(t, lastClick(t, 0.9, 1.7, 2.8, 3.7, 4.8, 5.7)),
                t - lastClick(t, 0.9, 1.7, 2.8, 3.7, 4.8, 5.7));
        scene.dispose();
    }

    /**
     * Step 3: joinery dragged from the side bar, which goes into the wall by itself
     */
    private void drawOpeningsScene(Graphics2D g, double time)
    {
        double loop = 9;
        double t = time % loop;
        Graphics2D scene = alpha(g, loopAlpha(t, loop, time));
        drawWindow(scene, getString("scene.window"));
        drawGrid(scene, getCanvas());
        int[] tools =
        {
                0, 3, 2
        };
        Point2D[] places =
        {
                onPlan(SampleHouse.WINDOW), onPlan(SampleHouse.DOOR), onPlan(SampleHouse.BAY)
        };
        double[] presses =
        {
                0.9, 3.1, 5.3
        };
        int current = t < 3 ? 0 : t < 5.2 ? 1 : 2;
        drawSideBar(scene, OPENINGS, t > presses[current] - 0.1 ? tools[current] : -1);
        Step[] steps =
        {
                Step.WALLS, Step.WINDOW, Step.DOOR, Step.OPENINGS
        };
        double drop = presses[current] + 1.3;
        // In the wall before its release: the application shows the opening as soon as the mouse comes near
        drawHouse(scene, steps[t > drop - 0.25 ? current + 1 : current]);
        Point2D start = getToolPlace(OPENINGS, tools[current]);
        Point2D place = places[current];
        Point2D cursor = path(t, new double[][]
        {
                { presses[current] - 0.8, current == 0 ? 420 : places[current - 1].getX(), current == 0 ? 250 : places[current - 1].getY() },
                { presses[current] - 0.1, start.getX(), start.getY() }, { presses[current] + 0.15, start.getX(), start.getY() },
                { drop, place.getX(), place.getY() }
        });
        boolean isDragging = t > presses[current] && t < drop + 0.15;
        if (isDragging && t < drop - 0.25)
        {
            Graphics2D dragged = alpha(scene, 0.85);
            drawToolIcon(dragged, OPENINGS, tools[current], cursor.getX(), cursor.getY(), 30);
            dragged.dispose();
        }
        double halo = seg(t, drop - 0.25, drop) * (1 - seg(t, drop + 0.5, drop + 0.9));
        if (halo > 0)
        {
            Graphics2D h = alpha(scene, halo);
            h.setColor(GettingStartedPalette.alpha(this.p.accent, 0.25));
            h.fill(new Ellipse2D.Double(place.getX() - 24, place.getY() - 24, 48, 48));
            h.dispose();
        }
        drawChip(scene, 395, 250, getString("scene.openings.drop"), seg(t, 1.6, 1.9), this.p.accent);
        drawCursor(scene, cursor, isDragging, t - lastClick(t, presses));
        scene.dispose();
    }

    /**
     * Step 4: a partition between two walls, then the rooms named, their surface measured
     */
    private void drawRoomsScene(Graphics2D g, double time)
    {
        double loop = 9;
        double t = time % loop;
        Graphics2D scene = alpha(g, loopAlpha(t, loop, time));
        drawWindow(scene, getString("scene.window"));
        drawGrid(scene, getCanvas());
        boolean isNaming = t > 4.4;
        drawSideBar(scene, isNaming ? ROOMS : WALLS, isNaming ? (t > 5.1 ? 0 : -1) : t > 0.8 ? 2 : -1);
        Point2D start = onPlan(SampleHouse.PARTITION_START);
        Point2D end = onPlan(SampleHouse.PARTITION_END);
        double way = easeInOut(seg(t, 1.8, 2.9));
        Step step = t < 3 ? Step.OPENINGS : t < 3.6 ? Step.PARTITION : t < 6.3 ? Step.PARTITIONS : Step.ROOMS;
        drawHouse(scene, step);
        if (t > 1.7 && t < 3)
        {
            Point2D to = new Point2D.Double(start.getX(), mixValue(start.getY(), end.getY(), way));
            scene.setColor(this.p.accent);
            scene.setStroke(new BasicStroke(2.4f));
            scene.draw(new Line2D.Double(start, to));
            drawLengthPill(scene, start.getX(), (start.getY() + to.getY()) / 2, way * 6.36);
        }
        Point2D partitionTool = getToolPlace(WALLS, 2);
        Point2D roomTool = getToolPlace(ROOMS, 0);
        Point2D living = onPlan(300, 420);
        Point2D cursor = path(t, new double[][]
        {
                { 0, 420, 250 }, { 0.7, partitionTool.getX(), partitionTool.getY() }, { 0.95, partitionTool.getX(), partitionTool.getY() },
                { 1.6, start.getX(), start.getY() }, { 1.8, start.getX(), start.getY() }, { 2.9, end.getX(), end.getY() },
                { 4.2, end.getX(), end.getY() }, { 5, roomTool.getX(), roomTool.getY() }, { 5.3, roomTool.getX(), roomTool.getY() },
                { 6.3, living.getX(), living.getY() }, { 6.6, living.getX(), living.getY() },
                { 7.1, living.getX() + 34, living.getY() + 26 }
        });
        if (t > 5.2 && t < 6.3)
        {
            Graphics2D dragged = alpha(scene, 0.85);
            drawToolIcon(dragged, ROOMS, 0, cursor.getX(), cursor.getY(), 30);
            dragged.dispose();
        }
        drawChip(scene, 395, 250, getString(isNaming ? "scene.rooms.name" : "scene.rooms.partition"),
                isNaming ? seg(t, 6.3, 6.6) : seg(t, 1.6, 1.9) * (1 - seg(t, 4, 4.3)), isNaming ? ORANGE : this.p.accent);
        drawCursor(scene, cursor, t > 1.7 && t < 2.95 || t > 5.15 && t < 6.35, t - lastClick(t, 0.8, 1.7, 5.15));
        scene.dispose();
    }

    /**
     * Step 5: the stairs laid along a wall, then the storey added in the panel, whose walls are already there
     */
    private void drawStoreysScene(Graphics2D g, double time)
    {
        double loop = 9.4;
        double t = time % loop;
        Graphics2D scene = alpha(g, loopAlpha(t, loop, time));
        drawWindow(scene, getString("scene.window"));
        Rectangle2D canvas = new Rectangle2D.Double(CANVAS_X, CANVAS_Y, PANEL_X - CANVAS_X, getCanvas().getHeight());
        drawGrid(scene, canvas);
        drawSideBar(scene, STAIRS, t > 0.8 && t < 3 ? 0 : -1);
        boolean isUpstairs = t > 5;
        Step step = t < 2.1 ? Step.ROOMS : t < 5 ? Step.STAIRS : Step.STOREY;
        Rectangle2D area = inset(canvas, 8);
        Graphics2D plan = alpha(scene, isUpstairs ? seg(t, 5, 5.4) : 1);
        drawSheet(plan, isUpstairs ? "storey" : step.name(), getPlan(step, isUpstairs ? 1 : 0), area);
        plan.dispose();
        drawPanel(scene, isUpstairs ? Step.STOREY : Step.STAIRS, isUpstairs ? 2 : 1, t > 3.4 && t < 5 ? 1 : 0);
        Point2D tool = getToolPlace(STAIRS, 0);
        Point2D place = getPointOf(getPlan(Step.STAIRS, 0), area, SampleHouse.STAIRS);
        Point2D plus = new Point2D.Double(PANEL_X + PANEL_WIDTH - 32, CANVAS_Y + 97);
        Point2D cursor = path(t, new double[][]
        {
                { 0, 400, 250 }, { 0.7, tool.getX(), tool.getY() }, { 1, tool.getX(), tool.getY() }, { 2.1, place.getX(), place.getY() },
                { 3.6, place.getX(), place.getY() }, { 4.6, plus.getX(), plus.getY() }
        });
        if (t > 0.9 && t < 2.1)
        {
            Graphics2D dragged = alpha(scene, 0.85);
            drawToolIcon(dragged, STAIRS, 0, cursor.getX(), cursor.getY(), 30);
            dragged.dispose();
        }
        drawChip(scene, 320, 250, getString(isUpstairs ? "scene.storeys.above" : "scene.storeys.stairs"),
                isUpstairs ? seg(t, 5.3, 5.6) : seg(t, 2.1, 2.4) * (1 - seg(t, 4.5, 4.8)), isUpstairs ? this.p.common : this.p.accent);
        drawCursor(scene, cursor, t > 0.85 && t < 2.15 || isPressed(t, 4.8), t - lastClick(t, 0.85, 4.8));
        scene.dispose();
    }

    /**
     * Step 6: the roof released over the walls takes their outline, and the house gets its volume
     */
    private void drawRoofScene(Graphics2D g, double time)
    {
        double loop = 8.4;
        double t = time % loop;
        Graphics2D scene = alpha(g, loopAlpha(t, loop, time));
        drawWindow(scene, getString("scene.window"));
        Rectangle2D canvas = getCanvas();
        drawGrid(scene, canvas);
        drawSideBar(scene, ROOFS, t > 0.8 ? 0 : -1);
        boolean isLaid = t > 2.2;
        Step step = isLaid ? Step.ROOF : Step.STOREY;
        Rectangle2D plan = new Rectangle2D.Double(canvas.getX() + 8, canvas.getY() + 22, 158, 150);
        Rectangle2D volume = new Rectangle2D.Double(canvas.getX() + 178, canvas.getY() + 10, 188, 176);
        drawSheet(scene, "roofs" + step, getBuilding(step).getRoofs(), plan);
        drawCard(scene, volume);
        Graphics2D picture = alpha(scene, isLaid ? seg(t, 2.2, 2.7) : 1);
        drawSheet(picture, "volume" + step, getBuilding(step).getVolume(), inset(volume, -22));
        picture.dispose();
        Point2D tool = getToolPlace(ROOFS, 0);
        Point2D cursor = path(t, new double[][]
        {
                { 0, 400, 250 }, { 0.7, tool.getX(), tool.getY() }, { 1, tool.getX(), tool.getY() },
                { 2.1, plan.getCenterX(), plan.getCenterY() }
        });
        if (t > 0.9 && !isLaid)
        {
            Graphics2D dragged = alpha(scene, 0.85);
            drawToolIcon(dragged, ROOFS, 0, cursor.getX(), cursor.getY(), 30);
            dragged.dispose();
        }
        drawChip(scene, 395, 250, getString("scene.roof"), seg(t, 2.6, 2.9), this.p.accent);
        drawCursor(scene, cursor, t > 0.85 && t < 2.25, t - lastClick(t, 0.85));
        scene.dispose();
    }

    /**
     * Step 7: the section and the facades, made by themselves
     */
    private void drawViewsScene(Graphics2D g, double time)
    {
        double loop = 9;
        double t = time % loop;
        Graphics2D scene = alpha(g, loopAlpha(t, loop, time));
        drawWindow(scene, getString("scene.window"));
        Rectangle2D canvas = new Rectangle2D.Double(WINDOW_X + 1, CANVAS_Y, WINDOW_WIDTH - 2, getCanvas().getHeight());
        drawGrid(scene, canvas);
        String[] names =
        {
                "scene.views.section", "scene.views.front", "scene.views.side"
        };
        PlanSheet[] sheets =
        {
                getBuilding(Step.ROOF).getSection(), getFacade(FacadeSide.FRONT), getFacade(FacadeSide.RIGHT)
        };
        double[] clicks =
        {
                0, 3.1, 5.9
        };
        int shown = t < clicks[1] ? 0 : t < clicks[2] ? 1 : 2;
        double[] centers = new double[names.length];
        for (int i = 0; i < names.length; i++)
        {
            centers[i] = 180 + i * 140;
            boolean isShown = i == shown;
            RoundRectangle2D tab = new RoundRectangle2D.Double(centers[i] - 62, CANVAS_Y + 8, 124, 22, 22, 22);
            scene.setColor(isShown ? this.p.brand : this.p.card);
            scene.fill(tab);
            scene.setColor(isShown ? this.p.brand : this.p.cardBorder);
            scene.setStroke(new BasicStroke(1f));
            scene.draw(tab);
            drawCenteredText(scene, getString(names[i]), centers[i], CANVAS_Y + 22.5, getBaseFont().deriveFont(Font.BOLD, 10.5f),
                    isShown ? Color.WHITE : this.p.text, 114);
        }
        Rectangle2D card = new Rectangle2D.Double(canvas.getX() + 60, CANVAS_Y + 38, canvas.getWidth() - 120, 164);
        drawCard(scene, card);
        Graphics2D picture = alpha(scene, shown == 0 ? 1 : seg(t, clicks[shown], clicks[shown] + 0.35));
        drawSheet(picture, names[shown], sheets[shown], inset(card, 8));
        picture.dispose();
        Point2D cursor = path(t, new double[][]
        {
                { 0, 430, 230 }, { 2.2, 430, 230 }, { 3, centers[1], CANVAS_Y + 20 }, { 5, centers[1] + 20, CANVAS_Y + 60 },
                { 5.8, centers[2], CANVAS_Y + 20 }
        });
        drawCursor(scene, cursor, isPressed(t, 3.1) || isPressed(t, 5.9), t - lastClick(t, 3.1, 5.9));
        scene.dispose();
    }

    /**
     * Step 8: furniture and fittings, laid in the rooms
     */
    private void drawFurnitureScene(Graphics2D g, double time)
    {
        double loop = 9;
        double t = time % loop;
        Graphics2D scene = alpha(g, loopAlpha(t, loop, time));
        drawWindow(scene, getString("scene.window"));
        drawGrid(scene, getCanvas());
        int category = FURNITURE_CATEGORY;
        double[] presses =
        {
                0.9, 3.1, 5.3
        };
        int[] tools =
        {
                0, 1, 2
        };
        Point2D[] places =
        {
                onPlan(170, 420), onPlan(430, 560), onPlan(800, 180)
        };
        double[] sizes =
        {
                44, 40, 36
        };
        int current = t < 3 ? 0 : t < 5.2 ? 1 : 2;
        drawSideBar(scene, category, t > presses[current] - 0.1 ? tools[current] : -1);
        drawHouse(scene, Step.STAIRS);
        for (int i = 0; i < presses.length; i++)
        {
            if (t > presses[i] + 1.3)
            {
                drawToolIcon(scene, category, tools[i], places[i].getX(), places[i].getY(), sizes[i]);
            }
        }
        Point2D start = getToolPlace(category, tools[current]);
        Point2D place = places[current];
        Point2D cursor = path(t, new double[][]
        {
                { presses[current] - 0.8, current == 0 ? 420 : places[current - 1].getX(), current == 0 ? 250 : places[current - 1].getY() },
                { presses[current] - 0.1, start.getX(), start.getY() }, { presses[current] + 0.15, start.getX(), start.getY() },
                { presses[current] + 1.3, place.getX(), place.getY() }
        });
        boolean isDragging = t > presses[current] && t < presses[current] + 1.3;
        if (isDragging)
        {
            drawToolIcon(scene, category, tools[current], cursor.getX(), cursor.getY(), sizes[current]);
        }
        drawChip(scene, 395, 250, getString("scene.furniture"), seg(t, 1.6, 1.9), this.p.accent);
        drawCursor(scene, cursor, isDragging, t - lastClick(t, presses));
        scene.dispose();
    }

    /**
     * Step 9: every sheet printed, or sent as a file anyone opens
     */
    private void drawPermitScene(Graphics2D g, double time)
    {
        double loop = 8;
        double t = time % loop;
        Graphics2D scene = alpha(g, loopAlpha(t, loop, time));
        String[] names =
        {
                "scene.permit.ground", "scene.permit.storey", "scene.permit.section", "scene.permit.facades"
        };
        PlanSheet[] sheets =
        {
                getPlan(Step.ROOF, 0), getPlan(Step.ROOF, 1), getBuilding(Step.ROOF).getSection(), getFacade(FacadeSide.FRONT)
        };
        double width = 118;
        double height = 128;
        for (int i = 0; i < sheets.length; i++)
        {
            double appear = easeOut(seg(t, 0.3 + i * 0.45, 0.9 + i * 0.45));
            if (appear <= 0)
            {
                continue;
            }
            Graphics2D c = alpha(scene, appear);
            double cx = 134 + i * 124;
            double y = 56 + (1 - appear) * 24;
            Rectangle2D page = new Rectangle2D.Double(cx - width / 2, y, width, height);
            drawCard(c, page);
            drawSheet(c, names[i], sheets[i], new Rectangle2D.Double(page.getX() + 6, page.getY() + 6, width - 12, height - 30));
            drawCenteredText(c, getString(names[i]), cx, y + height - 9, getBaseFont().deriveFont(Font.BOLD, 10f), this.p.text,
                    width - 12);
            c.dispose();
        }
        double files = easeOut(seg(t, 2.6, 3.2));
        if (files > 0)
        {
            Graphics2D c = alpha(scene, files);
            String[] labels =
            {
                    "PDF", "PNG", "HTML"
            };
            for (int i = 0; i < labels.length; i++)
            {
                double cx = 180 + i * 140;
                RoundRectangle2D pill = new RoundRectangle2D.Double(cx - 24, 206, 48, 22, 8, 8);
                c.setColor(i == 2 ? this.p.common : this.p.brand);
                c.fill(pill);
                drawCenteredText(c, labels[i], cx, 221, getBaseFont().deriveFont(Font.BOLD, 11f), Color.WHITE, 44);
                drawCenteredText(c, getString("scene.permit.file" + i), cx, 246, getBaseFont().deriveFont(Font.PLAIN, 10.5f),
                        this.p.textMuted, 134);
            }
            c.dispose();
        }
        scene.dispose();
    }

    /**
     * The end, still: the house, with its plan
     */
    private void drawFinishScene(Graphics2D g)
    {
        Rectangle2D volume = new Rectangle2D.Double(300, 46, 270, 218);
        Rectangle2D plan = new Rectangle2D.Double(70, 46, 218, 104);
        Rectangle2D front = new Rectangle2D.Double(70, 160, 218, 104);
        drawCard(g, volume);
        drawCard(g, plan);
        drawCard(g, front);
        drawSheet(g, "volume.end", getBuilding(Step.ROOF).getVolume(), inset(volume, -30));
        drawSheet(g, "plan.end", getPlan(Step.ROOF, 0), inset(plan, 7));
        drawSheet(g, "front.end", getFacade(FacadeSide.FRONT), inset(front, 7));
    }

    // What the scenes draw

    /**
     * @param category the category of tools shown, the others being folded to their name
     * @param activeTool the tool chosen in it, or -1
     * @return the center of that tool, or that of the first one
     */
    private Point2D drawSideBar(Graphics2D g, int category, int activeTool)
    {
        double bottom = WINDOW_Y + WINDOW_HEIGHT - 1;
        g.setColor(GettingStartedPalette.alpha(this.p.tileHover, 0.55));
        g.fill(new Rectangle2D.Double(SIDE_BAR_X, CANVAS_Y, SIDE_BAR_WIDTH, bottom - CANVAS_Y));
        g.setColor(this.p.separator);
        g.fill(new Rectangle2D.Double(SIDE_BAR_X + SIDE_BAR_WIDTH, CANVAS_Y, 1, bottom - CANVAS_Y));
        List<ToolCategory> categories = getTools();
        ToolCategory shown = categories.get(category);
        double y = CANVAS_Y + 16;
        drawCategoryTitle(g, shown.name(), y, true);
        Font font = getBaseFont().deriveFont(Font.PLAIN, 8f);
        for (int i = 0; i < Math.min(TILES, shown.prototypes().size()); i++)
        {
            Point2D center = getToolPlace(category, i);
            if (i == activeTool)
            {
                g.setColor(GettingStartedPalette.alpha(this.p.accent, 0.22));
                g.fill(new RoundRectangle2D.Double(center.getX() - 22, center.getY() - 19, 44, 46, 8, 8));
            }
            drawToolIcon(g, category, i, center.getX(), center.getY(), 26);
            drawCenteredText(g, ((AbstractNode) shown.prototypes().get(i)).getToolTip(), center.getX(), center.getY() + 23, font,
                    this.p.text, 45);
        }
        double after = getToolPlace(category, Math.min(TILES, shown.prototypes().size()) - 1).getY() + 44;
        for (int i = category + 1; i < categories.size() && after < bottom - 6; i++)
        {
            drawCategoryTitle(g, categories.get(i).name(), after, false);
            after += 18;
        }
        return getToolPlace(category, Math.max(0, activeTool));
    }

    private void drawCategoryTitle(Graphics2D g, String title, double baseline, boolean isOpen)
    {
        g.setColor(isOpen ? this.p.text : this.p.textMuted);
        drawFittedString(g, title, SIDE_BAR_X + 9, baseline, getBaseFont().deriveFont(isOpen ? Font.BOLD : Font.PLAIN, 9.5f),
                SIDE_BAR_WIDTH - 18);
    }

    private Point2D getToolPlace(int category, int tool)
    {
        return new Point2D.Double(SIDE_BAR_X + 27 + tool % 3 * 48, CANVAS_Y + 42 + tool / 3 * 52);
    }

    private List<ToolCategory> getTools()
    {
        return getBuilding(Step.WALLS).getToolCategories();
    }

    /**
     * A tool of the application, drawn as in its side bar
     */
    private void drawToolIcon(Graphics2D g, int category, int tool, double cx, double cy, double size)
    {
        INode prototype = (INode) getTools().get(category).prototypes().get(tool);
        Rectangle2D bounds = prototype.getBounds();
        double scale = size / Math.max(bounds.getWidth(), bounds.getHeight());
        Graphics2D icon = createDiagramGraphics(g);
        icon.translate(cx, cy);
        icon.scale(scale, scale);
        icon.translate(-bounds.getWidth() / 2, -bounds.getHeight() / 2);
        icon.setColor(Color.BLACK);
        icon.setStroke(new BasicStroke((float) (1 / scale)));
        prototype.draw(icon);
        icon.dispose();
    }

    /**
     * The panel of the building: its volume, its levels, its section and its surfaces
     *
     * @param levelCount how many levels are listed
     * @param highlight 1 when the button adding a level is pointed at
     */
    private void drawPanel(Graphics2D g, Step step, int levelCount, double highlight)
    {
        double bottom = WINDOW_Y + WINDOW_HEIGHT - 1;
        g.setColor(this.p.card);
        g.fill(new Rectangle2D.Double(PANEL_X, CANVAS_Y, PANEL_WIDTH, bottom - CANVAS_Y));
        g.setColor(this.p.separator);
        g.fill(new Rectangle2D.Double(PANEL_X, CANVAS_Y, 1, bottom - CANVAS_Y));
        Rectangle2D volume = new Rectangle2D.Double(PANEL_X + 8, CANVAS_Y + 8, PANEL_WIDTH - 16, 74);
        drawFrame(g, volume);
        drawSheet(g, "panel.volume" + step, getBuilding(step).getVolume(), inset(volume, -9));
        Rectangle2D section = new Rectangle2D.Double(PANEL_X + 8, CANVAS_Y + 88, PANEL_WIDTH - 16, 70);
        drawFrame(g, section);
        drawSheet(g, "panel.section" + step, getBuilding(step).getSection(),
                new Rectangle2D.Double(section.getX() + 3, section.getY() + 4, 60, section.getHeight() - 8));
        // The levels, highest first, below the button adding one
        double x = section.getX() + 66;
        double width = section.getMaxX() - x - 4;
        RoundRectangle2D plus = new RoundRectangle2D.Double(x, section.getY() + 3, width, 13, 6, 6);
        g.setColor(GettingStartedPalette.alpha(this.p.accent, 0.12 + 0.2 * highlight));
        g.fill(plus);
        g.setColor(this.p.accent);
        g.setStroke(new BasicStroke(1f));
        g.draw(plus);
        drawCenteredText(g, "+", plus.getCenterX(), section.getY() + 13.5, getBaseFont().deriveFont(Font.BOLD, 11f), this.p.accent,
                width);
        for (int i = 0; i < levelCount; i++)
        {
            int level = levelCount - 1 - i;
            double y = section.getY() + 21 + i * 15;
            boolean isShown = step == Step.STOREY ? level == 1 : level == 0;
            g.setColor(isShown ? this.p.accent : this.p.canvas);
            g.fill(new RoundRectangle2D.Double(x, y, width, 12, 6, 6));
            drawCenteredText(g, getBuilding(step).getLevels().size() > level ? getBuilding(step).getLevels().get(level).getTitle() : "",
                    x + width / 2, y + 9, getBaseFont().deriveFont(Font.PLAIN, 8f), isShown && !this.p.isDark ? Color.WHITE
                            : isShown ? new Color(0x14121F) : this.p.text, width - 4);
        }
        Rectangle2D surfaces = new Rectangle2D.Double(PANEL_X + 8, CANVAS_Y + 166, PANEL_WIDTH - 16, 40);
        drawFrame(g, surfaces);
        g.setColor(this.p.textMuted);
        drawFittedString(g, getString("scene.surface"), surfaces.getX() + 7, surfaces.getY() + 14,
                getBaseFont().deriveFont(Font.PLAIN, 8.5f), surfaces.getWidth() - 52);
        g.setColor(this.p.text);
        double surface = this.surfaces.computeIfAbsent(step, s -> new BuildingSurfaces(getBuilding(s)).getFloorSurface()) / 10000;
        drawFittedString(g, Math.round(surface) + " m\u00B2", surfaces.getMaxX() - 42,
                surfaces.getY() + 14, getBaseFont().deriveFont(Font.BOLD, 9.5f), 38);
        double gauge = surfaces.getWidth() - 14;
        g.setColor(this.p.track);
        g.fill(new RoundRectangle2D.Double(surfaces.getX() + 7, surfaces.getY() + 24, gauge, 6, 6, 6));
        g.setColor(this.p.common);
        g.fill(new RoundRectangle2D.Double(surfaces.getX() + 7, surfaces.getY() + 24, gauge * Math.min(1, surface * 10000 / BuildingSurfaces.ARCHITECT_SURFACE), 6, 6, 6));
    }

    private void drawFrame(Graphics2D g, Rectangle2D r)
    {
        RoundRectangle2D frame = new RoundRectangle2D.Double(r.getX(), r.getY(), r.getWidth(), r.getHeight(), 8, 8);
        g.setColor(this.p.canvas);
        g.fill(frame);
        g.setColor(this.p.cardBorder);
        g.setStroke(new BasicStroke(1f));
        g.draw(frame);
    }

    private void drawCard(Graphics2D g, Rectangle2D r)
    {
        drawShadow(g, r.getX(), r.getY(), r.getWidth(), r.getHeight(), 12);
        RoundRectangle2D card = new RoundRectangle2D.Double(r.getX(), r.getY(), r.getWidth(), r.getHeight(), 12, 12);
        g.setColor(this.p.card);
        g.fill(card);
        g.setColor(this.p.cardBorder);
        g.setStroke(new BasicStroke(1f));
        g.draw(card);
    }

    private void drawPictureCard(Graphics2D g, double cx, double cy, double w, double h, double angle, String key, PlanSheet sheet)
    {
        Graphics2D c = (Graphics2D) g.create();
        c.translate(cx, cy);
        c.rotate(Math.toRadians(angle));
        Rectangle2D card = new Rectangle2D.Double(-w / 2, -h / 2, w, h);
        drawCard(c, card);
        drawSheet(c, "card." + key, sheet, inset(card, sheet instanceof PlanVolume ? -14 : 7));
        c.dispose();
    }

    /** A wall while it is drawn: its thickness inside, its outside face as the line followed */
    private void drawWallBeingDrawn(Graphics2D g, Point2D from, Point2D to, int side, boolean isCurrent)
    {
        double thickness = 32 * SCALE;
        double dx = side == 1 ? -thickness : side == 3 ? thickness : 0;
        double dy = side == 0 ? thickness : side == 2 ? -thickness : 0;
        Path2D band = new Path2D.Double();
        band.moveTo(from.getX(), from.getY());
        band.lineTo(to.getX(), to.getY());
        band.lineTo(to.getX() + dx, to.getY() + dy);
        band.lineTo(from.getX() + dx, from.getY() + dy);
        band.closePath();
        g.setColor(GettingStartedPalette.alpha(isCurrent ? this.p.accent : this.p.elementBorder, 0.3));
        g.fill(band);
        g.setColor(isCurrent ? this.p.accent : this.p.elementBorder);
        g.setStroke(new BasicStroke(1.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(new Line2D.Double(from, to));
    }

    private void drawLengthPill(Graphics2D g, double cx, double cy, double meters)
    {
        RoundRectangle2D pill = new RoundRectangle2D.Double(cx - 22, cy - 9, 44, 18, 18, 18);
        g.setColor(this.p.brand);
        g.fill(pill);
        drawCenteredText(g, String.format("%.2f m", meters), cx, cy + 4, getBaseFont().deriveFont(Font.BOLD, 9.5f), Color.WHITE, 40);
    }

    // The sheets of the house

    private FloorPlanDiagramGraph getBuilding(Step step)
    {
        return this.buildings.computeIfAbsent(step, this.house::build);
    }

    private PlanSheet getPlan(Step step, int level)
    {
        return getBuilding(step).getLevels().get(level);
    }

    private PlanFacade getFacade(FacadeSide side)
    {
        for (PlanFacade aFacade : getBuilding(Step.ROOF).getFacades())
        {
            if (aFacade.getFacadeSide() == side)
            {
                return aFacade;
            }
        }
        throw new IllegalStateException("No facade " + side);
    }

    private Point2D onPlan(double x, double y)
    {
        return new Point2D.Double(HOUSE_X + x * SCALE, HOUSE_Y + y * SCALE);
    }

    private Point2D onPlan(Point2D point)
    {
        return onPlan(point.getX(), point.getY());
    }

    /**
     * Draws the ground floor where the cursor of the scenes finds it ({@link #onPlan})
     */
    private void drawHouse(Graphics2D g, Step step)
    {
        PlanSheet plan = getPlan(step, 0);
        Rectangle2D bounds = plan.getClipBounds();
        Point2D corner = onPlan(bounds.getX(), bounds.getY());
        Rectangle2D area = new Rectangle2D.Double(corner.getX(), corner.getY(), bounds.getWidth() * SCALE, bounds.getHeight() * SCALE);
        Graphics2D clipped = (Graphics2D) g.create();
        clipped.clip(getCanvas());
        drawSheet(clipped, "house" + step, plan, area);
        clipped.dispose();
    }

    /**
     * @return where a point of a sheet is on the stage, the sheet being drawn within this area by {@link #drawSheet}
     */
    private Point2D getPointOf(PlanSheet sheet, Rectangle2D area, Point2D point)
    {
        return getPlacement(sheet.getClipBounds(), area).transform(point, null);
    }

    private AffineTransform getPlacement(Rectangle2D bounds, Rectangle2D area)
    {
        double scale = Math.min(area.getWidth() / bounds.getWidth(), area.getHeight() / bounds.getHeight());
        AffineTransform placement = AffineTransform.getTranslateInstance(area.getCenterX(), area.getCenterY());
        placement.scale(scale, scale);
        placement.translate(-bounds.getCenterX(), -bounds.getCenterY());
        return placement;
    }

    /**
     * Draws a sheet as large as it holds in an area, from an image made once per size of the guide and theme: the demonstrations
     * are repainted thirty times a second
     */
    private void drawSheet(Graphics2D g, String key, PlanSheet sheet, Rectangle2D area)
    {
        AffineTransform transform = g.getTransform();
        double pixels = Math.max(0.5, Math.hypot(transform.getScaleX(), transform.getShearY()));
        String current = this.p.isDark + " " + Math.round(pixels * 100);
        if (!current.equals(this.picturesKey))
        {
            this.pictures.clear();
            this.picturesKey = current;
        }
        String name = key + " " + Math.round(area.getWidth()) + " " + Math.round(area.getHeight());
        BufferedImage picture = this.pictures.computeIfAbsent(name, k -> createPicture(sheet, area, pixels));
        Graphics2D copy = (Graphics2D) g.create();
        copy.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        AffineTransform place = AffineTransform.getTranslateInstance(area.getX(), area.getY());
        place.scale(1 / pixels, 1 / pixels);
        copy.drawImage(picture, place, null);
        copy.dispose();
    }

    private BufferedImage createPicture(PlanSheet sheet, Rectangle2D area, double pixels)
    {
        BufferedImage image = new BufferedImage((int) Math.ceil(area.getWidth() * pixels) + 1,
                (int) Math.ceil(area.getHeight() * pixels) + 1, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = image.createGraphics();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        g2.scale(pixels, pixels);
        g2.transform(getPlacement(sheet.getClipBounds(),
                new Rectangle2D.Double(0, 0, area.getWidth(), area.getHeight())));
        Graphics2D diagram = createDiagramGraphics(g2);
        sheet.draw(diagram);
        diagram.dispose();
        g2.dispose();
        return image;
    }

    /**
     * @return a copy of these graphics showing the colors of a diagram as the current theme does
     */
    private Graphics2D createDiagramGraphics(Graphics2D g)
    {
        return ThemeManager.getInstance().getTheme().getDiagramGraphics((Graphics2D) g.create());
    }

    private Rectangle2D inset(Rectangle2D r, double margin)
    {
        return new Rectangle2D.Double(r.getX() + margin, r.getY() + margin, r.getWidth() - 2 * margin, r.getHeight() - 2 * margin);
    }

    /** Tools shown in a category: three rows at most */
    private static final int TILES = 9;

    /** The furniture comes after the elements of the building */
    private static final int FURNITURE_CATEGORY = 5;
}
