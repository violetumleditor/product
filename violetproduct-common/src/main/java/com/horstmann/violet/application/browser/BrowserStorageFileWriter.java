package com.horstmann.violet.application.browser;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;

import com.horstmann.violet.framework.file.IFile;
import com.horstmann.violet.framework.file.persistence.IFileWriter;

/**
 * Writes a diagram file into the storage of the browser, /files.
 */
public class BrowserStorageFileWriter implements IFileWriter {

    private static final String STORAGE_DIRECTORY = BrowserInterfaceService.STORAGE_DIRECTORY;

    private final String filename;

    public BrowserStorageFileWriter(String filename) {
        this.filename = filename;
    }

    @Override
    public OutputStream getOutputStream() throws IOException {
        return new FileOutputStream(new File(STORAGE_DIRECTORY, filename));
    }

    @Override
    public IFile getFileDefinition() {
        return new IFile() {
            @Override
            public String getDirectory() {
                return STORAGE_DIRECTORY;
            }

            @Override
            public String getFilename() {
                return filename;
            }
        };
    }
}
