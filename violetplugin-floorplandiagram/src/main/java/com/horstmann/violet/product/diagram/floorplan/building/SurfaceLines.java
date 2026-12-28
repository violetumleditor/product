package com.horstmann.violet.product.diagram.floorplan.building;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The lines of a table of surfaces: those made from the plans, and what the user changed in them. A cell never typed in keeps
 * following the plans, so does a line added by a new room. Never changed itself: each correction gives a new value.
 *
 * @param automatic the lines made from the plans
 * @param corrections what the user changed, in the order of the table; none while the table is as made from the plans
 */
public record SurfaceLines(List<Row> automatic, List<Correction> corrections)
{
    enum Style
    {
        TITLE, ROOM, TOTAL, BUILDING_TOTAL
    }

    /**
     * A line made from the plans
     *
     * @param key says which line it is, whatever its name
     * @param counted for a room, the first letters of the totals it counts in; for a total, what it adds up; else empty
     * @param surface in cm², at least 1.80 m high; null for a title or a total
     * @param floor in cm², the whole floor
     */
    record Row(String key, Style style, String name, String counted, Double surface, Double floor)
    {
    }

    /**
     * What the user typed on a line, empty where nothing was
     *
     * @param key of a line made from the plans, or of a line of the user's
     */
    record Correction(String key, String name, String surface, String floor, boolean isRemoved)
    {
        boolean isOwnLine()
        {
            return this.key.startsWith(OWN_LINE);
        }

        private boolean isNothing()
        {
            return !isOwnLine() && !this.isRemoved && this.name.isEmpty() && this.surface.isEmpty() && this.floor.isEmpty();
        }
    }

    /**
     * A line as it is shown
     */
    record Line(Style style, String name, String surface, String floor, Correction correction)
    {
    }

    /**
     * @return the lines shown, from the top; the totals add up what is shown above them, but for the lines the user added
     */
    List<Line> getLines()
    {
        Map<String, Row> rows = new HashMap<String, Row>();
        this.automatic.forEach(aRow -> rows.put(aRow.key(), aRow));
        List<Correction> shown = getEveryCorrection();
        shown.removeIf(Correction::isRemoved);
        List<Line> lines = new ArrayList<Line>();
        for (Correction aCorrection : shown)
        {
            Row row = rows.get(aCorrection.key());
            if (row == null)
            {
                lines.add(new Line(Style.ROOM, aCorrection.name(), aCorrection.surface(), aCorrection.floor(), aCorrection));
                continue;
            }
            String surface = "";
            String floor = "";
            if (row.style() != Style.TITLE)
            {
                surface = PlanDrawing.formatArea(row.surface() != null ? row.surface() : getTotal(row, shown, rows, false));
                floor = PlanDrawing.formatArea(row.floor() != null ? row.floor() : getTotal(row, shown, rows, true));
            }
            lines.add(new Line(row.style(), aCorrection.name().isEmpty() ? row.name() : aCorrection.name(),
                    aCorrection.surface().isEmpty() ? surface : aCorrection.surface(),
                    aCorrection.floor().isEmpty() ? floor : aCorrection.floor(), aCorrection));
        }
        return lines;
    }

    private double getTotal(Row total, List<Correction> shown, Map<String, Row> rows, boolean isFloor)
    {
        double sum = 0;
        for (Correction aCorrection : shown)
        {
            Row row = rows.get(aCorrection.key());
            if (row != null && row.style() == Style.ROOM && row.counted().startsWith(total.counted()))
            {
                String typed = isFloor ? aCorrection.floor() : aCorrection.surface();
                sum += typed.isEmpty() ? isFloor ? row.floor() : row.surface() : parse(typed);
            }
        }
        return sum;
    }

    /**
     * @return the surface a text begins with, in cm², 0 if none
     */
    private double parse(String text)
    {
        Matcher matcher = NUMBER.matcher(text.replaceAll("[\\s\u00a0\u202f]", ""));
        return matcher.lookingAt() ? Double.parseDouble(matcher.group().replace(',', '.')) * 10000 : 0;
    }

    /**
     * @return a correction for each line, removed ones included, most of them changing nothing: those of the user in their order, the
     *         lines added to the plans since then after the one they follow there
     */
    private List<Correction> getEveryCorrection()
    {
        Set<String> keys = new LinkedHashSet<String>();
        this.automatic.forEach(aRow -> keys.add(aRow.key()));
        List<Correction> all = new ArrayList<Correction>(this.corrections);
        all.removeIf(aCorrection -> !aCorrection.isOwnLine() && !keys.contains(aCorrection.key()));
        int at = 0;
        for (String aKey : keys)
        {
            int found = find(all, aKey);
            if (found < 0)
            {
                all.add(at, new Correction(aKey, "", "", "", false));
                found = at;
            }
            at = found + 1;
        }
        return all;
    }

