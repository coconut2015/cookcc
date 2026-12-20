/*
 * Copyright (c) 2008-2026, Heng Yuan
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
package org.yuanheng.cookcc.input.xml;

import org.yuanheng.cookcc.doc.GrammarDoc;
import org.yuanheng.cookcc.doc.ParserDoc;
import org.yuanheng.cookcc.doc.RhsDoc;

import cookxml.core.interfaces.NoAdd;

/**
 * @author  Heng Yuan
 */
public class GrammarHelper implements NoAdd
{
    private final ParserDoc m_parser;
    private GrammarDoc m_grammar;
    private String m_id;

    public GrammarHelper (ParserDoc lexer)
    {
        m_parser = lexer;
    }

    public void setRule (String rule)
    {
        m_grammar = m_parser.getGrammar (rule);
    }

    /**
     * Sets the id of a &lt;grammar&gt; element.  Its productions that have no
     * id of their own get it.  The id is not kept on the grammar itself,
     * because several &lt;grammar&gt; elements can add to one nonterminal.
     *
     * @param   id
     *          the id, or null for none.
     */
    public void setCallerId (String id)
    {
        m_id = id;
    }

    public void add (RhsDoc rhs)
    {
        checkRule ();
        if (rhs.getCallerId () == null)
        {
            rhs.setCallerId (m_id);
        }
        m_grammar.addRhs (rhs);
    }

    /**
     * Checks that the grammar has a name.
     */
    void checkRule ()
    {
        if (m_grammar == null)
        {
            throw new IllegalArgumentException ("<grammar> needs a rule attribute");
        }
    }

    public GrammarDoc getGrammar ()
    {
        return m_grammar;
    }
}
