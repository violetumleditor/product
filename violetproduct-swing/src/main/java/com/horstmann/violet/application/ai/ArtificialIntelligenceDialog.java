package com.horstmann.violet.application.ai;

import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GraphicsEnvironment;
import java.awt.Insets;
import java.awt.LayoutManager;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.Toolkit;
import java.awt.Window;
import java.awt.datatransfer.StringSelection;
import java.awt.event.KeyEvent;
import java.awt.geom.AffineTransform;
import java.awt.geom.Line2D;
import java.awt.geom.RoundRectangle2D;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.file.Path;
import java.text.MessageFormat;
import java.util.ResourceBundle;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JCheckBox;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JViewport;
import javax.swing.KeyStroke;
import javax.swing.Scrollable;
import javax.swing.WindowConstants;
import javax.swing.border.EmptyBorder;

import com.horstmann.violet.application.mcp.IMcpServerControl;
import com.horstmann.violet.framework.file.chooser.IFileChooserService;
import com.horstmann.violet.framework.file.naming.ExtensionFilter;
import com.horstmann.violet.framework.file.persistence.IFileWriter;
import com.horstmann.violet.framework.injection.bean.ManiocFramework.BeanInjector;
import com.horstmann.violet.framework.injection.bean.ManiocFramework.InjectedBean;
import com.horstmann.violet.framework.swingextension.ToolShapes;
import com.horstmann.violet.framework.userpreferences.UserPreferencesService;
import com.horstmann.violet.mcpserver.SkillResources;

/**
 * File &gt; Artificial intelligence: what an AI assistant can do with Violet, then the two ways, as two cards side by side
 * (one below the other when narrow). The skill {@code violet-diagram}, to download: it teaches an assistant to write Violet
 * files without any access to Violet. The MCP server of this window, which goes further: the assistant works with Violet
 * itself, sees the diagram Violet drew right in its conversation, gets the rules checked, opens the diagram here; its state,
 * start / stop, start with Violet, its address to copy. No instruction specific to one assistant. Where no server can run (the web version),
 * that card says so. Always a floating dialog, never a whole page, at most as large as its owner.
 */
public class ArtificialIntelligenceDialog extends JDialog
{
    private static final int CARD_GAP = 16;

    private static final int SIDE_MARGIN = 22;

    /** Room left around the dialog within its owner */
    private static final int OWNER_MARGIN = 24;

    private final ResourceBundle bundle;

    private final StatusPill serverState = new StatusPill();

    private PillButton startStopButton;

    private final JCheckBox autoStartCheckBox = new JCheckBox()
    {
        @Override
        public Dimension getPreferredSize()
        {
            // Some room more: its text may be painted with other metrics than it was measured with, and cut
            Dimension size = super.getPreferredSize();
            return new Dimension(size.width + 12, size.height);
        }

        @Override
        public Dimension getMaximumSize()
        {
            return getPreferredSize();
        }
    };

    private final WrappedText serverMessage = new WrappedText("", Font.PLAIN, 12.5f, WrappedText.Tone.TEXT);

    private final StatusPill skillState = new StatusPill();

    private final WrappedText skillMessage = new WrappedText("", Font.PLAIN, 12.5f, WrappedText.Tone.TEXT);

    private SkillResources skillResources;

    public ArtificialIntelligenceDialog(JFrame owner)
    {
        super(owner);
        BeanInjector.getInjector().inject(this);
        this.bundle = ResourceBundle.getBundle(ArtificialIntelligenceDialog.class.getName());
        setTitle(this.bundle.getString("dialog.title"));
        setModal(true);
        setResizable(false);
        setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);

