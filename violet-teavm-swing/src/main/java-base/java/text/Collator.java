package java.text;

import java.util.Comparator;
import java.util.Locale;

import com.horstmann.violet.teavm.swing.BrowserTexts;

/**
 * Sorts the texts as in a language, with the rules of the browser
 */
public class Collator implements Comparator<Object>, Cloneable
{
    public static final int PRIMARY = 0;
    public static final int SECONDARY = 1;
    public static final int TERTIARY = 2;
    public static final int IDENTICAL = 3;

    protected Collator()
    {
        this(Locale.getDefault());
    }

    private Collator(Locale locale)
    {
        this.language = locale.toLanguageTag();
    }

    public static Collator getInstance()
    {
        return new Collator();
    }

    public static Collator getInstance(Locale locale)
    {
        return new Collator(locale);
    }

    public int compare(String source, String target)
    {
        return BrowserTexts.compare(source, target, this.language, SENSITIVITIES[Math.min(this.strength, TERTIARY)]);
    }

    @Override
    public int compare(Object source, Object target)
    {
        return compare((String) source, (String) target);
    }

    public boolean equals(String source, String target)
    {
        return compare(source, target) == 0;
    }

    public int getStrength()
    {
        return this.strength;
    }

    public void setStrength(int newStrength)
    {
        this.strength = newStrength;
    }

    @Override
    public Object clone()
    {
        Collator result = new Collator();
        result.language = this.language;
        result.strength = this.strength;
        return result;
    }

    private static final String[] SENSITIVITIES = { "base", "accent", "variant" };

    private String language;
    private int strength = TERTIARY;
}
