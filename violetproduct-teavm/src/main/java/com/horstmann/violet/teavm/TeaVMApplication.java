package com.horstmann.violet.teavm;

import org.teavm.jso.dom.html.HTMLDocument;
import org.teavm.jso.dom.html.HTMLElement;
import org.teavm.jso.dom.html.HTMLCanvasElement;
import org.teavm.jso.browser.Window;
import org.teavm.jso.canvas.CanvasRenderingContext2D;

import com.horstmann.violet.framework.graphics.Color;
import com.horstmann.violet.framework.graphics.Ellipse;
import com.horstmann.violet.framework.graphics.Graphics2D;
import com.horstmann.violet.framework.graphics.RoundRectangle;
import com.horstmann.violet.framework.graphics.Stroke;
import com.horstmann.violet.framework.platform.IHostPlatformService;
import com.horstmann.violet.platform.teavm.TeaVMHostPlatformService;
import com.horstmann.violet.platform.teavm.graphics.CanvasGraphics2D;

/** TeaVM browser entry point. */
public final class TeaVMApplication
{
    private TeaVMApplication() {}

    public static void main(String[] args)
    {
        IHostPlatformService hostPlatformService = new TeaVMHostPlatformService();
        HTMLDocument document = Window.current().getDocument();
        HTMLElement root = document.createElement("main");
        root.setAttribute("class", "violet-teavm-shell");
        root.setInnerHTML("<header><strong>Violet UML Editor</strong><span>" + hostPlatformService.getType() + "</span></header>"
                + "<section><canvas id='violet-canvas' width='1200' height='760'></canvas></section>");
        document.getBody().appendChild(root);

        HTMLElement canvasElement = document.getElementById("violet-canvas");
        if (canvasElement instanceof HTMLCanvasElement canvas)
        {
            drawPreview(canvas);
        }
    }

    private static void drawPreview(HTMLCanvasElement canvas)
    {
        CanvasRenderingContext2D context = (CanvasRenderingContext2D) canvas.getContext("2d");
        Graphics2D graphics = new CanvasGraphics2D(context);

        graphics.setColor(new Color(255, 255, 255));
        graphics.fill(new com.horstmann.violet.framework.graphics.Rectangle(0, 0, canvas.getWidth(), canvas.getHeight()));

        graphics.setStroke(new Stroke(2f));
        graphics.setColor(new Color(108, 78, 190));
        graphics.fill(new RoundRectangle(100, 100, 220, 120, 16, 16));
        graphics.setColor(Color.WHITE);
        graphics.drawString("Violet UML Editor", 135, 165);

        graphics.setColor(new Color(108, 78, 190));
        graphics.fill(new Ellipse(440, 120, 100, 100));
        graphics.setColor(new Color(60, 60, 60));
        graphics.drawString("TeaVM", 465, 175);

        graphics.setStroke(new Stroke(3f));
        graphics.setColor(new Color(108, 78, 190));
        context.beginPath();
        context.moveTo(320, 160);
        context.lineTo(440, 170);
        context.stroke();
    }
}
