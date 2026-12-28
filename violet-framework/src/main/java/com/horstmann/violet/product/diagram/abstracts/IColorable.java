/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.product.diagram.abstracts;

import java.awt.Color;

public interface IColorable
{

    public void setBackgroundColor(Color bgColor);
    
    public Color getBackgroundColor();
    
    public void setBorderColor(Color borderColor);

    public Color getBorderColor();
    
    public void setTextColor(Color textColor);
    
    public Color getTextColor();
    
}
