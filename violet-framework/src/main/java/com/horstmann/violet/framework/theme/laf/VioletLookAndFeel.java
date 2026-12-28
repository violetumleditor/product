/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.framework.theme.laf;

import static com.horstmann.violet.framework.theme.laf.VioletColors.contrast;
import static com.horstmann.violet.framework.theme.laf.VioletColors.darken;
import static com.horstmann.violet.framework.theme.laf.VioletColors.lighten;
import static com.horstmann.violet.framework.theme.laf.VioletColors.mix;
import static com.horstmann.violet.framework.theme.laf.VioletColors.shade;
import static com.horstmann.violet.framework.theme.laf.VioletColors.tint;

import java.awt.Color;
import java.awt.Font;
import java.awt.HeadlessException;
import java.awt.Insets;
import java.awt.Toolkit;
import java.awt.event.InputEvent;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

import javax.swing.BorderFactory;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.UIDefaults;
import javax.swing.text.DefaultEditorKit;
import javax.swing.plaf.BorderUIResource;
import javax.swing.plaf.ColorUIResource;
import javax.swing.plaf.DimensionUIResource;
import javax.swing.plaf.FontUIResource;
import javax.swing.plaf.InsetsUIResource;
import javax.swing.plaf.basic.BasicLookAndFeel;

/**
 * Violet's own look and feel: flat components, rounded corners, a violet accent, in a light and a dark variant. Written for the
 * components Violet uses, on top of the basic look and feel of the JDK.
 *
 * The themes give it their colors with {@link #setExtraDefaults(Map)}: "@name" keys are the variables the other colors derive
 * from (@background, @foreground, @accentColor, @menuBackground, @menuSelectionBackground), the other keys are UI defaults, as
 * "#RRGGBB", "true" or "false".
 */
public abstract class VioletLookAndFeel extends BasicLookAndFeel
{

    private static Map<String, String> extraDefaults = new HashMap<String, String>();

    /**
     * Sets the colors and values the themes choose, read the next time the look and feel is installed
     */
    public static void setExtraDefaults(Map<String, String> defaults)
    {
        extraDefaults = defaults == null ? new HashMap<String, String>() : new HashMap<String, String>(defaults);
    }

    /** @return true for the dark variant */
    public abstract boolean isDark();

    @Override
    public String getID()
    {
        return getName();
    }

    @Override
    public String getDescription()
    {
        return "Violet look and feel";
    }

    @Override
    public boolean isNativeLookAndFeel()
    {
        return false;
    }

    @Override
    public boolean isSupportedLookAndFeel()
    {
        return true;
    }

    @Override
    public boolean getSupportsWindowDecorations()
    {
        return VioletRootPaneUI.isDecorated();
    }

    private static javax.swing.PopupFactory formerPopupFactory;

    /**
     * Pop-ups always in windows of their own, as FlatLaf made them: lightweight pop-ups are panels of one layer of the window, and
     * submenus folded back over their menu on a narrow screen (a phone) overlapped there so that a tap on a submenu item reached
     * none, and closed the menus
     */
    private static class HeavyWeightPopupFactory extends javax.swing.PopupFactory
    {
        @Override
        public javax.swing.Popup getPopup(java.awt.Component owner, java.awt.Component contents, int x, int y)
        {
            return getPopup(owner, contents, x, y, true);
        }
    }

    @Override
    public void initialize()
    {
        super.initialize();
        if (!(javax.swing.PopupFactory.getSharedInstance() instanceof HeavyWeightPopupFactory))
        {
            formerPopupFactory = javax.swing.PopupFactory.getSharedInstance();
            javax.swing.PopupFactory.setSharedInstance(new HeavyWeightPopupFactory());
        }
        VioletStyle.installMnemonicHandler();
        if (VioletRootPaneUI.isDecorated())
        {
            javax.swing.JFrame.setDefaultLookAndFeelDecorated(true);
            javax.swing.JDialog.setDefaultLookAndFeelDecorated(true);
        }
    }

    @Override
    public void uninitialize()
    {
        VioletStyle.uninstallMnemonicHandler();
        if (formerPopupFactory != null && javax.swing.PopupFactory.getSharedInstance() instanceof HeavyWeightPopupFactory)
        {
            javax.swing.PopupFactory.setSharedInstance(formerPopupFactory);
            formerPopupFactory = null;
        }
        super.uninitialize();
    }

