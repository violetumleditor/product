package com.horstmann.violet.teavm.swing.supplements;

import java.io.File;
import java.nio.file.Path;

import com.horstmann.violet.teavm.swing.Supplement;

@Supplement("java.io.File")
final class FileSupplement
{
    static Path toPath(File file)
    {
        return Path.of(file.getPath());
    }
}
