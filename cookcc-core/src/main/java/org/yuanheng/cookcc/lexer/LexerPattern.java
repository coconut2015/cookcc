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
package org.yuanheng.cookcc.lexer;

import java.util.Collections;
import java.util.List;

import org.yuanheng.cookcc.doc.PatternGroup;

class LexerPattern
{
    private final boolean m_bol;
    private final ChainPattern m_pattern;
    private final ChainPattern m_trailPattern;
    // the lengths of the two parts, once setCharacters () has worked them out
    private int m_length;
    private int m_trailLength;
    private int m_precedence;
    private List<PatternGroup> m_groups = Collections.emptyList ();

    public LexerPattern (ChainPattern pattern, ChainPattern trailPattern, boolean bol, boolean eol)
    {
        m_pattern = pattern;
        m_bol = bol;
        if (eol)
        {
            if (trailPattern == null)
            {
                trailPattern = new ChainPattern (new CharPattern ('\n'));
            }
            else
            {
                trailPattern.addPattern (new CharPattern ('\n'));
            }
        }
        m_trailPattern = trailPattern;
    }

    /**
     * Sets how the pattern reads characters, which its lengths depend on.
     *
     * @param   ccl
     *          the character set of the lexer.
     * @param   nocase
     *          whether the pattern ignores case.
     */
    void setCharacters (CCL ccl, boolean nocase)
    {
        m_length = m_pattern.getLength (ccl, nocase);
        m_trailLength = m_trailPattern == null ? 0 : m_trailPattern.getLength (ccl, nocase);
    }

    public boolean requiresPreprocessing ()
    {
        return m_trailPattern != null || m_pattern.hasSubExpression ();
    }

    public int getTrailContext ()
    {
        if (m_trailPattern == null)
            return 0;
        if (isVariableTrail ())
        {
            return NFA.TRAIL_VAR;
        }
        // a pattern such as a{0} has the length 0
        if (m_length > 0 || m_length == 0 && m_trailLength < 0)
        {
            return NFA.getTrailContext (m_length, true, false);
        }
        if (!isTrailWholeChars ())
            return NFA.getTrailContext (m_trailLength, false, true);
        if (m_pattern.getCharCount () > 0)
            return NFA.getTrailContext (m_pattern.getCharCount (), true, false);
        return NFA.getTrailContext (m_trailPattern.getCharCount (), false, true);
    }

    /**
     * Checks if neither the pattern nor its trailing context has a fixed
     * length, in <code>char</code>s or in whole characters.  The generated
     * lexer then finds where the pattern ends with the tables from
     * {@link #getTrailTables(CCL, boolean, long, String)}.
     *
     * @return  true if neither part has a fixed length.
     */
    public boolean isVariableTrail ()
    {
        return m_trailPattern != null &&
               m_length < 0 && m_pattern.getCharCount () < 0 &&
               m_trailLength < 0 && m_trailPattern.getCharCount () < 0;
    }

    /**
     * Checks if the pattern before the trailing context can match the empty
     * string.  A match of the whole pattern then can leave no text, and the
     * lexer matches the same place again and again.
     *
     * @param   ccl
     *          the character set of the lexer.
     * @param   nocase
     *          whether the pattern ignores case.
     * @return  true if there is trailing context and the pattern before it
     *          can match the empty string.
     */
    public boolean isHeadEmpty (CCL ccl, boolean nocase)
    {
        if (m_trailPattern == null || m_length > 0)
        {
            return false;
        }
        return new TrailSplitter (ccl, 0, null).matchesEmpty (m_pattern, nocase);
    }

    /**
     * Builds the tables that find where the pattern ends in a match that
     * includes its trailing context.
     *
     * @param   ccl
     *          the character set of the lexer.
     * @param   nocase
     *          whether the pattern ignores case.
     * @param   lineNumber
     *          the line number of the pattern, for errors.
     * @param   input
     *          the pattern, for errors.
     * @return  the DFA of the pattern, which reads forward, and the DFA of
     *          the trailing context, which reads backward.  See
     *          {@link TrailSplitter}.
     */
    public String[] getTrailTables (CCL ccl, boolean nocase, long lineNumber, String input)
    {
        TrailSplitter splitter = new TrailSplitter (ccl, lineNumber, input);
        return new String[] { splitter.buildForward (m_pattern, nocase), splitter.buildBackward (m_trailPattern, nocase) };
    }

    /**
     * Checks if the length in the trailing context is in whole characters,
     * which can be one or two <code>char</code>s, or one to four bytes, each.
     *
     * @return  true if neither part has a fixed number of <code>char</code>s,
     *          but one has a fixed number of characters.
     */
    public boolean isTrailWholeChars ()
    {
        return m_trailPattern != null && m_length < 0 && m_trailLength < 0 &&
               (m_pattern.getCharCount () > 0 || m_trailPattern.getCharCount () >= 0);
    }

    public int getPrecedence ()
    {
        return m_precedence;
    }

    public void setPrecedence (int precedence)
    {
        m_precedence = precedence;
    }

    public List<PatternGroup> getGroups ()
    {
        return m_groups;
    }

    public void setGroups (List<PatternGroup> groups)
    {
        m_groups = groups;
    }

    public boolean isBol ()
    {
        return m_bol;
    }

    public ChainPattern getPattern ()
    {
        return m_pattern;
    }

    @Override
    public String toString ()
    {
        StringBuffer buffer = new StringBuffer ();
        if (m_bol)
            buffer.append ('^');
        buffer.append (m_pattern);
        if (m_trailPattern != null)
        {
            boolean isEol = false;
            if (m_trailPattern.size () == 1)
            {
                Pattern pattern = m_trailPattern.getFirstPattern ();
                if (pattern instanceof CharPattern)
                {
                    if (((CharPattern)pattern).getChar () == '\n')
                    {
                        isEol = true;
                        buffer.append ('$');
                    }
                }
            }
            if (!isEol)
                buffer.append ('/').append (m_trailPattern);
        }
        return m_pattern.toString ();
    }

    public int getLength ()
    {
        return m_length;
    }

    public boolean hasSubExpression ()
    {
        return m_pattern.hasSubExpression ();
    }

    public NFA constructNFA (NFAFactory factory, int caseValue, long lineNumber, boolean nocase)
    {
        NFA start = factory.createNFA ();
        start.caseValue = caseValue;
        start.lineNumber = lineNumber;
        start.precedence = m_precedence;
        start.trailContext = getTrailContext ();
        start.nocase = nocase;

        NFA end = m_pattern.constructNFA (factory, start);
        if (m_trailPattern != null)
        {
            m_trailPattern.constructNFA (factory, end);
        }

        return start;
    }
}
