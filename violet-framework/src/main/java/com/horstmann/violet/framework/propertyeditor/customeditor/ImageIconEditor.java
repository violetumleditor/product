/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.framework.propertyeditor.customeditor;

import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.beans.PropertyEditorSupport;
import java.io.File;

import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;

import com.horstmann.violet.framework.file.IFile;
import com.horstmann.violet.framework.file.chooser.IFileChooserService;
import com.horstmann.violet.framework.file.naming.ExtensionFilter;
import com.horstmann.violet.framework.file.naming.FileNamingService;
import com.horstmann.violet.framework.file.persistence.IFileReader;
import com.horstmann.violet.framework.injection.bean.ManiocFramework.BeanInjector;
import com.horstmann.violet.framework.injection.bean.ManiocFramework.InjectedBean;

/**
 * A PropertyEditor for Image objects that lets the browse and select an image
 * file.
 * 
 * @author Alexandre de Pellegrin
 */
public class ImageIconEditor extends PropertyEditorSupport {

    /** The file chooser to use with with menu */
    @InjectedBean
    private IFileChooserService fileChooserService;
    
    /** File services */
    @InjectedBean
    private FileNamingService fileNamingService;

    private ImageIcon source;

    public ImageIconEditor() {
	super();
	BeanInjector.getInjector().inject(this);
    }

    /**
     * Returns true because we do support a custom editor.
     * 
     * @return true
     */
    public boolean supportsCustomEditor() {
	return true;
    }

    /**
     * Gets the custom editor component.
     * 
     * @return a value of type 'java.awt.Component'
     */
    public java.awt.Component getCustomEditor() {
	this.source = (ImageIcon) getValue();

	JLabel imageLabel = new JLabel();
	imageLabel.setIcon(this.source);

	JButton chooseButton = new JButton();
	chooseButton.addActionListener(new ActionListener() {
	    @Override
	    public void actionPerformed(ActionEvent e) {
		try {
		    ExtensionFilter[] exportFilters = fileNamingService.getImageExtensionFilters();
		    IFileReader fileOpener = fileChooserService.chooseAndGetFileReader(exportFilters);
		    IFile selectedFile = fileOpener.getFileDefinition();
		    if (selectedFile == null)
			return;
		    String fullPath = selectedFile.getDirectory() + File.separator + selectedFile.getFilename();
		    ImageIcon imageIcon = new ImageIcon(fullPath);
		    ImageIconEditor.this.source.setImage(imageIcon.getImage());
		    firePropertyChange();
		} catch (Exception ex) {
		    throw new RuntimeException(ex);
		}
	    }
	});

	JPanel panel = new JPanel();
	panel.add(imageLabel);
	panel.add(chooseButton);
	return panel;
    }

}
