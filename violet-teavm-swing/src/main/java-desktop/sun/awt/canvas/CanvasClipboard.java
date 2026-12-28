package sun.awt.canvas;

import java.awt.Image;
import java.awt.datatransfer.Clipboard;
import java.awt.datatransfer.ClipboardOwner;
import java.awt.datatransfer.DataFlavor;
import java.awt.datatransfer.StringSelection;
import java.awt.datatransfer.Transferable;
import java.awt.image.BufferedImage;

/**
 * The clipboard: what is copied stays here with all its forms, the browser getting its text or its image. What another application
 * copied comes when it is pasted.
 */
public final class CanvasClipboard extends Clipboard
{
    private CanvasClipboard()
    {
        super("System");
    }

    static CanvasClipboard getInstance()
    {
        return INSTANCE;
    }

    @Override
    public void setContents(Transferable newContents, ClipboardOwner newOwner)
    {
        super.setContents(newContents, newOwner);
        this.givenText = null;
        if (newContents == null)
        {
            return;
        }
        try
        {
            if (newContents.isDataFlavorSupported(DataFlavor.stringFlavor))
            {
                this.givenText = (String) newContents.getTransferData(DataFlavor.stringFlavor);
                if (this.givenText != null)
                {
                    Browser.writeClipboard(this.givenText);
                }
            }
            else if (newContents.isDataFlavorSupported(DataFlavor.imageFlavor))
            {
                BufferedImage image = CanvasImages.toBufferedImage((Image) newContents.getTransferData(DataFlavor.imageFlavor));
                if (image != null)
                {
                    Browser.writeClipboardImage(image.getDrawnSurface().getCanvas());
                }
            }
        }
        catch (Exception e)
        {
            // Kept here at least
        }
    }

    /** What the browser is about to paste */
    void onTextPasted(String text)
    {
        if (!text.equals(this.givenText) && (this.givenText == null || !text.equals(this.givenText.replace("\n", "\r\n"))))
        {
            this.givenText = text;
            super.setContents(new StringSelection(text.replace("\r\n", "\n")), null);
        }
    }

    /** An image copied in another application */
    void onImagePasted(BufferedImage image)
    {
        this.givenText = null;
        super.setContents(new PastedImage(image), null);
    }

    private static final class PastedImage implements Transferable
    {
        PastedImage(BufferedImage image)
        {
            this.image = image;
        }

        @Override
        public DataFlavor[] getTransferDataFlavors()
        {
            return new DataFlavor[] { DataFlavor.imageFlavor };
        }

        @Override
        public boolean isDataFlavorSupported(DataFlavor flavor)
        {
            return DataFlavor.imageFlavor.equals(flavor);
        }

        @Override
        public Object getTransferData(DataFlavor flavor)
        {
            return this.image;
        }

        private final BufferedImage image;
    }

    private static final CanvasClipboard INSTANCE = new CanvasClipboard();

    /** Last text the browser and this clipboard share */
    private String givenText;
}