    @Override
    protected void initClassDefaults(UIDefaults table)
    {
        super.initClassDefaults(table);
        String pkg = getClass().getPackage().getName() + ".";
        Object[] classes = {
                "ButtonUI", pkg + "VioletButtonUI",
                "ToggleButtonUI", pkg + "VioletButtonUI",
                "CheckBoxUI", pkg + "VioletMiscUI$CheckBoxUI",
                "RadioButtonUI", pkg + "VioletMiscUI$RadioButtonUI",
                "LabelUI", pkg + "VioletMiscUI$LabelUI",
                "TextFieldUI", pkg + "VioletTextUI$TextFieldUI",
                "PasswordFieldUI", pkg + "VioletTextUI$PasswordFieldUI",
                "FormattedTextFieldUI", pkg + "VioletTextUI$FormattedTextFieldUI",
                "TextAreaUI", pkg + "VioletTextUI$TextAreaUI",
                "TextPaneUI", pkg + "VioletTextUI$TextPaneUI",
                "EditorPaneUI", pkg + "VioletTextUI$EditorPaneUI",
                "ComboBoxUI", pkg + "VioletComboBoxUI",
                "SpinnerUI", pkg + "VioletSpinnerUI",
                "SliderUI", pkg + "VioletMiscUI$SliderUI",
                "ProgressBarUI", pkg + "VioletMiscUI$ProgressBarUI",
                "ScrollBarUI", pkg + "VioletMiscUI$ScrollBarUI",
                "ScrollPaneUI", pkg + "VioletMiscUI$ScrollPaneUI",
                "TabbedPaneUI", pkg + "VioletTabbedPaneUI",
                "TableUI", pkg + "VioletMiscUI$TableUI",
                "TableHeaderUI", pkg + "VioletMiscUI$TableHeaderUI",
                "ListUI", pkg + "VioletMiscUI$ListUI",
                "ToolTipUI", pkg + "VioletMiscUI$ToolTipUI",
                "SeparatorUI", pkg + "VioletMiscUI$SeparatorUI",
                "PopupMenuSeparatorUI", pkg + "VioletMiscUI$PopupMenuSeparatorUI",
                "OptionPaneUI", pkg + "VioletMiscUI$OptionPaneUI",
                "MenuBarUI", pkg + "VioletMenuUI$MenuBarUI",
                "MenuUI", pkg + "VioletMenuUI$MenuUI",
                "MenuItemUI", pkg + "VioletMenuUI$MenuItemUI",
                "CheckBoxMenuItemUI", pkg + "VioletMenuUI$CheckBoxMenuItemUI",
                "RadioButtonMenuItemUI", pkg + "VioletMenuUI$RadioButtonMenuItemUI",
                "PopupMenuUI", pkg + "VioletMenuUI$PopupMenuUI",
                "RootPaneUI", pkg + "VioletRootPaneUI",
                "FileChooserUI", "javax.swing.plaf.metal.MetalFileChooserUI", };
        table.putDefaults(classes);
    }

