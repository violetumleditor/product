/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.workspace.sidebar.graphtools;

import java.io.IOException;
import java.io.OutputStream;
import java.text.MessageFormat;
import java.util.List;

import javax.swing.BoxLayout;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextField;

import com.horstmann.violet.framework.dialog.DialogFactory;
import com.horstmann.violet.framework.file.chooser.IFileChooserService;
import com.horstmann.violet.framework.file.naming.ExtensionFilter;
import com.horstmann.violet.framework.file.persistence.IFileWriter;
import com.horstmann.violet.framework.injection.bean.ManiocFramework.BeanInjector;
import com.horstmann.violet.framework.injection.bean.ManiocFramework.InjectedBean;
import com.horstmann.violet.framework.injection.resources.ResourceBundleInjector;
import com.horstmann.violet.framework.injection.resources.annotation.ResourceBundleBean;
import com.horstmann.violet.framework.shape.library.visio.VisioLibraryExporter;
import com.horstmann.violet.framework.shape.library.common.UserLibraries;
import com.horstmann.violet.framework.shape.library.common.UserLibraries.UserLibrary;
import com.horstmann.violet.framework.shape.IShape;
import com.horstmann.violet.workspace.sidebar.SideBar;

/**
 * What the user does to a custom library (the libraries imported from Visio stencils or made by the user), from the menu of its
 * section in the side bar or from the Library menu: create one, rename it, export it as a Visio stencil, remove it once
 * confirmed; and to one of its shapes, from the menu of its tile: rename it, remove it once confirmed.
 */
@ResourceBundleBean(resourceReference = SideBar.class)
public class UserLibraryActions
{

    public UserLibraryActions()
    {
        ResourceBundleInjector.getInjector().inject(this);
        BeanInjector.getInjector().inject(this);
    }

    /**
     * Removes a library once the user confirmed it: it can't be undone
     *
     * @return true if it was removed
     */
    public boolean remove(UserLibrary library)
    {
        JOptionPane optionPane = new JOptionPane(MessageFormat.format(this.removeConfirmText, library.getName()),
                JOptionPane.WARNING_MESSAGE, JOptionPane.OK_CANCEL_OPTION);
        optionPane.setInitialValue(Integer.valueOf(JOptionPane.CANCEL_OPTION));
        this.dialogFactory.showDialog(optionPane, this.removeText, true);
        if (!isOk(optionPane))
        {
            return false;
        }
        try
        {
            UserLibraries.getInstance().remove(library);
            return true;
        }
        catch (IOException | RuntimeException e)
        {
            this.dialogFactory.showErrorDialog(e.getMessage());
            return false;
        }
    }

    /**
     * Asks a new name for a library and gives it
     *
     * @return the library renamed, null if the user cancelled or the name was refused
     */
    public UserLibrary rename(UserLibrary library)
    {
        String name = askName(this.renameText, this.renamePrompt, library.getName());
        if (name == null || name.equals(library.getName()))
        {
            return null;
        }
        UserLibrary other = UserLibraries.getInstance().findLibrary(name);
        if (other != null && other != library)
        {
            this.dialogFactory.showErrorDialog(MessageFormat.format(this.renameTakenText, name));
            return null;
        }
        try
        {
            return UserLibraries.getInstance().rename(library, name);
        }
        catch (IOException | RuntimeException e)
        {
            this.dialogFactory.showErrorDialog(e.getMessage());
            return null;
        }
    }

    /**
     * Asks the name of a new library and creates it, empty: the user then drags elements of a diagram onto it
     *
     * @return the library created, null if the user cancelled or the name was refused
     */
    public UserLibrary create()
    {
        String name = askName(this.createText, this.createPrompt, "");
        if (name == null)
        {
            return null;
        }
        if (UserLibraries.getInstance().findLibrary(name) != null)
        {
            this.dialogFactory.showErrorDialog(MessageFormat.format(this.renameTakenText, name));
            return null;
        }
        try
        {
            UserLibraries.getInstance().setShownInTools(true);
            return UserLibraries.getInstance().create(name);
        }
        catch (IOException | RuntimeException e)
        {
            this.dialogFactory.showErrorDialog(e.getMessage());
            return null;
        }
    }

