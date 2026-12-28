/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.framework.dialog;

import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.Image;
import java.awt.image.BufferedImage;
import java.text.MessageFormat;
import java.util.ArrayList;
import java.util.List;

import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.ButtonGroup;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JRadioButton;

import com.horstmann.violet.framework.injection.bean.ManiocFramework.BeanInjector;
import com.horstmann.violet.framework.injection.bean.ManiocFramework.InjectedBean;
import com.horstmann.violet.framework.injection.resources.ResourceBundleInjector;
import com.horstmann.violet.framework.injection.resources.annotation.ResourceBundleBean;
import com.horstmann.violet.framework.util.SmoothImage;

/**
 * Asks, for a large image put into a diagram (pasted or chosen), the size it takes there, as other tools do: icon, small,
 * medium, large or its own size. A smaller image keeps the file light and is easier to handle in the diagram; it is made smoothly (see
 * {@link SmoothImage}). An image not larger than {@link #MEDIUM} on its largest side is kept as it is, without question.
 */
public class ImageSizeChooser
{
    /** Largest side of an image made an icon, in pixels (= graph units): the size of the icons of the shape libraries */
    public static final int ICON = 64;

    /** Largest side of a small image */
    public static final int SMALL = 256;

    /** Largest side of a medium image, the choice offered first; above it, the question is asked */
    public static final int MEDIUM = 512;

    /** Largest side of a large image */
    public static final int LARGE = 1024;

    public ImageSizeChooser()
    {
        ResourceBundleInjector.getInjector().inject(this);
        BeanInjector.getInjector().inject(this);
    }

    /**
     * @return true if the user is asked the size of this image: its largest side is over {@link #MEDIUM}
     */
    public boolean isAsked(Image image)
    {
        return image != null && Math.max(image.getWidth(null), image.getHeight(null)) > MEDIUM;
    }

    /**
     * @return the image at the size the user chose (the image itself at its own size, or without question when it isn't large),
     *         null if the user cancelled
     */
    public Image choose(Image anyImage)
    {
        if (anyImage == null)
        {
            return null;
        }
        // Loaded, so that its size is known (a toolkit image tells -1 until then)
        BufferedImage image = new SmoothImage(anyImage).getSource();
        if (!isAsked(image))
        {
            return image;
        }
        int width = image.getWidth();
        int height = image.getHeight();
        List<JRadioButton> buttons = new ArrayList<JRadioButton>();
        List<Dimension> sizes = new ArrayList<Dimension>();
        ButtonGroup group = new ButtonGroup();
        JPanel choices = new JPanel(new GridLayout(0, 1, 0, 4));
        choices.setOpaque(false);
        String[] names = { this.iconText, this.smallText, this.mediumText, this.largeText };
        int[] sides = { ICON, SMALL, MEDIUM, LARGE };
        JRadioButton mediumButton = null;
        for (int i = 0; i < sides.length; i++)
        {
            if (sides[i] < Math.max(width, height))
            {
                Dimension size = getSize(width, height, sides[i]);
                sizes.add(size);
                JRadioButton button = new JRadioButton(MessageFormat.format(this.choiceText, names[i], size.width, size.height));
                buttons.add(button);
                if (sides[i] == MEDIUM)
                {
                    mediumButton = button;
                }
            }
        }
        sizes.add(new Dimension(width, height));
        buttons.add(new JRadioButton(MessageFormat.format(this.choiceText, this.originalText, width, height)));
        for (JRadioButton aButton : buttons)
        {
            aButton.setOpaque(false);
            group.add(aButton);
            choices.add(aButton);
        }
        // Medium first: a large image is seldom wanted at its own size in a diagram
        (mediumButton != null ? mediumButton : buttons.get(0)).setSelected(true);
        JLabel question = new JLabel(MessageFormat.format(this.questionText, width, height));
        question.setFont(question.getFont().deriveFont(Font.PLAIN));
        JPanel content = new JPanel();
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.setOpaque(false);
        question.setAlignmentX(0);
        choices.setAlignmentX(0);
        choices.setBorder(BorderFactory.createEmptyBorder(10, 0, 0, 0));
        content.add(question);
        content.add(choices);
        JOptionPane optionPane = new JOptionPane(content, JOptionPane.QUESTION_MESSAGE, JOptionPane.OK_CANCEL_OPTION);
        this.dialogFactory.showDialog(optionPane, this.titleText, true);
        Object value = optionPane.getValue();
        if (!(value instanceof Integer) || ((Integer) value).intValue() != JOptionPane.OK_OPTION)
        {
            return null;
        }
        for (int i = 0; i < buttons.size(); i++)
        {
            if (buttons.get(i).isSelected())
            {
                return resize(image, sizes.get(i));
            }
        }
        return image;
    }

    /**
     * @return the image at this size, made smoothly; the image itself at its own size
     */
    public Image resize(Image image, Dimension size)
    {
        if (size.width == image.getWidth(null) && size.height == image.getHeight(null))
        {
            return image;
        }
        return new SmoothImage(image).createScaledCopy(size.width, size.height);
    }

    /**
     * @return the size of an image of this size once its largest side is brought to this one, keeping its ratio
     */
    public Dimension getSize(int width, int height, int largestSide)
    {
        double scale = (double) largestSide / Math.max(width, height);
        return new Dimension(Math.max(1, (int) Math.round(width * scale)), Math.max(1, (int) Math.round(height * scale)));
    }

    @InjectedBean
    private DialogFactory dialogFactory;

    @ResourceBundleBean(key = "image.size.title")
    private String titleText;

    @ResourceBundleBean(key = "image.size.question")
    private String questionText;

    @ResourceBundleBean(key = "image.size.choice")
    private String choiceText;

    @ResourceBundleBean(key = "image.size.icon")
    private String iconText;

    @ResourceBundleBean(key = "image.size.small")
    private String smallText;

    @ResourceBundleBean(key = "image.size.medium")
    private String mediumText;

    @ResourceBundleBean(key = "image.size.large")
    private String largeText;

    @ResourceBundleBean(key = "image.size.original")
    private String originalText;
}
