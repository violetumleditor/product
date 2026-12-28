package sun.awt.canvas.patch;

import sun.awt.canvas.Patch;

@Patch("javax.swing.plaf.basic.BasicComboBoxEditor")
final class BasicComboBoxEditorPatch
{
    /** The value has the type of the former one */
    static Object getItem(javax.swing.plaf.basic.BasicComboBoxEditor editor)
    {
        String text = editor.editor.getText();
        Object oldValue = editor.oldValue;
        if (oldValue == null || oldValue instanceof String)
        {
            return text;
        }
        if (text.equals(oldValue.toString()))
        {
            return oldValue;
        }
        try
        {
            return oldValue instanceof Integer ? Integer.valueOf(text)
                    : oldValue instanceof Double ? Double.valueOf(text)
                            : oldValue instanceof Float ? Float.valueOf(text)
                                    : oldValue instanceof Long ? Long.valueOf(text)
                                            : oldValue instanceof Boolean ? Boolean.valueOf(text) : (Object) text;
        }
        catch (NumberFormatException e)
        {
            return text;
        }
    }
}
