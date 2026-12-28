package com.horstmann.violet.product.diagram.floorplan.building;

import java.awt.BasicStroke;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.Graphics2D;
import java.awt.geom.Arc2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.beans.PropertyEditorSupport;
import java.text.MessageFormat;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

import javax.swing.Box;
import javax.swing.Icon;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSpinner;
import javax.swing.SpinnerNumberModel;

import com.horstmann.violet.framework.propertyeditor.CustomPropertyEditorSupport;
import com.horstmann.violet.framework.propertyeditor.customeditor.ChoiceIcons;
import com.horstmann.violet.framework.propertyeditor.customeditor.CountEditor;

/**
 * The editors of the properties of a building plan in their dialog: lengths in centimeters, sizes of joinery offered among the
 * standard sizes of the market, choices shown as chips
 */
public final class PlanEditors
{
    private PlanEditors()
    {
    }

    /**
     * A whole number of centimeters, 0 or more (a height of 0 = the one of the level)
     */
    public static class CentimeterEditor extends CountEditor
    {
        public CentimeterEditor()
        {
            super(0, 100000, " cm");
        }
    }

    /**
     * The crawl space below a floor: yes or no, then its height, chosen as a number of blocks or typed in centimeters. Its value is
     * the height in centimeters, 0 without crawl space
     */
    public static class CrawlSpaceEditor extends PropertyEditorSupport
    {
        @Override
        public boolean supportsCustomEditor()
        {
            return true;
        }

        @Override
        public Component getCustomEditor()
        {
            int height = getHeight();
            JCheckBox checkBox = new JCheckBox(PlanDrawing.getString("plan.choice.yesno.yes"), height > 0);
            checkBox.setOpaque(false);
            JComboBox<String> comboBox = new JComboBox<String>();
            for (int i = 1; i <= MAX_BLOCKS; i++)
            {
                comboBox.addItem(getText(i * BLOCK_HEIGHT));
            }
            comboBox.setEditable(true);
            comboBox.setSelectedItem(getText(height > 0 ? height : PlanLevel.DEFAULT_CRAWL_SPACE));
            comboBox.setEnabled(height > 0);
            int[] lastHeight = { height > 0 ? height : PlanLevel.DEFAULT_CRAWL_SPACE };
            checkBox.addActionListener(e -> {
                comboBox.setEnabled(checkBox.isSelected());
                changeHeight(checkBox.isSelected() ? lastHeight[0] : 0);
            });
            comboBox.addActionListener(e -> {
                if (!checkBox.isSelected())
                {
                    return;
                }
                int typed = parseHeight(String.valueOf(comboBox.getSelectedItem()));
                lastHeight[0] = typed > 0 ? typed : lastHeight[0];
                String text = getText(lastHeight[0]);
                if (!text.equals(comboBox.getSelectedItem()))
                {
                    comboBox.setSelectedItem(text);
                }
                changeHeight(lastHeight[0]);
            });
            JPanel panel = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
            panel.setOpaque(false);
            panel.add(checkBox);
            panel.add(Box.createHorizontalStrut(8));
            panel.add(comboBox);
            return panel;
        }

        private int getHeight()
        {
            return getValue() instanceof Number ? ((Number) getValue()).intValue() : 0;
        }

        private void changeHeight(int newHeight)
        {
            if (newHeight != getHeight())
            {
                setValue(Integer.valueOf(newHeight));
            }
        }

        /**
         * @return the height shown, as blocks when it is a whole number of them
         */
        static String getText(int height)
        {
            int blocks = height / BLOCK_HEIGHT;
            if (height % BLOCK_HEIGHT != 0 || blocks > MAX_BLOCKS)
            {
                return height + " cm";
            }
            return MessageFormat.format(PlanDrawing.getString(blocks == 1 ? "plan.crawlspace.block" : "plan.crawlspace.blocks"), blocks, height);
        }

        /**
         * @return the height typed, in cm: one of the texts offered, a number of blocks up to the most offered, else centimeters; 0 if
         *         it can't be read
         */
        static int parseHeight(String typed)
        {
            String text = typed.trim();
            for (int i = 1; i <= MAX_BLOCKS; i++)
            {
                if (text.equals(getText(i * BLOCK_HEIGHT)) || text.equals(String.valueOf(i)))
                {
                    return i * BLOCK_HEIGHT;
                }
            }
            try
            {
                double number = Double.parseDouble(text.replace("cm", "").trim().replace(',', '.'));
                return number > 0 && number <= MAX_HEIGHT ? (int) Math.round(number) : 0;
            }
            catch (NumberFormatException exception)
            {
                return 0;
            }
        }

        /** Height of a concrete block with its joint, cm */
        private static final int BLOCK_HEIGHT = 20;

        private static final int MAX_BLOCKS = 6;

        private static final int MAX_HEIGHT = 1000;
    }

