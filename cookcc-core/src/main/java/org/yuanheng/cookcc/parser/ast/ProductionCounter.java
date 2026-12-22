package org.yuanheng.cookcc.parser.ast;

import org.yuanheng.cookcc.exception.ParserException;

/**
 * @author  Heng Yuan
 */
public class ProductionCounter
{
    private short m_count;

    public ProductionCounter ()
    {
    }

    /**
     * Gets the number for a new rule.
     *
     * @param   lineNumber
     *          the line number of the rule.
     * @return  the number, starting from 1.
     * @throws  ParserException
     *          if there are more rules than the tables can store.
     */
    public short newId (long lineNumber)
    {
        if (m_count == Short.MAX_VALUE)
        {
            // the first number is for the start rule that CookCC adds
            throw new ParserException (lineNumber, "the grammar has more than " + (Short.MAX_VALUE - 1) +
                                       " rules, including those that ?, *, + and | add");
        }
        return ++m_count;
    }

    public short getCount ()
    {
        return m_count;
    }
}
