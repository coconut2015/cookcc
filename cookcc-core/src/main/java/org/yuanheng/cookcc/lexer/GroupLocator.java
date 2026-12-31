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

import java.util.*;

import org.yuanheng.cookcc.doc.GroupPosition;
import org.yuanheng.cookcc.doc.PatternGroup;
import org.yuanheng.cookcc.exception.LexerException;

/**
 * Works out where the named groups of a pattern are in the matched text.
 * <p>
 * The DFA only tells where the whole match ends.  The pattern is therefore
 * split into the items that follow each other, and the position between two
 * items is found in one of these ways:
 * <ul>
 * <li>It is a fixed distance from the start or the end of the match.</li>
 * <li>It is a fixed distance after another position that is known.</li>
 * <li>The characters that can follow it cannot be in the items between it and
 * an earlier position that is known.  Then it is at the first of these
 * characters, which the generated lexer scans for.</li>
 * </ul>
 * Each of these has only one possible result, so it does not matter how the
 * match is divided between the items.
 *
 * @author  Heng Yuan
 * @since   1.0.0
 */
class GroupLocator
{
    /** the length is not fixed */
    private final static int VARIABLE = -1;

    private final CCL m_ccl;
    private final long m_lineNumber;
    private final String m_input;
    private final boolean m_nocase;

    /**
     * The index of the first item of each group, and the index after its last
     * item.  The groups are in the order that they start.
     */
    private final Map<String, int[]> m_ranges = new LinkedHashMap<String, int[]> ();
    private final List<Pattern> m_items = new ArrayList<Pattern> ();
    /** whether each item ignores case */
    private final BitSet m_nocaseItems = new BitSet ();
    /** the length of each item in bytes or chars */
    private final List<Integer> m_lengths = new ArrayList<Integer> ();

    /**
     * @param   ccl
     *          the character set of the lexer.
     * @param   lineNumber
     *          the line number of the pattern, for error messages.
     * @param   input
     *          the text of the pattern, for error messages.
     * @param   nocase
     *          whether the pattern ignores case.
     */
    GroupLocator (CCL ccl, long lineNumber, String input, boolean nocase)
    {
        m_ccl = ccl;
        m_lineNumber = lineNumber;
        m_input = input;
        m_nocase = nocase;
    }

    /**
     * Finds the named groups in a pattern.
     *
     * @param   pattern
     *          the pattern, without its trailing context.
     * @return  the groups, in the order that they start.
     * @throws  LexerException
     *          if the position of a group cannot be found, or if two groups have the same name.
     */
    List<PatternGroup> locate (Pattern pattern)
    {
        if (!pattern.hasSubExpression ())
        {
            return Collections.emptyList ();
        }
        addItems (pattern, m_nocase);
        GroupPosition[] positions = getFixedPositions ();
        for (int[] range : m_ranges.values ())
        {
            if (positions[range[0]] == null || positions[range[1]] == null)
            {
                findPositions (positions);
                break;
            }
        }
        List<PatternGroup> groups = new ArrayList<PatternGroup> ();
        for (Map.Entry<String, int[]> entry : m_ranges.entrySet ())
        {
            String name = entry.getKey ();
            int[] range = entry.getValue ();
            groups.add (new PatternGroup (name,
                                          getPosition (positions, range[0], "start", name),
                                          getPosition (positions, range[1], "end", name)));
        }
        return groups;
    }

    private GroupPosition getPosition (GroupPosition[] positions, int index, String side, String name)
    {
        if (positions[index] == null)
        {
            throw error ("cannot tell where group " + name + " " + side + "s.  The " + side + " of a group must be at a"
                         + " fixed distance from the start or the end of the match, or be where a character comes that"
                         + " cannot be in the text before it");
        }
        return positions[index];
    }

    /**
     * Splits a pattern into items, and finds which items are in each group.
     *
     * @param   pattern
     *          the pattern.
     * @param   nocase
     *          whether the pattern ignores case.
     */
    private void addItems (Pattern pattern, boolean nocase)
    {
        if (pattern instanceof GroupPattern)
        {
            GroupPattern group = (GroupPattern)pattern;
            int[] range = { m_items.size (), 0 };
            if (m_ranges.put (group.getName (), range) != null)
            {
                throw error ("duplicate group name " + group.getName ());
            }
            addItems (group.getPattern (), nocase);
            range[1] = m_items.size ();
        }
        else if (pattern instanceof ChainPattern)
        {
            for (Pattern item : ((ChainPattern)pattern).getPatterns ())
            {
                addItems (item, nocase);
            }
        }
        else if (pattern instanceof NocasePattern)
        {
            NocasePattern nocasePattern = (NocasePattern)pattern;
            addItems (nocasePattern.getPattern (), nocasePattern.isNocase ());
        }
        else if (pattern.hasSubExpression ())
        {
            throw error ("named groups cannot be used inside |, *, +, ? or {n}");
        }
        else
        {
            m_nocaseItems.set (m_items.size (), nocase);
            m_items.add (pattern);
            m_lengths.add (pattern.getLength (m_ccl, nocase));
        }
    }