    /**
     * An altitude in centimeters, below the ground floor too
     */
    public static class AltitudeEditor extends CountEditor
    {
        public AltitudeEditor()
        {
            super(-10000, 100000, " cm");
        }
    }

    /**
     * A pitch in percent
     */
    public static class PitchEditor extends CountEditor
    {
        public PitchEditor()
        {
            super(0, RoofSide.MAX_PITCH, " %");
        }
    }

    /**
     * How many windows the front of a dormer has
     */
    public static class WindowCountEditor extends CountEditor
    {
        public WindowCountEditor()
        {
            super(0, 10, "");
        }
    }

    /**
     * How many chairs stand around a table
     */
    public static class SeatCountEditor extends CountEditor
    {
        public SeatCountEditor()
        {
            super(0, 60, "");
        }
    }

    /**
     * A decimal number with a spinner
     */
    public abstract static class DecimalEditor extends PropertyEditorSupport
    {
        protected DecimalEditor(double minimum, double maximum, double step, String suffix)
        {
            this.minimum = minimum;
            this.maximum = maximum;
            this.step = step;
            this.suffix = suffix;
        }

        @Override
        public boolean supportsCustomEditor()
        {
            return true;
        }

        @Override
        public Component getCustomEditor()
        {
            Object value = getValue();
            double number = value instanceof Number ? ((Number) value).doubleValue() : Math.max(this.minimum, 0);
            number = Math.max(this.minimum, Math.min(this.maximum, number));
            JSpinner spinner = new JSpinner(new SpinnerNumberModel(number, this.minimum, this.maximum, this.step));
            JSpinner.NumberEditor editor = new JSpinner.NumberEditor(spinner, this.step < 1 ? "0.00" : "0.#");
            spinner.setEditor(editor);
            editor.getTextField().setColumns(7);
            spinner.addChangeListener(e -> setValue(Double.valueOf(((Number) spinner.getValue()).doubleValue())));
            JPanel panel = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
            panel.setOpaque(false);
            panel.add(spinner);
            panel.add(new JLabel(this.suffix));
            return panel;
        }

        private final double minimum;

        private final double maximum;

        private final double step;

        private final String suffix;
    }

    /**
     * A length in centimeters (a wall, a dimension)
     */
    public static class LengthEditor extends DecimalEditor
    {
        public LengthEditor()
        {
            super(1, 100000, 1, " cm");
        }
    }

    /**
     * A distance in centimeters, 0 or more (where an opening lies in its wall)
     */
    public static class DistanceEditor extends DecimalEditor
    {
        public DistanceEditor()
        {
            super(0, 100000, 1, " cm");
        }
    }

    /**
     * An offset in centimeters, either side
     */
    public static class OffsetEditor extends DecimalEditor
    {
        public OffsetEditor()
        {
            super(-5000, 5000, 1, " cm");
        }
    }

    /**
     * An altitude NGF in meters
     */
    public static class NgfEditor extends DecimalEditor
    {
        public NgfEditor()
        {
            super(-500, 5000, 0.01, " m");
        }
    }

    /**
     * A size of joinery: a list of the standard sizes of the market, or any other size typed
     */
    public static class StandardSizeEditor extends PropertyEditorSupport
    {
        @Override
        public boolean supportsCustomEditor()
        {
            return true;
        }

        @Override
        public Component getCustomEditor()
        {
            final StandardSize size = (StandardSize) getValue();
            JComboBox<String> comboBox = new JComboBox<String>();
            for (int aStandard : size.getStandards())
            {
                comboBox.addItem(Integer.toString(aStandard));
            }
            comboBox.setEditable(true);
            comboBox.setSelectedItem(Integer.toString(size.getValue()));
            comboBox.addActionListener(e -> {
                Object selected = comboBox.getSelectedItem();
                if (selected == null)
                {
                    return;
                }
                try
                {
                    int value = (int) Math.round(Double.parseDouble(selected.toString().trim().replace(',', '.')));
                    if (value > 0 && value != ((StandardSize) getValue()).getValue())
                    {
                        setValue(new StandardSize(value, size.getStandards()));
                    }
                }
                catch (NumberFormatException exception)
                {
                    comboBox.setSelectedItem(Integer.toString(((StandardSize) getValue()).getValue()));
                }
            });
            JPanel panel = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
            panel.setOpaque(false);
            panel.add(comboBox);
            panel.add(new JLabel(" cm"));
            return panel;
        }
    }

    /**
     * A choice shown as chips, an icon and a name each
     */
    public abstract static class ChipsEditor extends CustomPropertyEditorSupport
    {
        protected ChipsEditor(String keyPrefix, String[] names, Object[] values)
        {
            super(names, values);
            this.keyPrefix = keyPrefix;
            this.names = names;
        }

        @Override
        public boolean isShownAsChips()
        {
            return true;
        }