    /**
     * Asks a new name for a shape of a library and gives it
     *
     * @return the library with the shape renamed, null if the user cancelled or the name was refused
     */
    public UserLibrary renameShape(UserLibrary library, IShape shape)
    {
        UserLibrary current = getCurrent(library);
        IShape currentShape = current == null ? null : current.findShape(shape.getName());
        if (currentShape == null)
        {
            return null;
        }
        String name = askName(this.renameShapeText, this.renameShapePrompt, currentShape.getLocalizedName());
        if (name == null || name.equals(currentShape.getLocalizedName()) && name.equals(currentShape.getName()))
        {
            return null;
        }
        IShape other = current.findShape(name);
        if (other != null && other != currentShape)
        {
            this.dialogFactory.showErrorDialog(MessageFormat.format(this.renameShapeTakenText, name));
            return null;
        }
        try
        {
            return UserLibraries.getInstance().renameShape(current, currentShape, name);
        }
        catch (IOException | RuntimeException e)
        {
            this.dialogFactory.showErrorDialog(e.getMessage());
            return null;
        }
    }

    /**
     * Removes a shape of a library once the user confirmed it: it can't be undone
     *
     * @return the library without the shape, null if the user cancelled or it failed
     */
    public UserLibrary removeShape(UserLibrary library, IShape shape)
    {
        UserLibrary current = getCurrent(library);
        IShape currentShape = current == null ? null : current.findShape(shape.getName());
        if (currentShape == null)
        {
            return null;
        }
        JOptionPane optionPane = new JOptionPane(MessageFormat.format(this.removeShapeConfirmText, currentShape.getLocalizedName(),
                current.getName()), JOptionPane.WARNING_MESSAGE, JOptionPane.OK_CANCEL_OPTION);
        optionPane.setInitialValue(Integer.valueOf(JOptionPane.CANCEL_OPTION));
        this.dialogFactory.showDialog(optionPane, this.removeShapeText, true);
        if (!isOk(optionPane))
        {
            return null;
        }
        try
        {
            return UserLibraries.getInstance().removeShape(current, currentShape);
        }
        catch (IOException | RuntimeException e)
        {
            this.dialogFactory.showErrorDialog(e.getMessage());
            return null;
        }
    }

    /**
     * @return the library as it is now (a library is replaced at each change), null if it was removed
     */
    private UserLibrary getCurrent(UserLibrary library)
    {
        return UserLibraries.getInstance().findLibrary(library.getName());
    }

    /**
     * Asks a name in a dialog of one text field
     *
     * @return the name typed, on one line, null if the user cancelled or typed nothing
     */
    private String askName(String title, String prompt, String initialName)
    {
        JTextField field = new JTextField(initialName, 24);
        field.selectAll();
        JPanel message = new JPanel();
        message.setLayout(new BoxLayout(message, BoxLayout.PAGE_AXIS));
        message.setOpaque(false);
        JLabel label = new JLabel(prompt);
        label.setAlignmentX(0);
        field.setAlignmentX(0);
        message.add(label);
        message.add(field);
        JOptionPane optionPane = new JOptionPane(message, JOptionPane.QUESTION_MESSAGE, JOptionPane.OK_CANCEL_OPTION)
        {
            private static final long serialVersionUID = 1L;

            @Override
            public void selectInitialValue()
            {
                field.requestFocusInWindow();
            }
        };
        field.addActionListener(e -> optionPane.setValue(Integer.valueOf(JOptionPane.OK_OPTION)));
        this.dialogFactory.showDialog(optionPane, title, true);
        String name = field.getText().replaceAll("[\\r\\n]+", " ").trim();
        return isOk(optionPane) && !name.isEmpty() ? name : null;
    }

