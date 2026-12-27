/*
 * Copyright (c) 2026, Heng Yuan
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package org.yuanheng.cookcc.codegen.java;

import java.text.MessageFormat;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

import org.yuanheng.cookcc.doc.GrammarDoc;
import org.yuanheng.cookcc.doc.RhsDoc;
import org.yuanheng.cookcc.parser.Production;
import org.yuanheng.cookcc.util.ActionUtils;

/**
 * The action of a parser rule, for the template.
 *
 * @author  Heng Yuan
 * @since   1.0.0
 */
public class ActionCase
{
    // a value that has a format.  $$ has none.
    private final static Pattern VALUE = Pattern.compile ("\\$[0-9]");

    /** The parser has to run the action. */
    final static int RUN = 0;
    /** The value of the rule is that of its only symbol. */
    final static int PASS_VALUE = 1;
    /** The rule has one symbol, and no value. */
    final static int PASS_NULL = 2;

    private final GrammarDoc m_grammar;
    private final RhsDoc m_rhs;
    private final int m_index;

    ActionCase (GrammarDoc grammar, RhsDoc rhs, int index)
    {
        m_grammar = grammar;
        m_rhs = rhs;
        m_index = index;
    }

    /**
     * @return  whether the action has a return with a value, which ends the parser.
     */
    boolean isReturningValue ()
    {
        return m_grammar.getType () == 'n' && ActionUtils.returnsValue (m_rhs.getAction ());
    }

    /**
     * Checks if the action may use local variables of parserprolog.
     *
     * @param   names
     *          the names of the variables.
     * @param   formats
     *          whether a format for the values, such as $1, has one of the names.
     * @return  true if the action has to be in yyParse ().
     */
    boolean isUsing (Set<String> names, boolean formats)
    {
        if (m_grammar.getType () != 'n')
        {
            return false;
        }
        String action = m_rhs.getAction ();
        return (formats && VALUE.matcher (action).find ()) || ActionUtils.hasName (action, names);
    }

    /**
     * Finds out if the parser can replace the symbol of the rule without running
     * the action.
     *
     * @param   size
     *          the number of symbols of the rule.
     * @param   formats
     *          the formats for the values of the symbols.
     * @return  {@link #PASS_VALUE}, {@link #PASS_NULL} or {@link #RUN}.
     */
    int getPassed (int size, Map<Integer, MessageFormat> formats)
    {
        if (size != 1)
        {
            return RUN;
        }
        switch (m_grammar.getType ())
        {
            case 'n':
                if (ActionUtils.isEmpty (m_rhs.getAction ()))
                {
                    return PASS_NULL;
                }
                return ActionUtils.passesValue (m_rhs.getAction ()) && !hasFormat (formats) ? PASS_VALUE : RUN;
            case '?':
            case '|':
                return PASS_VALUE;
            default:
                // the rules for * and + make a list
                return RUN;
        }
    }

    /**
     * Checks if $1 has a format, which can change the value, or be a cast that
     * fails.
     */
    private boolean hasFormat (Map<Integer, MessageFormat> formats)
    {
        Production production = (Production)m_rhs.getProperty ("Production");
        return formats.containsKey (production.getProduction ()[0]);
    }

    public GrammarDoc getGrammar ()
    {
        return m_grammar;
    }

    public RhsDoc getRhs ()
    {
        return m_rhs;
    }

    /**
     * @return  the index of the right hand side in the grammar.
     */
    public int getIndex ()
    {
        return m_index;
    }
}
