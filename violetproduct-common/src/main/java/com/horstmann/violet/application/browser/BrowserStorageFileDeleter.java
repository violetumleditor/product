package com.horstmann.violet.application.browser;

import java.io.File;

import com.horstmann.violet.framework.file.persistence.IFileDeleter;

/**
 * Deletes a file of the storage of the browser, /files.
 */
public class BrowserStorageFileDeleter implements IFileDeleter
{
    private static final String STORAGE_DIRECTORY = BrowserInterfaceService.STORAGE_DIRECTORY;

    public BrowserStorageFileDeleter(String filename)
    {
        this.filename = filename;
    }

    @Override
    public void delete()
    {
        new File(STORAGE_DIRECTORY, this.filename).delete();
    }

    private final String filename;
}
