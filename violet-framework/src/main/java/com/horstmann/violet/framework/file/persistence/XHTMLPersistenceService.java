/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.framework.file.persistence;

import java.awt.Dimension;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.regex.Pattern;

import javax.imageio.ImageIO;


import com.horstmann.violet.framework.file.export.FileExportService;
import com.horstmann.violet.framework.file.export.IFileViews;
import com.horstmann.violet.framework.file.export.IFileViews.FileView;
import com.horstmann.violet.framework.injection.bean.ManiocFramework.InjectedBean;
import com.horstmann.violet.framework.injection.bean.ManiocFramework.ManagedBean;
import com.horstmann.violet.framework.util.VersionChecker;
import com.horstmann.violet.product.diagram.abstracts.GeometryCache;
import com.horstmann.violet.product.diagram.abstracts.IGraph;

@ManagedBean
public class XHTMLPersistenceService implements IFilePersistenceService
{

    private static final String TEMPLATE_FILE = "XHTMLFileTemplate.violet.html";

    private static final String IMAGE_TYPE = "png";

    private static final String HTML_INLINE_IMAGE_PREFIX = "data:image/png;base64,";

    private static final String TEMPLATE_VERSION_KEY = "${version}";
    
    private static final String TEMPLATE_IMAGE_KEY = "${image}";

    /** Image shown when the page is in dark mode (its theme switch or the system's) */
    private static final String TEMPLATE_DARK_IMAGE_KEY = "${imageDark}";

    /** Size the page gives to the images, in CSS pixels = graph units, whatever their number of pixels */
    private static final String TEMPLATE_IMAGE_WIDTH_KEY = "${imageWidth}";

    private static final String TEMPLATE_IMAGE_HEIGHT_KEY = "${imageHeight}";

    /** The drawings of a graph having several ({@link IFileViews}), as JSON; empty for any other */
    private static final String TEMPLATE_VIEWS_KEY = "${views}";

    private static final String TEMPLATE_XMLCONTENT_KEY = "${content}";

    /**
     * Image pixels per graph unit: sharp on high density screens and up to a 200 % zoom of the page, and the browser shrinks a
     * larger image better than it enlarges a smaller one
     */
    private static final double IMAGE_SCALE = 2;

    /**
     * Above this number of pixels per image, the scale goes down (not below 1): beyond, the PNG takes long to write at each save,
     * makes the file heavy and some browsers (phones) refuse to decode it
     */
    private static final double MAX_IMAGE_PIXELS = 16_000_000;

    /** Largest width or height of an image that browsers decode everywhere */
    private static final int MAX_IMAGE_SIDE = 16_000;

    private IFilePersistenceService graphPersistenceService = new XMLPersistenceService();

    @InjectedBean
    private VersionChecker versionChecker;

    /** False for the files only Violet reads back (browser storage): rendering the images would cost time and space for nothing */
    private final boolean isWithImages;

    /**
     * Writes the light and dark images of the diagram, for files people open in a web browser
     */
    public XHTMLPersistenceService()
    {
        this(true);
    }

    /**
     * @param isWithImages false to leave the images out, for files only Violet reads back (the page then shows no diagram)
     */
    public XHTMLPersistenceService(boolean isWithImages)
    {
        this.isWithImages = isWithImages;
    }

    @Override
    public void write(IGraph graph, OutputStream out)
    {
        prepare(graph).writeTo(out);
    }

    /**
     * @return true if the files written hold the images of the diagram, whose encoding takes time
     */
    public boolean isWithImages()
    {
        return this.isWithImages;
    }

    /**
     * Does on the calling thread all that reads the graph (its XML, the drawing of its images); the file content is then written
     * by {@link PreparedFile#writeTo(OutputStream)} on any thread, while the graph may change: encoding the images in PNG was most
     * of an auto-save, on the event thread (class diagram of 150 classes: 0.4 s, the application frozen 2 s after each change)
     *
     * @param graph the diagram
     * @return the content to write
     */
    public PreparedFile prepare(IGraph graph)
    {
        ByteArrayOutputStream graphOutputStream = new ByteArrayOutputStream();
        graphPersistenceService.write(graph, graphOutputStream);
        if (!this.isWithImages)
        {
            return new PreparedFile(graphOutputStream, null, null);
        }
        List<FileView> views = getViews(graph);
        List<Picture> pictures = createPictures(graph, views);
        for (Picture aPicture : pictures)
        {
            aPicture.image = aPicture.isDark ? FileExportService.getDarkImage(aPicture.graph, aPicture.scale)
                    : FileExportService.getImage(aPicture.graph, aPicture.scale);
            if (!views.isEmpty())
            {
                aPicture.encode(); // one large image at a time in memory
            }
        }
        return new PreparedFile(graphOutputStream, pictures, views);
    }

