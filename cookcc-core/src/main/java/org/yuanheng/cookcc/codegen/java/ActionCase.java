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
