/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.product.diagram.classes.nodes;

import com.horstmann.violet.product.diagram.abstracts.property.MultiLineString;

/**
 * An interface: its name, under its stereotype, and its methods
 */
public class InterfaceNode extends CompartmentNode
{
    private MultiLineString name;
    private MultiLineString methods;

    public InterfaceNode()
    {
        this.methods = new MultiLineString();
        this.methods.setJustification(MultiLineString.Justification.LEFT);
        this.name = new MultiLineString();
        this.name.setSize(MultiLineString.FontSize.LARGE);
        this.name.setText("«interface»");
    }

    @Override
    protected MultiLineString[] getCompartmentTexts()
    {
        return new MultiLineString[] { this.name, this.methods };
    }

    public MultiLineString getName()
    {
        return this.name;
    }

    public void setName(MultiLineString text)
    {
        this.name = text;
    }

    public MultiLineString getMethods()
    {
        return this.methods;
    }

    public void setMethods(MultiLineString text)
    {
        this.methods = text;
    }

    @Override
    public InterfaceNode clone()
    {
        InterfaceNode copy = (InterfaceNode) super.clone();
        copy.setName(this.name.clone());
        copy.setMethods(this.methods.clone());
        return copy;
    }
}
