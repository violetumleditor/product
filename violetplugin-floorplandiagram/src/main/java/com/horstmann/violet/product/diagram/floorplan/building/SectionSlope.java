package com.horstmann.violet.product.diagram.floorplan.building;

import java.awt.geom.Point2D;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.horstmann.violet.product.diagram.abstracts.node.INode;

/**
 * A slope of the roof, or of the dormer, chosen on the section, whose pitch is written there and dragged
 *
 * @param node the roof or the dormer
 * @param side number of the side of the roof it rises from; not used for a dormer
 * @param isUpper true for the slope above the break of a mansard roof
 * @param place where its pitch is written: distance along the section, altitude
 * @param run how far its middle lies from its foot, on the plan
 * @param pitch in percent
 */
record SectionSlope(INode node, int side, boolean isUpper, Point2D place, double run, int pitch)
{
    /**
     * @return the slopes turned to the viewer or seen from their side
     */
    static List<SectionSlope> findAll(PlanSection section, INode node)
    {
        List<SectionSlope> slopes = new ArrayList<SectionSlope>();
        if (section.getLine() == null || !(node instanceof RoofNode) && !(node instanceof RoofElementNode))
        {
            return slopes;
        }
        SectionSpace space = new SectionSpace(section);
        Map<RoofPlane, RoofPiece> pieces = new LinkedHashMap<RoofPlane, RoofPiece>();
        for (RoofPiece aPiece : section.getBuilding().getRoofs().getRoofModel().getVisiblePieces())
        {
            RoofBody body = aPiece.getBody();
            RoofPlane plane = aPiece.getPlane();
            boolean isOfNode = node instanceof RoofNode ? body.getDormer() == null && body.getRoof() == node : body.getDormer() == node;
            double facing = plane.a() * space.getView().getX() + plane.b() * space.getView().getY();
            if (isOfNode && plane.getSlope() > 1e-6 && facing > -0.2 * plane.getSlope()
                    && (!pieces.containsKey(plane) || pieces.get(plane).getSurface() < aPiece.getSurface()))
            {
                pieces.put(plane, aPiece);
            }
        }
        for (Map.Entry<RoofPlane, RoofPiece> anEntry : pieces.entrySet())
        {
            RoofPlane plane = anEntry.getKey();
            Point2D middle = PlanGeometry.getCenter(anEntry.getValue().getPoints());
            double foot = Double.MAX_VALUE;
            for (Point2D p : anEntry.getValue().getPoints())
            {
                foot = Math.min(foot, (plane.a() * p.getX() + plane.b() * p.getY()) / plane.getSlope());
            }
            double run = (plane.a() * middle.getX() + plane.b() * middle.getY()) / plane.getSlope() - foot;
            Point2D place = new Point2D.Double(space.getPlace(middle), plane.getTop(middle.getX(), middle.getY()));
            if (node instanceof RoofElementNode)
            {
                Integer pitch = ((RoofElementNode) node).getPitch();
                return pitch == null ? slopes : List.of(new SectionSlope(node, 0, false, place, run, pitch));
            }
            RoofNode roof = (RoofNode) node;
            int[] side = roof.findSide(anEntry.getValue().getBody().getPlanes().indexOf(plane));
            if (side != null)
            {
                boolean isUpper = side[1] == 1;
                slopes.add(new SectionSlope(node, side[0], isUpper, place, run, isUpper ? roof.getUpperPitch() : roof.getSides().get(side[0]).pitch()));
            }
        }
        return slopes;
    }

    /**
     * Gives the slope another pitch, its foot staying where it is
     *
     * @param up how far its middle goes up
     * @param isFree true for no attraction by the pitches of the other sides
     */
    void raise(double up, boolean isFree)
    {
        int newPitch = (int) Math.round(this.pitch + up / Math.max(1, this.run) * 100);
        if (this.node instanceof RoofElementNode)
        {
            ((RoofElementNode) this.node).setPitch(Math.max(0, newPitch));
            return;
        }
        RoofNode roof = (RoofNode) this.node;
        if (this.isUpper)
        {
            roof.setUpperPitch(Math.max(1, newPitch));
            return;
        }
        List<RoofSide> sides = new ArrayList<RoofSide>(roof.getSides());
        for (int i = 0; i < sides.size() && !isFree; i++)
        {
            if (i != this.side && sides.get(i).isSloping() && Math.abs(sides.get(i).pitch() - newPitch) <= SAME_PITCH)
            {
                newPitch = sides.get(i).pitch();
            }
        }
        sides.set(this.side, sides.get(this.side).withPitch(Math.max(1, newPitch)));
        roof.setSides(sides);
    }

    /** As near as this to the pitch of another side, it takes the same one */
    private static final int SAME_PITCH = 1;
}
