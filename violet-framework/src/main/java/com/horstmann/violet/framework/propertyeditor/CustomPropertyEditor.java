/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.framework.propertyeditor;

import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Image;
import java.awt.Insets;
import java.awt.KeyboardFocusManager;
import java.awt.Window;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.ItemEvent;
import java.beans.BeanInfo;
import java.beans.IntrospectionException;
import java.beans.Introspector;
import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import java.beans.PropertyDescriptor;
import java.beans.PropertyEditor;
import java.beans.PropertyEditorManager;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.MissingResourceException;
import java.util.ResourceBundle;
import java.util.Set;

import javax.swing.Box;
import javax.swing.ImageIcon;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.text.JTextComponent;

import com.horstmann.violet.framework.theme.laf.VioletStyle;
import com.horstmann.violet.framework.dialog.FullPageDialogSupport;
import com.horstmann.violet.framework.injection.resources.ResourceBundleConstant;
import com.horstmann.violet.framework.propertyeditor.customeditor.AngleStyleEditor;
import com.horstmann.violet.framework.propertyeditor.customeditor.ArrowHeadEditor;
import com.horstmann.violet.framework.propertyeditor.customeditor.BentStyleEditor;
import com.horstmann.violet.framework.propertyeditor.customeditor.ChoiceListEditor;
import com.horstmann.violet.framework.propertyeditor.customeditor.ImageEditor;
import com.horstmann.violet.framework.propertyeditor.customeditor.ImageIconEditor;
import com.horstmann.violet.framework.propertyeditor.customeditor.LineStyleEditor;
import com.horstmann.violet.framework.propertyeditor.customeditor.MultiLineStringEditor;
import com.horstmann.violet.framework.propertyeditor.customeditor.StringEditor;
import com.horstmann.violet.framework.util.SerializableEnumeration;
import com.horstmann.violet.product.diagram.abstracts.IColorable;
import com.horstmann.violet.product.diagram.abstracts.property.AngleStyle;
import com.horstmann.violet.product.diagram.abstracts.property.ArrowHead;
import com.horstmann.violet.product.diagram.abstracts.property.BentStyle;
import com.horstmann.violet.product.diagram.abstracts.property.ChoiceList;
import com.horstmann.violet.product.diagram.abstracts.property.LineStyle;
import com.horstmann.violet.product.diagram.abstracts.property.MultiLineString;

/**
 * The properties of an element, each one with what changes it: the content of the properties dialog
 */
public class CustomPropertyEditor implements ICustomPropertyEditor
{
    /**
     * Shows the properties of an element in a window of any width
     */
    public CustomPropertyEditor(Object bean)
    {
        this(bean, Integer.MAX_VALUE);
    }

    /**
     * Shows the properties of an element
     *
     * @param bean the element, changed at once
     * @param windowWidth width of the window the sheet is shown over: in a narrow one, the rich texts take the whole width
     */
    public CustomPropertyEditor(Object bean, int windowWidth)
    {
        this.windowWidth = windowWidth;
        this.panel = new JPanel();
        IDynamicPropertyBean dynamicBean = bean instanceof IDynamicPropertyBean ? (IDynamicPropertyBean) bean : null;
        List<Property> properties = new ArrayList<Property>();
        for (PropertyDescriptor descriptor : getOrderedDescriptors(bean.getClass()))
        {
            String name = descriptor.getName();
            PropertyEditor editor = dynamicBean == null || dynamicBean.isPropertyShown(name) ? getEditor(bean, descriptor) : null;
            if (editor == null)
            {
                continue;
            }
            if (editor instanceof MultiLineStringEditor && bean instanceof IColorable)
            {
                // Shown in the color the diagram gives the characters that have none of their own
                ((MultiLineStringEditor) editor).setDefaultTextColor(((IColorable) bean).getTextColor());
            }
            String title = dynamicBean == null ? null : dynamicBean.getPropertyTitle(name);
            properties.add(new Property(name, title == null ? getTitle(name) : title, editor, getEditorComponent(editor)));
        }
        this.isEditable = !properties.isEmpty();
        layoutProperties(properties);
    }

