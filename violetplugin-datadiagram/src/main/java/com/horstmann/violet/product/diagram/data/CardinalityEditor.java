/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.product.diagram.data;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.util.Locale;
import java.util.MissingResourceException;
import java.util.ResourceBundle;

import javax.swing.Icon;

import com.horstmann.violet.framework.propertyeditor.CustomPropertyEditorSupport;
import com.horstmann.violet.framework.propertyeditor.customeditor.ChoiceIcons;

/**
 * Edits the cardinality of an end of a relationship with chips: the marks of the crow's foot notation and their meaning in
 * words, as the notation means nothing to who doesn't know it
 */
public class CardinalityEditor extends CustomPropertyEditorSupport
{

    public CardinalityEditor()
    {
        super(getNames(), Cardinality.values());
    }

    private static String[] getNames()
    {
        Cardinality[] choices = Cardinality.values();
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
        final Cardinality choice = Cardinality.values()[index];
        return ChoiceIcons.custom(g2 -> paintChoice(g2, choice));
    }

    /**
     * Paints the end of a line touching a table on the right, in a 24 x 14 area
     */
    private void paintChoice(Graphics2D g2, Cardinality choice)
    {
        double y = 7;
        double end = 23;
        g2.draw(new Line2D.Double(1, y, end, y));
        g2.draw(new Line2D.Double(end, 1, end, 13));
        double outer;
        if (choice.isMany())
        {
            g2.draw(new Line2D.Double(end - 8, y, end, 2));
            g2.draw(new Line2D.Double(end - 8, y, end, 12));
            outer = end - 12;
        }
        else
        {
            g2.draw(new Line2D.Double(end - 5, 2, end - 5, 12));
            outer = end - 10;
        }
        if (choice.isOptional())
        {
            Ellipse2D circle = new Ellipse2D.Double(outer - 6, y - 3, 6, 6);
            Color lineColor = g2.getColor();
            g2.setColor(Color.WHITE);
            g2.fill(circle);
            g2.setColor(lineColor);
            g2.draw(circle);
        }
        else
        {
            g2.draw(new Line2D.Double(outer, 2, outer, 12));
        }
    }

    @Override
    public boolean isShownAsChips()
    {
        return true;
    }

    @Override
    public String getDisplayName(int index)
    {
        String key = "cardinality." + Cardinality.values()[index].name().toLowerCase(Locale.ROOT);
        try
        {
            return ResourceBundle.getBundle(DataDiagramConstant.DATA_DIAGRAM_STRINGS, Locale.getDefault()).getString(key);
        }
        catch (MissingResourceException e)
        {
            return Cardinality.values()[index].name();
        }
    }

}
