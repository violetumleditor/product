package com.horstmann.violet.teavm.swing.supplements;

import com.horstmann.violet.teavm.swing.Supplement;

@Supplement("java.util.Enumeration")
final class EnumerationSupplement
{
    static java.util.Iterator<Object> asIterator(java.util.Enumeration<Object> enumeration)
    {
        return new java.util.Iterator<Object>()
        {
            @Override
            public boolean hasNext()
            {
                return enumeration.hasMoreElements();
            }

            @Override
            public Object next()
            {
                return enumeration.nextElement();
            }
        };
    }
}