    /**
     * @return the properties of a class by increasing "priority", an attribute given by its BeanInfo; those without it come last
     */
    private static List<PropertyDescriptor> getOrderedDescriptors(Class<?> beanClass)
    {
        Introspector.flushFromCaches(beanClass);
        try
        {
            List<PropertyDescriptor> ordered = new ArrayList<PropertyDescriptor>(
                    Arrays.asList(Introspector.getBeanInfo(beanClass).getPropertyDescriptors()));
            ordered.sort(Comparator.comparing(descriptor -> (Integer) descriptor.getValue("priority"),
                    Comparator.nullsLast(Comparator.naturalOrder())));
            return ordered;
        }
        catch (IntrospectionException e)
        {
            e.printStackTrace();
            return Collections.emptyList();
        }
    }

    /**
     * Lays out the properties compactly on a grid: a column of names, aligned to the left, and a column of editors. Related
     * properties share a row (see {@link #GROUPS}). Each rich text keeps its own formatting toolbar, with its name centered on it;
     * the rich texts of a group (the texts of an edge) share one place, each in a tab.
     *
     * @param properties to show, in their display order
     */
    private void layoutProperties(List<Property> properties)
    {
        panel.setLayout(new GridBagLayout());
        int row = 0;
        Set<String> laidOut = new HashSet<String>();
        for (Property property : properties)
        {
            if (laidOut.contains(property.name))
            {
                continue;
            }
            List<Property> members = getGroupMembers(property, properties);
            String title = property.title;
            Component editorComponent = property.component;
            boolean fill = isStretchable(property);
            if (members.size() > 1)
            {
                String[] group = getGroup(property.name);
                title = getTitle("group." + group[0]);
                editorComponent = createGroupComponent(group[0], members);
                fill = GROUP_LABELS.equals(group[0]) || GROUP_TEXTS.equals(group[0]);
                for (Property member : members)
                {
                    laidOut.add(member.name);
                }
            }
            boolean isText = property.editor instanceof MultiLineStringEditor;
            boolean isTabs = editorComponent instanceof LabelTabs;
            boolean isChips = editorComponent instanceof ChoiceChipGroup;
            Component firstField = members.get(0).component;
            boolean isMultiLine = isMultiLineField(firstField);
            boolean isBelowName = isText && this.windowWidth < NARROW_WIDTH;
            JLabel label = createNameLabel(title);
            int labelTop = 0;
            if (isMultiLine)
            {
                // Level with the first line, as the text area grows downwards
                JTextArea area = (JTextArea) firstField;
                Insets insets = area.getInsets();
                int oneLineHeight = area.getFontMetrics(area.getFont()).getHeight() + insets.top + insets.bottom;
                labelTop = Math.max(0, (oneLineHeight - label.getPreferredSize().height) / 2);
            }
            if (isChips)
            {
                // Level with the first line of chips
                Component firstChoice = ((Container) editorComponent).getComponent(0);
                labelTop = Math.max(0, 1 + (firstChoice.getPreferredSize().height - label.getPreferredSize().height) / 2);
            }
            if (isTabs)
            {
                // Level with the tabs
                labelTop = Math.max(0, (((LabelTabs) editorComponent).getTabRowHeight() - label.getPreferredSize().height) / 2);
                for (Property member : members)
                {
                    highlightOnFocus(label, ((MultiLineStringEditor) member.editor).getTextComponent());
                }
            }
            else if (isText)
            {
                MultiLineStringEditor textEditor = (MultiLineStringEditor) property.editor;
                if (isBelowName)
                {
                    textEditor.setMaxWidth(Math.max(MIN_TEXT_WIDTH, this.windowWidth - DIALOG_MARGINS));
                }
                // Centered on the toolbar, inside the one pixel border of the text box
                labelTop = Math.max(0, 1 + (textEditor.getToolbar().getPreferredSize().height - label.getPreferredSize().height) / 2);
                highlightOnFocus(label, textEditor.getTextComponent());
            }

            GridBagConstraints labelConstraints = new GridBagConstraints();
            labelConstraints.gridx = 0;
            labelConstraints.gridy = row;
            labelConstraints.anchor = isText || isChips || isMultiLine ? GridBagConstraints.NORTHWEST : GridBagConstraints.WEST;
            labelConstraints.insets = new Insets(labelTop, 0, ROW_GAP, COLUMN_GAP);
            if (isBelowName)
            {
                labelConstraints.gridwidth = 2;
                labelConstraints.insets = new Insets(0, 0, INNER_GAP, 0);
                row++;
            }
            panel.add(label, labelConstraints);

            GridBagConstraints editorConstraints = new GridBagConstraints();
            editorConstraints.gridx = isBelowName ? 0 : 1;
            editorConstraints.gridwidth = isBelowName ? 2 : 1;
            editorConstraints.gridy = row;
            editorConstraints.weightx = 1;
            editorConstraints.weighty = isText ? 1 : 0;
            editorConstraints.anchor = GridBagConstraints.WEST;
            editorConstraints.fill = isText ? GridBagConstraints.BOTH : (fill ? GridBagConstraints.HORIZONTAL : GridBagConstraints.NONE);
            editorConstraints.insets = new Insets(0, 0, ROW_GAP, 0);
            panel.add(editorComponent, editorConstraints);
            row++;
        }
    }

