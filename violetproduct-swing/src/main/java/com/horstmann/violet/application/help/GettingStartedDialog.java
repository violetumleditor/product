package com.horstmann.violet.application.help;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.LayoutManager;
import java.awt.RenderingHints;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.awt.geom.Ellipse2D;
import java.awt.geom.RoundRectangle2D;
import java.util.ArrayList;
import java.util.List;
import java.util.ResourceBundle;

import javax.swing.AbstractAction;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JPanel;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.UIManager;
import javax.swing.WindowConstants;

import com.horstmann.violet.framework.dialog.FullPageDialogSupport;
import com.horstmann.violet.framework.injection.bean.ManiocFramework.BeanInjector;
import com.horstmann.violet.framework.injection.bean.ManiocFramework.InjectedBean;
import com.horstmann.violet.framework.userpreferences.UserPreferencesService;

/**
 * Getting started guide, shown at startup until "Don't show at startup" is checked, and from the Help menu. Like the intro of a
 * game: a welcome screen where the flower blooms, four steps mimed by a cursor (create a diagram, add elements, link them, name
 * and style them) with a progress bar, then a "You're ready!" screen with a medal, stars and confetti, closed by "Let's go!".
 * <p>
 * It is a page on a phone (see {@link FullPageDialogSupport}): the illustration takes the room left by the text and the
 * buttons, which go on two rows when narrow; a swipe or the arrow keys change the page.
 */
public class GettingStartedDialog extends JDialog
{

    /**
     * Shows the guide once the main window is shown, unless the user asked not to
     *
     * @param owner the main window
     * @param delay milliseconds to wait, so that a splash screen is gone
     */
    public static void showAtStartupIfWanted(JFrame owner, int delay)
    {
        UserPreferencesService preferences = getPreferences();
        if (preferences == null || !preferences.isGettingStartedShownAtStartup())
        {
            return;
        }
        Timer timer = new Timer(Math.max(0, delay), e -> {
            if (owner.isShowing())
            {
                new GettingStartedDialog(owner).setVisible(true);
            }
        });
        timer.setRepeats(false);
        timer.start();
    }

    /**
     * Shows the guide now (Help menu)
     */
    public static void showGuide(JFrame owner)
    {
        new GettingStartedDialog(owner).setVisible(true);
    }

    private static UserPreferencesService getPreferences()
    {
        GettingStartedDialog.PreferencesHolder holder = new GettingStartedDialog.PreferencesHolder();
        return holder.preferences;
    }

