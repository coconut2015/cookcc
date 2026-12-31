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
package org.yuanheng.cookcc.doc;

import java.util.HashSet;
import java.util.LinkedList;
import java.util.StringTokenizer;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * @author  Heng Yuan
 */
public class RuleDoc extends TreeDoc
{
    /** The internal pattern for surrogates that are not part of a pair. */
    public final static String SURROGATE_PATTERN = "[\\ud800-\\udfff]";
    /**
     * The internal pattern for bytes that are not part of a UTF-8 character.
     * It stands for these bytes, not for the characters from U+0080 to U+00FF.
     */
    public final static String MALFORMED_PATTERN = "[\\x80-\\xff]";
    /** The internal pattern for the end of the input. */
    public final static String EOF_PATTERN = "<<EOF>>";

    /**
     * There are two internal rules:
     * &lt;&lt;EOF&gt;&gt;
     * for dealing with unexpected end of the file and
     * .|\n
     * that covers all characters.  This two internal rules ensures that
     * all inputs have some meaningful action.  In a Unicode lexer, they also
     * cover the surrogates that are not part of a pair, which .|\n does not.
     * In a UTF-8 lexer, they cover the bytes that are not part of a character.
     *
     * @param   lexer
     *          the parent LexerDoc
     * @param   unicode
     *          whether the lexer reads Unicode characters
     * @param   utf8
     *          whether the lexer matches UTF-8 bytes
     * @return  a rule that covers the internal patterns.
     */
    public static RuleDoc createInternalRule (LexerDoc lexer, boolean unicode, boolean utf8)
    {
        RuleDoc rule = new RuleDoc (lexer);
        rule.setInternal ();
        rule.addInternalPattern (".|\\n");
        if (unicode)
        {
            rule.addInternalPattern (SURROGATE_PATTERN);
        }
        if (utf8)
        {
            rule.addInternalPattern (MALFORMED_PATTERN);
        }
        rule.addInternalPattern (EOF_PATTERN);
        return rule;
    }

    // atomic, so that grammars read on different threads at the same time get unique ids
    private final static AtomicInteger s_count = new AtomicInteger ();

    private final LexerDoc m_lexer;
    private final int m_id;

    private final LinkedList<PatternDoc> m_patterns = new LinkedList<PatternDoc> ();

    private String m_action = "";
    private HashSet<LexerStateDoc> m_states = new HashSet<LexerStateDoc> ();

    private boolean m_internal;

    public RuleDoc (LexerDoc lexer)
    {
        m_lexer = lexer;
        m_id = s_count.getAndIncrement ();
    }

    /**
     * The order of the rule is important, so it is necessary to have a sequential id
     * that determines the order of the rules.
     *
     * @return  the sequential id of the rule.
     */
    public int getId ()
    {
        return m_id;
    }

    public void addPattern (PatternDoc pattern)
    {
        if (pattern.getCallerId () == null)
        {
            pattern.setCallerId (getCallerId ());
        }
        m_patterns.add (pattern);
    }

    /**
     * Sets the id of the rule.  Its patterns that have no id of their own
     * get it too.
     *
     * @param   id
     *          the id, or null for none.
     */
    @Override
    public void setCallerId (String id)
    {
        for (PatternDoc pattern : m_patterns)
        {
            if (pattern.getCallerId () == null || pattern.getCallerId ().equals (getCallerId ()))
            {
                pattern.setCallerId (id);
            }
        }
        super.setCallerId (id);
    }

    private void addInternalPattern (String text)
    {
        PatternDoc pattern = new PatternDoc (true);
        pattern.setPattern (text);
        pattern.setInternal ();
        addPattern (pattern);
    }

    public PatternDoc[] getPatterns ()
    {
        return m_patterns.toArray (new PatternDoc[m_patterns.size ()]);
    }

    public void setAction (String action)
    {
        if (action == null)
            action = "";
        m_action = action;
    }

    public String getAction ()
    {
        return m_action;
    }

    /**
     * Add a comma separated list of states that this pattern applies to.
     *
     * @param   states
     *          a comma separated list of states
     */
    public void addStates (String states)
    {
        StringTokenizer tokenizer = new StringTokenizer (states, ", ");
        while (tokenizer.hasMoreTokens ())
        {
            String tok = tokenizer.nextToken ().trim ();
            if (tok.length () == 0)
                continue;
            LexerStateDoc lexerState = m_lexer.getLexerState (tok);
            if (!m_states.contains (lexerState))
            {
                m_states.add (lexerState);
                lexerState.addRule (this);
            }
        }
    }

    public LexerStateDoc[] getStates ()
    {
        return m_states.toArray (new LexerStateDoc[m_states.size ()]);
    }

    public boolean getInternal ()
    {
        return m_internal;
    }

    private void setInternal ()
    {
        m_internal = true;
    }
}