    @Override
    protected void initComponentDefaults(UIDefaults table)
    {
        super.initComponentDefaults(table);
        boolean dark = isDark();
        Map<String, String> extra = extraDefaults;

        // ---------------------------------------------------------------- variables
        Color bg = var(extra, "@background", dark ? new Color(0x3C3F41) : new Color(0xF2F2F2));
        Color fg = var(extra, "@foreground", dark ? new Color(0xBBBBBB) : Color.BLACK);
        Color accent = var(extra, "@accentColor", dark ? new Color(0x4B6EAF) : new Color(0x2675BF));
        Color disabledFg = dark ? shade(fg, 25) : tint(fg, 55);
        Color buttonBg = dark ? tint(bg, 9) : lighten(bg, 5);
        Color componentBg = dark ? tint(bg, 5) : lighten(bg, 5);
        Color menuBg = var(extra, "@menuBackground", dark ? darken(bg, 5) : lighten(bg, 5));
        Color selectionBg = accent;
        Color selectionFg = dark ? contrast(selectionBg, bg, fg, 25) : contrast(selectionBg, fg, Color.WHITE, 43);
        Color selectionInactiveBg = dark ? VioletColors.spin(VioletColors.saturate(shade(selectionBg, 70), 20), -15) : shade(bg, 13);
        Color menuSelectionBg = var(extra, "@menuSelectionBackground", selectionBg);
        Color menuHoverBg = dark ? lighten(menuBg, 10) : darken(menuBg, 10);
        Color menuCheckBg = dark ? darken(menuSelectionBg, 10) : lighten(menuSelectionBg, 40);
        Color menuAcceleratorFg = dark ? darken(fg, 15) : lighten(fg, 30);
        Color focusColor = accent;
        Color borderColor = dark ? tint(bg, 19) : shade(bg, 20);
        borderColor = var(extra, "Component.borderColor", borderColor);
        Color disabledBorderColor = tint(borderColor, 20);
        Color focusedBorderColor = dark ? lighten(focusColor, 5) : shade(focusColor, 10);
        Color arrowColor = dark ? shade(fg, 17) : tint(fg, 40);
        Color disabledArrowColor = dark ? darken(arrowColor, 25) : lighten(arrowColor, 25);
        Color separatorColor = dark ? tint(bg, 10) : shade(bg, 15);

        // ---------------------------------------------------------------- fonts
        Font font = getDefaultFont();
        FontUIResource uiFont = new FontUIResource(font);
        table.put("defaultFont", uiFont);
        for (Object key : table.keySet().toArray())
        {
            if (key instanceof String && ((String) key).endsWith(".font"))
            {
                table.put(key, uiFont);
            }
        }
        table.put("MenuItem.acceleratorFont", uiFont);
        table.put("ProgressBar.font", new FontUIResource(font.deriveFont(font.getSize2D() - 2)));

        // ---------------------------------------------------------------- base colors
        put(table, "control", bg, "controlText", fg, "controlShadow", shade(bg, 25), "controlDkShadow", shade(bg, 45), "controlHighlight",
                lighten(bg, 3), "controlLtHighlight", lighten(bg, 6), "text", componentBg, "textText", fg, "textHighlight", selectionBg,
                "textHighlightText", selectionFg, "textInactiveText", disabledFg, "window", componentBg, "windowText", fg, "windowBorder",
                borderColor, "menu", menuBg, "menuText", fg, "info", componentBg, "infoText", fg, "desktop", bg, "activeCaption", bg,
                "activeCaptionText", fg, "inactiveCaption", bg, "inactiveCaptionText", disabledFg);
        put(table, "Component.borderColor", borderColor, "Component.disabledBorderColor", disabledBorderColor, "Component.focusColor",
                focusColor, "Component.focusedBorderColor", focusedBorderColor, "Component.accentColor", accent, "Component.linkColor", accent);
        table.put("Component.arc", 5);
        table.put("Component.innerFocusWidth", 0.5f);
        table.put("Component.minimumWidth", 64);

        for (String prefix : new String[] { "Panel", "RootPane", "OptionPane", "Label", "TabbedPane", "Slider", "Separator", "ToolBar",
                "CheckBox", "RadioButton", "ScrollBar", "SplitPane", "Viewport", "ColorChooser", "FileChooser", "ScrollPane" })
        {
            put(table, prefix + ".background", bg, prefix + ".foreground", fg);
        }
        put(table, "Label.disabledForeground", disabledFg, "Label.disabledShadow", disabledFg, "OptionPane.messageForeground", fg);

        // ---------------------------------------------------------------- buttons
        Color buttonHover = dark ? lighten(buttonBg, 3) : darken(buttonBg, 3);
        Color buttonPressed = dark ? lighten(buttonBg, 6) : darken(buttonBg, 10);
        Color buttonSelected = dark ? lighten(buttonBg, 10) : darken(buttonBg, 20);
        Color defaultBg = dark ? accent : buttonBg;
        for (String prefix : new String[] { "Button", "ToggleButton" })
        {
            put(table, prefix + ".background", buttonBg, prefix + ".foreground", fg, prefix + ".disabledText", disabledFg, prefix
                    + ".hoverBackground", buttonHover, prefix + ".pressedBackground", buttonPressed, prefix + ".selectedBackground",
                    buttonSelected, prefix + ".selectedForeground", fg, prefix + ".disabledSelectedBackground",
                    dark ? lighten(buttonBg, 8) : darken(buttonBg, 13), prefix + ".borderColor", borderColor, prefix
                            + ".disabledBorderColor", disabledBorderColor, prefix + ".focusedBorderColor", focusedBorderColor, prefix
                            + ".hoverBorderColor", focusedBorderColor, prefix + ".toolbar.hoverBackground",
                    dark ? lighten(buttonBg, 1) : darken(buttonBg, 12), prefix + ".toolbar.pressedBackground",
                    dark ? lighten(buttonBg, 4) : darken(buttonBg, 15), prefix + ".toolbar.selectedBackground",
                    dark ? lighten(buttonBg, 7) : buttonSelected);
            if (!dark)
            {
                table.put(prefix + ".focusedBackground", new ColorUIResource(VioletColors.changeLightness(focusColor, 95)));
            }
            table.put(prefix + ".margin", new InsetsUIResource(2, 14, 2, 14));
            table.put(prefix + ".border", new VioletButtonUI.ButtonBorder());
            table.put(prefix + ".iconTextGap", 4);
            table.put(prefix + ".rollover", Boolean.TRUE);
            table.put(prefix + ".arc", 6);
            table.put(prefix + ".minimumWidth", 72);
            table.put(prefix + ".toolbar.margin", new InsetsUIResource(3, 3, 3, 3));
            table.put(prefix + ".toolbar.spacingInsets", new InsetsUIResource(1, 2, 1, 2));
        }
        put(table, "Button.default.background", defaultBg, "Button.default.foreground",
                dark ? contrast(defaultBg, bg, fg, 25) : fg, "Button.default.borderColor", dark ? tint(defaultBg, 15) : accent,
                "Button.default.hoverBackground", dark ? lighten(defaultBg, 3) : darken(defaultBg, 3), "Button.default.pressedBackground",
                dark ? lighten(defaultBg, 6) : darken(defaultBg, 10));
        table.put("Button.default.borderWidth", dark ? 1 : 2);
        table.put("Button.default.boldText", dark);
        table.put("Button.defaultButtonFollowsFocus", Boolean.FALSE);

        // ---------------------------------------------------------------- check boxes and radio buttons
        Color checkBorder = dark ? tint(borderColor, 5) : shade(borderColor, 10);
        Color checkBg = dark ? tint(bg, 5) : buttonBg;
        Color checkmark = dark ? shade(fg, 10) : accent;
        put(table, "CheckBox.icon.borderColor", checkBorder, "CheckBox.icon.background", checkBg, "CheckBox.icon.checkmarkColor", checkmark,
                "CheckBox.icon.selectedBorderColor", dark ? tint(checkBorder, 20) : checkmark, "CheckBox.icon.disabledBorderColor",
                tint(checkBorder, 20), "CheckBox.icon.disabledBackground", bg, "CheckBox.icon.disabledCheckmarkColor",
                lighten(VioletColors.fromHsl(0, 0, VioletColors.getLightness(checkmark), 255), 5), "CheckBox.icon.focusedBorderColor",
                dark ? focusedBorderColor : shade(focusedBorderColor, 10), "CheckBox.icon.focusedBackground",
                dark ? checkBg : VioletColors.changeLightness(focusColor, 95), "CheckBox.icon.hoverBackground",
                dark ? lighten(checkBg, 3) : darken(checkBg, 3), "CheckBox.icon.pressedBackground",
                dark ? lighten(checkBg, 6) : darken(checkBg, 10), "CheckBox.disabledText", disabledFg, "RadioButton.disabledText",
                disabledFg);
        for (String prefix : new String[] { "CheckBox", "RadioButton" })
        {
            table.put(prefix + ".margin", new InsetsUIResource(2, 2, 2, 2));
            table.put(prefix + ".border", new BorderUIResource(BorderFactory.createEmptyBorder()));
            table.put(prefix + ".iconTextGap", 4);
            table.put(prefix + ".rollover", Boolean.TRUE);
            table.put(prefix + ".textIconGap", 4);
        }
        table.put("CheckBox.icon", new VioletIcons.CheckBoxIcon());
        table.put("RadioButton.icon", new VioletIcons.RadioButtonIcon());

        // ---------------------------------------------------------------- texts
        for (String prefix : new String[] { "TextField", "FormattedTextField", "PasswordField", "TextArea", "TextPane", "EditorPane" })
        {
            put(table, prefix + ".background", componentBg, prefix + ".foreground", fg, prefix + ".caretForeground", fg, prefix
                    + ".selectionBackground", selectionBg, prefix + ".selectionForeground", selectionFg, prefix + ".inactiveBackground",
                    bg, prefix + ".disabledBackground", bg, prefix + ".inactiveForeground", disabledFg, prefix + ".placeholderForeground",
                    disabledFg);
            table.put(prefix + ".margin", new InsetsUIResource(2, 6, 2, 6));
        }
        table.put("TextField.border", new VioletTextUI.TextBorder());
        table.put("FormattedTextField.border", new VioletTextUI.TextBorder());
        table.put("PasswordField.border", new VioletTextUI.TextBorder());
        table.put("TextArea.border", new VioletTextUI.MarginBorder());
        table.put("TextPane.border", new VioletTextUI.MarginBorder());
        table.put("EditorPane.border", new VioletTextUI.MarginBorder());
        table.put("PasswordField.echoChar", '•');
        putTextInputMaps(table);

        // ---------------------------------------------------------------- combo box and spinner
        put(table, "ComboBox.background", componentBg, "ComboBox.foreground", fg, "ComboBox.disabledBackground", bg,
                "ComboBox.disabledForeground", disabledFg, "ComboBox.selectionBackground", selectionBg, "ComboBox.selectionForeground",
                selectionFg, "ComboBox.buttonBackground", componentBg, "ComboBox.buttonEditableBackground",
                dark ? lighten(componentBg, 2) : darken(componentBg, 2), "ComboBox.buttonSeparatorColor", borderColor,
                "ComboBox.buttonDisabledSeparatorColor", disabledBorderColor, "ComboBox.buttonArrowColor", arrowColor,
                "ComboBox.buttonDisabledArrowColor", disabledArrowColor, "ComboBox.buttonHoverArrowColor",
                dark ? lighten(arrowColor, 10) : lighten(arrowColor, 20), "ComboBox.buttonPressedArrowColor",
                dark ? lighten(arrowColor, 20) : lighten(arrowColor, 30));
        table.put("ComboBox.padding", new InsetsUIResource(2, 6, 2, 6));
        table.put("ComboBox.border", new VioletTextUI.TextBorder());
        table.put("ComboBox.minimumWidth", 72);
        table.put("ComboBox.maximumRowCount", 15);
        put(table, "Spinner.background", componentBg, "Spinner.foreground", fg, "Spinner.disabledBackground", bg,
                "Spinner.disabledForeground", disabledFg, "Spinner.buttonBackground", dark ? lighten(componentBg, 2) : darken(componentBg, 2),
                "Spinner.buttonSeparatorColor", borderColor, "Spinner.buttonDisabledSeparatorColor", disabledBorderColor,
                "Spinner.buttonArrowColor", arrowColor, "Spinner.buttonDisabledArrowColor", disabledArrowColor,
                "Spinner.buttonHoverArrowColor", dark ? lighten(arrowColor, 10) : lighten(arrowColor, 20), "Spinner.buttonPressedArrowColor",
                dark ? lighten(arrowColor, 20) : lighten(arrowColor, 30));
        table.put("Spinner.border", new VioletTextUI.TextBorder());
        table.put("Spinner.padding", new InsetsUIResource(2, 6, 2, 6));
        table.put("Spinner.editorBorderPainted", Boolean.FALSE);
        table.put("Spinner.arrowButtonSize", new DimensionUIResource(16, 5));

        // ---------------------------------------------------------------- slider and progress bar
        put(table, "Slider.trackValueColor", accent, "Slider.trackColor", dark ? lighten(bg, 15) : darken(bg, 18), "Slider.thumbColor", accent,
                "Slider.hoverThumbColor", dark ? lighten(accent, 5) : darken(accent, 5), "Slider.pressedThumbColor",
                dark ? lighten(accent, 8) : darken(accent, 8), "Slider.disabledTrackColor", dark ? lighten(bg, 13) : darken(bg, 13),
                "Slider.tickColor", disabledFg, "Slider.focus", bg);
        table.put("Slider.focusInsets", new InsetsUIResource(0, 0, 0, 0));
        put(table, "ProgressBar.background", dark ? lighten(bg, 8) : darken(bg, 13), "ProgressBar.foreground", accent,
                "ProgressBar.selectionBackground", fg, "ProgressBar.selectionForeground", componentBg);
        table.put("ProgressBar.border", new BorderUIResource(BorderFactory.createEmptyBorder()));
        table.put("ProgressBar.horizontalSize", new DimensionUIResource(146, 4));
        table.put("ProgressBar.verticalSize", new DimensionUIResource(4, 146));
        table.put("ProgressBar.cycleTime", 4000);
        table.put("ProgressBar.repaintInterval", 15);

        // ---------------------------------------------------------------- scroll bars and panes
        Color track = lighten(bg, 1);
        Color thumb = dark ? lighten(track, 10) : darken(track, 10);
        put(table, "ScrollBar.track", track, "ScrollBar.thumb", thumb, "ScrollBar.hoverTrackColor", dark ? lighten(track, 3) : darken(track, 3),
                "ScrollBar.hoverThumbColor", dark ? lighten(thumb, 10) : darken(thumb, 10), "ScrollBar.pressedThumbColor",
                dark ? lighten(thumb, 15) : darken(thumb, 20), "ScrollPane.background", track);
        table.put("ScrollBar.width", 10);
        table.put("ScrollBar.minimumThumbSize", new DimensionUIResource(10, 10));
        table.put("ScrollBar.maximumThumbSize", new DimensionUIResource(100000, 100000));
        table.put("ScrollBar.allowsAbsolutePositioning", Boolean.TRUE);
        table.put("ScrollPane.border", new VioletMiscUI.ScrollPaneBorder());
        table.put("Table.scrollPaneBorder", new VioletMiscUI.ScrollPaneBorder());
        table.put("ScrollPane.smoothScrolling", Boolean.TRUE);

        // ---------------------------------------------------------------- tabbed pane
        put(table, "TabbedPane.underlineColor", accent, "TabbedPane.inactiveUnderlineColor", mix(accent, bg, 50),
                "TabbedPane.disabledUnderlineColor", dark ? lighten(bg, 28) : darken(bg, 28), "TabbedPane.hoverColor",
                dark ? lighten(bg, 5) : darken(bg, 7), "TabbedPane.contentAreaColor", borderColor, "TabbedPane.disabledForeground",
                disabledFg, "TabbedPane.focus", fg, "TabbedPane.selected", bg, "TabbedPane.shadow", bg, "TabbedPane.darkShadow", bg,
                "TabbedPane.highlight", bg, "TabbedPane.light", bg);
        table.put("TabbedPane.tabHeight", 32);
        table.put("TabbedPane.tabSelectionHeight", 3);
        table.put("TabbedPane.tabInsets", new InsetsUIResource(4, 12, 4, 12));
        table.put("TabbedPane.tabAreaInsets", new InsetsUIResource(0, 0, 0, 0));
        table.put("TabbedPane.selectedTabPadInsets", new InsetsUIResource(0, 0, 0, 0));
        table.put("TabbedPane.contentBorderInsets", new InsetsUIResource(1, 0, 0, 0));
        table.put("TabbedPane.tabRunOverlay", 0);
        table.put("TabbedPane.tabsOverlapBorder", Boolean.FALSE);
        table.put("TabbedPane.textIconGap", 4);

        // ---------------------------------------------------------------- table and list
        put(table, "Table.background", componentBg, "Table.foreground", fg, "Table.selectionBackground", selectionBg,
                "Table.selectionForeground", selectionFg, "Table.selectionInactiveBackground", selectionInactiveBg,
                "Table.selectionInactiveForeground", fg, "Table.gridColor", dark ? lighten(componentBg, 8) : darken(componentBg, 8),
                "Table.focusCellBackground", componentBg, "Table.focusCellForeground", fg, "Table.dropLineColor", lighten(selectionBg, 20),
                "TableHeader.background", componentBg, "TableHeader.foreground", fg, "TableHeader.separatorColor",
                dark ? lighten(componentBg, 10) : darken(componentBg, 10), "TableHeader.bottomSeparatorColor",
                dark ? lighten(componentBg, 10) : darken(componentBg, 10), "TableHeader.focusCellBackground", componentBg);
        table.put("Table.rowHeight", 20);
        table.put("Table.showHorizontalLines", Boolean.FALSE);
        table.put("Table.showVerticalLines", Boolean.FALSE);
        table.put("Table.intercellSpacing", new DimensionUIResource(0, 0));
        Object cellBorder = new BorderUIResource(BorderFactory.createEmptyBorder(2, 3, 2, 3));
        table.put("Table.cellNoFocusBorder", cellBorder);
        table.put("Table.focusCellHighlightBorder", cellBorder);
        table.put("Table.focusSelectedCellHighlightBorder", cellBorder);
        table.put("TableHeader.cellBorder", new VioletMiscUI.TableHeaderBorder());
        table.put("TableHeader.height", 25);
        put(table, "List.background", componentBg, "List.foreground", fg, "List.selectionBackground", selectionBg, "List.selectionForeground",
                selectionFg, "List.selectionInactiveBackground", selectionInactiveBg, "List.selectionInactiveForeground", fg);
        Object listBorder = new BorderUIResource(BorderFactory.createEmptyBorder(1, 6, 1, 6));
        table.put("List.cellNoFocusBorder", listBorder);
        table.put("List.focusCellHighlightBorder", listBorder);
        table.put("List.focusSelectedCellHighlightBorder", listBorder);
        table.put("List.border", new BorderUIResource(BorderFactory.createEmptyBorder()));

        // ---------------------------------------------------------------- menus
        put(table, "MenuBar.background", menuBg, "MenuBar.foreground", fg, "MenuBar.hoverBackground", menuHoverBg, "MenuBar.borderColor",
                separatorColor, "MenuBar.selectionBackground", menuHoverBg, "MenuBar.selectionForeground", fg);
        for (String prefix : new String[] { "Menu", "MenuItem", "CheckBoxMenuItem", "RadioButtonMenuItem" })
        {
            put(table, prefix + ".background", menuBg, prefix + ".foreground", fg, prefix + ".selectionBackground", menuSelectionBg, prefix
                    + ".selectionForeground", selectionFg, prefix + ".disabledForeground", disabledFg, prefix + ".acceleratorForeground",
                    menuAcceleratorFg, prefix + ".acceleratorSelectionForeground", selectionFg);
            table.put(prefix + ".margin", new InsetsUIResource(3, 6, 3, 6));
            table.put(prefix + ".opaque", Boolean.FALSE);
            table.put(prefix + ".borderPainted", Boolean.TRUE);
            table.put(prefix + ".border", new BorderUIResource(BorderFactory.createEmptyBorder()));
            table.put(prefix + ".acceleratorFont", uiFont);
        }
        put(table, "MenuItem.checkBackground", menuCheckBg, "Menu.icon.arrowColor", arrowColor, "Menu.icon.disabledArrowColor",
                disabledArrowColor, "CheckBoxMenuItem.icon.checkmarkColor", accent, "CheckBoxMenuItem.icon.disabledCheckmarkColor",
                disabledArrowColor, "PopupMenu.background", menuBg, "PopupMenu.foreground", fg, "PopupMenu.borderColor",
                dark ? tint(bg, 17) : shade(bg, 28), "Separator.foreground", separatorColor, "PopupMenuSeparator.foreground",
                separatorColor);
        table.put("MenuBar.itemMargins", new InsetsUIResource(3, 8, 3, 8));
        table.put("MenuBar.border", new VioletMenuUI.MenuBarBorder());
        table.put("PopupMenu.border", new VioletMenuUI.PopupMenuBorder());
        table.put("PopupMenu.consumeEventOnClose", Boolean.FALSE);
        table.put("Menu.submenuPopupOffsetX", -4);
        table.put("Menu.submenuPopupOffsetY", -4);
        table.put("Menu.menuPopupOffsetY", 0);
        table.put("MenuItem.acceleratorDelimiter", "+");
        table.put("CheckBoxMenuItem.checkIcon", new VioletIcons.MenuCheckIcon());
        table.put("RadioButtonMenuItem.checkIcon", new VioletIcons.MenuRadioIcon());
        table.put("Menu.arrowIcon", new VioletIcons.ChevronIcon(8, 8, SwingConstants.EAST, 8, "Menu.icon.arrowColor"));
        table.put("Separator.height", 3);
        table.put("PopupMenuSeparator.height", 9);

        // ---------------------------------------------------------------- tool tip, option pane, title bar, file chooser
        put(table, "ToolTip.background", dark ? shade(bg, 50) : lighten(bg, 3), "ToolTip.foreground", fg, "ToolTip.borderColor",
                dark ? lighten(bg, 15) : shade(bg, 40));
        table.put("ToolTip.border", new VioletMiscUI.ToolTipBorder());
        table.put("OptionPane.border", new BorderUIResource(BorderFactory.createEmptyBorder(12, 12, 12, 12)));
        table.put("OptionPane.messageAreaBorder", new BorderUIResource(BorderFactory.createEmptyBorder()));
        table.put("OptionPane.buttonAreaBorder", new BorderUIResource(BorderFactory.createEmptyBorder(12, 0, 0, 0)));
        table.put("OptionPane.sameSizeButtons", Boolean.TRUE);
        table.put("OptionPane.buttonPadding", 8);
        table.put("OptionPane.buttonOrientation", SwingConstants.RIGHT);
        table.put("OptionPane.buttonMinimumWidth", 72);
        table.put("OptionPane.iconMessageGap", 16);
        table.put("OptionPane.messagePadding", 3);
        table.put("OptionPane.isYesLast", Boolean.FALSE);
        table.put("OptionPane.errorIcon", new VioletIcons.OptionPaneIcon('x'));
        table.put("OptionPane.informationIcon", new VioletIcons.OptionPaneIcon('i'));
        table.put("OptionPane.warningIcon", new VioletIcons.OptionPaneIcon('!'));
        table.put("OptionPane.questionIcon", new VioletIcons.OptionPaneIcon('?'));
        put(table, "TitlePane.background", menuBg, "TitlePane.inactiveBackground", menuBg, "TitlePane.foreground", fg,
                "TitlePane.inactiveForeground", disabledFg, "TitlePane.embeddedForeground", fg, "TitlePane.buttonHoverBackground",
                dark ? lighten(menuBg, 15) : darken(menuBg, 10), "TitlePane.buttonPressedBackground",
                dark ? lighten(menuBg, 10) : darken(menuBg, 8), "TitlePane.closeHoverBackground", new Color(0xC42B1C),
                "TitlePane.closePressedBackground", VioletColors.fade(new Color(0xC42B1C), 90), "TitlePane.closeHoverForeground", Color.WHITE,
                "RootPane.activeBorderColor", dark ? lighten(bg, 12) : darken(bg, 50), "RootPane.inactiveBorderColor",
                dark ? lighten(bg, 8) : darken(bg, 30));
        table.put("TitlePane.showIcon", Boolean.TRUE);
        table.put("FileChooser.usesSingleFilePane", Boolean.TRUE);
        table.put("FileView.directoryIcon", new VioletIcons.FileIcon('d'));
        table.put("FileView.fileIcon", new VioletIcons.FileIcon('f'));
        table.put("FileView.computerIcon", new VioletIcons.FileIcon('c'));
        table.put("FileView.hardDriveIcon", new VioletIcons.FileIcon('h'));
        table.put("FileView.floppyDriveIcon", new VioletIcons.FileIcon('h'));
        table.put("FileChooser.upFolderIcon", new VioletIcons.FileIcon('u'));
        table.put("FileChooser.homeFolderIcon", new VioletIcons.FileIcon('H'));
        table.put("FileChooser.newFolderIcon", new VioletIcons.FileIcon('n'));
        table.put("FileChooser.listViewIcon", new VioletIcons.FileIcon('l'));
        table.put("FileChooser.detailsViewIcon", new VioletIcons.FileIcon('D'));
        table.put("Tree.closedIcon", new VioletIcons.FileIcon('d'));
        table.put("Tree.openIcon", new VioletIcons.FileIcon('d'));
        table.put("Tree.leafIcon", new VioletIcons.FileIcon('f'));

        putTextAntialiasing(table);

        // ---------------------------------------------------------------- the themes' own values, last
        for (Map.Entry<String, String> e : extra.entrySet())
        {
            if (e.getKey().startsWith("@"))
            {
                continue;
            }
            String value = e.getValue();
            Color color = VioletColors.parse(value);
            if (color != null)
            {
                table.put(e.getKey(), new ColorUIResource(color));
            }
            else if ("true".equalsIgnoreCase(value) || "false".equalsIgnoreCase(value))
            {
                table.put(e.getKey(), Boolean.valueOf(value));
            }
            else
            {
                try
                {
                    table.put(e.getKey(), Integer.valueOf(value));
                }
                catch (NumberFormatException ex)
                {
                    table.put(e.getKey(), value);
                }
            }
        }
    }

