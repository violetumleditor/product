/*
 Violet UML Editor
 Copyright (C) 2002-2008 Cay S. Horstmann
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.application.help;

import java.awt.BorderLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Point;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.text.MessageFormat;

import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextPane;
import javax.swing.WindowConstants;
import javax.swing.border.EmptyBorder;

import com.horstmann.violet.application.product.IVioletProduct;
import com.horstmann.violet.framework.dialog.FullPageDialogSupport;
import com.horstmann.violet.framework.injection.bean.ManiocFramework.BeanInjector;
import com.horstmann.violet.framework.injection.bean.ManiocFramework.InjectedBean;
import com.horstmann.violet.framework.injection.resources.ResourceBundleInjector;
import com.horstmann.violet.framework.injection.resources.annotation.ResourceBundleBean;
import com.horstmann.violet.framework.util.VersionChecker;

/**
 * The About dialog box: version, then license
 */
public class AboutDialog extends JDialog
{

    public AboutDialog(JFrame parent)
    {
        super(parent);
        ResourceBundleInjector.getInjector().inject(this);
        BeanInjector.getInjector().inject(this);
        this.setTitle(MessageFormat.format(this.dialogTitle, this.product.getName()));
        this.setLocationRelativeTo(null);
        this.setModal(true);
        this.setResizable(false);
        this.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
        this.getContentPane().setLayout(new BorderLayout());

        JPanel buttonPanel = getButtonPanel();
        this.getContentPane().add(getVersionPanel(), BorderLayout.CENTER);
        this.getContentPane().add(buttonPanel, BorderLayout.SOUTH);

        this.pack();
        if (!new FullPageDialogSupport(this, parent).install())
        {
            setLocation(parent);
        }

    }

    private JPanel getButtonPanel()
    {
        JPanel buttonPanel = new JPanel();
        buttonPanel.setBorder(new EmptyBorder(10, 10, 10, 10));
        buttonPanel.setLayout(new GridBagLayout());
        GridBagConstraints c = new GridBagConstraints();
        c.anchor = GridBagConstraints.WEST;
        c.weightx = 1;
        c.gridx = 0;
        c.gridy = 0;
        buttonPanel.add(this.nextButton, c);
        c = new GridBagConstraints();
        c.anchor = GridBagConstraints.EAST;
        c.weightx = 1;
        c.gridx = 1;
        c.gridy = 0;
        JButton closeButton = new JButton(this.closeButtonLabel);
        closeButton.addActionListener(new ActionListener()
        {
            public void actionPerformed(ActionEvent e)
            {
                dispose();
            }
        });
        this.getRootPane().setDefaultButton(closeButton);
        buttonPanel.add(closeButton, c);
        return buttonPanel;
    }

    private void setLocation(JFrame parent)
    {
        Point point = parent.getLocationOnScreen();
        int x = (int) point.getX() + parent.getWidth() / 2;
        int y = (int) point.getY() + parent.getHeight() / 2;
        setLocation(x - getWidth() / 2, y - getHeight() / 2);
    }

    private JPanel getLicensePanel()
    {
        if (this.licensePanel == null)
        {
            JTextPane tp = new JTextPane();
            JScrollPane js = new JScrollPane();
            js.getViewport().add(tp);

            try
            {
                try (InputStream input = this.product.getLicense().openStream())
                {
                    tp.setText(new String(input.readAllBytes(), StandardCharsets.UTF_8));
                }
                tp.setEditable(false);
                tp.setCaretPosition(0);
            }
            catch (IOException e)
            {
                e.printStackTrace();
            }

            this.licensePanel = new JPanel(new BorderLayout());
            this.licensePanel.add(js);

        }
        this.nextButton.setText(this.showVersionButtonLabel);
        removeActionListener(this.nextButton);
        this.nextButton.addActionListener(new ActionListener()
        {
            public void actionPerformed(ActionEvent e)
            {
                getContentPane().remove(getLicensePanel());
                getContentPane().add(getVersionPanel(), BorderLayout.CENTER);
                getContentPane().repaint();
            }
        });
        return this.licensePanel;
    }

    private JPanel getVersionPanel()
    {
        if (this.versionPanel == null)
        {
            String mergedText = this.versionText;
            mergedText = mergedText.replace("${version}", this.versionChecker.getAppVersionNumber());
            mergedText = mergedText.replace("${date}", this.versionChecker.getAppReleaseDate());
            JLabel image = new JLabel(this.product.getSplashPicture());
            JLabel text = new JLabel(mergedText);
            text.setBorder(new EmptyBorder(0, 0, 0, 4));
            this.versionPanel = new JPanel();
            this.versionPanel.setLayout(new GridBagLayout());
            GridBagConstraints c = new GridBagConstraints();
            c.anchor = GridBagConstraints.CENTER;
            c.weightx = 1;
            c.gridx = 0;
            c.gridy = 0;
            this.versionPanel.add(image, c);
            c = new GridBagConstraints();
            c.anchor = GridBagConstraints.EAST;
            c.weightx = 1;
            c.gridx = 0;
            c.gridy = 1;
            this.versionPanel.add(text, c);
        }
        this.nextButton.setText(this.showLicenceButtonLabel);
        removeActionListener(this.nextButton);
        this.nextButton.addActionListener(new ActionListener()
        {
            public void actionPerformed(ActionEvent e)
            {
                getContentPane().remove(getVersionPanel());
                getContentPane().add(getLicensePanel(), BorderLayout.CENTER);
                getContentPane().repaint();
            }
        });
        return this.versionPanel;
    }

    private void removeActionListener(JButton button)
    {
        ActionListener[] listeners = button.getActionListeners();
        for (int i = 0; i < listeners.length; i++)
        {
            button.removeActionListener(listeners[i]);
        }
    }

    private JPanel versionPanel;

    private JPanel licensePanel;

    private JButton nextButton = new JButton();
    
    @ResourceBundleBean(key="dialog.title")
    private String dialogTitle;
    
    @ResourceBundleBean(key="dialog.button.label")
    private String closeButtonLabel;
    
    @ResourceBundleBean(key="dialog.button.show_version")
    private String showVersionButtonLabel;
    
    
    @ResourceBundleBean(key="dialog.button.show_license")
    private String showLicenceButtonLabel;
    
    
    @ResourceBundleBean(key="app.version.text")
    private String versionText;
    
    @InjectedBean
    private VersionChecker versionChecker;

    /** The application running: its name and pictures */
    @InjectedBean
    private IVioletProduct product;

    
}
