package sun.awt.canvas.patch;

import sun.awt.canvas.Patch;

@Patch("javax.swing.text.AbstractDocument")
final class AbstractDocumentPatch
{
    /** Texts are written from the left to the right */
    static byte[] calculateBidiLevels(javax.swing.text.AbstractDocument document, int firstPStart, int lastPEnd)
    {
        return new byte[lastPEnd - firstPStart];
    }
}