    /**
     * @return the drawings the page shows under tabs, none for a graph with a single drawing
     */
    private List<FileView> getViews(IGraph graph)
    {
        List<FileView> views = graph instanceof IFileViews ? ((IFileViews) graph).getFileViews() : List.of();
        // The first picture is the one of a page read without its script
        return views.stream().anyMatch(aView -> aView.model() == null) ? views : List.of();
    }

    /**
     * @return the pictures to draw: the light and the dark one of the graph, or one for each of its flat drawings (their dark side is
     *         made by the page: twice as many pictures would make the file heavy)
     */
    private List<Picture> createPictures(IGraph graph, List<FileView> views)
    {
        List<Picture> pictures = new ArrayList<Picture>();
        if (views.isEmpty())
        {
            pictures.add(new Picture(graph, false));
            pictures.add(new Picture(graph, true));
        }
        for (FileView aView : views)
        {
            if (aView.model() == null)
            {
                pictures.add(new Picture(aView.graph(), false));
            }
        }
        return pictures;
    }

    /**
     * A picture of the page
     */
    private final class Picture
    {
        Picture(IGraph graph, boolean isDark)
        {
            this.graph = graph;
            this.isDark = isDark;
            this.size = FileExportService.getImageSize(graph);
            this.scale = getImageScale(this.size);
            this.origin = graph.getClipBounds();
        }

        /**
         * Turns the pixels into the text the page holds, and forgets them
         */
        synchronized String encode()
        {
            if (this.encoded == null)
            {
                try
                {
                    this.encoded = getInlineImage(this.image);
                }
                catch (IOException e)
                {
                    throw new UncheckedIOException(e);
                }
                this.image = null;
            }
            return this.encoded;
        }

        final IGraph graph;

        final boolean isDark;

        final double scale;

        /** On the page, in graph units */
        final Dimension size;

        final Rectangle2D origin;

        BufferedImage image;

        private String encoded;
    }

    /**
     * Prepares the content of a file as {@link #prepare(IGraph)} does, but draws its images band by band, each call of
     * {@link StepwisePreparation#step(long)} drawing for about the given time: the event thread then handles the user's actions
     * between the steps, instead of being frozen while a large diagram is drawn twice (light and dark) at twice its size. The graph
     * must not change between the first step and the last (the caller gives up and starts again if it does).
     *
     * @param graph the diagram
     * @return the preparation, whose steps are to be called on the event thread
     */
    public StepwisePreparation prepareInSteps(IGraph graph)
    {
        return new StepwisePreparation(graph);
    }

    /**
     * See {@link #prepareInSteps(IGraph)}
     */
    public final class StepwisePreparation
    {
        private final IGraph graph;

        /** The geometry of the graph, computed once for all the bands */
        private final GeometryCache.Snapshot snapshot = GeometryCache.newSnapshot();

        private List<FileView> views;

        private List<Picture> pictures;

        /** The one being drawn */
        private int rank;

        private BufferedImage buffer;

        /** First line of the next band of this picture */
        private int nextLine;

        private PreparedFile preparedFile;

        private StepwisePreparation(IGraph graph)
        {
            this.graph = graph;
        }

