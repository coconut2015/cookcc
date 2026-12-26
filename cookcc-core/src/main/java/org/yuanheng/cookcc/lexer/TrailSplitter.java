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

import org.yuanheng.cookcc.exception.LexerException;

/**
 * Builds the tables that find where the text of a pattern ends in a match of
 * <code>r/s</code> when neither <code>r</code> nor <code>s</code> has a fixed
 * length.
 * <p>
 * The generated lexer runs a DFA for <code>r</code> forward over the match and
 * notes each place where it accepts, then runs a DFA for <code>s</code>
 * backward from the end of the match.  The first place where both accept is
 * the end of the longest <code>r</code> whose rest matches <code>s</code>.
 * <p>
 * Each DFA is a string.  A state is at an offset in the string: the first
 * <code>char</code> is 1 if the state accepts and 0 if not, the second is the
 * number of ranges, and each range is three <code>char</code>s: the first and
 * the last character of the range, and the offset of the next state.  The
 * start state is at offset 0.  A character that is in none of the ranges
 * stops the DFA.
 *
 * @author  Heng Yuan
 * @since   1.0.0
 */
class TrailSplitter
{
    /**
     * The largest table: the generated code has it as one string constant,
     * which takes up to 3 bytes a char in a class file, and a constant can
     * have at most 65535 bytes.
     */
    private static final int MAX_TABLE = 65535 / 3;

    private final CCL m_ccl;
    private final long m_lineNumber;
    private final String m_input;

    /** the states of the NFA, numbered */
    private final List<NFA> m_states = new ArrayList<NFA> ();
    private final IdentityHashMap<NFA, Integer> m_ids = new IdentityHashMap<NFA, Integer> ();
    /** the empty moves of each state */
    private final List<List<Integer>> m_empty = new ArrayList<List<Integer>> ();
    /** the moves on characters of each state */
    private final List<List<Move>> m_moves = new ArrayList<List<Move>> ();

    /**
     * @param   ccl
     *          the character set of the lexer.
     * @param   lineNumber
     *          the line number of the pattern, for errors.
     * @param   input
     *          the pattern, for errors.
     */
    TrailSplitter (CCL ccl, long lineNumber, String input)
    {
        m_ccl = ccl;
        m_lineNumber = lineNumber;
        m_input = input;
    }

    /**
     * Builds the DFA for a pattern, which reads the text forward.
     *
     * @param   pattern
     *          the pattern.
     * @param   nocase
     *          whether the pattern ignores case.
     * @return  the DFA as a string.
     */
    String buildForward (ChainPattern pattern, boolean nocase)
    {
        NFA start = construct (pattern, nocase);
        BitSet starts = new BitSet ();
        starts.set (m_ids.get (start));
        BitSet accepts = new BitSet ();
        for (int i = 0; i < m_states.size (); ++i)
        {
            if (m_states.get (i).isAccept ())
            {
                accepts.set (i);
            }
        }
        return build (starts, accepts, m_empty, m_moves);
    }

    /**
     * Builds the DFA for a pattern, which reads the text backward from its
     * end.
     *
     * @param   pattern
     *          the pattern.
     * @param   nocase
     *          whether the pattern ignores case.
     * @return  the DFA as a string.
     */
    String buildBackward (ChainPattern pattern, boolean nocase)
    {
        NFA start = construct (pattern, nocase);
        int size = m_states.size ();
        List<List<Integer>> empty = new ArrayList<List<Integer>> ();
        List<List<Move>> moves = new ArrayList<List<Move>> ();
        for (int i = 0; i < size; ++i)
        {
            empty.add (new ArrayList<Integer> ());
            moves.add (new ArrayList<Move> ());
        }
        BitSet starts = new BitSet ();
        for (int i = 0; i < size; ++i)
        {
            if (m_states.get (i).isAccept ())
            {
                starts.set (i);
            }
            for (int to : m_empty.get (i))
            {
                empty.get (to).add (i);
            }
            for (Move move : m_moves.get (i))
            {
                moves.get (move.to).add (new Move (move.chars, i));
            }
        }
        BitSet accepts = new BitSet ();
        accepts.set (m_ids.get (start));
        return build (starts, accepts, empty, moves);
    }

