/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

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
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.Window;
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

import com.horstmann.violet.application.browser.BrowserInterfaceService;
import com.horstmann.violet.framework.file.chooser.IFileChooserService;
import com.horstmann.violet.framework.file.naming.ExtensionFilter;
import com.horstmann.violet.framework.file.persistence.IFileWriter;
import com.horstmann.violet.framework.injection.bean.ManiocFramework.BeanInjector;
import com.horstmann.violet.framework.injection.bean.ManiocFramework.InjectedBean;
import com.horstmann.violet.framework.swingextension.ToolShapes;
import com.horstmann.violet.framework.userpreferences.LaunchingPreferences;

/**
 * File &gt; Artificial intelligence: what an AI assistant can do with Violet, then the skill {@code violet} as a card,
 * to download (a download in the web version too): it teaches an assistant to write Violet files without any access to Violet,
 * and carries Violet's jar, which draws their pictures where Java is, so the assistant shows the diagram right in its
 * conversation, where the user asks for corrections. Wide and low on a desktop ({@link SkillBody}: two columns), one column on
 * a phone. No instruction specific to one assistant. Always a floating dialog, never a whole page, at most as large as its
 * owner.
 */
public class ArtificialIntelligenceDialog extends JDialog
{
    private static final int SIDE_MARGIN = 22;

    /** End of the name of the archive the website holds beside the web version */
    private static final String PUBLISHED_ARCHIVE_SUFFIX = "latest.zip";

    /** Room left around the dialog within its owner */
    private static final int OWNER_MARGIN = 24;

    private final ResourceBundle bundle;

    private final StatusPill skillState = new StatusPill();

    private final WrappedText skillMessage = new WrappedText("", Font.PLAIN, 12.5f, WrappedText.Tone.TEXT);

    private final AiSkill skill;

    private SkillResources skillResources;

    /**
     * @param skill of the running application
     */
    public ArtificialIntelligenceDialog(JFrame owner, AiSkill skill)
    {
        super(owner);
        this.skill = skill;
        BeanInjector.getInjector().inject(this);
        this.bundle = ResourceBundle.getBundle(ArtificialIntelligenceDialog.class.getName());
        setTitle(this.bundle.getString("dialog.title"));
        setModal(true);
        setResizable(false);
        setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);

        Body body = new Body();
        body.add(createHeader());
        ColumnPanel cardsArea = new ColumnPanel(0, new Insets(20, SIDE_MARGIN, 20, SIDE_MARGIN),
                SkillCard.NOMINAL_WIDTH + 2 * SIDE_MARGIN);
        cardsArea.add(createSkillCard());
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
        header.add(new WrappedText(this.skill.texts().getString("header.title"), Font.BOLD, 21f, WrappedText.Tone.TEXT));
        header.add(new WrappedText(this.skill.texts().getString("header.text"), Font.PLAIN, 13.5f, WrappedText.Tone.MUTED));
        return header;
    }

    private SkillCard createSkillCard()
    {
        SkillCard card = new SkillCard();

        ColumnPanel explanation = new ColumnPanel(0, new Insets(0, 0, 0, 0), 0);
        explanation.add(new WrappedText(this.skill.texts().getString("skill.text"), Font.PLAIN, 13f, WrappedText.Tone.TEXT));
        addPoints(explanation, "skill.point.", WrappedText.Mark.COMMON);

        ColumnPanel action = new ColumnPanel(0, new Insets(0, 0, 0, 0), 0);
        action.add(this.skillState);
        PillButton downloadButton = new PillButton(this.bundle.getString("skill.download"), PillButton.Kind.PRIMARY_COMMON);
        downloadButton.addActionListener(e -> downloadSkill());
        action.addWithGap(row(downloadButton), 12);
        action.addWithGap(new WrappedText(this.bundle.getString("skill.hint"), Font.PLAIN, 12f, WrappedText.Tone.MUTED), 8);
        this.skillMessage.setVisible(false);
        action.addWithGap(this.skillMessage, 8);

        card.add(new SkillBody(new SkillPicture(this.bundle, this.skill.sketch()), explanation, action));
        return card;
    }

    private void addPoints(ColumnPanel column, String prefix, WrappedText.Mark mark)
    {
        for (int i = 1; this.skill.texts().containsKey(prefix + i); i++)
        {
            column.addWithGap(new WrappedText(this.skill.texts().getString(prefix + i), Font.PLAIN, 13f, WrappedText.Tone.TEXT, mark),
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

    private void refreshSkill()
    {
        if (this.launchingPreferences.isBrowserMode())
        {
            // The files of the skill are on the website, already in an archive
            this.skillState.setState(StatusPill.State.ON, this.skill.name());
            return;
        }
        try
        {
            this.skillState.setState(StatusPill.State.ON, MessageFormat.format(this.bundle.getString("skill.state"),
                    this.skill.name(), getSkillResources().getSkillFileCount()));
        }
        catch (RuntimeException e)
        {
            this.skillState.setState(StatusPill.State.MISSING,
                    MessageFormat.format(this.bundle.getString("skill.state.missing"), this.skill.name()));
        }
    }

    private void downloadSkill()
    {
        this.skillMessage.setVisible(false);
        try
        {
            ExtensionFilter filter = new ExtensionFilter(this.bundle.getString("skill.filter"), ".zip");
            IFileWriter writer = this.fileChooserService.chooseAndGetFileWriter(getSkillResources().getArchiveName(), filter);
            if (writer == null)
            {
                // Cancelled
                relayout();
                return;
            }
            if (this.launchingPreferences.isBrowserMode())
            {
                // Published with the web version, made by the desktop one
                byte[] archive = BrowserInterfaceService.readPublishedFile(this.skill.archivePrefix() + PUBLISHED_ARCHIVE_SUFFIX);
                try (OutputStream out = writer.getOutputStream())
                {
                    out.write(archive);
                }
                showMessage(this.skillMessage, this.bundle.getString("skill.downloaded"), false);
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
            this.skillResources = new SkillResources(this.skill);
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
            super(0, new Insets(0, 0, 0, 0), SkillCard.NOMINAL_WIDTH + 2 * SIDE_MARGIN);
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

    @InjectedBean
    private LaunchingPreferences launchingPreferences;

    @InjectedBean
    private IFileChooserService fileChooserService;
}
