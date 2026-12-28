/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.application.browser;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;

import com.horstmann.violet.framework.file.IFile;
import com.horstmann.violet.framework.file.persistence.IFileWriter;

public class BrowserDownloadFileWriter implements IFileWriter {

    private final String filename;
    private final BrowserDownloadOutputStream stream;

    public BrowserDownloadFileWriter(String filename) {
        this.filename = filename;
        this.stream = new BrowserDownloadOutputStream(filename);
    }

    @Override
    public OutputStream getOutputStream() {
        return stream;
    }

    @Override
    public IFile getFileDefinition() {
        return new IFile() {
            @Override
            public String getDirectory() {
                return "browser";
            }

            @Override
            public String getFilename() {
                return filename;
            }
        };
    }

    private static String guessMimeType(String filename, byte[] content) {
        String lower = filename == null ? "" : filename.toLowerCase();
        if (lower.endsWith(".png")) {
            return "image/png";
        }
        if (lower.endsWith(".jpg") || lower.endsWith(".jpeg")) {
            return "image/jpeg";
        }
        if (lower.endsWith(".gif")) {
            return "image/gif";
        }
        if (lower.endsWith(".zip")) {
            return "application/zip";
        }
        if (lower.endsWith(".pdf")) {
            return "application/pdf";
        }
        if (lower.endsWith(".svg")) {
            return "image/svg+xml";
        }
        if (lower.endsWith(".html") || lower.endsWith(".htm")) {
            String contentText = new String(content, StandardCharsets.UTF_8);
            if (contentText.contains("<html")) {
                return "text/html;charset=UTF-8";
            }
            if (contentText.contains("<svg")) {
                return "image/svg+xml";
            }
        }
        return "application/octet-stream";
    }

    private static final class BrowserDownloadOutputStream extends ByteArrayOutputStream {

        private final String filename;
        private boolean closed = false;

        private BrowserDownloadOutputStream(String filename) {
            this.filename = filename;
        }

        @Override
        public void close() throws IOException {
            if (this.closed) {
                return;
            }
            this.closed = true;
            super.close();
            byte[] content = toByteArray();
            String mimeType = guessMimeType(filename, content);
            BrowserInterfaceService.downloadFile(filename, mimeType, content);
        }
    }
}