    /**
     * Shows the name of a property in the accent color while its editor has the focus, as the border of the editor.
     *
     * @param label name of the property
     * @param editor component which gets the focus
     */
    private static void highlightOnFocus(final JLabel label, JComponent editor)
    {
        final Color normal = label.getForeground();
        editor.addFocusListener(new FocusAdapter()
        {
            @Override
            public void focusGained(FocusEvent e)
            {
                Color accent = UIManager.getColor("Component.focusColor");
                label.setForeground(accent != null ? accent : normal);
            }

            @Override
            public void focusLost(FocusEvent e)
            {
                label.setForeground(normal);
            }
        });
    }

    /**
     * @param property a property
     * @param properties all the properties
     * @return the properties of the group of the given property, in display order, or only this property if it has no group
     */
    private static List<Property> getGroupMembers(Property property, List<Property> properties)
    {
        List<Property> members = new ArrayList<Property>();
        String[] group = getGroup(property.name);
        if (group == null)
        {
            members.add(property);
            return members;
        }
        List<String> names = Arrays.asList(group).subList(1, group.length);
        for (Property aProperty : properties)
        {
            if (names.contains(aProperty.name))
            {
                members.add(aProperty);
            }
        }
        return members;
    }

    /**
     * @param propertyName name of a property
     * @return its group (key, then property names), or null
     */
    private static String[] getGroup(String propertyName)
    {
        for (String[] group : GROUPS)
        {
            for (int i = 1; i < group.length; i++)
            {
                if (group[i].equals(propertyName)) return group;
            }
        }
        return null;
    }

    /**
     * @param groupKey key of the group
     * @param members the properties of the group shown on this row
     * @return a component holding the editors of the members
     */
    private Component createGroupComponent(String groupKey, List<Property> members)
    {
        if ((GROUP_LABELS.equals(groupKey) || GROUP_TEXTS.equals(groupKey)) && members.get(0).editor instanceof MultiLineStringEditor)
        {
            return createLabelTabs(members);
        }
        if (GROUP_LABELS.equals(groupKey))
        {
            JPanel fields = new JPanel(new GridLayout(1, members.size(), INNER_GAP, 0));
            fields.setOpaque(false);
            for (Property member : members)
            {
                if (member.component instanceof JTextField || isMultiLineField(member.component))
                {
                    JTextComponent field = (JTextComponent) member.component;
                    if (field instanceof JTextField)
                    {
                        ((JTextField) field).setColumns(5);
                    }
                    else
                    {
                        ((JTextArea) field).setColumns(5);
                    }
                    field.putClientProperty(VioletStyle.PLACEHOLDER_TEXT, getShortTitle(member));
                    field.setToolTipText(member.title);
                    field.getAccessibleContext().setAccessibleName(member.title);
                }
                fields.add(member.component);
            }
            return fields;
        }
        JPanel line = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        line.setOpaque(false);
        for (int i = 0; i < members.size(); i++)
        {
            Property member = members.get(i);
            if (i > 0)
            {
                line.add(Box.createHorizontalStrut(COLUMN_GAP));
                if (GROUP_LINE.equals(groupKey))
                {
                    line.add(createNameLabel(getShortTitle(member)));
                    line.add(Box.createHorizontalStrut(INNER_GAP + 2));
                }
            }
            if (member.component instanceof JComponent)
            {
                ((JComponent) member.component).setToolTipText(member.title);
            }
            line.add(member.component);
        }
        return line;
    }

    /**
     * @param members the rich texts of an edge (start, middle, end)
     * @return a tab for each one, the middle one open
     */
    private LabelTabs createLabelTabs(List<Property> members)
    {
        LabelTabs tabs = new LabelTabs();
        int middleIndex = -1;
        for (Property member : members)
        {
            MultiLineStringEditor textEditor = (MultiLineStringEditor) member.editor;
            if (this.windowWidth < NARROW_WIDTH)
            {
                textEditor.setMaxWidth(Math.max(MIN_TEXT_WIDTH, this.windowWidth - DIALOG_MARGINS));
            }
            if (MIDDLE_LABEL.equals(member.name))
            {
                middleIndex = tabs.getTabCount();
            }
            textEditor.getTextComponent().getAccessibleContext().setAccessibleName(member.title);
            tabs.addLabel(getShortTitle(member), member.title, textEditor, member.component);
        }
        tabs.selectFirstShown(middleIndex);
        return tabs;
    }

