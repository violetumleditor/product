package com.horstmann.violet.product.diagram.floorplan.building;

import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.List;

import com.horstmann.violet.framework.file.export.IPagedGraph;

/**
 * The document of a building permit, one drawing per A4 page: the building in volume, its levels and its roofs, its sections and its
 * facades. The plans of all the levels lie at the same place of their page, at the same scale: put upon each other, they line up.
 */
public class PlanPages
{
    /**
     * @param sections across and along the building
     */
    public PlanPages(IBuilding building, List<PlanSection> sections)
    {
        this.building = building;
        this.sections = sections;
    }

    /**
     * @return the pages in their order, none while no wall is drawn
     */
    public List<IPagedGraph.Page> create()
    {
        List<PlanPage> pages = new ArrayList<PlanPage>();
        if (!this.building.getVolume().isEmpty())
        {
            pages.add(createVolumePage());
            PlanSite site = this.building.getSite();
            if (site != null)
            {
                Rectangle2D shown = site.getClipBounds();
                pages.add(createPage(site, PlanDrawing.getString("plan.page.code.site"), shown, shown.getWidth(), shown.getHeight()));
            }
            pages.addAll(createPlanPages());
            pages.addAll(createElevationPages());
        }
        for (int i = 0; i < pages.size(); i++)
        {
            pages.get(i).setNumber(i + 1, pages.size());
        }
        return new ArrayList<IPagedGraph.Page>(pages);
    }

    /**
     * The volume as the user turned it, with the table of surfaces laid on a plan, if any
     */
    private PlanPage createVolumePage()
    {
        PlanVolume volume = this.building.getVolume();
        SurfaceTableNode table = findTable();
        PlanPage page = new PlanPage(PlanDrawing.getString("plan.page.volume"), "", table == null, 0);
        Rectangle2D room = PlanPage.getRoom(table == null);
        double tableHeight = 0;
        if (table != null)
        {
            Rectangle2D size = table.getBounds();
            double scale = Math.min(MAX_TABLE_SCALE, Math.min(room.getWidth() / size.getWidth(), room.getHeight() * 0.6 / size.getHeight()));
            tableHeight = size.getHeight() * scale + 20;
            page.add(table::draw, scale, room.getCenterX() - (table.getLocationOnGraph().getX() + size.getWidth() / 2) * scale,
                    room.getMaxY() - 10 - (table.getLocationOnGraph().getY() + size.getHeight()) * scale);
        }
        Rectangle2D size = volume.getFrameBounds();
        double scale = Math.min(room.getWidth() / size.getWidth(), (room.getHeight() - tableHeight) / size.getHeight());
        page.add(volume::draw, scale, room.getCenterX() - size.getCenterX() * scale,
                room.getY() + (room.getHeight() - tableHeight) / 2 - size.getCenterY() * scale);
        return page;
    }

    private SurfaceTableNode findTable()
    {
        for (PlanLevel aLevel : this.building.getLevels())
        {
            List<SurfaceTableNode> tables = PlacedNode.findAll(aLevel, SurfaceTableNode.class);
            if (!tables.isEmpty())
            {
                return tables.get(0);
            }
        }
        return null;
    }

    private List<PlanPage> createPlanPages()
    {
        List<PlanSheet> plans = new ArrayList<PlanSheet>();
        for (PlanLevel aLevel : this.building.getLevels())
        {
            if (aLevel.getOwnBounds() != null)
            {
                plans.add(new LevelPicture(aLevel, false));
            }
        }
        if (!this.building.getRoofs().getRoofNodes().isEmpty())
        {
            plans.add(this.building.getRoofs());
        }
        Rectangle2D all = null;
        for (PlanSheet aPlan : plans)
        {
            all = all == null ? aPlan.getClipBounds() : all.createUnion(aPlan.getClipBounds());
        }
        List<PlanPage> pages = new ArrayList<PlanPage>();
        for (PlanSheet aPlan : plans)
        {
            String code = aPlan instanceof PlanRoofs ? PlanDrawing.getString("plan.page.code.facades") : "";
            PlanPage page = createPage(aPlan, code, all, all.getWidth(), all.getHeight());
            CompassNode compass = this.building.getSite() == null ? null : this.building.getSite().getCompass();
            if (compass != null)
            {
                Rectangle2D room = PlanPage.getRoom(page.getWidth() > page.getHeight());
                Point2D place = new Point2D.Double(room.getMaxX() - COMPASS_SIZE, room.getY() + COMPASS_SIZE);
                page.add(g2 -> CompassNode.draw(g2, place, COMPASS_SIZE, compass.getAngle()), 1, 0, 0);
            }
            pages.add(page);
        }
        return pages;
    }