        /**
         * Draws the next bands, for about this time (at least one band), then, at the last step, writes the XML of the graph
         *
         * @param budgetNanos the time to take
         * @return true once the file is prepared, see {@link #getPreparedFile()}
         */
        public boolean step(long budgetNanos)
        {
            if (this.preparedFile != null)
            {
                return true;
            }
            long start = System.nanoTime();
            GeometryCache.begin(this.snapshot);
            try
            {
                if (this.pictures == null)
                {
                    if (!isWithImages)
                    {
                        this.preparedFile = prepare(this.graph);
                        return true;
                    }
                    this.views = getViews(this.graph);
                    this.pictures = createPictures(this.graph, this.views);
                }
                do
                {
                    if (this.rank >= this.pictures.size())
                    {
                        ByteArrayOutputStream graphOutputStream = new ByteArrayOutputStream();
                        graphPersistenceService.write(this.graph, graphOutputStream);
                        this.preparedFile = new PreparedFile(graphOutputStream, this.pictures, this.views);
                        this.buffer = null;
                        return true;
                    }
                    Picture picture = this.pictures.get(this.rank);
                    if (picture.image == null)
                    {
                        picture.image = FileExportService.createEmptyImage(picture.graph, picture.scale);
                        this.buffer = this.buffer != null && this.buffer.getWidth() == picture.image.getWidth() ? this.buffer
                                : new BufferedImage(picture.image.getWidth(), FileExportService.getBandBufferHeight(BAND_HEIGHT),
                                        picture.image.getType());
                    }
                    int bottom = Math.min(picture.image.getHeight(), this.nextLine + BAND_HEIGHT);
                    FileExportService.renderBand(picture.graph, picture.image, this.buffer, picture.isDark, picture.scale, this.nextLine,
                            bottom);
                    this.nextLine = bottom;
                    if (bottom >= picture.image.getHeight())
                    {
                        this.rank++;
                        this.nextLine = 0;
                        if (!this.views.isEmpty())
                        {
                            // Many pictures: each one is encoded, beside the event thread, while the next ones are drawn
                            CompletableFuture.runAsync(picture::encode);
                        }
                    }
                }
                while (System.nanoTime() - start < budgetNanos);
                return false;
            }
            finally
            {
                GeometryCache.end();
            }
        }

        /**
         * @return the content to write once {@link #step(long)} returned true, else null
         */
        public PreparedFile getPreparedFile()
        {
            return this.preparedFile;
        }
    }

    /** Lines of an image drawn at once by a {@link StepwisePreparation} */
    private static final int BAND_HEIGHT = 192;

    /**
     * The content of a file, the graph already read: see {@link #prepare(IGraph)}
     */
    public final class PreparedFile
    {
        private final ByteArrayOutputStream graphOutputStream;

        /** Null for a file without images */
        private final List<Picture> pictures;

        private final List<FileView> views;

        private PreparedFile(ByteArrayOutputStream graphOutputStream, List<Picture> pictures, List<FileView> views)
        {
            this.graphOutputStream = graphOutputStream;
            this.pictures = pictures;
            this.views = views;
        }

        /**
         * @return the drawings of the page, as JSON: the first picture is already in the page
         */
        private String getViewsText()
        {
            StringBuilder out = new StringBuilder();
            int rank = 0;
            for (FileView aView : this.views)
            {
                out.append(out.length() == 0 ? "[" : ",\n").append("{\"name\":").append(quote(aView.name())).append(",\"group\":")
                        .append(quote(aView.group())).append(",\"aligned\":").append(aView.isAligned());
                if (aView.model() != null)
                {
                    out.append(",\"model\":").append(aView.model()).append('}');
                    continue;
                }
                Picture picture = this.pictures.get(rank);
                out.append(",\"x\":").append(Math.round(picture.origin.getX())).append(",\"y\":").append(Math.round(picture.origin.getY()))
                        .append(",\"width\":").append(picture.size.width).append(",\"height\":").append(picture.size.height)
                        .append(",\"image\":").append(rank == 0 ? "null" : quote(picture.encode())).append('}');
                rank++;
            }
            return out.length() == 0 ? "" : out.append(']').toString();
        }

        /**
         * @return a text in JSON, which can't close the script holding it
         */
        private String quote(String text)
        {
            StringBuilder out = new StringBuilder("\"");
            for (char c : text.toCharArray())
            {
                if (c == '"' || c == '\\' || c == '<' || c < ' ' || c > '~')
                {
                    out.append(String.format("\\u%04x", (int) c));
                }
                else
                {
                    out.append(c);
                }
            }
            return out.append('"').toString();
        }

