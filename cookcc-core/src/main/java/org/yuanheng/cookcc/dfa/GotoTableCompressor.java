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
package org.yuanheng.cookcc.dfa;

import java.util.*;

/**
 * Adds the goto table of a parser to its compressed action table.
 * <p>
 * Most non-terminals lead to the same state from nearly everywhere, which is
 * their default state.  The table only has the exceptions: for non-terminal n
 * added to state s, the entry at base[baseAdd + n] + s if its check value is
 * baseAdd + n.  They fill entries that the action table does not use.
 * <p>
 * The parser never looks up a goto that does not exist (0 in the goto table), so
 * it does not matter that it would get the default state.
 *
 * @author  Heng Yuan
 */
class GotoTableCompressor
{
    /** For each state, the state that each non-terminal leads to, or 0. */
    private final ArrayList<short[]> m_goto;
    private final int m_nonTerminalCount;

    private int m_baseAdd;
    /** The check value of the entries that are not used. */
    private short m_freeCheck;

    private short[] m_default;
    private short[] m_next;
    private short[] m_check;
    private short[] m_base;

    GotoTableCompressor (ArrayList<short[]> gotoTable)
    {
        m_goto = gotoTable;
        m_nonTerminalCount = gotoTable.get (0).length;
    }

    /**
     * Gets the states that have a goto for each non-terminal.  It reads the
     * goto table only once, row by row, since most of it is 0.
     */
    private int[][] findStates ()
    {
        int[] counts = new int[m_nonTerminalCount];
        int[][] states = new int[m_nonTerminalCount][];
        for (int i = 0; i < m_goto.size (); ++i)
        {
            short[] row = m_goto.get (i);
            for (int n = 0; n < m_nonTerminalCount; ++n)
            {
                if (row[n] == 0)
                {
                    continue;
                }
                if (states[n] == null)
                {
                    states[n] = new int[4];
                }
                else if (counts[n] == states[n].length)
                {
                    states[n] = Arrays.copyOf (states[n], 2 * counts[n]);
                }
                states[n][counts[n]++] = i;
            }
        }
        for (int n = 0; n < m_nonTerminalCount; ++n)
        {
            states[n] = states[n] == null ? new int[0] : Arrays.copyOf (states[n], counts[n]);
        }
        return states;
    }

    /**
     * Gets the state that a non-terminal leads to most often, and the smallest
     * one if there are several.
     */
    private short findDefault (int nonTerminal, int[] states)
    {
        TreeMap<Short, Integer> counts = new TreeMap<Short, Integer> ();
        for (int state : states)
        {
            short next = m_goto.get (state)[nonTerminal];
            Integer count = counts.get (next);
            counts.put (next, count == null ? 1 : count + 1);
        }
        short defaultState = 0;
        int max = 0;
        for (Map.Entry<Short, Integer> entry : counts.entrySet ())
        {
            if (entry.getValue () > max)
            {
                max = entry.getValue ();
                defaultState = entry.getKey ();
            }
        }
        return defaultState;
    }

    /**
     * Gets the states from which a non-terminal does not lead to its default
     * state.
     */
    private int[] findExceptions (int nonTerminal, int[] states)
    {
        int[] exceptions = new int[states.length];
        int count = 0;
        for (int state : states)
        {
            if (m_goto.get (state)[nonTerminal] != m_default[nonTerminal])
            {
                exceptions[count++] = state;
            }
        }
        return Arrays.copyOf (exceptions, count);
    }

    /** Gets the first base where all entries of these states are not used. */
    private int findBase (int[] states)
    {
        for (int base = 0;; ++base)
        {
            boolean free = true;
            for (int state : states)
            {
                int pos = base + state;
                if (pos < m_check.length && m_check[pos] != m_freeCheck)
                {
                    free = false;
                    break;
                }
            }
            if (free)
            {
                return base;
            }
        }
    }

    private void resize (int size)
    {
        if (size > m_next.length)
        {
            TableCompressor.checkLimit (size, "table entries");
            m_next = TableCompressor.resize (m_next, size, (short)0);
            m_check = TableCompressor.resize (m_check, size, m_freeCheck);
        }
    }

    private void addNonTerminal (int nonTerminal, int[] states, int[] exceptions)
    {
        if (states.length == 0)
        {
            return;
        }
        int row = m_baseAdd + nonTerminal;
        int base = findBase (exceptions);
        // the parser also looks up the states that lead to the default state
        resize (base + states[states.length - 1] + 1);
        m_base[row] = (short)base;
        for (int state : exceptions)
        {
            m_next[base + state] = m_goto.get (state)[nonTerminal];
            m_check[base + state] = (short)row;
        }
    }

    /**
     * Adds the goto table to an action table.
     *
     * @param   base
     *          the base of each row of the action table.
     * @param   next
     *          the entries of the action table.
     * @param   check
     *          the row that each entry belongs to.
     * @param   hasDefault
     *          whether the action table has default rows.  The last row is then
     *          the one of the errors, and entries that are not used also have it
     *          as their check value.  Otherwise their check value is the number of
     *          rows.
     */
    void compute (short[] base, short[] next, short[] check, boolean hasDefault)
    {
        m_baseAdd = base.length;
        TableCompressor.checkLimit (m_baseAdd + m_nonTerminalCount + 1, "states");
        m_base = TableCompressor.resize (base, m_baseAdd + m_nonTerminalCount, (short)0);
        m_next = next.clone ();
        m_check = check.clone ();

        // the entries of the error row are at the end
        int end = hasDefault ? base[m_baseAdd - 1] : m_check.length;
        int unused = hasDefault ? m_baseAdd - 1 : m_baseAdd;
        m_freeCheck = (short)(m_baseAdd + m_nonTerminalCount);
        for (int i = 0; i < end; ++i)
        {
            if (m_check[i] == unused)
            {
                m_check[i] = m_freeCheck;
            }
        }

        m_default = new short[m_nonTerminalCount];
        int[][] states = findStates ();
        final int[][] exceptions = new int[m_nonTerminalCount][];
        Integer[] order = new Integer[m_nonTerminalCount];
        for (int i = 0; i < m_nonTerminalCount; ++i)
        {
            m_default[i] = findDefault (i, states[i]);
            exceptions[i] = findExceptions (i, states[i]);
            order[i] = i;
        }
        // those with the most exceptions are the hardest to place
        Arrays.sort (order, new Comparator<Integer> ()
        {
            @Override
            public int compare (Integer a, Integer b)
            {
                return exceptions[b].length - exceptions[a].length;
            }
        });
        for (int nonTerminal : order)
        {
            addNonTerminal (nonTerminal, states[nonTerminal], exceptions[nonTerminal]);
        }
    }

    short[] getNext ()
    {
        return m_next;
    }

    short[] getCheck ()
    {
        return m_check;
    }

    short[] getBase ()
    {
        return m_base;
    }

    int getBaseAdd ()
    {
        return m_baseAdd;
    }

    /**
     * Gets the default state of each non-terminal.
     *
     * @return  the default states.  A non-terminal that is never looked up has 0.
     */
    short[] getDefault ()
    {
        return m_default;
    }
}
