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
 * A class: its name, its attributes, its methods
 */
public class ClassNode extends CompartmentNode
{
    private MultiLineString name;
    private MultiLineString attributes;
    private MultiLineString methods;

    public ClassNode()
    {
        this.name = new MultiLineString();
        this.name.setSize(MultiLineString.FontSize.LARGE);
        this.attributes = new MultiLineString();
        this.methods = new MultiLineString();
        this.attributes.setJustification(MultiLineString.Justification.LEFT);
        this.methods.setJustification(MultiLineString.Justification.LEFT);
    }

    @Override
    protected MultiLineString[] getCompartmentTexts()
    {
        return new MultiLineString[] { this.name, this.attributes, this.methods };
    }

    public MultiLineString getName()
    {
        return this.name;
    }

    public void setName(MultiLineString text)
    {
        this.name = text;
    }

    public MultiLineString getAttributes()
    {
        return this.attributes;
    }

    public void setAttributes(MultiLineString text)
    {
        this.attributes = text;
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
    public ClassNode clone()
    {
        ClassNode copy = (ClassNode) super.clone();
        copy.setName(this.name.clone());
        copy.setAttributes(this.attributes.clone());
        copy.setMethods(this.methods.clone());
        return copy;
    }
}
