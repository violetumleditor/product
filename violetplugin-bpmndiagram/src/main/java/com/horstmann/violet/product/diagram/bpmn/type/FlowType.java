/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.product.diagram.bpmn.type;

/**
 * The kind of a BPMN sequence flow: normal, or timer (a clock where it starts: the next step waits for a date or a delay, as a
 * scheduled task). Saved by name.
 */
public enum FlowType
{
    NORMAL, TIMER;
}