    /**
     * The keys of the text components (select all, copy, paste, word and line moves, selection by Shift...), which
     * BasicLookAndFeel leaves to its subclasses: without them Ctrl+A selected nothing in a text. The same bindings as
     * Metal's, with the modifier of the menu shortcuts (Cmd on macOS, Ctrl elsewhere). Tab is left out: the rich texts
     * use it to go to the next field.
     */
    private void putTextInputMaps(UIDefaults table)
    {
        String m = getMenuShortcutModifier();
        String copy = DefaultEditorKit.copyAction;
        String paste = DefaultEditorKit.pasteAction;
        String cut = DefaultEditorKit.cutAction;
        Object[] single = {
                m + " C", copy, m + " V", paste, m + " X", cut, "COPY", copy, "PASTE", paste, "CUT", cut, "control INSERT", copy,
                "shift INSERT", paste, "shift DELETE", cut,
                m + " A", DefaultEditorKit.selectAllAction, m + " BACK_SLASH", "unselect",
                "shift LEFT", DefaultEditorKit.selectionBackwardAction, "shift KP_LEFT", DefaultEditorKit.selectionBackwardAction,
                "shift RIGHT", DefaultEditorKit.selectionForwardAction, "shift KP_RIGHT", DefaultEditorKit.selectionForwardAction,
                "ctrl LEFT", DefaultEditorKit.previousWordAction, "ctrl KP_LEFT", DefaultEditorKit.previousWordAction,
                "ctrl RIGHT", DefaultEditorKit.nextWordAction, "ctrl KP_RIGHT", DefaultEditorKit.nextWordAction,
                "ctrl shift LEFT", DefaultEditorKit.selectionPreviousWordAction, "ctrl shift KP_LEFT",
                DefaultEditorKit.selectionPreviousWordAction, "ctrl shift RIGHT", DefaultEditorKit.selectionNextWordAction,
                "ctrl shift KP_RIGHT", DefaultEditorKit.selectionNextWordAction,
                "HOME", DefaultEditorKit.beginLineAction, "END", DefaultEditorKit.endLineAction,
                "shift HOME", DefaultEditorKit.selectionBeginLineAction, "shift END", DefaultEditorKit.selectionEndLineAction,
                "BACK_SPACE", DefaultEditorKit.deletePrevCharAction, "shift BACK_SPACE", DefaultEditorKit.deletePrevCharAction,
                "ctrl H", DefaultEditorKit.deletePrevCharAction, "DELETE", DefaultEditorKit.deleteNextCharAction,
                "ctrl DELETE", DefaultEditorKit.deleteNextWordAction, "ctrl BACK_SPACE", DefaultEditorKit.deletePrevWordAction,
                "RIGHT", DefaultEditorKit.forwardAction, "LEFT", DefaultEditorKit.backwardAction,
                "KP_RIGHT", DefaultEditorKit.forwardAction, "KP_LEFT", DefaultEditorKit.backwardAction };
        Object[] fieldOnly = { "ENTER", JTextField.notifyAction };
        Object[] multiOnly = {
                "UP", DefaultEditorKit.upAction, "KP_UP", DefaultEditorKit.upAction, "DOWN", DefaultEditorKit.downAction,
                "KP_DOWN", DefaultEditorKit.downAction, "PAGE_UP", DefaultEditorKit.pageUpAction,
                "PAGE_DOWN", DefaultEditorKit.pageDownAction, "shift PAGE_UP", "selection-page-up",
                "shift PAGE_DOWN", "selection-page-down", "ctrl shift PAGE_UP", "selection-page-left",
                "ctrl shift PAGE_DOWN", "selection-page-right", "shift UP", DefaultEditorKit.selectionUpAction,
                "shift KP_UP", DefaultEditorKit.selectionUpAction, "shift DOWN", DefaultEditorKit.selectionDownAction,
                "shift KP_DOWN", DefaultEditorKit.selectionDownAction, "ctrl HOME", DefaultEditorKit.beginAction,
                "ctrl END", DefaultEditorKit.endAction, "ctrl shift HOME", DefaultEditorKit.selectionBeginAction,
                "ctrl shift END", DefaultEditorKit.selectionEndAction, "ENTER", DefaultEditorKit.insertBreakAction };
        Object fieldMap = new UIDefaults.LazyInputMap(concat(single, fieldOnly));
        Object multilineMap = new UIDefaults.LazyInputMap(concat(single, multiOnly));
        table.put("TextField.focusInputMap", fieldMap);
        table.put("PasswordField.focusInputMap", fieldMap);
        table.put("TextArea.focusInputMap", multilineMap);
        table.put("TextPane.focusInputMap", multilineMap);
        table.put("EditorPane.focusInputMap", multilineMap);
    }

