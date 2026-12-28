package sun.awt.canvas.patch;

import sun.awt.canvas.Patch;

@Patch("javax.swing.JEditorPane")
final class JEditorPanePatch
{
    static javax.swing.text.EditorKit createEditorKitForContentType(String type)
    {
        return type.equals("text/html") ? new javax.swing.text.html.HTMLEditorKit()
                : type.equals("text/plain") ? new javax.swing.JEditorPane.PlainEditorKit() : null;
    }
}
