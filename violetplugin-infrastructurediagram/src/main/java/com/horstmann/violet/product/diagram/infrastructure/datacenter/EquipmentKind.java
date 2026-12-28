/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.product.diagram.infrastructure.datacenter;

/**
 * The kinds of rack-mount equipment, with their height in units and their number of ports when created
 */
public enum EquipmentKind
{
    SERVER(1, 4), SWITCH(1, 48), ROUTER(1, 8), FIREWALL(1, 8), STORAGE(2, 4), PATCH_PANEL(1, 24), PDU(1, 8), UPS(2, 8),
    KVM_CONSOLE(1, 0), KVM_SWITCH(1, 8), CABLE_MANAGER(1, 0), SHELF(1, 0), BLANK(1, 0);

    private EquipmentKind(int defaultUnits, int defaultPorts)
    {
        this.defaultUnits = defaultUnits;
        this.defaultPorts = defaultPorts;
    }

    public int getDefaultUnits()
    {
        return this.defaultUnits;
    }

    public int getDefaultPorts()
    {
        return this.defaultPorts;
    }

    /**
     * @return true if its number of ports (or outlets) can be chosen
     */
    public boolean hasPorts()
    {
        return this.defaultPorts > 0;
    }

    private final int defaultUnits;

    private final int defaultPorts;
}
