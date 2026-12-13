package com.horstmann.violet.framework.file.persistence;

import java.awt.Dimension;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.regex.Pattern;

import javax.imageio.ImageIO;


import com.horstmann.violet.framework.file.export.FileExportService;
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
            return new PreparedFile(graphOutputStream, null, null, null);
        }
        Dimension imageSize = FileExportService.getImageSize(graph);
        double scale = getImageScale(imageSize);
        return new PreparedFile(graphOutputStream, FileExportService.getImage(graph, scale), FileExportService.getDarkImage(graph, scale),
                imageSize);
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

        private Dimension imageSize;

        private double scale;

        private BufferedImage image;

        private BufferedImage darkImage;

        private BufferedImage buffer;

        /** First line of the next band, the dark image's lines following the light one's */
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
                if (this.image == null)
                {
                    if (!isWithImages)
                    {
                        this.preparedFile = prepare(this.graph);
                        return true;
                    }
                    this.imageSize = FileExportService.getImageSize(this.graph);
                    this.scale = getImageScale(this.imageSize);
                    this.image = FileExportService.createEmptyImage(this.graph, this.scale);
                    this.darkImage = FileExportService.createEmptyImage(this.graph, this.scale);
                    this.buffer = new BufferedImage(this.image.getWidth(), FileExportService.getBandBufferHeight(BAND_HEIGHT),
                            this.image.getType());
                }
                int height = this.image.getHeight();
                do
                {
                    if (this.nextLine >= 2 * height)
                    {
                        ByteArrayOutputStream graphOutputStream = new ByteArrayOutputStream();
                        graphPersistenceService.write(this.graph, graphOutputStream);
                        this.preparedFile = new PreparedFile(graphOutputStream, this.image, this.darkImage, this.imageSize);
                        this.buffer = null;
                        return true;
                    }
                    boolean isDark = this.nextLine >= height;
                    int top = this.nextLine - (isDark ? height : 0);
                    int bottom = Math.min(height, top + BAND_HEIGHT);
                    FileExportService.renderBand(this.graph, isDark ? this.darkImage : this.image, this.buffer, isDark, this.scale, top,
                            bottom);
                    this.nextLine += bottom - top;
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

        private final BufferedImage image;

        private final BufferedImage darkImage;

        private final Dimension imageSize;

        private PreparedFile(ByteArrayOutputStream graphOutputStream, BufferedImage image, BufferedImage darkImage, Dimension imageSize)
        {
            this.graphOutputStream = graphOutputStream;
            this.image = image;
            this.darkImage = darkImage;
            this.imageSize = imageSize;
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
                if (this.image != null)
                {
                    template = template.replace(TEMPLATE_IMAGE_KEY, getInlineImage(this.image));
                    template = template.replace(TEMPLATE_DARK_IMAGE_KEY, getInlineImage(this.darkImage));
                    template = template.replace(TEMPLATE_IMAGE_WIDTH_KEY, String.valueOf(this.imageSize.width));
                    template = template.replace(TEMPLATE_IMAGE_HEIGHT_KEY, String.valueOf(this.imageSize.height));
                }
                else
                {
                    // Files only Violet reads back (web browser storage): no image, nor their size, which measures the whole
                    // diagram
                    template = template.replace(TEMPLATE_IMAGE_KEY, "").replace(TEMPLATE_DARK_IMAGE_KEY, "")
                            .replace(TEMPLATE_IMAGE_WIDTH_KEY, "").replace(TEMPLATE_IMAGE_HEIGHT_KEY, "");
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
