package com.horstmann.violet.product.diagram.floorplan.building;

import java.util.ArrayList;
import java.util.List;

/**
 * The four facades of the building together, to print or export them as a permit asks for them
 */
public class PlanFacades extends PlanOverview
{
    @Override
    public String getTitle()
    {
        return PlanDrawing.getString("plan.sheet.facades");
    }

    @Override
    List<Place> getPlaces()
    {
        List<Place> places = new ArrayList<Place>();
        addFacades(0, places);
        return places;
    }
}
