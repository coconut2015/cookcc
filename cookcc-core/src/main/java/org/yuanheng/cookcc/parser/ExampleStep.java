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
package org.yuanheng.cookcc.parser;

import java.util.*;

/**
 * A step of the search for an example input of a conflict.
 *
 * @author  Heng Yuan
 * @since   1.0.0
 */
class ExampleStep implements Comparable<ExampleStep>
{
    final int m_cost;
    final int m_order;
    /** the states that lead to the conflict */
    final int[] m_path;
    /** the symbols between the states */
    final ExampleTree[] m_symbols;
    final ExampleSide[] m_sides;
    /** whether the token with the conflict is read */
    final boolean m_shifted;
    /** the tokens that can be next after the reductions so far, or null for any */
    final BitSet m_next;

    ExampleStep (int cost, int order, int[] path, ExampleTree[] symbols, ExampleSide[] sides, boolean shifted, BitSet next)
    {
        m_cost = cost;
        m_order = order;
        m_path = path;
        m_symbols = symbols;
        m_sides = sides;
        m_shifted = shifted;
        m_next = next;
    }

    int getState (int index)
    {
        ExampleSide side = m_sides[index];
        return side.m_top == null ? m_path[side.m_pathSize] : side.m_top.m_state;
    }

    Object getKey ()
    {
        List<Integer> key = new ArrayList<Integer> ();
        for (int state : m_path)
        {
            key.add (state);
        }
        for (ExampleSide side : m_sides)
        {
            key.add (-1);
            key.add (side.m_reduce == null ? 0 : (int)side.m_reduce.getId ());
            key.add (side.m_pathSize);
            for (ExampleNode node = side.m_top; node != null; node = node.m_below)
            {
                key.add (node.m_state);
            }
        }
        return Arrays.<Object>asList (key, m_shifted, m_next);
    }

    @Override
    public int compareTo (ExampleStep o)
    {
        return m_cost != o.m_cost ? Integer.compare (m_cost, o.m_cost) : Integer.compare (m_order, o.m_order);
    }
}