        @Override
        public Icon getIcon(int index)
        {
            return ChoiceIcons.custom(g2 -> paintChoice(g2, index));
        }

        @Override
        public String getDisplayName(int index)
        {
            return PlanDrawing.getString("plan.choice." + this.keyPrefix + "." + this.names[index].toLowerCase(Locale.ROOT));
        }

        /**
         * Paints the icon of a choice, with the color and the stroke set, in a 24 x 14 area at the origin
         */
        protected abstract void paintChoice(Graphics2D g2, int index);

        /** The tiles of an icon, compared with the real ones */
        static final double ICON_TILES = 0.25;

        private final String keyPrefix;

        private final String[] names;
    }

    /**
     * Yes or no
     */
    public static class YesNoEditor extends ChipsEditor
    {
        public YesNoEditor()
        {
            super("yesno", new String[] { "yes", "no" }, new Object[] { Boolean.TRUE, Boolean.FALSE });
        }

        @Override
        protected void paintChoice(Graphics2D g2, int index)
        {
            g2.setStroke(new BasicStroke(1.6f));
            if (index == 0)
            {
                Path2D.Double check = new Path2D.Double();
                check.moveTo(7, 7);
                check.lineTo(11, 11);
                check.lineTo(18, 3);
                g2.draw(check);
            }
            else
            {
                g2.draw(new Line2D.Double(8, 3, 16, 11));
                g2.draw(new Line2D.Double(16, 3, 8, 11));
            }
        }
    }

    /**
     * What covers a roof
     */
    public static class RoofCoveringEditor extends ChipsEditor
    {
        public RoofCoveringEditor()
        {
            super("covering", new String[] { "interlocking", "flat_tiles", "canal", "slate", "metal", "terrace" },
                    new Object[] { RoofCovering.INTERLOCKING, RoofCovering.FLAT_TILES, RoofCovering.CANAL, RoofCovering.SLATE, RoofCovering.METAL,
                            RoofCovering.TERRACE });
        }

        @Override
        protected void paintChoice(Graphics2D g2, int index)
        {
            RoofCovering covering = RoofCovering.valueOf(getTags()[index].toUpperCase(Locale.ROOT));
            g2.setColor(covering.getColor());
            g2.fill(new Rectangle2D.Double(2, 0, 20, 14));
            g2.setColor(covering.getLineColor());
            g2.setStroke(new BasicStroke(1f));
            Path2D.Double path = new Path2D.Double();
            for (RoofPattern.Line aLine : new RoofPattern(covering).createLines(List.of(new Point2D.Double(2, 0), new Point2D.Double(22, 0),
                    new Point2D.Double(22, 14), new Point2D.Double(2, 14)), 0, 0.1, new RoofCovering.Detail(ICON_TILES, false)))
            {
                path.moveTo(aLine.x1(), aLine.y1());
                path.lineTo(aLine.x2(), aLine.y2());
            }
            g2.draw(path);
            g2.draw(new Rectangle2D.Double(2, 0, 20, 14));
        }
    }

    /**
     * What the outside of a wall is covered with
     */
    public static class WallCladdingEditor extends ChipsEditor
    {
        public WallCladdingEditor()
        {
            super("cladding", new String[] { "render", "dark_render", "wood", "brick", "stone", "metal" }, new Object[] { WallCladding.RENDER,
                    WallCladding.DARK_RENDER, WallCladding.WOOD, WallCladding.BRICK, WallCladding.STONE, WallCladding.METAL });
        }

        @Override
        protected void paintChoice(Graphics2D g2, int index)
        {
            SurfacePattern covering = WallCladding.valueOf(getTags()[index].toUpperCase(Locale.ROOT)).getPattern();
            g2.setColor(covering.getColor());
            g2.fill(new Rectangle2D.Double(2, 0, 20, 14));
            g2.setColor(covering.getRow() + covering.getJoint() > 0 ? covering.getLineColor() : PlanDrawing.THIN);
            g2.setStroke(new BasicStroke(1f));
            double scale = covering.getRow() > 10 ? 0.25 : covering.getRow() > 0 ? 0.6 : 0.3;
            for (RoofPattern.Line aLine : new RoofPattern(covering).createLinesOnWall(List.of(new Point2D.Double(2, 0),
                    new Point2D.Double(22, 0), new Point2D.Double(22, 14), new Point2D.Double(2, 14)), new SurfacePattern.Detail(scale, false)))
            {
                g2.draw(new Line2D.Double(aLine.x1(), aLine.y1(), aLine.x2(), aLine.y2()));
            }
            g2.draw(new Rectangle2D.Double(2, 0, 20, 14));
        }
    }

