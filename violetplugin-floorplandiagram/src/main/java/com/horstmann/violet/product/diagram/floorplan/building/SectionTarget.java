package com.horstmann.violet.product.diagram.floorplan.building;

import java.awt.geom.Area;

import com.horstmann.violet.product.diagram.abstracts.node.INode;

/**
 * An element of the plans seen on the section, where it may be chosen, moved and set
 *
 * @param node the element
 * @param shape what shows it: distance along the section, altitude upwards
 * @param face the outside face showing it, null where it is cut
 */
record SectionTarget(INode node, Area shape, VolumeFace face)
{
}
