package com.horstmann.violet.product.diagram.floorplan.building;

import java.util.List;

import com.horstmann.violet.product.diagram.abstracts.IGraph;

/**
 * A building: its levels, one plan each, lying upon each other at the same coordinates, its roofs and its section.
 * It shows one sheet at a time, chosen in the panel at the right of the plan ({@link BuildingPanel}).
 */
public interface IBuilding extends IGraph
{
    /**
     * @return the levels, lowest first; at least the ground floor
     */
    List<PlanLevel> getLevels();

    /**
     * @return 0 for the ground floor, 1 and more above it, -1 and less below it
     */
    int getLevelNumber(PlanLevel level);

    /**
     * @return the altitude of the finished floor of a level, in cm from the ground floor's: the heights of the levels between them
     */
    int getElevation(PlanLevel level);

    /**
     * Adds a level and shows it: above the highest one (the attic stays above it), whose outside walls are copied, or below the lowest one, empty (a basement
     * seldom lies under the whole house)
     */
    PlanLevel addLevel(boolean isAbove);

    /**
     * @return the level under the roof, null if there is none
     */
    PlanLevel getAttic();

    /**
     * Adds a level under the roof and shows it: inside the outside walls of the level below, it takes nothing off the roof
     */
    PlanLevel addAttic();

    /**
     * Removes a level with all that is drawn on it (never the ground floor)
     */
    void removeLevel(PlanLevel level);

    /**
     * @return the section of the building, the only one
     */
    PlanSection getSection();

    /**
     * @return the drawings of its facades, in the order of {@link FacadeSide}
     */
    List<PlanFacade> getFacades();

    /**
     * @return the roofs of all the levels, seen from above
     */
    PlanRoofs getRoofs();

    /**
     * @return the plot with the building seen from above, null until the user asks for it
     */
    PlanSite getSite();

    /**
     * Lays the plot and the compass around the building, if they are not there yet, and shows them
     */
    PlanSite addSite();

    /**
     * Removes the plot with all that is laid on it
     */
    void removeSite();

    /**
     * @return all the sheets at once, to print or export them: never shown
     */
    PlanOverview getOverview();

    /**
     * @return the building seen from outside, in volume
     */
    PlanVolume getVolume();

    /**
     * @return the sheet shown
     */
    PlanSheet getActiveSheet();

    /**
     * @return the level shown, or the one shown last
     */
    PlanLevel getLastLevel();

    /**
     * @return the plan shown, or the one shown last: a level, the roofs or the site
     */
    PlanSheet getLastPlan();

    /**
     * Makes a plan (a level or the roofs) the one shown last, whatever is shown
     */
    void setLastPlan(PlanSheet plan);

    /**
     * @return the plan told from the others by its color in the volume and the section: the one shown last, null once the user has
     *         unselected it, until a plan is chosen again
     */
    PlanSheet getSelectedPlan();

    /**
     * No storey is told from the others any more; the plan shown last stays the one to go back to
     */
    void unselectPlan();

    /**
     * Shows a sheet
     */
    void activate(PlanSheet sheet);

    /**
     * @return true if a level is drawn in shadow below another one: as the user chose, else the level below for an upper floor, the
     *         one above for a basement
     */
    boolean isSilhouette(PlanLevel level, PlanLevel below);

    /**
     * Draws a level in shadow below all the others, or no more
     */
    void setSilhouette(PlanLevel level, boolean isShown);

    /**
     * @return the levels drawn in shadow below a level
     */
    List<PlanLevel> getSilhouettes(PlanLevel level);

    /**
     * @return the levels, their settings and the sheet shown, to undo a change of them ({@link #setLevelsState(Object)})
     */
    Object getLevelsState();

    void setLevelsState(Object state);
}