    /**
     * Finds the positions that are a fixed distance from the start or the end
     * of the match.
     *
     * @return  the position before each item and the one after the last item.
     *          The other positions are null.
     */
    private GroupPosition[] getFixedPositions ()
    {
        int size = m_items.size ();
        GroupPosition[] positions = new GroupPosition[size + 1];
        // the distance in bytes or chars, and in whole characters
        int length = 0;
        int count = 0;
        for (int i = size; i >= 0; --i)
        {
            if (i < size)
            {
                length = add (length, m_lengths.get (i));
                count = add (count, m_items.get (i).getCharCount ());
            }
            if (length != VARIABLE || count != VARIABLE)
            {
                positions[i] = GroupPosition.atEnd (length != VARIABLE ? length : count, length == VARIABLE);
            }
        }
        length = 0;
        count = 0;
        for (int i = 0; i <= size; ++i)
        {
            if (i > 0)
            {
                length = add (length, m_lengths.get (i - 1));
                count = add (count, m_items.get (i - 1).getCharCount ());
            }
            // a distance in chars is simpler, even if it is from the end
            if (length != VARIABLE || (count != VARIABLE && (positions[i] == null || positions[i].isWholeChars ())))
            {
                positions[i] = GroupPosition.atStart (length != VARIABLE ? length : count, length == VARIABLE);
            }
        }
        return positions;
    }

    /**
     * Finds the other positions from the ones before them, with as few scans
     * as possible.
     *
     * @param   positions
     *          the positions to fill in.  The ones that cannot be found stay null.
     */
    private void findPositions (GroupPosition[] positions)
    {
        int size = m_items.size ();
        NFAFactory factory = new NFAFactory (m_ccl, false);
        BitSet[] chars = new BitSet[size];
        // the characters that can follow each position
        BitSet[] follows = new BitSet[size + 1];
        follows[size] = new BitSet ();
        for (int i = size - 1; i >= 0; --i)
        {
            NFA start = factory.createNFA ();
            start.nocase = m_nocaseItems.get (i);
            NFA end = m_items.get (i).constructNFA (factory, start);
            chars[i] = new BitSet ();
            addChars (start, chars[i], false, new HashSet<NFA> ());
            follows[i] = new BitSet ();
            Set<NFA> visited = new HashSet<NFA> ();
            addChars (start, follows[i], true, visited);
            if (visited.contains (end))
            {
                // the item can be empty
                follows[i].or (follows[i + 1]);
            }
        }
        for (int i = 1; i < size; ++i)
        {
            if (positions[i] != null)
            {
                continue;
            }
            GroupPosition best = null;
            int length = 0;
            int count = 0;
            BitSet between = new BitSet ();
            for (int j = i - 1; j >= 0; --j)
            {
                length = add (m_lengths.get (j), length);
                count = add (m_items.get (j).getCharCount (), count);
                between.or (chars[j]);
                if (positions[j] == null)
                {
                    continue;
                }
                GroupPosition position = null;
                if (length != VARIABLE || count != VARIABLE)
                {
                    position = positions[j].skip (length != VARIABLE ? length : count, length == VARIABLE);
                }
                else if (!between.intersects (follows[i]))
                {
                    position = positions[j].scan (toRanges (follows[i]));
                }
                if (position != null &&
                    (best == null || position.getScans ().size () < best.getScans ().size ()))
                {
                    best = position;
                }
            }
            positions[i] = best;
        }
    }

    /**
     * Collects the characters of an NFA.  The end of the input is not one of
     * them, because it adds nothing to the matched text.
     *
     * @param   start
     *          the state to start from.
     * @param   chars
     *          the set to add the characters to.
     * @param   first
     *          whether to collect only the characters that can come first.
     * @param   visited
     *          the states that were reached.
     */
    private void addChars (NFA start, BitSet chars, boolean first, Set<NFA> visited)
    {
        ArrayDeque<NFA> states = new ArrayDeque<NFA> ();
        states.add (start);
        while (!states.isEmpty ())
        {
            NFA nfa = states.remove ();
            if (!visited.add (nfa))
            {
                continue;
            }
            boolean isChar = true;
            if (nfa.thisChar == NFA.ISCCL)
            {
                for (int i = 0; i < m_ccl.MAX_SYMBOL; ++i)
                {
                    if (nfa.charSet[i])
                    {
                        chars.set (i);
                    }
                }
            }
            else if (nfa.thisChar >= 0 && nfa.thisChar < m_ccl.MAX_SYMBOL)
            {
                chars.set (nfa.thisChar);
            }
            else
            {
                isChar = false;
            }
            if (first && isChar)
            {
                continue;
            }
            if (nfa.next != null)
            {
                states.add (nfa.next);
            }
            if (nfa.next2 != null)
            {
                states.add (nfa.next2);
            }
        }
    }

    private static String toRanges (BitSet chars)
    {
        StringBuilder builder = new StringBuilder ();
        for (int i = chars.nextSetBit (0); i >= 0;)
        {
            int end = chars.nextClearBit (i);
            builder.append ((char)i).append ((char)(end - 1));
            i = chars.nextSetBit (end);
        }
        return builder.toString ();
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
