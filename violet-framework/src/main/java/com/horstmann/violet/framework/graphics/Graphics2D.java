package com.horstmann.violet.framework.graphics;

/**
 * Platform-independent drawing contract inspired by AWT Graphics2D.
 */
public interface Graphics2D
{

    void setColor(Color color);

    Color getColor();

    void setStroke(Stroke stroke);

    Stroke getStroke();

    void setFont(Font font);

    Font getFont();

    void draw(Shape shape);

    void fill(Shape shape);

    void drawString(String text, float x, float y);

    void drawImage(Image image, double x, double y, double width, double height);

    void setTransform(Transform transform);

    Transform getTransform();

    void translate(double tx, double ty);

    void scale(double sx, double sy);

    void rotate(double radians);

    void clip(Shape shape);

    Rectangle getClipBounds();

    Graphics2D create();

    void dispose();
}
