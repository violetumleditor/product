package com.horstmann.violet.teavm.swing.supplements;

import java.text.DecimalFormatSymbols;

import com.horstmann.violet.teavm.swing.Supplement;

/** Only read by the formatters of the text fields, to know which characters a number may hold: no field for amounts of money */
@Supplement("java.text.DecimalFormatSymbols")
final class DecimalFormatSymbolsSupplement
{
    static String getCurrencySymbol(DecimalFormatSymbols symbols)
    {
        return "";
    }

    static String getInternationalCurrencySymbol(DecimalFormatSymbols symbols)
    {
        return "";
    }
}
