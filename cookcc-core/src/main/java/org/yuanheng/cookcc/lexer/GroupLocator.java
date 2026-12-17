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
package org.yuanheng.cookcc.lexer;

import java.util.ArrayList;
import java.util.List;

import org.yuanheng.cookcc.doc.PatternGroup;
import org.yuanheng.cookcc.exception.LexerException;

/**
 * Works out where the named groups of a pattern are in the matched text.
 * The DFA only tells where the whole match ends, so each end of a group has
 * to be at a fixed distance from the start or from the end of the match.
 *
 * @author  Heng Yuan
 * @since   1.0.0
 */
class GroupLocator
{
    /** the distance is not fixed */
    private final static int VARIABLE = -1;

    private final long m_lineNumber;
    private final String m_input;
    private final List<PatternGroup> m_groups = new ArrayList<PatternGroup> ();

    /**
     * @param   lineNumber  the line number of the pattern, for error messages.
     * @param   input       the text of the pattern, for error messages.
     */
    GroupLocator (long lineNumber, String input)
    {
        m_lineNumber = lineNumber;
        m_input = input;
    }

    /**
     * Finds the named groups in a pattern.
     *
     * @param   pattern the pattern, without its trailing context.
     * @return  the groups, in the order that they start.
     * @throws  LexerException  if the position of a group is not fixed, or
     *                          if two groups have the same name.
     */
    List<PatternGroup> locate (Pattern pattern)
    {
        locate (pattern, 0, 0);
        return m_groups;
    }

    /**
     * Finds the named groups in a part of the pattern.
     *
     * @param   pattern the part of the pattern.
     * @param   before  the length of the text before it, or VARIABLE.
     * @param   after   the length of the text after it, or VARIABLE.
     */
    private void locate (Pattern pattern, int before, int after)
    {
        if (!pattern.hasSubExpression ())
        {
            return;
        }
        if (pattern instanceof GroupPattern)
        {
            GroupPattern group = (GroupPattern)pattern;
            addGroup (group, before, after);
            locate (group.getPattern (), before, after);
        }
        else if (pattern instanceof ChainPattern)
        {
            List<Pattern> patterns = ((ChainPattern)pattern).getPatterns ();
            int[] afters = new int[patterns.size ()];
            for (int i = patterns.size () - 1; i >= 0; --i)
            {
                afters[i] = after;
                after = add (after, patterns.get (i).getLength ());
            }
            for (int i = 0; i < afters.length; ++i)
            {
                locate (patterns.get (i), before, afters[i]);
                before = add (before, patterns.get (i).getLength ());
            }
        }
        else
        {
            throw error ("named groups cannot be used inside |, *, +, ? or {n}");
        }
    }

    private void addGroup (GroupPattern group, int before, int after)
    {
        for (PatternGroup other : m_groups)
        {
            if (other.getName ().equals (group.getName ()))
            {
                throw error ("duplicate group name " + group.getName ());
            }
        }
        int length = group.getLength ();
        int startFromEnd = add (after, length);
        int endFromStart = add (before, length);
        if ((before == VARIABLE && startFromEnd == VARIABLE) ||
            (after == VARIABLE && endFromStart == VARIABLE))
        {
            throw error ("the position of group " + group.getName () + " is not fixed.  Each end of a group must be"
                         + " at a fixed distance from the start or the end of the match");
        }
        boolean startAtEnd = before == VARIABLE;
        boolean endAtEnd = endFromStart == VARIABLE;
        m_groups.add (new PatternGroup (group.getName (),
                                        startAtEnd ? startFromEnd : before, startAtEnd,
                                        endAtEnd ? after : endFromStart, endAtEnd));
    }

    private static int add (int length1, int length2)
    {
        return length1 == VARIABLE || length2 == VARIABLE ? VARIABLE : length1 + length2;
    }

    private LexerException error (String msg)
    {
        return new LexerException (m_lineNumber, m_input, msg);
    }
}
