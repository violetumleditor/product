package com.horstmann.violet.application.web;

import java.awt.Dimension;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Map;

import javax.imageio.ImageIO;

import com.horstmann.violet.framework.file.export.FileExportService;
import com.horstmann.violet.framework.file.persistence.XHTMLPersistenceService;
import com.horstmann.violet.framework.injection.bean.ManiocFramework.BeanFactory;
import com.horstmann.violet.framework.userpreferences.LaunchingPreferences;
import com.horstmann.violet.mcpserver.DiagramFiles;
import com.horstmann.violet.mcpserver.Json;
import com.horstmann.violet.product.diagram.abstracts.IGraph;

/**
 * Draws the images of a diagram, without any window, for the web page {@code render.html}: a diagram file saved without its
 * images (the browser storage keeps none) asks it for them. The page runs Violet's jar as a library under CheerpJ and calls
 * {@link #render(String)}.
 */
public class DiagramImageRenderer
{
    private static final String PNG_DATA_URI_PREFIX = "data:image/png;base64,";

    /** The one renderer of the page: it keeps the element names of the diagram types it has read */
    private static DiagramImageRenderer instance;

    private DiagramFiles diagramFiles;

    private XHTMLPersistenceService persistenceService;

    private Json json;

    /**
     * Entry point of the web page (static, as CheerpJ calls a class, not an object)
     *
     * @param text the XML content of a diagram or a whole {@code .violet.html} file
     * @return a JSON object: {@code width}, {@code height} (size of the diagram on the page, in graph units), {@code image} and
     *         {@code imageDark} (PNG data URIs, as a saved file holds them), or {@code error} with the reason
     */
    public static synchronized String render(String text)
    {
        if (instance == null)
        {
            instance = new DiagramImageRenderer();
        }
        return instance.renderAsJson(text);
    }

    /**
     * @see #render(String)
     */
    public String renderAsJson(String text)
    {
        Map<String, Object> result = new LinkedHashMap<String, Object>();
        try
        {
            IGraph graph = getDiagramFiles().read(text);
            Dimension size = FileExportService.getImageSize(graph);
            double scale = getPersistenceService().getImageScale(size);
            result.put("width", size.width);
            result.put("height", size.height);
            result.put("image", toDataUri(FileExportService.getImage(graph, scale)));
            result.put("imageDark", toDataUri(FileExportService.getDarkImage(graph, scale)));
        }
        catch (Exception | LinkageError e)
        {
            result.clear();
            String message = e.getMessage();
            result.put("error", message != null && !message.isBlank() ? message : e.getClass().getSimpleName());
        }
        return getJson().write(result);
    }

    private String toDataUri(BufferedImage image) throws IOException
    {
        ByteArrayOutputStream png = new ByteArrayOutputStream();
        ImageIO.write(image, "png", png);
        return PNG_DATA_URI_PREFIX + Base64.getEncoder().encodeToString(png.toByteArray());
    }

    private DiagramFiles getDiagramFiles()
    {
        if (this.diagramFiles == null)
        {
            // As the MCP server alone: the beans read while loading a diagram find the launching options
            if (!BeanFactory.getFactory().contains(LaunchingPreferences.class))
            {
                BeanFactory.getFactory().register(LaunchingPreferences.class, new LaunchingPreferences(new String[0]));
            }
            this.diagramFiles = new DiagramFiles();
        }
        return this.diagramFiles;
    }

    private XHTMLPersistenceService getPersistenceService()
    {
        if (this.persistenceService == null)
        {
            this.persistenceService = new XHTMLPersistenceService(true);
        }
        return this.persistenceService;
    }

    private Json getJson()
    {
        if (this.json == null)
        {
            this.json = new Json();
        }
        return this.json;
    }
}