    /**
     * A roof or a pergola
     */
    public static class CanopyKindEditor extends ChipsEditor
    {
        public CanopyKindEditor()
        {
            super("canopy", new String[] { "roof", "pergola" }, new Object[] { CanopyKind.ROOF, CanopyKind.PERGOLA });
        }

        @Override
        protected void paintChoice(Graphics2D g2, int index)
        {
            paintLine(g2, new double[][] { { 4, 13 }, { 4, 3 }, { 20, 3 }, { 20, 13 } });
            for (int i = 0; index == 1 && i < 4; i++)
            {
                paintLine(g2, new double[][] { { 6 + 4 * i, 3 }, { 6 + 4 * i, 0 } });
            }
            if (index == 0)
            {
                paintLine(g2, new double[][] { { 2, 1 }, { 22, 1 }, { 22, 3 }, { 2, 3 }, { 2, 1 } });
            }
        }
    }

    /**
     * Insulation inside or outside the blocks
     */
    public static class InsulationSideEditor extends ChipsEditor
    {
        public InsulationSideEditor()
        {
            super("insulationside", new String[] { "inside", "outside" },
                    new Object[] { InsulationSide.INSIDE, InsulationSide.OUTSIDE });
        }

        @Override
        protected void paintChoice(Graphics2D g2, int index)
        {
            Rectangle2D blocks = new Rectangle2D.Double(index == 0 ? 3 : 11, 2, 10, 10);
            Rectangle2D insulation = new Rectangle2D.Double(index == 0 ? 13 : 3, 2, 8, 10);
            g2.draw(blocks);
            g2.draw(new Line2D.Double(blocks.getX(), blocks.getMaxY(), blocks.getMaxX(), blocks.getY()));
            g2.setColor(PlanDrawing.INSULATION.darker());
            g2.fill(insulation);
        }
    }

    /**
     * What a partition is made of
     */
    public static class PartitionKindEditor extends ChipsEditor
    {
        public PartitionKindEditor()
        {
            super("partition", new String[] { "simple", "thick", "insulated" },
                    new Object[] { PartitionKind.SIMPLE, PartitionKind.THICK, PartitionKind.INSULATED });
        }

        @Override
        protected void paintChoice(Graphics2D g2, int index)
        {
            double height = 3 + 3 * index;
            Rectangle2D band = new Rectangle2D.Double(1, 8 - height / 2, 20, height);
            if (index == 2)
            {
                g2.draw(band);
                g2.setColor(PlanDrawing.INSULATION.darker());
                g2.fill(new Rectangle2D.Double(2, 5.5, 18, 5));
                return;
            }
            g2.fill(band);
        }
    }

    /**
     * Drawn as usual, lighter, or only on the screen
     */
    public static class DimensionStyleEditor extends ChipsEditor
    {
        public DimensionStyleEditor()
        {
            super("dimensionstyle", new String[] { "normal", "light", "screen_only" },
                    new Object[] { DimensionStyle.NORMAL, DimensionStyle.LIGHT, DimensionStyle.SCREEN_ONLY });
        }

        @Override
        protected void paintChoice(Graphics2D g2, int index)
        {
            DimensionStyle style = DimensionStyle.values()[index];
            g2.setColor(style.getColor());
            g2.draw(new Line2D.Double(2, 7, 22, 7));
            g2.draw(new Line2D.Double(0, 9, 4, 5));
            g2.draw(new Line2D.Double(20, 9, 24, 5));
        }
    }

    /**
     * Hinged on the right or on the left
     */
    public static class HandEditor extends ChipsEditor
    {
        public HandEditor()
        {
            super("hand", new String[] { "right", "left" }, new Object[] { Hand.RIGHT, Hand.LEFT });
        }

        @Override
        protected void paintChoice(Graphics2D g2, int index)
        {
            // A door seen from where one pushes: the leaf and its arc
            double hinge = index == 0 ? 19 : 5;
            double free = index == 0 ? 7 : 17;
            g2.setStroke(new BasicStroke(1.5f));
            g2.draw(new Line2D.Double(hinge, 13, hinge, 2));
            g2.setStroke(new BasicStroke(1f));
            g2.draw(new Arc2D.Double(hinge - 12, 1, 24, 24, index == 0 ? 90 : 0, 90, Arc2D.OPEN));
            g2.draw(new Line2D.Double(free - 2, 13, hinge, 13));
        }
    }

    /**
     * Leaves swinging inside or outside
     */
    public static class SwingEditor extends ChipsEditor
    {
        public SwingEditor()
        {
            super("swing", new String[] { "inside", "outside" }, new Object[] { Boolean.FALSE, Boolean.TRUE });
        }

        @Override
        protected void paintChoice(Graphics2D g2, int index)
        {
            g2.setStroke(new BasicStroke(2f));
            g2.draw(new Line2D.Double(2, 7, 22, 7));
            g2.setStroke(new BasicStroke(1f));
            double y = index == 0 ? 13 : 1;
            g2.draw(new Line2D.Double(12, 7, 12, y));
            g2.draw(new Line2D.Double(9, index == 0 ? 10 : 4, 12, y));
            g2.draw(new Line2D.Double(15, index == 0 ? 10 : 4, 12, y));
        }
    }