    /**
     * @param property a property
     * @return true if its editor should take the width of the column
     */
    private static boolean isStretchable(Property property)
    {
        // Chips wrap in the width they are given
        return property.component instanceof JTextField || isMultiLineField(property.component)
                || property.component instanceof ChoiceChipGroup;
    }

    /**
     * @param text name of a property
     * @return a label drawn a little lighter than the text, so that the values stand out
     */
    private static JLabel createNameLabel(String text)
    {
        JLabel label = new JLabel(text);
        label.setFont(label.getFont().deriveFont(Font.PLAIN));
        Color foreground = UIManager.getColor("Label.foreground");
        Color background = UIManager.getColor("Panel.background");
        if (foreground != null && background != null)
        {
            float ratio = 0.68f;
            label.setForeground(new Color(Math.round(foreground.getRed() * ratio + background.getRed() * (1 - ratio)),
                    Math.round(foreground.getGreen() * ratio + background.getGreen() * (1 - ratio)),
                    Math.round(foreground.getBlue() * ratio + background.getBlue() * (1 - ratio))));
        }
        return label;
    }

    /**
     * @param key of a property name or a group
     * @return its title in the user's language, with an upper case first letter
     */
    private static String getTitle(String key)
    {
        String title = getString(key.toLowerCase(Locale.ROOT));
        if (title == null) title = key;
        return title.substring(0, Math.min(1, title.length())).toUpperCase() + title.substring(Math.min(1, title.length()));
    }

    /**
     * @param property a property shown after another one on a shared row
     * @return its short title
     */
    private static String getShortTitle(Property property)
    {
        String shortTitle = getString(property.name.toLowerCase(Locale.ROOT) + ".short");
        return shortTitle != null ? shortTitle : property.title;
    }

    /**
     * @param key of a node and edge string
     * @return the string, or null if missing
     */
    private static String getString(String key)
    {
        try
        {
            return ResourceBundle.getBundle(ResourceBundleConstant.NODE_AND_EDGE_STRINGS, Locale.getDefault()).getString(key);
        }
        catch (MissingResourceException e)
        {
            return null;
        }
    }

    /**
     * An editable property, as shown in the sheet
     */
    private static class Property
    {
        Property(String name, String title, PropertyEditor editor, Component component)
        {
            this.name = name;
            this.title = title;
            this.editor = editor;
            this.component = component;
        }

        final String name;
        final String title;
        final PropertyEditor editor;
        final Component component;
    }

    /*
     * (non-Javadoc)
     * 
     * @see com.horstmann.violet.framework.display.clipboard.IPropertyEditor#getAWTComponent()
     */
    public JComponent getAWTComponent()
    {
        return panel;
    }

    /**
     * Makes what edits a property of an object: each change made with it goes to the object at once, and is told to the listeners
     * 
     * @return the editor, null if the property can't be read, or changed, or if nothing edits its type
     */
    private PropertyEditor getEditor(Object bean, PropertyDescriptor property)
    {
        Method getter = property.getReadMethod();
        Method setter = property.getWriteMethod();
        if (getter == null || setter == null)
        {
            return null;
        }
        try
        {
            PropertyEditor editor = createEditor(property);
            if (editor == null)
            {
                return null;
            }
            if (editor instanceof CustomPropertyEditorSupport)
            {
                ((CustomPropertyEditorSupport) editor).setPropertyName(property.getName());
            }
            Object current = getter.invoke(bean);
            editor.setValue(current);
            // A copy, as some editors change the value itself
            Object formerValue = isKnownImmutable(property.getPropertyType()) ? current : copyIfPossible(current);
            editor.addPropertyChangeListener(e -> applyChange(bean, property.getName(), setter, formerValue, editor.getValue()));
            return editor;
        }
        catch (ReflectiveOperationException e)
        {
            e.printStackTrace();
            return null;
        }
    }