    /**
     * @return "meta" when the menu shortcuts use Cmd (macOS), else "ctrl" (also without a screen)
     */
    private String getMenuShortcutModifier()
    {
        try
        {
            return Toolkit.getDefaultToolkit().getMenuShortcutKeyMaskEx() == InputEvent.META_DOWN_MASK ? "meta" : "ctrl";
        }
        catch (HeadlessException e)
        {
            return "ctrl";
        }
    }

    private Object[] concat(Object[] first, Object[] second)
    {
        Object[] all = Arrays.copyOf(first, first.length + second.length);
        System.arraycopy(second, 0, all, first.length, second.length);
        return all;
    }

    /**
     * Anti-aliased texts as the desktop asks (JComponent reads these two keys when its UI is set), anti-aliased where it tells nothing
     */
    private static void putTextAntialiasing(UIDefaults table)
    {
        Object desktopHints = Toolkit.getDefaultToolkit().getDesktopProperty("awt.font.desktophints");
        Object aa = null;
        Object contrast = null;
        if (desktopHints instanceof Map)
        {
            aa = ((Map<?, ?>) desktopHints).get(java.awt.RenderingHints.KEY_TEXT_ANTIALIASING);
            contrast = ((Map<?, ?>) desktopHints).get(java.awt.RenderingHints.KEY_TEXT_LCD_CONTRAST);
        }
        if (aa == null || aa == java.awt.RenderingHints.VALUE_TEXT_ANTIALIAS_OFF || aa == java.awt.RenderingHints.VALUE_TEXT_ANTIALIAS_DEFAULT)
        {
            aa = java.awt.RenderingHints.VALUE_TEXT_ANTIALIAS_ON;
            contrast = 140;
        }
        table.put(java.awt.RenderingHints.KEY_TEXT_ANTIALIASING, aa);
        table.put(java.awt.RenderingHints.KEY_TEXT_LCD_CONTRAST, contrast != null ? contrast : 140);
    }