        /**
         * Writes the file, on any thread: the graph is no longer read
         *
         * @param out where to write it
         */
        public void writeTo(OutputStream out)
        {
            try
            {
                String template;
                try (InputStream templateAsStream = XHTMLPersistenceService.class.getResourceAsStream(TEMPLATE_FILE))
                {
                    template = getInputStreamContent(templateAsStream);
                }
                template = template.replace(TEMPLATE_VERSION_KEY, versionChecker.getAppVersionNumber());
                if (this.pictures != null)
                {
                    Picture picture = this.pictures.get(0);
                    template = template.replace(TEMPLATE_IMAGE_KEY, picture.encode());
                    template = template.replace(TEMPLATE_DARK_IMAGE_KEY, this.views.isEmpty() ? this.pictures.get(1).encode() : "");
                    template = template.replace(TEMPLATE_IMAGE_WIDTH_KEY, String.valueOf(picture.size.width));
                    template = template.replace(TEMPLATE_IMAGE_HEIGHT_KEY, String.valueOf(picture.size.height));
                    template = template.replace(TEMPLATE_VIEWS_KEY, getViewsText());
                }
                else
                {
                    // Files only Violet reads back (web browser storage): no image, nor their size, which measures the whole
                    // diagram
                    template = template.replace(TEMPLATE_IMAGE_KEY, "").replace(TEMPLATE_DARK_IMAGE_KEY, "")
                            .replace(TEMPLATE_IMAGE_WIDTH_KEY, "").replace(TEMPLATE_IMAGE_HEIGHT_KEY, "").replace(TEMPLATE_VIEWS_KEY, "");
                }
                // The content last, so that a text of the diagram looking like a key is kept as typed; written around the
                // template rather than replaced in it, which made one more copy of the whole file in memory
                OutputStreamWriter writer = new OutputStreamWriter(out, StandardCharsets.UTF_8);
                int contentIndex = template.indexOf(TEMPLATE_XMLCONTENT_KEY);
                if (contentIndex < 0)
                {
                    writer.write(template);
                }
                else
                {
                    writer.write(template, 0, contentIndex);
                    writer.flush();
                    // The XML is already UTF-8: its bytes go out as they are
                    this.graphOutputStream.writeTo(out);
                    int afterContent = contentIndex + TEMPLATE_XMLCONTENT_KEY.length();
                    String rest = template.substring(afterContent);
                    if (rest.contains(TEMPLATE_XMLCONTENT_KEY))
                    {
                        rest = rest.replace(TEMPLATE_XMLCONTENT_KEY, this.graphOutputStream.toString(StandardCharsets.UTF_8));
                    }
                    writer.write(rest);
                }
                writer.close();
            }
            catch (IOException e)
            {
                throw new RuntimeException(e);
            }
        }
    }

    @Override
    public IGraph read(InputStream in) throws IOException
    {
        byte[] htmlContent;
        try (InputStream input = in)
        {
            htmlContent = input.readAllBytes();
        }
        String xmlContent = extractXmlContent(htmlContent);
        InputStream xmlContentStream = new ByteArrayInputStream(xmlContent.getBytes(StandardCharsets.UTF_8));
        IGraph graph = this.graphPersistenceService.read(xmlContentStream);
        xmlContentStream.close();
        return graph;
    }

    /**
     * @param imageSize size of the diagram's image at scale 1
     * @return the number of image pixels per graph unit, {@link #IMAGE_SCALE} unless the image would get too large
     */
    private double getImageScale(Dimension imageSize)
    {
        double scale = IMAGE_SCALE;
        scale = Math.min(scale, Math.sqrt(MAX_IMAGE_PIXELS / ((double) imageSize.width * imageSize.height)));
        scale = Math.min(scale, (double) MAX_IMAGE_SIDE / Math.max(imageSize.width, imageSize.height));
        return Math.max(1, scale);
    }

    /**
     * @param image
     * @return the image as a PNG data URI, to put in an img src attribute, in base64 without line breaks: browsers
     *         skip them, but stricter readers (an assistant's preview of the file) refuse the image
     * @throws IOException
     */
    private String getInlineImage(BufferedImage image) throws IOException
    {
        ByteArrayOutputStream imageOutputStream = new ByteArrayOutputStream();
        try (OutputStream base64ImageOutputStream = Base64.getEncoder().wrap(imageOutputStream))
        {
            ImageIO.write(image, IMAGE_TYPE, base64ImageOutputStream);
        }
        return HTML_INLINE_IMAGE_PREFIX + imageOutputStream.toString(StandardCharsets.UTF_8);
    }

