package com.horstmann.violet.teavm.swing.supplements;

import java.io.ByteArrayOutputStream;

import com.horstmann.violet.teavm.swing.Supplement;

@Supplement("java.io.ByteArrayOutputStream")
final class ByteArrayOutputStreamSupplement
{
    static void writeBytes(ByteArrayOutputStream output, byte[] bytes)
    {
        output.write(bytes, 0, bytes.length);
    }
}
