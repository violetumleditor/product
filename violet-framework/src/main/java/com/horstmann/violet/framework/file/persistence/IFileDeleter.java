/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.framework.file.persistence;

/**
 * Represents a delete operation for a specific file.
 * Implementations are environment-specific (standard filesystem, browser storage, etc.).
 * Analogous to {@link IFileWriter} for write operations.
 */
public interface IFileDeleter
{
    /**
     * Deletes the file this deleter is bound to.
     * Implementations should perform best-effort deletion without throwing.
     */
    void delete();
}
