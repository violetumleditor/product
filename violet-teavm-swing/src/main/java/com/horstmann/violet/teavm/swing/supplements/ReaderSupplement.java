package com.horstmann.violet.teavm.swing.supplements;

import com.horstmann.violet.teavm.swing.Supplement;

@Supplement("java.io.Reader")
final class ReaderSupplement
{
    static long transferTo(java.io.Reader reader, java.io.Writer writer) throws java.io.IOException
    {
        char[] buffer = new char[8192];
        long result = 0;
        for (int count = reader.read(buffer); count >= 0; count = reader.read(buffer))
        {
            writer.write(buffer, 0, count);
            result += count;
        }
        return result;
    }
}
