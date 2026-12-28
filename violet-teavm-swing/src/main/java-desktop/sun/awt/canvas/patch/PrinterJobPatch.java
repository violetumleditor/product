package sun.awt.canvas.patch;

import java.awt.HeadlessException;
import java.awt.print.PrinterJob;

import sun.awt.canvas.Patch;

/** A page prints through a PDF or the browser */
@Patch("java.awt.print.PrinterJob")
final class PrinterJobPatch
{
    static PrinterJob getPrinterJob()
    {
        throw new HeadlessException();
    }
}
