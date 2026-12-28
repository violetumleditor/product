/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.framework.theme.laf;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.awt.Toolkit;
import java.awt.event.ActionEvent;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;

import javax.swing.Action;
import javax.swing.JComponent;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.JTextPane;
import javax.swing.KeyStroke;
import javax.swing.LookAndFeel;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import javax.swing.text.DefaultEditorKit;
import javax.swing.text.JTextComponent;

import org.junit.jupiter.api.Test;

/**
 * The text components of Violet's look and feel know the usual keys: Ctrl+A (Cmd+A on macOS) selects the whole text, in a
 * field, a text area and the rich text pane of the in-place editing and of the dialog.
 */
public class TextInputMapTest
{

    @Test
    public void shouldSelectTheWholeTextWithTheSelectAllShortcut() throws Exception
    {
        SwingUtilities.invokeAndWait(() -> {
            LookAndFeel former = UIManager.getLookAndFeel();
            try
            {
                UIManager.setLookAndFeel(new VioletLightLookAndFeel());
                for (JTextComponent text : new JTextComponent[] { new JTextField("hello world"), new JTextArea("hello\nworld"),
                        new JTextPane() })
                {
                    if (text instanceof JTextPane)
                    {
                        text.setText("hello world");
                    }
                    text.setCaretPosition(2);
                    KeyStroke selectAll = KeyStroke.getKeyStroke(KeyEvent.VK_A, getMenuShortcutModifier());
                    Object actionKey = text.getInputMap(JComponent.WHEN_FOCUSED).get(selectAll);
                    assertEquals(DefaultEditorKit.selectAllAction, actionKey, text.getClass().getSimpleName());
                    Action action = text.getActionMap().get(actionKey);
                    action.actionPerformed(new ActionEvent(text, ActionEvent.ACTION_PERFORMED, ""));
                    assertEquals(text.getText(), text.getSelectedText(), text.getClass().getSimpleName());
                }
            }
            catch (Exception e)
            {
                throw new RuntimeException(e);
            }
            finally
            {
                try
                {
                    UIManager.setLookAndFeel(former);
                }
                catch (Exception e)
                {
                    // the former one stays
                }
            }
        });
    }

    private int getMenuShortcutModifier()
    {
        try
        {
            return Toolkit.getDefaultToolkit().getMenuShortcutKeyMaskEx();
        }
        catch (java.awt.HeadlessException e)
        {
            return InputEvent.CTRL_DOWN_MASK;
        }
    }
}
