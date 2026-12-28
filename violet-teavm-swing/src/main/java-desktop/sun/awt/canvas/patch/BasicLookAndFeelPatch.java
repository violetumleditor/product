package sun.awt.canvas.patch;

import javax.swing.Action;
import javax.swing.ActionMap;
import javax.swing.plaf.ActionMapUIResource;
import javax.swing.plaf.basic.BasicLookAndFeel;

import sun.awt.canvas.Patch;

/** Without the sounds of the look and feel */
@Patch("javax.swing.plaf.basic.BasicLookAndFeel")
final class BasicLookAndFeelPatch
{
    static ActionMap getAudioActionMap(BasicLookAndFeel look)
    {
        return new ActionMapUIResource();
    }

    static Action createAudioAction(BasicLookAndFeel look, Object key)
    {
        return null;
    }

    static void playSound(BasicLookAndFeel look, Action audioAction)
    {
        // No sound
    }
}
