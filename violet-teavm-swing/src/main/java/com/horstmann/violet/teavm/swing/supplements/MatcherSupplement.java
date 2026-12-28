package com.horstmann.violet.teavm.swing.supplements;

import com.horstmann.violet.teavm.swing.Supplement;

@Supplement("java.util.regex.Matcher")
final class MatcherSupplement
{
    static java.util.regex.Matcher appendReplacement(java.util.regex.Matcher matcher, StringBuilder builder, String replacement)
    {
        StringBuffer buffer = new StringBuffer();
        matcher.appendReplacement(buffer, replacement);
        builder.append(buffer);
        return matcher;
    }

    static StringBuilder appendTail(java.util.regex.Matcher matcher, StringBuilder builder)
    {
        return builder.append(matcher.appendTail(new StringBuffer()));
    }

    static String replaceAll(java.util.regex.Matcher matcher,
            java.util.function.Function<java.util.regex.MatchResult, String> replacer)
    {
        matcher.reset();
        StringBuffer buffer = new StringBuffer();
        while (matcher.find())
        {
            matcher.appendReplacement(buffer, replacer.apply(matcher));
        }
        return matcher.appendTail(buffer).toString();
    }
}