        Body body = new Body();
        body.add(createHeader());
        ColumnPanel cardsArea = new ColumnPanel(0, new Insets(20, SIDE_MARGIN, 20, SIDE_MARGIN),
                2 * WayCard.NOMINAL_WIDTH + CARD_GAP + 2 * SIDE_MARGIN);
        cardsArea.add(new TwoCards(createSkillCard(), createServerCard()));
        body.add(cardsArea);
        JScrollPane scrollPane = new JScrollPane(body, JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scrollPane.setBorder(BorderFactory.createEmptyBorder());
        scrollPane.setOpaque(false);
        scrollPane.getViewport().setOpaque(false);
        scrollPane.getVerticalScrollBar().setUnitIncrement(16);

        JPanel content = new JPanel(new BorderLayout())
        {
            @Override
            protected void paintComponent(Graphics g)
            {
                g.setColor(AiPalette.current().background);
                g.fillRect(0, 0, getWidth(), getHeight());
            }
        };
        content.add(scrollPane, BorderLayout.CENTER);
        content.add(createFooter(), BorderLayout.SOUTH);
        setContentPane(content);
        getRootPane().registerKeyboardAction(e -> dispose(), KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0),
                JComponent.WHEN_IN_FOCUSED_WINDOW);

        refreshServer();
        refreshSkill();
        fitToOwner();
        setLocationRelativeTo(owner);
    }

    private JComponent createHeader()
    {
        ColumnPanel header = new ColumnPanel(6, new Insets(22, SIDE_MARGIN + 46 + 16, 20, SIDE_MARGIN), 0)
        {
            @Override
            protected void paintComponent(Graphics graphics)
            {
                AiPalette p = AiPalette.current();
                Graphics2D g2 = (Graphics2D) graphics.create();
                try
                {
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    g2.setPaint(new GradientPaint(0, 0, p.bandTop, 0, getHeight(), p.bandBottom));
                    g2.fillRect(0, 0, getWidth(), getHeight());
                    g2.setColor(p.separator);
                    g2.draw(new Line2D.Double(0, getHeight() - 0.5, getWidth(), getHeight() - 0.5));
                    // The icon of the menu item, white on the violet of the logo
                    double size = 46;
                    double x = SIDE_MARGIN;
                    double y = 22;
                    g2.setColor(p.brand);
                    g2.fill(new RoundRectangle2D.Double(x, y, size, size, 14, 14));
                    double scale = size * 0.62 / 24;
                    AffineTransform transform = new AffineTransform();
                    transform.translate(x + (size - 24 * scale) / 2, y + (size - 24 * scale) / 2);
                    transform.scale(scale, scale);
                    g2.setColor(Color.WHITE);
                    g2.fill(transform.createTransformedShape(ToolShapes.SPARKLES));
                }
                finally
                {
                    g2.dispose();
                }
            }
        };
        header.add(new WrappedText(this.bundle.getString("header.title"), Font.BOLD, 21f, WrappedText.Tone.TEXT));
        header.add(new WrappedText(this.bundle.getString("header.text"), Font.PLAIN, 13.5f, WrappedText.Tone.MUTED));
        return header;
    }

    private WayCard createSkillCard()
    {
        WayCard card = new WayCard("1", this.bundle.getString("skill.title"), this.bundle.getString("skill.badge"), false);
        card.addWithGap(new WaysPicture(WaysPicture.Way.SKILL, this.bundle), 14);
        card.addWithGap(new WrappedText(this.bundle.getString("skill.text"), Font.PLAIN, 13f, WrappedText.Tone.TEXT), 14);
        addPoints(card, "skill.point.", WrappedText.Mark.COMMON);
        card.pushDownFrom(card.getComponentCount());
        card.addWithGap(this.skillState, 18);
        PillButton downloadButton = new PillButton(this.bundle.getString("skill.download"), PillButton.Kind.PRIMARY_COMMON);
        downloadButton.addActionListener(e -> downloadSkill());
        card.add(row(downloadButton));
        card.addWithGap(new WrappedText(this.bundle.getString("skill.hint"), Font.PLAIN, 12f, WrappedText.Tone.MUTED), 8);
        this.skillMessage.setVisible(false);
        card.addWithGap(this.skillMessage, 8);
        return card;
    }

    private WayCard createServerCard()
    {
        WayCard card = new WayCard("2", this.bundle.getString("server.title"), this.bundle.getString("server.badge"), true);
        card.addWithGap(new WaysPicture(WaysPicture.Way.MCP, this.bundle), 14);
        card.addWithGap(new WrappedText(this.bundle.getString("server.text"), Font.PLAIN, 13f, WrappedText.Tone.TEXT), 14);
        addPoints(card, "server.point.", WrappedText.Mark.ACCENT);
        card.pushDownFrom(card.getComponentCount());
        card.addWithGap(this.serverState, 18);
        if (!this.mcpServerControl.isAvailable())
        {
            // Where no server can run (the web version), only why
            this.serverState.setState(StatusPill.State.OFF, this.bundle.getString("server.state.unavailable"));
            card.add(new WrappedText(this.bundle.getString("server.unavailable"), Font.PLAIN, 12.5f, WrappedText.Tone.MUTED));
            return card;
        }
        this.startStopButton = new PillButton(this.bundle.getString("server.start"), PillButton.Kind.PRIMARY);
        this.startStopButton.addActionListener(e -> setRunning(!this.mcpServerControl.isRunning()));
        this.autoStartCheckBox.setText(this.bundle.getString("server.auto_start"));
        this.autoStartCheckBox.setOpaque(false);
        this.autoStartCheckBox.setFont(AiPalette.font(Font.PLAIN, 13f));
        this.autoStartCheckBox.addActionListener(e -> {
            boolean isStarted = this.autoStartCheckBox.isSelected();
            this.userPreferencesService.setMcpServerStartedAtLaunch(isStarted);
            // Wanted at each launch: wanted now too
            if (isStarted && !this.mcpServerControl.isRunning())
            {
                setRunning(true);
            }
        });
        card.add(row(this.startStopButton, this.autoStartCheckBox));
        PillButton copyButton = new PillButton(this.bundle.getString("server.copy_address"), PillButton.Kind.LINK);
        copyButton.addActionListener(e -> copyAddress());
        card.addWithGap(row(copyButton), 4);
        card.addWithGap(new WrappedText(this.bundle.getString("server.hint"), Font.PLAIN, 12f, WrappedText.Tone.MUTED), 2);
        this.serverMessage.setVisible(false);
        card.addWithGap(this.serverMessage, 8);
        return card;
    }

    private void addPoints(WayCard card, String prefix, WrappedText.Mark mark)
    {
        for (int i = 1; this.bundle.containsKey(prefix + i); i++)
        {
            card.addWithGap(new WrappedText(this.bundle.getString(prefix + i), Font.PLAIN, 13f, WrappedText.Tone.TEXT, mark),
                    i == 1 ? 12 : 6);
        }
    }

    /**
     * @return these components side by side, on the left, at their preferred size
     */
    private JComponent row(JComponent... components)
    {
        JPanel row = new JPanel();
        row.setLayout(new BoxLayout(row, BoxLayout.X_AXIS));
        row.setOpaque(false);
        for (int i = 0; i < components.length; i++)
        {
            if (i > 0)
            {
                row.add(Box.createHorizontalStrut(14));
            }
            components[i].setAlignmentY(Component.CENTER_ALIGNMENT);
            row.add(components[i]);
        }
        row.add(Box.createHorizontalGlue());
        return row;
    }

    private JComponent createFooter()
    {
        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0))
        {
            @Override
            protected void paintComponent(Graphics graphics)
            {
                Graphics2D g2 = (Graphics2D) graphics.create();
                g2.setColor(AiPalette.current().separator);
                g2.setStroke(new BasicStroke(1f));
                g2.drawLine(0, 0, getWidth(), 0);
                g2.dispose();
            }
        };
        footer.setOpaque(false);
        footer.setBorder(new EmptyBorder(10, SIDE_MARGIN, 12, SIDE_MARGIN));
        PillButton closeButton = new PillButton(this.bundle.getString("button.close"), PillButton.Kind.SECONDARY);
        closeButton.addActionListener(e -> dispose());
        footer.add(closeButton);
        getRootPane().setDefaultButton(closeButton);
        return footer;
    }

    /**
     * Shows the state of the server, which may change elsewhere (started at launch)
     */
    private void refreshServer()
    {
        if (!this.mcpServerControl.isAvailable())
        {
            return;
        }
        boolean isRunning = this.mcpServerControl.isRunning();
        this.serverState.setState(isRunning ? StatusPill.State.ON : StatusPill.State.OFF, isRunning
                ? MessageFormat.format(this.bundle.getString("server.state.running"), this.mcpServerControl.getAddress())
                : this.bundle.getString("server.state.stopped"));
        this.startStopButton.setText(this.bundle.getString(isRunning ? "server.stop" : "server.start"));
        this.startStopButton.setKind(isRunning ? PillButton.Kind.SECONDARY : PillButton.Kind.PRIMARY);
        this.autoStartCheckBox.setSelected(this.userPreferencesService.isMcpServerStartedAtLaunch());
    }

    private void setRunning(boolean isRunning)
    {
        this.serverMessage.setVisible(false);
        if (!isRunning)
        {
            this.mcpServerControl.stop();
        }
        else
        {
            try
            {
                this.mcpServerControl.start();
            }
            catch (IOException e)
            {
                showMessage(this.serverMessage, MessageFormat.format(this.bundle.getString("server.start_failed"),
                        this.mcpServerControl.getAddress(), e.getMessage()), true);
            }
        }
        refreshServer();
        relayout();
    }

    private void copyAddress()
    {
        Toolkit.getDefaultToolkit().getSystemClipboard()
                .setContents(new StringSelection(this.mcpServerControl.getAddress()), null);
        showMessage(this.serverMessage, this.bundle.getString("server.copied"), false);
    }

    private void refreshSkill()
    {
        try
        {
            this.skillState.setState(StatusPill.State.ON, MessageFormat.format(this.bundle.getString("skill.state"),
                    SkillResources.SKILL_NAME, getSkillResources().getSkillFileCount()));
        }
        catch (RuntimeException e)
        {
            this.skillState.setState(StatusPill.State.MISSING,
                    MessageFormat.format(this.bundle.getString("skill.state.missing"), SkillResources.SKILL_NAME));
        }
    }

    private void downloadSkill()
    {
        this.skillMessage.setVisible(false);
        try
        {
            ExtensionFilter filter = new ExtensionFilter(this.bundle.getString("skill.filter"), ".zip");
            IFileWriter writer = this.fileChooserService.chooseAndGetFileWriter(SkillResources.SKILL_NAME + ".zip", filter);
            if (writer == null)
            {
                // Cancelled
                relayout();
                return;
            }
            // Violet's jar goes with the skill: where Java is, its script has Violet write the files with their pictures
            Path violetJar = new RunningJar().find();
            try (OutputStream out = writer.getOutputStream())
            {
                getSkillResources().writeArchive(out, violetJar);
            }
            showMessage(this.skillMessage,
                    this.bundle.getString(violetJar != null ? "skill.downloaded" : "skill.downloaded.without_jar"), false);
        }
        catch (IOException | RuntimeException e)
        {
            showMessage(this.skillMessage, MessageFormat.format(this.bundle.getString("skill.download_failed"), e.getMessage()),
                    true);
        }
    }

    private void showMessage(WrappedText message, String text, boolean isError)
    {
        message.setText(text, isError ? WrappedText.Tone.ERROR : WrappedText.Tone.SUCCESS);
        message.setVisible(true);
        relayout();
    }

    /**
     * Fits the dialog to what it shows now, where it is
     */
    private void relayout()
    {
        fitToOwner();
        getContentPane().revalidate();
        repaint();
    }

    /**
     * Gives the dialog its own size, but never more than its owner's (or the screen's) less a margin: it always floats, never
     * a whole page (user's choice); what doesn't hold scrolls, and the cards go one below the other when narrow
     */
    private void fitToOwner()
    {
        pack();
        Window owner = getOwner();
        Rectangle room = owner != null && owner.isShowing() ? owner.getBounds()
                : GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
        Dimension size = getSize();
        int width = Math.min(size.width, Math.max(320, room.width - 2 * OWNER_MARGIN));
        int height = Math.min(size.height, Math.max(320, room.height - 2 * OWNER_MARGIN));
        if (width != size.width || height != size.height)
        {
            setSize(width, height);
            validate();
        }
        // Kept within the room left, where it was
        if (isShowing())
        {
            int x = Math.max(room.x, Math.min(getX(), room.x + room.width - width));
            int y = Math.max(room.y, Math.min(getY(), room.y + room.height - height));
            setLocation(x, y);
        }
    }

    private SkillResources getSkillResources()
    {
        if (this.skillResources == null)
        {
            this.skillResources = new SkillResources();
        }
        return this.skillResources;
    }

    /**
     * Everything above the footer, scrolled when the dialog is a page too small for it, always as wide as the page
     */
    private static class Body extends ColumnPanel implements Scrollable
    {
        Body()
        {
            super(0, new Insets(0, 0, 0, 0), 2 * WayCard.NOMINAL_WIDTH + CARD_GAP + 2 * SIDE_MARGIN);
        }

        @Override
        public Dimension getPreferredSize()
        {
            Container parent = getParent();
            if (parent instanceof JViewport && parent.getWidth() > 0)
            {
                return new Dimension(parent.getWidth(), getHeightForWidth(parent.getWidth()));
            }
            return super.getPreferredSize();
        }

        @Override
        public Dimension getPreferredScrollableViewportSize()
        {
            return super.getPreferredSize();
        }

        @Override
        public int getScrollableUnitIncrement(Rectangle visibleRect, int orientation, int direction)
        {
            return 16;
        }

        @Override
        public int getScrollableBlockIncrement(Rectangle visibleRect, int orientation, int direction)
        {
            return Math.max(16, visibleRect.height - 32);
        }

        @Override
        public boolean getScrollableTracksViewportWidth()
        {
            return true;
        }

        @Override
        public boolean getScrollableTracksViewportHeight()
        {
            Container parent = getParent();
            return parent instanceof JViewport && parent.getHeight() > getPreferredSize().height;
        }
    }

    /**
     * The two cards side by side, as high as the higher one, or one below the other when there isn't room for both
     */
    private static class TwoCards extends JPanel implements HeightForWidth
    {
        private static final int MIN_CARD_WIDTH = 300;

        TwoCards(WayCard first, WayCard second)
        {
            setOpaque(false);
            setLayout(new TwoCardsLayout());
            add(first);
            add(second);
        }

        private boolean isSideBySide(int width)
        {
            return width >= 2 * MIN_CARD_WIDTH + CARD_GAP;
        }

        @Override
        public int getHeightForWidth(int width)
        {
            Component first = getComponent(0);
            Component second = getComponent(1);
            if (isSideBySide(width))
            {
                int cardWidth = (width - CARD_GAP) / 2;
                return Math.max(HeightForWidth.of(first, cardWidth), HeightForWidth.of(second, cardWidth));
            }
            return HeightForWidth.of(first, width) + CARD_GAP + HeightForWidth.of(second, width);
        }

        @Override
        public Dimension getPreferredSize()
        {
            int width = 2 * WayCard.NOMINAL_WIDTH + CARD_GAP;
            return new Dimension(width, getHeightForWidth(getWidth() > 0 ? getWidth() : width));
        }

        private class TwoCardsLayout implements LayoutManager
        {
            @Override
            public void addLayoutComponent(String name, Component component)
            {
                // Nothing to remember
            }

            @Override
            public void removeLayoutComponent(Component component)
            {
                // Nothing to forget
            }

            @Override
            public Dimension preferredLayoutSize(Container parent)
            {
                return getPreferredSize();
            }

            @Override
            public Dimension minimumLayoutSize(Container parent)
            {
                return new Dimension(0, 0);
            }

            @Override
            public void layoutContainer(Container parent)
            {
                Component first = getComponent(0);
                Component second = getComponent(1);
                int width = getWidth();
                if (isSideBySide(width))
                {
                    int cardWidth = (width - CARD_GAP) / 2;
                    int height = getHeightForWidth(width);
                    first.setBounds(0, 0, cardWidth, height);
                    second.setBounds(width - cardWidth, 0, cardWidth, height);
                }
                else
                {
                    int firstHeight = HeightForWidth.of(first, width);
                    first.setBounds(0, 0, width, firstHeight);
                    second.setBounds(0, firstHeight + CARD_GAP, width, HeightForWidth.of(second, width));
                }
            }
        }
    }

    @InjectedBean
    private IMcpServerControl mcpServerControl;

    @InjectedBean
    private UserPreferencesService userPreferencesService;

    @InjectedBean
    private IFileChooserService fileChooserService;
}