    /**
     * How many leaves, from one to another number
     */
    private abstract static class LeavesChipsEditor extends ChipsEditor
    {
        LeavesChipsEditor(int first, String[] names, Object[] values)
        {
            super("leaves", names, values);
            this.first = first;
        }

        @Override
        protected void paintChoice(Graphics2D g2, int index)
        {
            int leaves = this.first + index;
            g2.draw(new Rectangle2D.Double(3, 1, 18, 12));
            for (int i = 1; i < leaves; i++)
            {
                double x = 3 + 18.0 * i / leaves;
                g2.draw(new Line2D.Double(x, 1, x, 13));
            }
        }

        private final int first;
    }

    /**
     * Of a window
     */
    public static class LeavesEditor extends LeavesChipsEditor
    {
        public LeavesEditor()
        {
            super(1, new String[] { "one", "two", "three", "four" }, new Object[] { 1, 2, 3, 4 });
        }
    }

    /**
     * Of a door
     */
    public static class DoorLeavesEditor extends LeavesChipsEditor
    {
        public DoorLeavesEditor()
        {
            super(1, new String[] { "one", "two" }, new Object[] { 1, 2 });
        }
    }

    /**
     * Of a sliding bay
     */
    public static class BayLeavesEditor extends LeavesChipsEditor
    {
        public BayLeavesEditor()
        {
            super(2, new String[] { "two", "three", "four" }, new Object[] { 2, 3, 4 });
        }
    }

    /**
     * The head of an opening
     */
    public static class ArchEditor extends ChipsEditor
    {
        public ArchEditor()
        {
            super("arch", new String[] { "straight", "low", "round", "triangle", "sloped" },
                    new Object[] { ArchKind.STRAIGHT, ArchKind.LOW, ArchKind.ROUND, ArchKind.TRIANGLE, ArchKind.SLOPED });
        }

        @Override
        protected void paintChoice(Graphics2D g2, int index)
        {
            if (index > 2)
            {
                paintLine(g2, index == 3 ? new double[][] { { 4, 13 }, { 20, 13 }, { 12, 3 }, { 4, 13 } }
                        : new double[][] { { 6, 13 }, { 18, 13 }, { 18, 1 }, { 6, 8 }, { 6, 13 } });
                return;
            }
            double top = index == 0 ? 1 : index == 1 ? 4 : 7;
            Path2D.Double outline = new Path2D.Double();
            outline.moveTo(6, 13);
            outline.lineTo(6, top);
            if (index == 0)
            {
                outline.lineTo(18, top);
            }
            else
            {
                double control = top - (top - 1) * 4 / 3;
                outline.curveTo(6 + index - 1, control, 19 - index, control, 18, top);
            }
            outline.lineTo(18, 13);
            outline.closePath();
            g2.draw(outline);
        }
    }

    /**
     * None, swinging or rolling
     */
    public static class ShuttersEditor extends ChipsEditor
    {
        public ShuttersEditor()
        {
            super("shutters", new String[] { "none", "swinging", "rolling" },
                    new Object[] { ShutterKind.NONE, ShutterKind.SWINGING, ShutterKind.ROLLING });
        }

        @Override
        protected void paintChoice(Graphics2D g2, int index)
        {
            g2.draw(new Rectangle2D.Double(7, 1, 10, 12));
            if (index == 1)
            {
                g2.fill(new Rectangle2D.Double(2, 1, 4, 12.5));
                g2.fill(new Rectangle2D.Double(18.5, 1, 4, 12.5));
            }
            else if (index == 2)
            {
                for (double y = 3; y < 9; y += 2)
                {
                    g2.draw(new Line2D.Double(7, y, 17, y));
                }
            }
        }
    }

    /**
     * Where a window or a door lies in the thickness of its wall
     */
    public static class JoineryEditor extends ChipsEditor
    {
        public JoineryEditor()
        {
            super("joinery", new String[] { "inside", "middle", "outside" },
                    new Object[] { JoineryPosition.INSIDE, JoineryPosition.MIDDLE, JoineryPosition.OUTSIDE });
        }

        @Override
        protected void paintChoice(Graphics2D g2, int index)
        {
            // The wall cut on both sides of the opening, its inside at the bottom
            g2.setStroke(new BasicStroke(1f));
            g2.draw(new Rectangle2D.Double(1, 1, 5, 12));
            g2.draw(new Rectangle2D.Double(18, 1, 5, 12));
            g2.setStroke(new BasicStroke(2.4f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER));
            double y = index == 0 ? 12 : index == 1 ? 7 : 2;
            g2.draw(new Line2D.Double(6, y, 18, y));
        }
    }