    /** The tag of the block holding the diagram: {@code <script type="text/xml" id="content">} */
    private static final Pattern CONTENT_SCRIPT_TAG = Pattern.compile("<script[^>]+id=[\"']content[\"'][^>]*>",
            Pattern.CASE_INSENSITIVE);

    private static final String CDATA_START = "<![CDATA[";

    private static final String CDATA_END = "]]>";

    /**
     * @return the content of the CDATA section of the {@code <script id="content">} block, decoded alone. Found in the bytes,
     *         from the end of the page, where Violet writes it: the images of a downloaded file come first (megabytes of base64),
     *         which a regular expression over the whole page went through character by character, seconds at the start of the
     *         browser version. Searching bytes for these ASCII marks is safe in UTF-8, where no byte of another character is
     *         ASCII.
     */
    private static String extractXmlContent(byte[] html) throws IOException
    {
        int from = html.length - CDATA_START.length();
        while (true)
        {
            int start = lastIndexOf(html, CDATA_START, from);
            if (start < 0)
            {
                break;
            }
            int end = indexOf(html, CDATA_END, start + CDATA_START.length());
            if (end >= 0 && isContentScriptTagBefore(html, start) && isScriptEndAfter(html, end + CDATA_END.length()))
            {
                return new String(html, start + CDATA_START.length(), end - start - CDATA_START.length(), StandardCharsets.UTF_8)
                        .trim();
            }
            from = start - 1;
        }
        throw new IOException("Invalid XHTML file format: missing CDATA section in <SCRIPT id=\"content\">");
    }

    /**
     * @return true if only blanks lie between the {@code <script id="content">} tag and this position
     */
    private static boolean isContentScriptTagBefore(byte[] html, int position)
    {
        int tagEnd = position - 1;
        while (tagEnd >= 0 && isBlank(html[tagEnd]))
        {
            tagEnd--;
        }
        if (tagEnd < 0 || html[tagEnd] != '>')
        {
            return false;
        }
        int tagStart = tagEnd;
        while (tagStart >= 0 && html[tagStart] != '<')
        {
            tagStart--;
        }
        return tagStart >= 0 && CONTENT_SCRIPT_TAG
                .matcher(new String(html, tagStart, tagEnd + 1 - tagStart, StandardCharsets.ISO_8859_1)).matches();
    }

    /**
     * @return true if only blanks lie between this position and {@code </script>}
     */
    private static boolean isScriptEndAfter(byte[] html, int position)
    {
        int index = position;
        while (index < html.length && isBlank(html[index]))
        {
            index++;
        }
        String scriptEnd = "</script>";
        return index + scriptEnd.length() <= html.length
                && new String(html, index, scriptEnd.length(), StandardCharsets.ISO_8859_1).equalsIgnoreCase(scriptEnd);
    }

    private static boolean isBlank(byte b)
    {
        return b == ' ' || b == '\t' || b == '\n' || b == '\r' || b == '\f';
    }

    /**
     * @return where the last occurrence of this ASCII text starts at or before this index, or -1
     */
    private static int lastIndexOf(byte[] bytes, String text, int fromIndex)
    {
        for (int i = Math.min(fromIndex, bytes.length - text.length()); i >= 0; i--)
        {
            if (isAt(bytes, text, i))
            {
                return i;
            }
        }
        return -1;
    }

    /**
     * @return where the first occurrence of this ASCII text starts at or after this index, or -1
     */
    private static int indexOf(byte[] bytes, String text, int fromIndex)
    {
        for (int i = Math.max(0, fromIndex); i <= bytes.length - text.length(); i++)
        {
            if (isAt(bytes, text, i))
            {
                return i;
            }
        }
        return -1;
    }

    private static boolean isAt(byte[] bytes, String text, int index)
    {
        for (int j = 0; j < text.length(); j++)
        {
            if (bytes[index + j] != text.charAt(j))
            {
                return false;
            }
        }
        return true;
    }

    private String getInputStreamContent(InputStream in) throws IOException
    {
        // At once: byte by byte, a file of megabytes took long in the browser
        try (InputStream input = in)
        {
            return new String(input.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    

}