    private GettingStartedDialog(JFrame owner)
    {
        super(owner);
        BeanInjector.getInjector().inject(this);
        this.bundle = ResourceBundle.getBundle(GettingStartedDialog.class.getName());
        setTitle(this.bundle.getString("dialog.title"));
        setModal(true);
        setResizable(false);
        setDefaultCloseOperation(WindowConstants.DO_NOTHING_ON_CLOSE);
        addWindowListener(new WindowAdapter()
        {
            @Override
            public void windowClosing(WindowEvent e)
            {
                close();
            }

            @Override
            public void windowClosed(WindowEvent e)
            {
                GettingStartedDialog.this.timer.stop();
            }
        });
        this.scenes = new GettingStartedScenes(this.bundle, this::move);
        this.text = new PageText();
        this.progress = new ProgressBar();
        this.dontShowCheckBox = new JCheckBox(this.bundle.getString("checkbox.dontshow"));
        this.dontShowCheckBox.setOpaque(false);
        this.dontShowCheckBox.setFocusable(false);
        this.dontShowCheckBox.setSelected(this.preferences != null && !this.preferences.isGettingStartedShownAtStartup());
        this.skipButton = new PillButton(this.bundle.getString("button.skip"), PillButton.LINK);
        this.skipButton.addActionListener(e -> close());
        this.previousButton = new PillButton(this.bundle.getString("button.previous"), PillButton.SECONDARY);
        this.previousButton.addActionListener(e -> move(-1));
        this.nextButton = new PillButton(this.bundle.getString("button.next"), PillButton.PRIMARY);
        this.nextButton.addActionListener(e -> {
            if (this.page == PAGE_COUNT - 1)
            {
                close();
            }
            else
            {
                move(1);
            }
        });
        JPanel buttons = new JPanel(new RowLayout(8));
        buttons.setOpaque(false);
        buttons.add(this.skipButton);
        buttons.add(this.previousButton);
        buttons.add(this.nextButton);
        JPanel footer = new JPanel(new FooterLayout());
        footer.setOpaque(false);
        footer.add(this.dontShowCheckBox);
        footer.add(buttons);
        JPanel content = new ContentPanel();
        content.setLayout(new ContentLayout(this.scenes, this.text, this.progress, footer));
        content.add(this.scenes);
        content.add(this.text);
        content.add(this.progress);
        content.add(footer);
        setContentPane(content);
        installKeys(content);
        getRootPane().setDefaultButton(this.nextButton);
        this.timer = new Timer(FRAME_DELAY, e -> {
            this.scenes.repaint();
            this.text.repaint();
            this.progress.repaint();
            this.nextButton.repaint();
        });
        showPage(0, true);
        pack();
        if (!new FullPageDialogSupport(this, owner).install())
        {
            setLocationRelativeTo(owner);
        }
        this.timer.start();
        SwingUtilities.invokeLater(() -> this.nextButton.requestFocusInWindow());
    }

