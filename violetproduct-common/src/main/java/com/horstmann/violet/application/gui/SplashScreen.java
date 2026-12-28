/*
 Violet UML Editor
 Copyright (C) 2002-2008 Cay S. Horstmann
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.application.gui;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.Toolkit;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

import javax.swing.Icon;
import javax.swing.JLabel;
import javax.swing.JWindow;
import javax.swing.SwingUtilities;


/**
 * Violet's splash screen
 * 
 * @author Alexandre de Pellegrin
 * 
 */
public class SplashScreen extends JWindow
{

    public SplashScreen(MainFrame editorFrame, Icon picture)
    {
        super(editorFrame);
        prepare(picture);
    }

    private void prepare(Icon picture)
    {
        JLabel l = new JLabel(picture);
        getContentPane().add(l, BorderLayout.CENTER);
        pack();

        Dimension screenSize = Toolkit.getDefaultToolkit().getScreenSize();
        Dimension labelSize = l.getPreferredSize();

        // Put image at the middle of the screen
        setLocation(screenSize.width / 2 - (labelSize.width / 2), screenSize.height / 2 - (labelSize.height / 2));
    }

    /**
     * @param picture that of the application
     * @param waitTime milliseconds it stays; none if 0
     */
    public static void displayOverEditor(MainFrame editorFrame, Icon picture, int waitTime)
    {
        // If waitTime is 0 or negative, do not display the splash screen
        if (waitTime <= 0)
        {
            return;
        }
      
        
        final SplashScreen splashScreen = new SplashScreen(editorFrame, picture);

        splashScreen.addMouseListener(new MouseAdapter()
        {
            public void mousePressed(MouseEvent e)
            {
                splashScreen.setVisible(false);
                splashScreen.dispose();
            }
        });
        final int pause = waitTime;
        final Runnable closerRunner = new Runnable()
        {
            public void run()
            {
                splashScreen.setVisible(false);
                splashScreen.dispose();
            }
        };
        Runnable waitRunner = new Runnable()
        {
            public void run()
            {
                try
                {
                    Thread.sleep(pause);
                    SwingUtilities.invokeAndWait(closerRunner);
                }
                catch (Exception e)
                {
                    e.printStackTrace();
                    // can catch InvocationTargetException
                    // can catch InterruptedException
                }
            }
        };

        splashScreen.setVisible(true);
        Thread splashThread = new Thread(waitRunner, "SplashThread");
        splashThread.start();
    }
    
}
