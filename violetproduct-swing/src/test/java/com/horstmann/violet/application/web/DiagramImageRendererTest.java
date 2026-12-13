package com.horstmann.violet.application.web;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Map;

import javax.imageio.ImageIO;

import org.junit.jupiter.api.Test;

import com.horstmann.violet.mcpserver.Json;

/**
 * The images the web page render.html sends back to a diagram file saved without them
 */
class DiagramImageRendererTest
{
    @Test
    void shouldRenderTheLightAndDarkImagesOfAWholeFileAtTheScaleOfASavedFile() throws IOException
    {
        Map<?, ?> result = render(readSample("sample.class.violet.html"));
        assertTrue(!result.containsKey("error"), "Error: " + result.get("error"));
        long width = ((Number) result.get("width")).longValue();
        long height = ((Number) result.get("height")).longValue();
        assertTrue(width > 0 && height > 0);
        BufferedImage light = decode((String) result.get("image"));
        BufferedImage dark = decode((String) result.get("imageDark"));
        // Two pixels per graph unit, as in a saved file
        assertEquals(2 * width, light.getWidth());
        assertEquals(2 * height, light.getHeight());
        assertEquals(light.getWidth(), dark.getWidth());
        assertEquals(light.getHeight(), dark.getHeight());
    }

    @Test
    void shouldTellWhyATextIsNotADiagram()
    {
        Map<?, ?> result = render("this is not a diagram");
        assertNotNull(result.get("error"));
        assertTrue(!result.containsKey("image"));
    }

    private Map<?, ?> render(String text)
    {
        return (Map<?, ?>) new Json().parse(new DiagramImageRenderer().renderAsJson(text));
    }

    private BufferedImage decode(String dataUri) throws IOException
    {
        String prefix = "data:image/png;base64,";
        assertTrue(dataUri.startsWith(prefix));
        BufferedImage image = ImageIO.read(new ByteArrayInputStream(Base64.getDecoder().decode(dataUri.substring(prefix.length()))));
        assertNotNull(image);
        return image;
    }

    private String readSample(String name) throws IOException
    {
        try (InputStream in = getClass().getResourceAsStream("/" + name))
        {
            assertNotNull(in, name);
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }
}
