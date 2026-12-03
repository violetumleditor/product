package com.horstmann.violet.application;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import com.horstmann.violet.framework.theme.FlatLightTheme;
import com.horstmann.violet.framework.theme.ITheme;
import com.horstmann.violet.framework.theme.ThemeManager;
import com.horstmann.violet.workspace.sidebar.colortools.ColorChoice;
import com.horstmann.violet.workspace.sidebar.colortools.ColorToolsBarPanel;

/**
 * A color chosen again loses its background, then is filled with its border color, then gets its own colors back
 */
class ColorToggleTest
{

    @BeforeAll
    static void installTheme()
    {
        FlatLightTheme theme = new FlatLightTheme();
        new ThemeManager()
        {
            @Override
            public ITheme getTheme()
            {
                return theme;
            }
        };
    }

    @Test
    void shouldCycleThroughTheStatesOfTheCurrentColor()
    {
        ColorToolsBarPanel panel = new ColorToolsBarPanel();
        List<ColorChoice> applied = new ArrayList<ColorChoice>();
        panel.addColorChoiceChangeListener(applied::add);
        ColorChoice red = ColorChoice.PASTEL_RED;
        ColorChoice blue = ColorChoice.PASTEL_BLUE;
        panel.toggleColorChoice(red);
        panel.toggleColorChoice(red);
        panel.toggleColorChoice(red);
        panel.toggleColorChoice(red);
        panel.toggleColorChoice(blue);
        assertEquals(Arrays.asList(red, red.withoutBackground(), red.filled(), red, blue), applied);
    }

    @Test
    void shouldFillAnElementShownWithItsBorderOnly()
    {
        ColorToolsBarPanel panel = new ColorToolsBarPanel();
        panel.setShownColorChoice(ColorChoice.PASTEL_RED.withoutBackground());
        panel.toggleColorChoice(ColorChoice.PASTEL_RED);
        assertEquals(ColorChoice.PASTEL_RED.filled(), panel.getShownColorChoice());
        panel.toggleColorChoice(ColorChoice.PASTEL_RED);
        assertEquals(ColorChoice.PASTEL_RED, panel.getShownColorChoice());
    }

    @Test
    void shouldKeepTheDefaultColorAsItIs()
    {
        ColorToolsBarPanel panel = new ColorToolsBarPanel();
        panel.toggleColorChoice(ColorChoice.DEFAULT);
        panel.toggleColorChoice(ColorChoice.DEFAULT);
        panel.toggleColorChoice(ColorChoice.DEFAULT);
        assertEquals(ColorChoice.DEFAULT, panel.getShownColorChoice());
    }

}