    /**
     * @return the editor named by the BeanInfo, else the one of the type, else the one Java has for it; null if there is none
     */
    private static PropertyEditor createEditor(PropertyDescriptor property) throws ReflectiveOperationException
    {
        Class<?> type = property.getPropertyType();
        Class<?> own = property.getPropertyEditorClass();
        Class<?> chosen = own == null ? EDITORS.get(type) : own;
        return chosen == null ? PropertyEditorManager.findEditor(type) : (PropertyEditor) chosen.getDeclaredConstructor().newInstance();
    }

    private void applyChange(Object bean, String propertyName, Method setter, Object formerValue, Object newValue)
    {
        try
        {
            setter.invoke(bean, newValue);
        }
        catch (IllegalAccessException | InvocationTargetException e)
        {
            e.printStackTrace();
            return;
        }
        firePropertyStateChanged(new PropertyChangeEvent(bean, propertyName, formerValue, newValue));
    }

    /**
     * @return a clone of the value, or the value itself if it has no public method for that
     */
    private static Object copyIfPossible(Object value)
    {
        try
        {
            return value == null ? null : value.getClass().getMethod("clone").invoke(value);
        }
        catch (ReflectiveOperationException | RuntimeException e)
        {
            return value;
        }
    }

    private static boolean isKnownImmutable(Class<?> type)
    {
        return type.isPrimitive() || IMMUTABLE_TYPES.contains(type) || SerializableEnumeration.class.isAssignableFrom(type);
    }

    /**
     * @return what the sheet shows for an editor: its own component if it has one, a row of icons, a list of names, or a text field
     */
    private Component getEditorComponent(PropertyEditor editor)
    {
        if (editor.supportsCustomEditor())
        {
            return editor.getCustomEditor();
        }
        if (editor instanceof CustomPropertyEditorSupport)
        {
            CustomPropertyEditorSupport choice = (CustomPropertyEditorSupport) editor;
            if (choice.getChoiceCount() > 0 && choice.getIcon(0) != null)
            {
                return choice.isShownAsChips() ? new ChoiceChipGroup(choice) : new ChoiceButtonGroup(choice);
            }
        }
        if (editor.getTags() != null)
        {
            JComboBox<String> list = new JComboBox<String>(editor.getTags());
            list.setSelectedItem(editor.getAsText());
            list.addItemListener(e -> {
                if (e.getStateChange() == ItemEvent.SELECTED)
                {
                    editor.setAsText((String) e.getItem());
                }
            });
            return list;
        }
        if (editor instanceof StringEditor)
        {
            return createMultiLineField(editor, editor.getAsText());
        }
        JTextField field = new JTextField(editor.getAsText(), 10);
        field.getDocument().addDocumentListener(new TypingListener(() -> setTextIfValid(editor, field.getText())));
        return field;
    }

    /**
     * What is being typed may not be a value yet (a lone minus sign): it is then left out
     */
    private static void setTextIfValid(PropertyEditor editor, String typed)
    {
        try
        {
            editor.setAsText(typed);
        }
        catch (IllegalArgumentException e)
        {
            // Waits for the rest
        }
    }

    /** Tells each change of a text field */
    private static final class TypingListener implements DocumentListener
    {
        private final Runnable action;

        TypingListener(Runnable action)
        {
            this.action = action;
        }

        @Override
        public void insertUpdate(DocumentEvent e)
        {
            this.action.run();
        }

        @Override
        public void removeUpdate(DocumentEvent e)
        {
            this.action.run();
        }

        @Override
        public void changedUpdate(DocumentEvent e)
        {
            // Only the look of the text
        }
    }

    /**
     * The texts of the edges (String properties) may hold several lines: they are typed in a text area that looks like a text field
     * on one line and grows with its lines. Enter starts a new line (it doesn't close the dialog), Tab goes to the next field.
     *
     * @param editor the editor of the property
     * @param text its value
     * @return the text area
     */
    private Component createMultiLineField(final PropertyEditor editor, String text)
    {
        final JTextArea area = new JTextArea(text == null ? "" : text, 1, 10);
        area.setBorder(UIManager.getBorder("TextField.border"));
        Insets margin = UIManager.getInsets("TextField.margin");
        if (margin != null)
        {
            area.setMargin(margin);
        }
        area.setFocusTraversalKeys(KeyboardFocusManager.FORWARD_TRAVERSAL_KEYS, null);
        area.setFocusTraversalKeys(KeyboardFocusManager.BACKWARD_TRAVERSAL_KEYS, null);
        area.getDocument().addDocumentListener(new TypingListener(() -> {
            editor.setAsText(area.getText());
            growWindow(area);
        }));
        return area;
    }