    private static Color var(Map<String, String> extra, String key, Color defaultColor)
    {
        Color color = VioletColors.parse(extra.get(key));
        return color != null ? color : defaultColor;
    }

    private static void put(UIDefaults table, Object... keysAndColors)
    {
        for (int i = 0; i < keysAndColors.length; i += 2)
        {
            Color c = (Color) keysAndColors[i + 1];
            table.put(keysAndColors[i], c == null ? null : new ColorUIResource(c));
        }
    }

    /**
     * @return the font of the system's user interface, as the flat look and feels choose it
     */
    static Font getDefaultFont()
    {
        String os = System.getProperty("os.name", "").toLowerCase(Locale.ENGLISH);
        Toolkit toolkit = Toolkit.getDefaultToolkit();
        if (os.startsWith("windows"))
        {
            Object font = toolkit.getDesktopProperty("win.messagebox.font");
            if (font instanceof Font)
            {
                return ((Font) font).deriveFont(Font.PLAIN);
            }
            return new Font("Segoe UI", Font.PLAIN, 12);
        }
        if (os.startsWith("mac"))
        {
            return new Font(".AppleSystemUIFont", Font.PLAIN, 13);
        }
        int dpi = 96;
        try
        {
            dpi = toolkit.getScreenResolution();
        }
        catch (Exception | Error e)
        {
            // headless: 96
        }
        Object gtkFont = toolkit.getDesktopProperty("gnome.Gtk/FontName");
        if (gtkFont instanceof String)
        {
            String name = ((String) gtkFont).trim();
            int space = name.lastIndexOf(' ');
            try
            {
                float points = Float.parseFloat(name.substring(space + 1));
                String family = name.substring(0, space).replace(",", "").trim();
                int style = Font.PLAIN;
                for (String word : new String[] { " Bold", " Italic", " Regular", " Medium" })
                {
                    if (family.endsWith(word))
                    {
                        family = family.substring(0, family.length() - word.length());
                    }
                }
                Font f = new Font(family, style, Math.round(points * dpi / 72f));
                if (!Font.DIALOG.equals(f.getFamily()) || family.equalsIgnoreCase(Font.DIALOG))
                {
                    return f;
                }
            }
            catch (RuntimeException e)
            {
                // falls back below
            }
        }
        return new Font(Font.SANS_SERIF, Font.PLAIN, Math.round(10 * dpi / 72f));
    }

    static Insets copy(Insets insets)
    {
        return new Insets(insets.top, insets.left, insets.bottom, insets.right);
    }
}