    /**
     * The form of a roof: what each of its sides is
     */
    public static class RoofKindEditor extends ChipsEditor
    {
        public RoofKindEditor()
        {
            super("roofkind", new String[] { "one_slope", "two_slopes", "three_slopes", "four_slopes", "mansard", "flat" },
                    new Object[] { RoofKind.ONE_SLOPE, RoofKind.TWO_SLOPES, RoofKind.THREE_SLOPES, RoofKind.FOUR_SLOPES, RoofKind.MANSARD, RoofKind.FLAT });
        }

        @Override
        protected void paintChoice(Graphics2D g2, int index)
        {
            double[][][] roofs = { { { 2, 12 }, { 22, 4 } }, { { 2, 12 }, { 12, 3 }, { 22, 12 } },
                    { { 2, 12 }, { 12, 3 }, { 22, 12 }, { 2, 12 } },
                    { { 2, 12 }, { 8, 3 }, { 16, 3 }, { 22, 12 }, { 2, 12 } }, { { 3, 13 }, { 6, 5 }, { 12, 2 }, { 18, 5 }, { 21, 13 } },
                    { { 3, 4 }, { 3, 9 }, { 21, 9 }, { 21, 4 } } };
            paintLine(g2, roofs[index]);
        }
    }

    /**
     * Slope or gable
     */
    public static class SideKindEditor extends ChipsEditor
    {
        public SideKindEditor()
        {
            super("sidekind", new String[] { "slope", "gable" }, new Object[] { Boolean.TRUE, Boolean.FALSE });
        }

        @Override
        protected void paintChoice(Graphics2D g2, int index)
        {
            double[][][] sides = { { { 3, 13 }, { 8, 3 }, { 16, 3 }, { 21, 13 }, { 3, 13 } },
                    { { 5, 13 }, { 5, 8 }, { 12, 2 }, { 19, 8 }, { 19, 13 }, { 5, 13 } } };
            paintLine(g2, sides[index]);
        }
    }

    /**
     * The form of the roof of a dormer
     */
    public static class DormerKindEditor extends ChipsEditor
    {
        public DormerKindEditor()
        {
            super("dormerkind", new String[] { "gabled", "hipped", "shed", "shed_with_sides", "inverted", "flat", "arched" },
                    new Object[] { DormerKind.GABLED, DormerKind.HIPPED, DormerKind.SHED, DormerKind.SHED_WITH_SIDES,
                            DormerKind.INVERTED, DormerKind.FLAT, DormerKind.ARCHED });
        }

        @Override
        protected void paintChoice(Graphics2D g2, int index)
        {
            // From the front for both first ones and the wide one, else from the side upon the slope
            double[][][] dormers = { { { 6, 13 }, { 6, 8 }, { 3, 8 }, { 12, 1 }, { 21, 8 }, { 18, 8 }, { 18, 13 } },
                    { { 6, 13 }, { 6, 8 }, { 3, 8 }, { 9, 2 }, { 15, 2 }, { 21, 8 }, { 18, 8 }, { 18, 13 } },
                    { { 1, 13 }, { 8, 10 }, { 8, 6 }, { 5, 6 }, { 22, 3 } },
                    { { 4, 13 }, { 4, 8 }, { 1, 8 }, { 5, 4 }, { 19, 4 }, { 23, 8 }, { 20, 8 }, { 20, 13 } }, { { 1, 13 }, { 8, 10 }, { 8, 2 }, { 5, 1 }, { 20, 6 } },
                    { { 1, 13 }, { 8, 10 }, { 8, 4 }, { 5, 4 }, { 21, 4 } },
                    { { 6, 13 }, { 6, 8 }, { 3, 8 }, { 5, 4.5 }, { 9, 2 }, { 12, 1.5 }, { 15, 2 }, { 19, 4.5 }, { 21, 8 }, { 18, 8 }, { 18, 13 } } };
            paintLine(g2, dormers[index]);
        }
    }

    /**
     * The looks of a kind of furniture, seen from above
     */
    private abstract static class FurnitureStyleEditor extends ChipsEditor
    {
        FurnitureStyleEditor(FurnitureKind kind)
        {
            super("furniture", kind.getStyles().stream().map(Enum::name).toArray(String[]::new), kind.getStyles().toArray());
            this.kind = kind;
        }

        @Override
        protected void paintChoice(Graphics2D g2, int index)
        {
            FurnitureNode sample = new FurnitureNode(this.kind);
            sample.setStyle(this.kind.getStyles().get(index));
            new FurnitureDrawing(g2, sample).drawIcon(new Rectangle2D.Double(0, 0, 24, 14));
        }

        private final FurnitureKind kind;
    }

