package com.horstmann.violet.application.home;

import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.RenderingHints;

import javax.swing.Icon;
import javax.swing.ImageIcon;

/**
 * A picture of Violet Home Editor (splash screen, about box): the house and the drawings of a building permit, in the look of the
 * pictures of Violet UML Editor. Each picture comes in two sizes, the one twice as large being drawn on the high density screens.
 */
class HomePicture implements Icon
{
    /** The splash screen, 400 x 265 */
    static final String SPLASH = "about-violet-home";

    /** The banner of the about box, 400 x 80 */
    static final String BANNER = "about-violet-home-banner";

    private final ImageIcon picture;

    private final Image largePicture;

    /**
     * @param name {@link #SPLASH} or {@link #BANNER}
     */
    HomePicture(String name)
    {
        this.picture = load(name + ".png");
        this.largePicture = load(name + "@2x.png").getImage();
    }

    private static ImageIcon load(String fileName)
    {
        return new ImageIcon(HomePicture.class.getResource(fileName));
    }

    @Override
    public int getIconWidth()
    {
        return this.picture.getIconWidth();
    }

    @Override
    public int getIconHeight()
    {
        return this.picture.getIconHeight();
    }

    @Override
    public void paintIcon(Component c, Graphics graphics, int x, int y)
    {
        Graphics2D g = (Graphics2D) graphics.create();
        boolean isLarge = g.getTransform().getScaleX() > 1;
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g.drawImage(isLarge ? this.largePicture : this.picture.getImage(), x, y, getIconWidth(), getIconHeight(), null);
        g.dispose();
    }
}