    /**
     * Checks if a pattern can match the empty string.
     *
     * @param   pattern
     *          the pattern.
     * @param   nocase
     *          whether the pattern ignores case.
     * @return  true if the pattern can match the empty string.
     */
    boolean matchesEmpty (ChainPattern pattern, boolean nocase)
    {
        NFA start = construct (pattern, nocase);
        BitSet starts = new BitSet ();
        starts.set (m_ids.get (start));
        BitSet first = closure (starts, m_empty);
        for (int i = first.nextSetBit (0); i >= 0; i = first.nextSetBit (i + 1))
        {
            if (m_states.get (i).isAccept ())
            {
                return true;
            }
        }
        return false;
    }

    /**
     * Constructs the NFA of a pattern and numbers its states.
     */
    private NFA construct (ChainPattern pattern, boolean nocase)
    {
        m_states.clear ();
        m_ids.clear ();
        m_empty.clear ();
        m_moves.clear ();

        NFAFactory factory = new NFAFactory (m_ccl, false);
        NFA start = factory.createNFA ();
        start.nocase = nocase;
        pattern.constructNFA (factory, start);

        ArrayDeque<NFA> todo = new ArrayDeque<NFA> ();
        todo.add (start);
        while (!todo.isEmpty ())
        {
            NFA nfa = todo.remove ();
            if (m_ids.containsKey (nfa))
            {
                continue;
            }
            m_ids.put (nfa, m_states.size ());
            m_states.add (nfa);
            if (nfa.next != null)
            {
                todo.add (nfa.next);
            }
            if (nfa.next2 != null)
            {
                todo.add (nfa.next2);
            }
        }
        for (NFA nfa : m_states)
        {
            List<Integer> empty = new ArrayList<Integer> ();
            List<Move> moves = new ArrayList<Move> ();
            if (nfa.thisChar == NFA.EPSILON)
            {
                if (nfa.next != null)
                {
                    empty.add (m_ids.get (nfa.next));
                }
                if (nfa.next2 != null)
                {
                    empty.add (m_ids.get (nfa.next2));
                }
            }
            else if (nfa.thisChar == NFA.ISCCL)
            {
                BitSet chars = new BitSet ();
                for (int ch = 0; ch < m_ccl.MAX_SYMBOL; ++ch)
                {
                    if (nfa.charSet[ch])
                    {
                        chars.set (ch);
                    }
                }
                moves.add (new Move (chars, m_ids.get (nfa.next)));
            }
            else
            {
                BitSet chars = new BitSet ();
                chars.set (nfa.thisChar);
                moves.add (new Move (chars, m_ids.get (nfa.next)));
            }
            m_empty.add (empty);
            m_moves.add (moves);
        }
        return start;
    }