    private void installKeys(JComponent content)
    {
        bindKey(content, KeyStroke.getKeyStroke(KeyEvent.VK_RIGHT, 0), "next", () -> move(1));
        bindKey(content, KeyStroke.getKeyStroke(KeyEvent.VK_LEFT, 0), "previous", () -> move(-1));
        bindKey(content, KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), "close", this::close);
    }

    private void bindKey(JComponent component, KeyStroke key, String name, Runnable action)
    {
        component.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(key, name);
        component.getActionMap().put(name, new AbstractAction()
        {
            @Override
            public void actionPerformed(ActionEvent e)
            {
                action.run();
            }
        });
    }

    /**
     * @param delta +1 for the next page, -1 for the previous one; nothing beyond the first and the last
     */
    private void move(int delta)
    {
        int target = this.page + delta;
        if (target >= 0 && target < PAGE_COUNT)
        {
            showPage(target, delta > 0);
        }
    }

    private void showPage(int page, boolean isForward)
    {
        this.page = page;
        this.scenes.showPage(page, isForward);
        this.text.showPage(page);
        this.progress.showPage(page);
        boolean isLast = page == PAGE_COUNT - 1;
        this.nextButton.setText(this.bundle.getString(page == 0 ? "button.begin" : isLast ? "button.start" : "button.next"));
        this.nextButton.setCelebrating(isLast);
        this.previousButton.setVisible(page > 0);
        this.skipButton.setVisible(!isLast);
        Container parent = this.nextButton.getParent();
        if (parent != null)
        {
            parent.revalidate();
            parent.repaint();
        }
    }

    /**
     * Saves the choice of the check box and closes, whatever the way (button, Escape, window close)
     */
    private void close()
    {
        if (this.preferences != null)
        {
            this.preferences.setGettingStartedShownAtStartup(!this.dontShowCheckBox.isSelected());
        }
        this.timer.stop();
        dispose();
    }

    // ------------------------------------------------------------------ Content

    /**
     * Background of the dialog, in the theme's color
     */
    private static class ContentPanel extends JPanel
    {
        @Override
        protected void paintComponent(Graphics g)
        {
            g.setColor(GettingStartedPalette.current().background);
            g.fillRect(0, 0, getWidth(), getHeight());
        }
    }

    /**
     * Text, progress bar and buttons at their height, the illustration in the room left above them
     */
    private static class ContentLayout implements LayoutManager
    {
        ContentLayout(GettingStartedScenes scenes, PageText text, ProgressBar progress, JComponent footer)
        {
            this.scenes = scenes;
            this.text = text;
            this.progress = progress;
            this.footer = footer;
        }

        @Override
        public void addLayoutComponent(String name, Component comp)
        {
            // Components are given to the constructor
        }

        @Override
        public void removeLayoutComponent(Component comp)
        {
            // Components are given to the constructor
        }

        @Override
        public Dimension preferredLayoutSize(Container parent)
        {
            int width = PREFERRED_WIDTH;
            return new Dimension(width, GettingStartedScenes.STAGE_HEIGHT + getFixedHeight(width));
        }

        @Override
        public Dimension minimumLayoutSize(Container parent)
        {
            return new Dimension(280, getFixedHeight(280));
        }

        private int getFixedHeight(int width)
        {
            return this.text.getHeightForWidth(width) + this.progress.getPreferredSize().height
                    + getFooterHeight(width);
        }

        private int getFooterHeight(int width)
        {
            return ((FooterLayout) this.footer.getLayout()).getHeightForWidth(this.footer, width);
        }

        @Override
        public void layoutContainer(Container parent)
        {
            Insets insets = parent.getInsets();
            int width = parent.getWidth() - insets.left - insets.right;
            int height = parent.getHeight() - insets.top - insets.bottom;
            int footerHeight = getFooterHeight(width);
            int progressHeight = this.progress.getPreferredSize().height;
            int textHeight = this.text.getHeightForWidth(width);
            int scenesHeight = Math.max(0, height - footerHeight - progressHeight - textHeight);
            // Too small to tell anything: the text takes it
            if (scenesHeight < MIN_SCENES_HEIGHT)
            {
                textHeight += scenesHeight;
                scenesHeight = 0;
            }
            int y = insets.top;
            this.scenes.setBounds(insets.left, y, width, scenesHeight);
            this.scenes.setVisible(scenesHeight > 0);
            y += scenesHeight;
            this.text.setBounds(insets.left, y, width, textHeight);
            y += textHeight;
            this.progress.setBounds(insets.left, y, width, progressHeight);
            y += progressHeight;
            this.footer.setBounds(insets.left, y, width, Math.max(footerHeight, height - y + insets.top));
        }

        private final GettingStartedScenes scenes;
        private final PageText text;
        private final ProgressBar progress;
        private final JComponent footer;
    }

    /**
     * Title and text of the page, centered, the words coming one after the other. Words between ** are in bold.
     */
    private class PageText extends JComponent
    {

        void showPage(int page)
        {
            this.shownPage = page;
            this.start = System.nanoTime();
            repaint();
        }

        /**
         * @return the height of the tallest page at this width, so that nothing jumps from a page to the next
         */
        int getHeightForWidth(int width)
        {
            int textWidth = Math.max(120, Math.min(MAX_TEXT_WIDTH, width - 2 * SIDE_MARGIN));
            int max = 0;
            for (int i = 0; i < PAGE_COUNT; i++)
            {
                max = Math.max(max, layOut(i, textWidth).height);
            }
            return max + TOP_MARGIN + BOTTOM_MARGIN;
        }

        @Override
        public Dimension getPreferredSize()
        {
            return new Dimension(PREFERRED_WIDTH, getHeightForWidth(PREFERRED_WIDTH));
        }

        @Override
        protected void paintComponent(Graphics g)
        {
            GettingStartedPalette palette = GettingStartedPalette.current();
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
            int textWidth = Math.max(120, Math.min(MAX_TEXT_WIDTH, getWidth() - 2 * SIDE_MARGIN));
            Layout layout = layOut(this.shownPage, textWidth);
            double age = (System.nanoTime() - this.start) / 1e9;
            int index = 0;
            // Centered in the room kept for the tallest page
            double y = TOP_MARGIN + Math.max(0, (getHeight() - TOP_MARGIN - BOTTOM_MARGIN - layout.height) / 2.0);
            for (Line aLine : layout.lines)
            {
                double x = (getWidth() - aLine.width) / 2.0;
                for (Word aWord : aLine.words)
                {
                    // Title words come one by one, then the text as a whole
                    double delay = aLine.isTitle ? index * 0.06 : 0.25 + (aLine.isTip ? 0.25 : 0);
                    double appear = GettingStartedScenes.easeOut(GettingStartedScenes.seg(age, delay, delay + 0.4));
                    if (appear > 0)
                    {
                        Graphics2D w = GettingStartedScenes.alpha(g2, appear);
                        w.translate(0, (1 - appear) * 10);
                        w.setFont(aWord.font);
                        w.setColor(aLine.isTitle ? palette.text : aLine.isTip ? palette.textMuted
                                : aWord.isBold ? palette.text : GettingStartedPalette.mix(palette.textMuted, palette.text,
                                        0.25));
                        w.drawString(aWord.text, (float) (x + aWord.x), (float) (y + aLine.ascent));
                        w.dispose();
                    }
                    index++;
                }
                y += aLine.height + aLine.spaceAfter;
            }
            g2.dispose();
        }

        private Layout layOut(int page, int width)
        {
            Font base = GettingStartedScenes.getBaseFont();
            Font title = base.deriveFont(Font.BOLD, TITLE_SIZE);
            Font body = base.deriveFont(Font.PLAIN, BODY_SIZE);
            Font bold = base.deriveFont(Font.BOLD, BODY_SIZE);
            Font tip = base.deriveFont(Font.PLAIN, TIP_SIZE);
            String key = "page" + page;
            List<Line> lines = new ArrayList<>();
            addParagraph(lines, getString(key + ".title"), title, title, width, true, false, 10);
            addParagraph(lines, getString(key + ".text"), body, bold, width, false, false, 8);
            if (this.bundleHasKey(key + ".tip"))
            {
                addParagraph(lines, getString(key + ".tip"), tip, tip, width, false, true, 0);
            }
            Layout layout = new Layout();
            layout.lines = lines;
            for (int i = 0; i < lines.size(); i++)
            {
                layout.height += lines.get(i).height + (i < lines.size() - 1 ? lines.get(i).spaceAfter : 0);
            }
            return layout;
        }

        private boolean bundleHasKey(String key)
        {
            return bundle.containsKey(key);
        }

        private void addParagraph(List<Line> lines, String text, Font plain, Font bold, int width, boolean isTitle,
                boolean isTip, int spaceAfter)
        {
            FontMetrics plainMetrics = getFontMetrics(plain);
            FontMetrics boldMetrics = getFontMetrics(bold);
            String[] parts = text.split("\\*\\*", -1);
            Line line = newLine(plainMetrics, isTitle, isTip);
            double spaceWidth = plainMetrics.charWidth(' ');
            for (int i = 0; i < parts.length; i++)
            {
                boolean isBold = i % 2 == 1;
                FontMetrics metrics = isBold ? boldMetrics : plainMetrics;
                for (String aToken : parts[i].split(" "))
                {
                    if (aToken.isEmpty())
                    {
                        continue;
                    }
                    double wordWidth = metrics.stringWidth(aToken);
                    double x = line.words.isEmpty() ? 0 : line.width + spaceWidth;
                    if (!line.words.isEmpty() && x + wordWidth > width && !isGlued(aToken))
                    {
                        lines.add(line);
                        line = newLine(plainMetrics, isTitle, isTip);
                        x = 0;
                    }
                    else if (!line.words.isEmpty() && isGlued(aToken))
                    {
                        x = line.width;
                    }
                    Word word = new Word();
                    word.text = aToken;
                    word.font = isBold ? bold : plain;
                    word.isBold = isBold;
                    word.x = x;
                    line.words.add(word);
                    line.width = x + wordWidth;
                }
            }
            if (!line.words.isEmpty())
            {
                lines.add(line);
            }
            if (!lines.isEmpty())
            {
                lines.get(lines.size() - 1).spaceAfter = spaceAfter;
            }
        }

        /**
         * @return true for a punctuation glued to the previous word (after a bold part, "**word**," gives a token ",")
         */
        private boolean isGlued(String token)
        {
            char first = token.charAt(0);
            return first == '\u00a0' || first == ',' || first == '.' || first == ';' || first == ':' || first == ')' || first == '!'
                    || first == '?';
        }

        private Line newLine(FontMetrics metrics, boolean isTitle, boolean isTip)
        {
            Line line = new Line();
            line.isTitle = isTitle;
            line.isTip = isTip;
            line.ascent = metrics.getAscent();
            line.height = (int) Math.ceil(metrics.getHeight() * (isTitle ? 1.05 : 1.18));
            line.spaceAfter = 0;
            return line;
        }

        private int shownPage;
        private long start = System.nanoTime();
    }

    private static class Layout
    {
        List<Line> lines;
        int height;
    }

    private static class Line
    {
        List<Word> words = new ArrayList<>();
        double width;
        int ascent;
        int height;
        int spaceAfter;
        boolean isTitle;
        boolean isTip;
    }

    private static class Word
    {
        String text;
        Font font;
        boolean isBold;
        double x;
    }

    /**
     * Progress as in a game: a track filling up to the current step, a node per page, a star at the end lit once finished. A
     * click on a node goes to its page.
     */
    private class ProgressBar extends JComponent
    {
        ProgressBar()
        {
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            addMouseListener(new MouseAdapter()
            {
                @Override
                public void mouseClicked(MouseEvent e)
                {
                    int target = findNode(e.getX());
                    if (target >= 0 && target != page)
                    {
                        GettingStartedDialog.this.showPage(target, target > page);
                    }
                }
            });
        }

        void showPage(int target)
        {
            this.from = getShownProgress();
            this.target = target;
            this.start = System.nanoTime();
        }

        private double getShownProgress()
        {
            double age = (System.nanoTime() - this.start) / 1e9;
            return this.from + (this.target - this.from) * GettingStartedScenes.easeInOut(age / 0.5);
        }

        @Override
        public Dimension getPreferredSize()
        {
            return new Dimension(PREFERRED_WIDTH, 34);
        }

        private double getTrackStart()
        {
            return (getWidth() - getTrackWidth()) / 2.0;
        }

        private double getTrackWidth()
        {
            return Math.max(140, Math.min(300, getWidth() - 96));
        }

        private int findNode(int x)
        {
            double step = getTrackWidth() / (PAGE_COUNT - 1);
            int index = (int) Math.round((x - getTrackStart()) / step);
            if (index < 0 || index >= PAGE_COUNT || Math.abs(x - (getTrackStart() + index * step)) > step / 2)
            {
                return -1;
            }
            return index;
        }

        @Override
        protected void paintComponent(Graphics g)
        {
            GettingStartedPalette palette = GettingStartedPalette.current();
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            double cy = getHeight() / 2.0 - 2;
            double start = getTrackStart();
            double width = getTrackWidth();
            double step = width / (PAGE_COUNT - 1);
            double shown = getShownProgress();
            g2.setColor(palette.track);
            g2.fill(new RoundRectangle2D.Double(start, cy - 2.5, width, 5, 5, 5));
            double fillWidth = step * shown;
            if (fillWidth > 0)
            {
                g2.setPaint(new GradientPaint((float) start, 0, palette.brandLight, (float) (start + width), 0, palette.brand));
                g2.fill(new RoundRectangle2D.Double(start, cy - 2.5, fillWidth, 5, 5, 5));
                // A light runs along the filled part
                double age = (System.nanoTime() / 1e9) % 2.4;
                double shineX = start + fillWidth * (age / 2.4);
                Graphics2D shine = GettingStartedScenes.alpha(g2, 0.7 * Math.sin(Math.PI * age / 2.4));
                shine.setColor(Color.WHITE);
                shine.fill(new Ellipse2D.Double(shineX - 6, cy - 1.5, 12, 3));
                shine.dispose();
            }
            double time = System.nanoTime() / 1e9;
            for (int i = 0; i < PAGE_COUNT; i++)
            {
                double x = start + i * step;
                double reached = GettingStartedScenes.clamp01(shown - i + 1);
                boolean isCurrent = i == page;
                if (i == PAGE_COUNT - 1)
                {
                    // Final star, lit once reached
                    double size = 9 + 3 * reached + (isCurrent ? Math.sin(time * 4) * 0.8 : 0);
                    if (reached > 0.99)
                    {
                        g2.setColor(GettingStartedPalette.alpha(palette.gold, 0.25));
                        g2.fill(new Ellipse2D.Double(x - size - 5, cy - size - 5, 2 * size + 10, 2 * size + 10));
                    }
                    g2.setColor(GettingStartedPalette.mix(palette.track, palette.gold, reached > 0.99 ? 1 : 0));
                    if (reached <= 0.99)
                    {
                        g2.setColor(palette.isDark ? new Color(0x4A4566) : new Color(0xD9D3EC));
                    }
                    g2.fill(GettingStartedScenes.createStar(x, cy, size, size * 0.48));
                    continue;
                }
                double r = isCurrent ? 7 : 5;
                if (isCurrent)
                {
                    g2.setColor(GettingStartedPalette.alpha(palette.brand, 0.2 + 0.08 * Math.sin(time * 4)));
                    g2.fill(new Ellipse2D.Double(x - r - 5, cy - r - 5, 2 * r + 10, 2 * r + 10));
                }
                g2.setColor(reached > 0.99 ? palette.brand : palette.isDark ? new Color(0x4A4566) : new Color(0xD9D3EC));
                g2.fill(new Ellipse2D.Double(x - r, cy - r, 2 * r, 2 * r));
                if (isCurrent)
                {
                    g2.setColor(Color.WHITE);
                    g2.fill(new Ellipse2D.Double(x - 2.5, cy - 2.5, 5, 5));
                }
            }
            g2.dispose();
        }

        private double from;
        private int target;
        private long start = System.nanoTime();
    }

    /**
     * Rounded button: filled violet (primary, glowing on the last page), outlined (secondary) or a plain text (link)
     */
    private static class PillButton extends JButton
    {
        PillButton(String text, int kind)
        {
            super(text);
            this.kind = kind;
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setOpaque(false);
            setRolloverEnabled(true);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setFocusable(kind == PRIMARY);
        }

        void setCelebrating(boolean isCelebrating)
        {
            this.isCelebrating = isCelebrating;
            repaint();
        }

        @Override
        public void updateUI()
        {
            super.updateUI();
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setOpaque(false);
        }

        @Override
        public Dimension getPreferredSize()
        {
            FontMetrics metrics = getFontMetrics(getButtonFont());
            int padding = this.kind == LINK ? 12 : 22;
            return new Dimension(metrics.stringWidth(getText()) + 2 * padding + (this.kind == PRIMARY ? 8 : 0), HEIGHT);
        }

        private Font getButtonFont()
        {
            return GettingStartedScenes.getBaseFont().deriveFont(this.kind == LINK ? Font.PLAIN : Font.BOLD, 13.5f);
        }

        @Override
        protected void paintComponent(Graphics g)
        {
            GettingStartedPalette palette = GettingStartedPalette.current();
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            boolean isOver = getModel().isRollover();
            boolean isPressed = getModel().isPressed();
            int w = getWidth();
            int h = getHeight();
            double inset = 3;
            RoundRectangle2D shape = new RoundRectangle2D.Double(inset, inset, w - 2 * inset, h - 2 * inset, h - 2 * inset,
                    h - 2 * inset);
            Color textColor;
            if (this.kind == PRIMARY)
            {
                if (this.isCelebrating)
                {
                    double pulse = 0.5 + 0.5 * Math.sin(System.nanoTime() / 1e9 * 3.2);
                    g2.setColor(GettingStartedPalette.alpha(palette.brand, 0.18 + 0.2 * pulse));
                    g2.fill(new RoundRectangle2D.Double(0, 0, w, h, h, h));
                }
                Color top = isPressed ? palette.brandDark : isOver ? palette.brandLight : new Color(0x7B5DD6);
                Color bottom = isPressed ? palette.brandDark : palette.brand;
                g2.setPaint(new GradientPaint(0, (float) inset, top, 0, (float) (h - inset), bottom));
                g2.fill(shape);
                if (isFocusOwner())
                {
                    g2.setColor(new Color(255, 255, 255, 110));
                    g2.setStroke(new BasicStroke(1.5f));
                    g2.draw(new RoundRectangle2D.Double(inset + 2, inset + 2, w - 2 * inset - 4, h - 2 * inset - 4,
                            h - 2 * inset - 4, h - 2 * inset - 4));
                }
                textColor = Color.WHITE;
            }
            else if (this.kind == SECONDARY)
            {
                if (isOver || isPressed)
                {
                    g2.setColor(palette.tileHover);
                    g2.fill(shape);
                }
                g2.setColor(GettingStartedPalette.alpha(palette.accent, isOver ? 0.7 : 0.4));
                g2.setStroke(new BasicStroke(1.2f));
                g2.draw(shape);
                textColor = palette.accent;
            }
            else
            {
                textColor = isOver ? palette.accent : palette.textMuted;
            }
            g2.setFont(getButtonFont());
            FontMetrics metrics = g2.getFontMetrics();
            String label = getText();
            int textWidth = metrics.stringWidth(label);
            g2.setColor(textColor);
            g2.drawString(label, (w - textWidth) / 2f, (h + metrics.getAscent() - metrics.getDescent()) / 2f);
            g2.dispose();
        }

        static final int PRIMARY = 0;
        static final int SECONDARY = 1;
        static final int LINK = 2;
        private static final int HEIGHT = 44;

        private final int kind;
        private boolean isCelebrating;
    }

    /**
     * Components side by side at their preferred size, the visible ones only
     */
    private static class RowLayout implements LayoutManager
    {
        RowLayout(int gap)
        {
            this.gap = gap;
        }

        @Override
        public void addLayoutComponent(String name, Component comp)
        {
            // Nothing to remember
        }

        @Override
        public void removeLayoutComponent(Component comp)
        {
            // Nothing to remember
        }

        @Override
        public Dimension preferredLayoutSize(Container parent)
        {
            int width = 0;
            int height = 0;
            for (Component aComponent : parent.getComponents())
            {
                if (aComponent.isVisible())
                {
                    Dimension size = aComponent.getPreferredSize();
                    width += (width > 0 ? this.gap : 0) + size.width;
                    height = Math.max(height, size.height);
                }
            }
            return new Dimension(width, height);
        }

        @Override
        public Dimension minimumLayoutSize(Container parent)
        {
            return preferredLayoutSize(parent);
        }

        @Override
        public void layoutContainer(Container parent)
        {
            Dimension preferred = preferredLayoutSize(parent);
            int x = parent.getWidth() - preferred.width;
            for (Component aComponent : parent.getComponents())
            {
                if (aComponent.isVisible())
                {
                    Dimension size = aComponent.getPreferredSize();
                    aComponent.setBounds(x, (parent.getHeight() - size.height) / 2, size.width, size.height);
                    x += size.width + this.gap;
                }
            }
        }

        private final int gap;
    }

    /**
     * Check box on the left and buttons on the right; when both don't fit side by side, the buttons above, the check box below
     */
    private static class FooterLayout implements LayoutManager
    {
        @Override
        public void addLayoutComponent(String name, Component comp)
        {
            // First added = check box, second = buttons
        }

        @Override
        public void removeLayoutComponent(Component comp)
        {
            // Nothing to remember
        }

        int getHeightForWidth(Container parent, int width)
        {
            Dimension left = parent.getComponent(0).getPreferredSize();
            Dimension right = parent.getComponent(1).getPreferredSize();
            if (isOnOneRow(parent, width))
            {
                return Math.max(left.height, right.height) + 2 * VERTICAL_MARGIN;
            }
            return left.height + right.height + ROW_GAP + 2 * VERTICAL_MARGIN;
        }

        private boolean isOnOneRow(Container parent, int width)
        {
            Dimension left = parent.getComponent(0).getPreferredSize();
            Dimension right = parent.getComponent(1).getPreferredSize();
            return left.width + right.width + 24 + 2 * HORIZONTAL_MARGIN <= width;
        }

        @Override
        public Dimension preferredLayoutSize(Container parent)
        {
            return new Dimension(PREFERRED_WIDTH, getHeightForWidth(parent, PREFERRED_WIDTH));
        }

        @Override
        public Dimension minimumLayoutSize(Container parent)
        {
            return preferredLayoutSize(parent);
        }

        @Override
        public void layoutContainer(Container parent)
        {
            Component left = parent.getComponent(0);
            Component right = parent.getComponent(1);
            Dimension leftSize = left.getPreferredSize();
            Dimension rightSize = right.getPreferredSize();
            int width = parent.getWidth();
            int available = width - 2 * HORIZONTAL_MARGIN;
            if (isOnOneRow(parent, width))
            {
                int rowHeight = Math.max(leftSize.height, rightSize.height);
                int top = VERTICAL_MARGIN;
                left.setBounds(HORIZONTAL_MARGIN, top + (rowHeight - leftSize.height) / 2, leftSize.width, leftSize.height);
                right.setBounds(width - HORIZONTAL_MARGIN - rightSize.width, top + (rowHeight - rightSize.height) / 2,
                        rightSize.width, rightSize.height);
            }
            else
            {
                int rightWidth = Math.min(available, rightSize.width);
                right.setBounds(width - HORIZONTAL_MARGIN - rightWidth, VERTICAL_MARGIN, rightWidth, rightSize.height);
                int leftWidth = Math.min(available, leftSize.width);
                left.setBounds((width - leftWidth) / 2, VERTICAL_MARGIN + rightSize.height + ROW_GAP, leftWidth,
                        leftSize.height);
            }
        }

        private static final int HORIZONTAL_MARGIN = 18;
        private static final int VERTICAL_MARGIN = 10;
        private static final int ROW_GAP = 4;
    }

    private String getString(String key)
    {
        return this.bundle.getString(key);
    }

    /**
     * Gets the preferences service through the injector, outside of a dialog
     */
    private static class PreferencesHolder
    {
        PreferencesHolder()
        {
            BeanInjector.getInjector().inject(this);
        }

        @InjectedBean
        private UserPreferencesService preferences;
    }

    /** Welcome, four steps, then the end */
    static final int PAGE_COUNT = 6;

    private static final int PREFERRED_WIDTH = 640;
    private static final int MAX_TEXT_WIDTH = 520;
    private static final int SIDE_MARGIN = 28;
    private static final int TOP_MARGIN = 20;
    private static final int BOTTOM_MARGIN = 6;
    private static final int MIN_SCENES_HEIGHT = 90;
    private static final float TITLE_SIZE = 22f;
    private static final float BODY_SIZE = 14.5f;
    private static final float TIP_SIZE = 12f;
    private static final int FRAME_DELAY = 33;

    @InjectedBean
    private UserPreferencesService preferences;

    private final ResourceBundle bundle;
    private final GettingStartedScenes scenes;
    private final PageText text;
    private final ProgressBar progress;
    private final JCheckBox dontShowCheckBox;
    private final PillButton skipButton;
    private final PillButton previousButton;
    private final PillButton nextButton;
    private final Timer timer;
    private int page;
}