    /**
     * The looks of a piece of furniture: table
     */
    public static class TableStyleEditor extends FurnitureStyleEditor
    {
        public TableStyleEditor()
        {
            super(FurnitureKind.TABLE);
        }
    }

    /**
     * The looks of a piece of furniture: sofa
     */
    public static class SofaStyleEditor extends FurnitureStyleEditor
    {
        public SofaStyleEditor()
        {
            super(FurnitureKind.SOFA);
        }
    }

    /**
     * The looks of a piece of furniture: storage
     */
    public static class StorageStyleEditor extends FurnitureStyleEditor
    {
        public StorageStyleEditor()
        {
            super(FurnitureKind.STORAGE);
        }
    }

    /**
     * The looks of a piece of furniture: fireplace
     */
    public static class FireplaceStyleEditor extends FurnitureStyleEditor
    {
        public FireplaceStyleEditor()
        {
            super(FurnitureKind.FIREPLACE);
        }
    }

    /**
     * The looks of a piece of furniture: kitchen
     */
    public static class KitchenStyleEditor extends FurnitureStyleEditor
    {
        public KitchenStyleEditor()
        {
            super(FurnitureKind.KITCHEN);
        }
    }

    /**
     * The looks of what grows on the plot
     */
    public static class TreeStyleEditor extends FurnitureStyleEditor
    {
        public TreeStyleEditor()
        {
            super(FurnitureKind.TREE);
        }
    }

    /**
     * What a driveway is made of
     */
    public static class DrivewaySurfaceEditor extends ChipsEditor
    {
        public DrivewaySurfaceEditor()
        {
            super("driveway", new String[] { "gravel", "pavers", "asphalt", "grass_pavers" }, new Object[] { DrivewaySurface.GRAVEL,
                    DrivewaySurface.PAVERS, DrivewaySurface.ASPHALT, DrivewaySurface.GRASS_PAVERS });
        }

        @Override
        protected void paintChoice(Graphics2D g2, int index)
        {
            g2.setColor(DrivewaySurface.values()[index].getColor());
            g2.fill(new Rectangle2D.Double(2, 0, 20, 14));
            g2.setColor(PlanDrawing.THIN);
            g2.draw(new Rectangle2D.Double(2, 0, 20, 14));
        }
    }

    /**
     * What a fence is made of
     */
    public static class FenceKindEditor extends ChipsEditor
    {
        public FenceKindEditor()
        {
            super("fence", new String[] { "low_wall_and_panels", "panels", "wood", "wall" }, FenceKind.values());
        }

        @Override
        protected void paintChoice(Graphics2D g2, int index)
        {
            FenceKind kind = FenceKind.values()[index];
            double top = kind == FenceKind.LOW_WALL_AND_PANELS ? 9 : kind == FenceKind.WALL ? 1 : 14;
            for (double x = 3; x < 22 && kind != FenceKind.WALL; x += kind == FenceKind.WOOD ? 4.5 : 3)
            {
                g2.fill(new Rectangle2D.Double(x, 1, kind == FenceKind.WOOD ? 3.2 : 0.8, top - 1));
            }
            if (kind.isMasonry())
            {
                g2.draw(new Rectangle2D.Double(2, top, 20, 14 - top));
            }
            else
            {
                g2.draw(new Line2D.Double(2, 4, 22, 4));
            }
        }
    }

    /**
     * A volume in cubic meters
     */
    public static class CubicMeterEditor extends DecimalEditor
    {
        public CubicMeterEditor()
        {
            super(0.1, 1000, 0.1, " m\u00b3");
        }
    }

    /**
     * A number of parking spaces
     */
    public static class SpaceCountEditor extends CountEditor
    {
        public SpaceCountEditor()
        {
            super(1, 100, "");
        }
    }

    /**
     * A direction, clockwise from the top of the plans
     */
    public static class DegreesEditor extends CountEditor
    {
        public DegreesEditor()
        {
            super(0, 359, " \u00b0");
        }
    }

    /**
     * The form of a staircase, seen from above
     */
    public static class StairsKindEditor extends ChipsEditor
    {
        public StairsKindEditor()
        {
            super("stairskind", new String[] { "straight", "quarter_turn", "two_quarter_turns", "half_turn", "spiral" },
                    new Object[] { StairsKind.STRAIGHT, StairsKind.QUARTER_TURN, StairsKind.TWO_QUARTER_TURNS, StairsKind.HALF_TURN,
                            StairsKind.SPIRAL });
        }