    /**
     * Turns an NFA into a DFA by the subset construction, and writes the DFA
     * as a string.
     *
     * @param   starts
     *          the start states of the NFA.
     * @param   accepts
     *          the accepting states of the NFA.
     * @param   empty
     *          the empty moves of each state.
     * @param   moves
     *          the moves on characters of each state.
     * @return  the DFA as a string.
     */
    private String build (BitSet starts, BitSet accepts, List<List<Integer>> empty, List<List<Move>> moves)
    {
        // the characters where some set of characters starts or ends, so that
        // all the characters between two of them move the same way
        TreeSet<Integer> bounds = new TreeSet<Integer> ();
        bounds.add (0);
        bounds.add (m_ccl.MAX_SYMBOL);
        for (List<Move> list : moves)
        {
            for (Move move : list)
            {
                for (int ch = move.chars.nextSetBit (0); ch >= 0; ch = move.chars.nextSetBit (ch))
                {
                    int end = move.chars.nextClearBit (ch);
                    bounds.add (ch);
                    bounds.add (end);
                    ch = end;
                }
            }
        }
        Integer[] cuts = bounds.toArray (new Integer[bounds.size ()]);

        List<BitSet> dfaStates = new ArrayList<BitSet> ();
        Map<BitSet, Integer> dfaIds = new HashMap<BitSet, Integer> ();
        List<int[]> ranges = new ArrayList<int[]> ();
        int tableSize = 0;
        BitSet first = closure (starts, empty);
        dfaStates.add (first);
        dfaIds.put (first, 0);
        for (int i = 0; i < dfaStates.size (); ++i)
        {
            BitSet state = dfaStates.get (i);
            // first character, last character, next state; merged when the
            // next ranges go to the same state
            List<Integer> list = new ArrayList<Integer> ();
            for (int c = 0; c < cuts.length - 1; ++c)
            {
                int ch = cuts[c];
                BitSet next = new BitSet ();
                for (int s = state.nextSetBit (0); s >= 0; s = state.nextSetBit (s + 1))
                {
                    for (Move move : moves.get (s))
                    {
                        if (move.chars.get (ch))
                        {
                            next.set (move.to);
                        }
                    }
                }
                if (next.isEmpty ())
                {
                    continue;
                }
                next = closure (next, empty);
                Integer id = dfaIds.get (next);
                if (id == null)
                {
                    id = dfaStates.size ();
                    dfaStates.add (next);
                    dfaIds.put (next, id);
                }
                int size = list.size ();
                if (size > 0 && list.get (size - 2) == ch - 1 && list.get (size - 1) == id)
                {
                    list.set (size - 2, cuts[c + 1] - 1);
                }
                else
                {
                    list.add (ch);
                    list.add (cuts[c + 1] - 1);
                    list.add (id);
                }
            }
            int[] array = new int[list.size ()];
            for (int j = 0; j < array.length; ++j)
            {
                array[j] = list.get (j);
            }
            ranges.add (array);
            // checked here, since the number of states can double with each
            // character of the pattern
            tableSize += 2 + array.length;
            if (tableSize > MAX_TABLE)
            {
                throw new LexerException (m_lineNumber, m_input, "the table that finds where the pattern ends before its trailing context is too large");
            }
        }

        int[] offsets = new int[dfaStates.size ()];
        int offset = 0;
        for (int i = 0; i < offsets.length; ++i)
        {
            offsets[i] = offset;
            offset += 2 + ranges.get (i).length;
        }
        StringBuilder buffer = new StringBuilder ();
        for (int i = 0; i < offsets.length; ++i)
        {
            buffer.append (dfaStates.get (i).intersects (accepts) ? (char)1 : (char)0);
            int[] array = ranges.get (i);
            buffer.append ((char)(array.length / 3));
            for (int j = 0; j < array.length; j += 3)
            {
                buffer.append ((char)array[j]);
                buffer.append ((char)array[j + 1]);
                buffer.append ((char)offsets[array[j + 2]]);
            }
        }
        return buffer.toString ();
    }

    /**
     * Adds the states that can be reached by empty moves.
     */
    private static BitSet closure (BitSet states, List<List<Integer>> empty)
    {
        BitSet result = (BitSet)states.clone ();
        ArrayDeque<Integer> todo = new ArrayDeque<Integer> ();
        for (int s = states.nextSetBit (0); s >= 0; s = states.nextSetBit (s + 1))
        {
            todo.add (s);
        }
        while (!todo.isEmpty ())
        {
            for (int to : empty.get (todo.remove ()))
            {
                if (!result.get (to))
                {
                    result.set (to);
                    todo.add (to);
                }
            }
        }
        return result;
    }
}