    /**
     * Asks which library to export (all of them in a list, the given one chosen first), then exports it
     *
     * @param chosen the library chosen first, null for the first one
     */
    public void chooseAndExport(UserLibrary chosen)
    {
        List<UserLibrary> libraries = UserLibraries.getInstance().getLibraries();
        if (libraries.isEmpty())
        {
            this.dialogFactory.showDialog(new JOptionPane(this.exportNoneText, JOptionPane.INFORMATION_MESSAGE),
                    this.exportChooseTitle, true);
            return;
        }
        JComboBox<UserLibraryPanel.LibraryItem> choice = new JComboBox<UserLibraryPanel.LibraryItem>();
        for (UserLibrary aLibrary : libraries)
        {
            UserLibraryPanel.LibraryItem item = new UserLibraryPanel.LibraryItem(aLibrary);
            choice.addItem(item);
            if (aLibrary == chosen)
            {
                choice.setSelectedItem(item);
            }
        }
        JPanel message = new JPanel();
        message.setLayout(new BoxLayout(message, BoxLayout.PAGE_AXIS));
        message.setOpaque(false);
        JLabel label = new JLabel(this.exportChooseText);
        label.setAlignmentX(0);
        choice.setAlignmentX(0);
        message.add(label);
        message.add(choice);
        JOptionPane optionPane = new JOptionPane(message, JOptionPane.QUESTION_MESSAGE, JOptionPane.OK_CANCEL_OPTION);
        this.dialogFactory.showDialog(optionPane, this.exportChooseTitle, true);
        Object item = choice.getSelectedItem();
        if (isOk(optionPane) && item instanceof UserLibraryPanel.LibraryItem)
        {
            export(((UserLibraryPanel.LibraryItem) item).library());
        }
    }

    /**
     * Writes a library as a Visio stencil (.vssx) where the user chooses: a file on the desktop, a download in the browser
     */
    public void export(UserLibrary library)
    {
        try
        {
            byte[] stencil = VisioLibraryExporter.write(library.getName(), library.getShapes());
            ExtensionFilter filter = new ExtensionFilter(this.exportFilterText, VisioLibraryExporter.EXTENSION);
            IFileWriter writer = this.fileChooserService.chooseAndGetFileWriter(VisioLibraryExporter.getFileName(library.getName()),
                    filter);
            if (writer == null)
            {
                // Cancelled by the user
                return;
            }
            try (OutputStream out = writer.getOutputStream())
            {
                if (out == null)
                {
                    throw new IOException("no output stream");
                }
                out.write(stencil);
            }
        }
        catch (IOException | RuntimeException e)
        {
            this.dialogFactory.showErrorDialog(MessageFormat.format(this.exportErrorText, e.getMessage()));
        }
    }

    private boolean isOk(JOptionPane optionPane)
    {
        Object value = optionPane.getValue();
        return value instanceof Integer && ((Integer) value).intValue() == JOptionPane.OK_OPTION;
    }

    @InjectedBean
    private DialogFactory dialogFactory;

    @InjectedBean
    private IFileChooserService fileChooserService;

    @ResourceBundleBean(key = "imported.remove")
    private String removeText;

    @ResourceBundleBean(key = "imported.remove.confirm")
    private String removeConfirmText;

    @ResourceBundleBean(key = "imported.rename")
    private String renameText;

    @ResourceBundleBean(key = "imported.rename.prompt")
    private String renamePrompt;

    @ResourceBundleBean(key = "imported.rename.taken")
    private String renameTakenText;

    @ResourceBundleBean(key = "imported.create")
    private String createText;

    @ResourceBundleBean(key = "imported.create.prompt")
    private String createPrompt;

    @ResourceBundleBean(key = "imported.shape.rename")
    private String renameShapeText;

    @ResourceBundleBean(key = "imported.shape.rename.prompt")
    private String renameShapePrompt;

    @ResourceBundleBean(key = "imported.shape.rename.taken")
    private String renameShapeTakenText;

    @ResourceBundleBean(key = "imported.shape.remove")
    private String removeShapeText;

    @ResourceBundleBean(key = "imported.shape.remove.confirm")
    private String removeShapeConfirmText;

    @ResourceBundleBean(key = "imported.export.choose.title")
    private String exportChooseTitle;

    @ResourceBundleBean(key = "imported.export.choose")
    private String exportChooseText;

    @ResourceBundleBean(key = "imported.export.none")
    private String exportNoneText;

    @ResourceBundleBean(key = "imported.export.filter")
    private String exportFilterText;

    @ResourceBundleBean(key = "imported.export.error")
    private String exportErrorText;

}
