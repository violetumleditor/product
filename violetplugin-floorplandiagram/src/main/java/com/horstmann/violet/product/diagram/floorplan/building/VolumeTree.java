package com.horstmann.violet.product.diagram.floorplan.building;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * The faces of a building sorted by the planes they lie in (a binary space partition), once for all directions: from any of them it
 * gives the faces from the farthest to the nearest, so that drawn in this order each one hides what lies behind it. The result is
 * made of plain shapes, as sharp on paper as on the screen.
 */
final class VolumeTree
{
    /**
     * @param faces at least one
     */
    VolumeTree(List<VolumeFace> faces)
    {
        VolumeFace plane = choosePlane(faces);
        List<VolumeFace> inFront = new ArrayList<VolumeFace>();
        List<VolumeFace> behind = new ArrayList<VolumeFace>();
        for (VolumeFace aFace : faces)
        {
            int side = aFace == plane ? 0 : plane.getSide(aFace);
            if (side == 0)
            {
                this.faces.add(aFace);
            }
            else if (side == 2)
            {
                VolumeFace[] parts = plane.split(aFace);
                addIfAny(inFront, parts[0]);
                addIfAny(behind, parts[1]);
            }
            else
            {
                (side > 0 ? inFront : behind).add(aFace);
            }
        }
        this.normal = plane.getNormal();
        this.front = inFront.isEmpty() ? null : new VolumeTree(inFront);
        this.back = behind.isEmpty() ? null : new VolumeTree(behind);
    }

    private void addIfAny(List<VolumeFace> list, VolumeFace face)
    {
        if (!face.getPoints().isEmpty())
        {
            list.add(face);
        }
    }

    /**
     * @return among some faces, the one whose plane cuts the fewest others
     */
    private VolumeFace choosePlane(List<VolumeFace> faces)
    {
        VolumeFace best = faces.get(0);
        double bestCost = Double.MAX_VALUE;
        int step = Math.max(1, faces.size() / CANDIDATES);
        for (int i = 0; i < faces.size(); i += step)
        {
            int cuts = 0;
            int balance = 0;
            for (VolumeFace aFace : faces)
            {
                int side = faces.get(i).getSide(aFace);
                cuts += side == 2 ? 1 : 0;
                balance += side == 2 ? 0 : side;
            }
            double cost = cuts * 8.0 + Math.abs(balance);
            if (cost < bestCost)
            {
                bestCost = cost;
                best = faces.get(i);
            }
        }
        return best;
    }

    /**
     * Gives the faces from the farthest to the nearest, those of a same plane together
     *
     * @param toViewer direction the building is looked at from
     */
    void visit(double[] toViewer, Consumer<List<VolumeFace>> visitor)
    {
        boolean isFrontNearer = this.normal[0] * toViewer[0] + this.normal[1] * toViewer[1] + this.normal[2] * toViewer[2] > 0;
        VolumeTree farther = isFrontNearer ? this.back : this.front;
        VolumeTree nearer = isFrontNearer ? this.front : this.back;
        if (farther != null)
        {
            farther.visit(toViewer, visitor);
        }
        visitor.accept(this.faces);
        if (nearer != null)
        {
            nearer.visit(toViewer, visitor);
        }
    }

    /**
     * @return those lying in its plane
     */
    List<VolumeFace> getFaces()
    {
        return this.faces;
    }

    double[] getNormal()
    {
        return this.normal;
    }

    /**
     * @return what lies in front of its plane, null for nothing
     */
    VolumeTree getFront()
    {
        return this.front;
    }

    VolumeTree getBack()
    {
        return this.back;
    }

    private final List<VolumeFace> faces = new ArrayList<VolumeFace>();

    private final double[] normal;

    private final VolumeTree front;

    private final VolumeTree back;

    /** How many planes are tried at most for each part */
    private static final int CANDIDATES = 12;
}
