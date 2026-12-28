package com.horstmann.violet.teavm.swing.supplements;

import com.horstmann.violet.teavm.swing.Supplement;

@Supplement("java.util.Base64$Encoder")
final class EncoderSupplement
{
    static java.io.OutputStream wrap(java.util.Base64.Encoder encoder, java.io.OutputStream output)
    {
        return new java.io.OutputStream()
        {
            @Override
            public void write(int value) throws java.io.IOException
            {
                this.buffer[this.size++] = (byte) value;
                if (this.size == this.buffer.length)
                {
                    writeBuffer();
                }
            }

            private void writeBuffer() throws java.io.IOException
            {
                output.write(encoder.encode(java.util.Arrays.copyOf(this.buffer, this.size)));
                this.size = 0;
            }

            @Override
            public void close() throws java.io.IOException
            {
                writeBuffer();
                output.close();
            }

            /** A multiple of three: written without padding */
            private final byte[] buffer = new byte[3 * 4096];
            private int size;
        };
    }
}
