package org.yuanheng.cookcc.parser.ast;

import java.util.ArrayList;

import org.yuanheng.cookcc.doc.ParserDoc;

/**
 * @author  Heng Yuan
 */
public abstract class InternalSymbol extends AbstractSymbol
{
    private final Symbol m_symbol;
    private boolean m_added;

    public InternalSymbol (Symbol symbol)
    {
        super (symbol.getName ());
        m_symbol = symbol;
    }

    Symbol getSymbol ()
    {
        return m_symbol;
    }

    @Override
    public int getValue (SymbolLibrary library, long lineNumber)
    {
        return m_symbol.getValue (library, lineNumber);
    }

    @Override
    public boolean isInternal ()
    {
        return true;
    }

    /**
     * Adds the helper rules of this symbol, the first time only.  The symbol can
     * be in more than one rule: X+ has a rule for the first X and one for the
     * others.
     */
    @Override
    public final void addNewRules (ArrayList<SingleRule> rules, SymbolLibrary library, long lineNumber, ParserDoc parserDoc, ProductionCounter counter)
    {
        if (m_added)
        {
            return;
        }
        m_added = true;
        addHelperRules (rules, library, lineNumber, parserDoc, counter);
    }

    /**
     * Adds the helper rules that the operator stands for.
     *
     * @param   rules
     *          the list to add the rules to.
     * @param   library
     *          the symbols of the grammar.
     * @param   lineNumber
     *          the line number of the rule that has the operator.
     * @param   parserDoc
     *          the parser specification, which gets the rules too.
     * @param   counter
     *          the counter for the rule numbers.
     */
    abstract void addHelperRules (ArrayList<SingleRule> rules, SymbolLibrary library, long lineNumber, ParserDoc parserDoc, ProductionCounter counter);
}