        @Override
        protected void paintChoice(Graphics2D g2, int index)
        {
            if (index == 4)
            {
                g2.draw(new Ellipse2D.Double(5.5, 0.5, 13, 13));
                for (int i = 0; i < 4; i++)
                {
                    double angle = Math.PI * i / 4;
                    g2.draw(new Line2D.Double(12 - 6.5 * Math.cos(angle), 7 - 6.5 * Math.sin(angle), 12 + 6.5 * Math.cos(angle),
                            7 + 6.5 * Math.sin(angle)));
                }
                return;
            }
            double[][][] outlines = { { { 2, 4 }, { 22, 4 }, { 22, 10 }, { 2, 10 }, { 2, 4 } },
                    { { 4, 1 }, { 20, 1 }, { 20, 13 }, { 14, 13 }, { 14, 6 }, { 4, 6 }, { 4, 1 } },
                    { { 3, 13 }, { 3, 1 }, { 21, 1 }, { 21, 13 }, { 16, 13 }, { 16, 6 }, { 8, 6 }, { 8, 13 }, { 3, 13 } },
                    { { 3, 1 }, { 21, 1 }, { 21, 13 }, { 3, 13 }, { 3, 8 }, { 15, 8 }, { 15, 6 }, { 3, 6 }, { 3, 1 } } };
            paintLine(g2, outlines[index]);
            g2.setStroke(new BasicStroke(1f));
            double[][][] steps = { { { 6, 4, 6, 10 }, { 10, 4, 10, 10 }, { 14, 4, 14, 10 }, { 18, 4, 18, 10 } },
                    { { 7, 1, 7, 6 }, { 10.5, 1, 10.5, 6 }, { 14, 6, 20, 6 }, { 14, 9.5, 20, 9.5 } },
                    { { 3, 9.5, 8, 9.5 }, { 3, 6, 8, 6 }, { 8, 1, 8, 6 }, { 12, 1, 12, 6 }, { 16, 1, 16, 6 }, { 16, 6, 21, 6 }, { 16, 9.5, 21, 9.5 } },
                    { { 7, 1, 7, 6 }, { 11, 1, 11, 6 }, { 7, 8, 7, 13 }, { 11, 8, 11, 13 } } };
            for (double[] aStep : steps[index])
            {
                g2.draw(new Line2D.Double(aStep[0], aStep[1], aStep[2], aStep[3]));
            }
        }
    }

    /**
     * The way one turns going up
     */
    public static class StairsTurnEditor extends ChipsEditor
    {
        public StairsTurnEditor()
        {
            super("stairsturn", new String[] { "right", "left" }, new Object[] { Hand.RIGHT, Hand.LEFT });
        }

        @Override
        protected void paintChoice(Graphics2D g2, int index)
        {
            double sign = index == 0 ? 1 : -1;
            paintLine(g2, new double[][] { { 12 - 5 * sign, 13 }, { 12 - 5 * sign, 5 }, { 12 + 7 * sign, 5 }, { 12 + 3 * sign, 1 },
                    { 12 + 7 * sign, 5 }, { 12 + 3 * sign, 9 } });
        }
    }

    /**
     * How many times one goes up
     */
    public static class StepCountEditor extends CountEditor
    {
        public StepCountEditor()
        {
            super(1, 60, "");
        }
    }

    private static void paintLine(Graphics2D g2, double[][] points)
    {
        Path2D.Double line = new Path2D.Double();
        line.moveTo(points[0][0], points[0][1]);
        for (double[] aPoint : points)
        {
            line.lineTo(aPoint[0], aPoint[1]);
        }
        g2.setStroke(new BasicStroke(1.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.draw(line);
    }

    /**
     * A list of named values, any other number of centimeters typed if the choice is free
     */
    public static class RoofChoiceEditor extends PropertyEditorSupport
    {
        @Override
        public boolean supportsCustomEditor()
        {
            return true;
        }

        @Override
        public Component getCustomEditor()
        {
            RoofChoice choice = (RoofChoice) getValue();
            JComboBox<String> comboBox = new JComboBox<String>();
            choice.names().forEach(comboBox::addItem);
            comboBox.setEditable(choice.isFree());
            comboBox.setSelectedItem(getText(choice));
            comboBox.addActionListener(e -> {
                RoofChoice current = (RoofChoice) getValue();
                String typed = String.valueOf(comboBox.getSelectedItem()).trim();
                int index = current.names().indexOf(typed);
                Integer value = null;
                if (index >= 0)
                {
                    value = current.values().get(index);
                }
                else
                {
                    try
                    {
                        value = (int) Math.round(Double.parseDouble(typed.replace("cm", "").trim().replace(',', '.')));
                    }
                    catch (NumberFormatException exception)
                    {
                        comboBox.setSelectedItem(getText(current));
                        return;
                    }
                }
                if (!Objects.equals(value, current.value()))
                {
                    setValue(current.withValue(value));
                }
            });
            JPanel panel = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
            panel.setOpaque(false);
            panel.add(comboBox);
            return panel;
        }

        private String getText(RoofChoice choice)
        {
            int index = choice.values().indexOf(choice.value());
            return index >= 0 ? choice.names().get(index) : choice.value() + " cm";
        }
    }
}