    /**
     * Makes the dialog taller when a text area got a new line and no longer fits
     *
     * @param area the text area
     */
    private void growWindow(final JTextArea area)
    {
        SwingUtilities.invokeLater(new Runnable()
        {
            public void run()
            {
                area.revalidate();
                Window window = SwingUtilities.getWindowAncestor(area);
                if (window == null)
                {
                    return;
                }
                FullPageDialogSupport support = FullPageDialogSupport.get(window);
                if (support != null && support.isPage())
                {
                    support.fit(); // a page never goes beyond the window, its content scrolls
                    return;
                }
                int preferredHeight = window.getPreferredSize().height;
                if (preferredHeight > window.getHeight())
                {
                    window.setSize(window.getWidth(), preferredHeight);
                }
            }
        });
    }

    /**
     * @param component an editor
     * @return true if it is a multi-line text field, see {@link #createMultiLineField(PropertyEditor, String)}
     */
    private static boolean isMultiLineField(Component component)
    {
        return component instanceof JTextArea;
    }

    /*
     * (non-Javadoc)
     * 
     * @see
     * com.horstmann.violet.framework.display.clipboard.IPropertyEditor#addPropertyChangeListener(java.beans.PropertyChangeListener)
     */
    public void addPropertyChangeListener(PropertyChangeListener listener)
    {
        synchronized (listeners)
        {
            listeners.add(listener);
        }
    }

    /*
     * (non-Javadoc)
     * 
     * @see
     * com.horstmann.violet.framework.display.clipboard.IPropertyEditor#removePropertyChangeListener(java.beans.PropertyChangeListener
     * )
     */
    public void removePropertyChangeListener(PropertyChangeListener listener)
    {
        synchronized (listeners)
        {
            listeners.remove(listener);
        }
    }

    /**
     * Tells everyone listening that a property was just changed
     */
    private void firePropertyStateChanged(PropertyChangeEvent event)
    {
        synchronized (listeners)
        {
            for (PropertyChangeListener listener : listeners)
                listener.propertyChange(event);
        }
    }

    /*
     * (non-Javadoc)
     * 
     * @see com.horstmann.violet.framework.display.clipboard.IPropertyEditor#isEditable()
     */
    public boolean isEditable()
    {
        return this.isEditable;
    }

    private ArrayList<PropertyChangeListener> listeners = new ArrayList<PropertyChangeListener>();

    /**
     * Flag indicating that the bean has a minimum of one editable property
     */
    private boolean isEditable = false;

    private JPanel panel;

    private final int windowWidth;

    /** Under this width of the window, a rich text goes below its name instead of beside it */
    private static final int NARROW_WIDTH = 560;

    /** What a dialog takes of its width around the sheet */
    private static final int DIALOG_MARGINS = 60;

    private static final int MIN_TEXT_WIDTH = 120;

    /** What edits each type of property, unless its BeanInfo tells otherwise */
    private static final Map<Class<?>, Class<? extends PropertyEditor>> EDITORS = Map.of(MultiLineString.class, MultiLineStringEditor.class,
            String.class, StringEditor.class, LineStyle.class, LineStyleEditor.class, ArrowHead.class, ArrowHeadEditor.class,
            BentStyle.class, BentStyleEditor.class, AngleStyle.class, AngleStyleEditor.class, ChoiceList.class, ChoiceListEditor.class,
            Image.class, ImageEditor.class, ImageIcon.class, ImageIconEditor.class);

    private static final String GROUP_LABELS = "labels";

    /** The text zones of a shape (ShapeNode), one tab each */
    private static final String GROUP_TEXTS = "texts";

    private static final String MIDDLE_LABEL = "middleLabel";

    private static final String GROUP_LINE = "line";

    /**
     * Properties shown on one row when at least two of them are present: key of the row title (group.&lt;key&gt; in the node and
     * edge strings), then property names, in the order of the row.
     */
    private static final String[][] GROUPS =
    {
            { GROUP_LABELS, "startLabel", MIDDLE_LABEL, "endLabel" },
            { GROUP_TEXTS, "text", "text2", "text3", "text4" },
            { "arrows", "startArrowHead", "endArrowHead" },
            { GROUP_LINE, "lineStyle", "angleStyle" }
    };

    private static final int ROW_GAP = 6;

    private static final int COLUMN_GAP = 10;

    private static final int INNER_GAP = 4;

    private static final Set<Class<?>> IMMUTABLE_TYPES = Set.of(Boolean.class, Integer.class, Double.class, String.class);
}