    /**
     * The sections and the facades, each at the largest scale its page allows
     */
    private List<PlanPage> createElevationPages()
    {
        List<PlanSection> elevations = new ArrayList<PlanSection>(this.sections);
        List<PlanFacade> facades = this.building.getFacades();
        elevations.addAll(List.of(facades.get(0), facades.get(2), facades.get(3), facades.get(1)));
        elevations.removeIf(aSection -> aSection.getOwnBounds() == null);
        List<PlanPage> pages = new ArrayList<PlanPage>();
        for (PlanSection aSection : elevations)
        {
            String code = PlanDrawing.getString(aSection instanceof PlanFacade ? "plan.page.code.facades" : "plan.page.code.section");
            String title = getTitle(aSection);
            if (!(aSection instanceof PlanFacade))
            {
                String letter = this.sections.indexOf(aSection) == 0 ? "A" : "B";
                title += " " + letter + "\u2013" + letter + "\u2019";
            }
            PlanPage page = createPage(aSection, title, code, aSection.getClipBounds(), aSection.getClipBounds().getWidth(),
                    aSection.getClipBounds().getHeight());
            if (!(aSection instanceof PlanFacade))
            {
                Rectangle2D room = PlanPage.getRoom(page.getWidth() > page.getHeight());
                page.add(new CutKeyPlan(aSection, this.sections.indexOf(aSection) == 0 ? "A" : "B", KEY_PLAN_SIZE)::draw, 1, room.getX(), room.getY());
            }
            pages.add(page);
        }
        return pages;
    }

    /**
     * @param shown the part of the drawing centered on the page
     * @param width the room the largest of the drawings at this scale needs
     */
    private PlanPage createPage(PlanSheet sheet, String code, Rectangle2D shown, double width, double height)
    {
        return createPage(sheet, getTitle(sheet), code, shown, width, height);
    }

    private PlanPage createPage(PlanSheet sheet, String title, String code, Rectangle2D shown, double width, double height)
    {
        int upright = findScale(false, width, height);
        int landscape = findScale(true, width, height);
        boolean isLandscape = landscape < upright || landscape == upright && width >= height;
        int scale = Math.min(upright, landscape);
        double points = PlanPage.getPointsPerCentimeter(scale);
        Rectangle2D room = PlanPage.getRoom(isLandscape);
        PlanPage page = new PlanPage(title, code, isLandscape, scale);
        page.add(sheet instanceof PlanSection ? g2 -> ((PlanSection) sheet).drawForPage(g2, scale) : sheet::draw, points, room.getCenterX() - shown.getCenterX() * points, room.getCenterY() - shown.getCenterY() * points);
        return page;
    }

    /**
     * @return the name of a sheet, both sections told from each other
     */
    public static String getTitle(PlanSheet sheet)
    {
        if (sheet instanceof PlanSection && !(sheet instanceof PlanFacade))
        {
            return PlanDrawing.getString(((PlanSection) sheet).isLengthwise() ? "plan.section.lengthwise.title" : "plan.section.across.title");
        }
        return sheet.getTitle();
    }

    /**
     * @return the largest usual scale at which a drawing fits in a page
     */
    private int findScale(boolean isLandscape, double width, double height)
    {
        Rectangle2D room = PlanPage.getRoom(isLandscape);
        for (int aScale : SCALES)
        {
            double points = PlanPage.getPointsPerCentimeter(aScale);
            if (width * points <= room.getWidth() && height * points <= room.getHeight())
            {
                return aScale;
            }
        }
        int scale = SCALES[SCALES.length - 1];
        while (width * PlanPage.getPointsPerCentimeter(scale) > room.getWidth() || height * PlanPage.getPointsPerCentimeter(scale) > room.getHeight())
        {
            scale *= 2;
        }
        return scale;
    }

    private final IBuilding building;

    private final List<PlanSection> sections;

    private static final int[] SCALES = { 50, 75, 100, 125, 150, 200, 250, 500 };

    /** In points */
    private static final double COMPASS_SIZE = 30;

    private static final double KEY_PLAN_SIZE = 105;

    private static final double MAX_TABLE_SCALE = 0.85;
}
