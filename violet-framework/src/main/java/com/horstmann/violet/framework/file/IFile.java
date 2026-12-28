/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.framework.file;

public interface IFile
{

    public abstract String getFilename();

    public abstract String getDirectory();

    /**
     * @return true if this file is using a temporary auto-generated filename and has not yet been
     *         explicitly named by the user. Defaults to false for plain file references.
     */
    public default boolean isTemporaryFilename()
    {
        return false;
    }

}