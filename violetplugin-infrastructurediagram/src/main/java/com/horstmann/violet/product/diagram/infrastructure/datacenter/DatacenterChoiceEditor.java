/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.product.diagram.infrastructure.datacenter;

import java.awt.Graphics2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Rectangle2D;
import java.util.Locale;
import java.util.MissingResourceException;
import java.util.ResourceBundle;

import javax.swing.Icon;

import com.horstmann.violet.framework.propertyeditor.CustomPropertyEditorSupport;
import com.horstmann.violet.framework.propertyeditor.customeditor.ChoiceIcons;

/**
 * Edits a choice of a piece of equipment with chips (icon + name): the kind of links of a patch panel, the orientation of a PDU
 */
abstract class DatacenterChoiceEditor extends CustomPropertyEditorSupport
{
    DatacenterChoiceEditor(Enum<?>[] choices, String keyPrefix)
    {
        super(getNames(choices), choices);
        this.choices = choices;
        this.keyPrefix = keyPrefix;
    }

    private static String[] getNames(Enum<?>[] choices)
    {
        String[] names = new String[choices.length];
        for (int i = 0; i < choices.length; i++)
        {
            names[i] = choices[i].name();
        }
        return names;
    }

    @Override
    public Icon getIcon(int index)
    {
        final Enum<?> choice = this.choices[index];
        return ChoiceIcons.custom(g2 -> paintChoice(g2, choice));
    }

    @Override
    public boolean isShownAsChips()
    {
        return true;
    }

    @Override
    public String getDisplayName(int index)
    {
        String key = "datacenter." + this.keyPrefix + "." + this.choices[index].name().toLowerCase(Locale.ROOT);
        try
        {
            return ResourceBundle.getBundle("properties.InfrastructureDiagramGraphStrings", Locale.getDefault()).getString(key);
        }
        catch (MissingResourceException e)
        {
            return this.choices[index].name();
        }
    }

    /**
     * Paints the icon of a choice, with the color and the stroke set, in a 24 x 14 area at the origin
     */
    protected abstract void paintChoice(Graphics2D g2, Enum<?> choice);

    private final Enum<?>[] choices;

    private final String keyPrefix;

    /**
     * Copper (an RJ45 socket) or fiber (a duplex LC)
     */
    public static class PortTypeEditor extends DatacenterChoiceEditor
    {
        public PortTypeEditor()
        {
            super(PortType.values(), "porttype");
        }

        @Override
        protected void paintChoice(Graphics2D g2, Enum<?> choice)
        {
            if (PortType.FIBER.equals(choice))
            {
                g2.draw(new Ellipse2D.Double(4, 3, 7, 7));
                g2.draw(new Ellipse2D.Double(13, 3, 7, 7));
                g2.fill(new Ellipse2D.Double(6.5, 5.5, 2, 2));
                g2.fill(new Ellipse2D.Double(15.5, 5.5, 2, 2));
            }
            else
            {
                g2.draw(new Rectangle2D.Double(6, 2, 12, 10));
                g2.draw(new Rectangle2D.Double(9, 9, 6, 3));
            }
        }
    }

    /**
     * Horizontal (across the rack) or vertical (along its side)
     */
    public static class OrientationEditor extends DatacenterChoiceEditor
    {
        public OrientationEditor()
        {
            super(PduOrientation.values(), "orientation");
        }

        @Override
        protected void paintChoice(Graphics2D g2, Enum<?> choice)
        {
            if (PduOrientation.VERTICAL.equals(choice))
            {
                g2.draw(new Rectangle2D.Double(9, 0, 6, 14));
                g2.draw(new Line2D.Double(12, 3, 12, 4));
                g2.draw(new Line2D.Double(12, 7, 12, 8));
                g2.draw(new Line2D.Double(12, 11, 12, 12));
            }
            else
            {
                g2.draw(new Rectangle2D.Double(0, 4, 24, 6));
                g2.draw(new Line2D.Double(5, 7, 6, 7));
                g2.draw(new Line2D.Double(11, 7, 12, 7));
                g2.draw(new Line2D.Double(17, 7, 18, 7));
            }
        }
    }
}