    private int find(List<Correction> list, String key)
    {
        for (int i = 0; i < list.size(); i++)
        {
            if (list.get(i).key().equals(key))
            {
                return i;
            }
        }
        return -1;
    }

    private SurfaceLines with(List<Correction> newCorrections)
    {
        List<String> order = this.automatic.stream().map(Row::key).toList();
        boolean isUntouched = newCorrections.stream().allMatch(Correction::isNothing)
                && newCorrections.stream().map(Correction::key).toList().equals(order);
        return new SurfaceLines(this.automatic, isUntouched ? List.of() : List.copyOf(newCorrections));
    }

    /**
     * @param line rank of a line shown
     * @param column 0 for its name, 1 for its surface, 2 for its whole floor
     * @param text typed; empty = made from the plans again
     */
    SurfaceLines type(int line, int column, String text)
    {
        List<Correction> all = getEveryCorrection();
        int at = all.indexOf(getLines().get(line).correction());
        Correction old = all.get(at);
        Correction plain = new Correction(old.key(), column == 0 ? "" : old.name(), column == 1 ? "" : old.surface(), column == 2 ? "" : old.floor(),
                false);
        all.set(at, plain);
        // Typed as it was: it keeps following the plans
        Line followed = with(all).getLines().get(line);
        String typed = text.trim();
        String made = column == 0 ? followed.name() : column == 1 ? followed.surface() : followed.floor();
        if (!typed.equals(made))
        {
            all.set(at, new Correction(old.key(), column == 0 ? typed : old.name(), column == 1 ? complete(typed) : old.surface(),
                    column == 2 ? complete(typed) : old.floor(), false));
        }
        return with(all);
    }

    /**
     * @return a number written as the other surfaces, any other text as it is
     */
    private String complete(String typed)
    {
        String number = typed.replaceAll("[\\s\u00a0\u202f]", "").replaceAll("m(²|2)$", "");
        return NUMBER.matcher(number).matches() ? PlanDrawing.formatArea(parse(number)) : typed;
    }

    SurfaceLines remove(int line)
    {
        List<Correction> all = getEveryCorrection();
        Correction old = getLines().get(line).correction();
        int at = all.indexOf(old);
        if (old.isOwnLine())
        {
            all.remove(at);
        }
        else
        {
            all.set(at, new Correction(old.key(), old.name(), old.surface(), old.floor(), true));
        }
        return with(all);
    }

    /**
     * Adds a line of the user's after another one, -1 to put it at the end
     */
    SurfaceLines add(int line)
    {
        List<Correction> all = getEveryCorrection();
        int at = line < 0 ? all.size() : all.indexOf(getLines().get(line).correction()) + 1;
        all.add(at, new Correction(OWN_LINE + UUID.randomUUID().toString().substring(0, 8), "", "", "", false));
        return with(all);
    }

    /**
     * Moves a line up (-1) or down (1), beyond the next line shown
     */
    SurfaceLines move(int line, int step)
    {
        List<Line> lines = getLines();
        if (line + step < 0 || line + step >= lines.size())
        {
            return this;
        }
        List<Correction> all = getEveryCorrection();
        Correction moved = lines.get(line).correction();
        all.remove(moved);
        int at = all.indexOf(lines.get(line + step).correction());
        all.add(step < 0 ? at : at + 1, moved);
        return with(all);
    }

    /**
     * @return the table as made from the plans
     */
    SurfaceLines reset()
    {
        return new SurfaceLines(this.automatic, List.of());
    }

    /**
     * @return the corrections as they are saved: "key|name|surface|floor|x" separated by ";"; null for none
     */
    String write()
    {
        List<String> items = new ArrayList<String>();
        for (Correction c : this.corrections)
        {
            items.add(escape(c.key()) + "|" + escape(c.name()) + "|" + escape(c.surface()) + "|" + escape(c.floor()) + "|" + (c.isRemoved() ? "x" : ""));
        }
        return items.isEmpty() ? null : String.join(";", items);
    }

    static List<Correction> read(String saved)
    {
        List<Correction> corrections = new ArrayList<Correction>();
        for (String anItem : saved == null || saved.isEmpty() ? new String[0] : saved.split(";"))
        {
            String[] parts = anItem.split("\\|", -1);
            if (parts.length >= 4)
            {
                corrections.add(new Correction(unescape(parts[0]), unescape(parts[1]), unescape(parts[2]), unescape(parts[3]),
                        parts.length > 4 && parts[4].equals("x")));
            }
        }
        return corrections;
    }

    private static String escape(String text)
    {
        return text.replace("%", "%25").replace("|", "%7C").replace(";", "%3B");
    }

    private static String unescape(String text)
    {
        return text.replace("%7C", "|").replace("%3B", ";").replace("%25", "%");
    }

    private static final String OWN_LINE = "+";

    private static final Pattern NUMBER = Pattern.compile("\\d+([.,]\\d+)?");
}
