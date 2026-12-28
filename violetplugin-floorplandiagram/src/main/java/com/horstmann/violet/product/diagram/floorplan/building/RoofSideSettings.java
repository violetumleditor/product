package com.horstmann.violet.product.diagram.floorplan.building;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import com.horstmann.violet.framework.propertyeditor.IDynamicPropertyBean;

/**
 * The settings of one side of a roof, as their dialog shows them: each change goes to the roof at once
 */
public class RoofSideSettings implements IDynamicPropertyBean
{
    public RoofSideSettings(RoofNode roof, int side)
    {
        this.roof = roof;
        this.side = side;
    }

    private RoofSide getSide()
    {
        return this.roof.getSides().get(this.side);
    }

    private void setSide(RoofSide newValue)
    {
        List<RoofSide> sides = new ArrayList<RoofSide>(this.roof.getSides());
        sides.set(this.side, newValue);
        this.roof.setSides(sides);
    }

    /**
     * @return true for a slope, false for a gable
     */
    public Boolean getSloping()
    {
        return getSide().isSloping();
    }

    public void setSloping(Boolean newValue)
    {
        setSide(getSide().withSloping(Boolean.TRUE.equals(newValue)));
    }

    public Integer getPitch()
    {
        return getSide().pitch();
    }

    public void setPitch(Integer newValue)
    {
        setSide(getSide().withPitch(newValue == null ? RoofSide.DEFAULT_PITCH : newValue));
    }

    public Integer getOverhang()
    {
        return getSide().overhang();
    }

    public void setOverhang(Integer newValue)
    {
        setSide(getSide().withOverhang(newValue == null ? RoofSide.DEFAULT_OVERHANG : newValue));
    }

    /**
     * @return where its slope starts above the floor: as the whole roof, or at a height of its own
     */
    public RoofChoice getStartChoice()
    {
        RoofChoice whole = this.roof.getStartChoice();
        List<Integer> values = new ArrayList<Integer>(whole.values());
        List<String> names = new ArrayList<String>(whole.names());
        names.set(0, PlanDrawing.getString("plan.roof.start.same"));
        return new RoofChoice(getSide().start(), values, names, true);
    }

    public void setStartChoice(RoofChoice newValue)
    {
        setSide(getSide().withStart(newValue == null ? null : newValue.value()));
    }

    @Override
    public boolean isPropertyShown(String propertyName)
    {
        return true;
    }

    @Override
    public String getPropertyTitle(String propertyName)
    {
        return PlanDrawing.getString("plan.property.roofside" + propertyName.toLowerCase(Locale.ROOT));
    }

    private final RoofNode roof;

    private final int side;
}
