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

import java.util.Set;
import java.util.regex.Pattern;

import org.yuanheng.cookcc.doc.GrammarDoc;
import org.yuanheng.cookcc.doc.RhsDoc;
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
