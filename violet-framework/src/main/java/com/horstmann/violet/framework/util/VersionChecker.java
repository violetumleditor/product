/*
 Violet UML Editor
 Copyright (C) 2002-2008 Cay S. Horstmann
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.framework.util;

import java.text.MessageFormat;
import java.util.Locale;
import java.util.ResourceBundle;
import java.util.StringTokenizer;

import javax.swing.JOptionPane;

import com.horstmann.violet.framework.dialog.DialogFactory;
import com.horstmann.violet.framework.injection.bean.ManiocFramework.InjectedBean;
import com.horstmann.violet.framework.injection.bean.ManiocFramework.ManagedBean;
import com.horstmann.violet.framework.injection.resources.ResourceBundleConstant;

/**
 * Checks if the Java version of the current VM is at least a given version.
 */
@ManagedBean
public class VersionChecker
{

    /** Minimum compliant Java version */
    private static final String JAVA_VERSION = "1.6";

    /** Needed to display dialog boxes */
    @InjectedBean
    private DialogFactory dialogFactory;

    /**
     * @return Violet's version number
     */
    public String getAppVersionNumber()
    {
        ResourceBundle resources = ResourceBundle.getBundle(ResourceBundleConstant.OTHER_STRINGS, Locale.getDefault());
        return resources.getString("app.version.number");
    }
    
    /**
     * @return Violet's version number
     */
    public String getAppReleaseDate()
    {
        ResourceBundle resources = ResourceBundle.getBundle(ResourceBundleConstant.OTHER_STRINGS, Locale.getDefault());
        return resources.getString("app.release.date");
    }

    /**
     * Checks if the current VM has at least the given version, and exits the program with an error dialog if not.
     * 
     */
    public void checkJavaVersion()
    {
        String actualVersion = System.getProperty("java.version");
        boolean versionOk;
        try
        {
            versionOk = versionCompare(actualVersion, JAVA_VERSION) >= 0;
        }
        catch (NumberFormatException exception)
        {
            versionOk = false;
        }
        if (!versionOk)
        {
            ResourceBundle resources = ResourceBundle.getBundle(ResourceBundleConstant.OTHER_STRINGS, Locale.getDefault());
            String versionError = resources.getString("dialog.error_version.text");
            MessageFormat formatter = new MessageFormat(versionError);
            String message = formatter.format(new Object[]
            {
                JAVA_VERSION
            });
            String title = resources.getString("dialog.error_version.title");
            JOptionPane optionPane = new JOptionPane();
            optionPane.setMessage(message);
            this.dialogFactory.showDialog(optionPane, title, true);
            System.exit(1);
        }
    }

    private int versionCompare(String v1, String v2)
    {
        StringTokenizer t1 = new StringTokenizer(v1, "._");
        StringTokenizer t2 = new StringTokenizer(v2, "._");
        while (t1.hasMoreTokens())
        {
            if (!t2.hasMoreTokens()) return 1;
            int n1 = Integer.parseInt(t1.nextToken());
            int n2 = Integer.parseInt(t2.nextToken());
            int d = n1 - n2;
            if (d != 0) return d;
        }
        return t2.hasMoreTokens() ? -1 : 0;
    }

}
