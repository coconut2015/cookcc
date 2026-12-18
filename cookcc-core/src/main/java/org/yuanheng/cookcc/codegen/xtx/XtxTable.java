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
package org.yuanheng.cookcc.codegen.xtx;

import java.util.Map;

/**
 * The DFA table of a lexer or a parser read from XTX.  It has the same
 * properties as the table classes that the code generator templates read
 * (ECSTable, CompressedParserTable and the like).
 *
 * @author  Heng Yuan
 * @since   1.0
 */
public class XtxTable
{
    private final Map<String, int[]> m_arrays;
    private final int[][] m_table;
    private final int m_size;
    private final int m_baseAdd;
    private final int m_usedTerminalCount;

    XtxTable (Map<String, int[]> arrays, int[][] table, int size, int baseAdd, int usedTerminalCount)
    {
        m_arrays = arrays;
        m_table = table;
        m_size = size;
        m_baseAdd = baseAdd;
        m_usedTerminalCount = usedTerminalCount;
    }

    /**
     * Gets the number of states.
     *
     * @return  the number of states.
     */
    public int getSize ()
    {
        return m_size;
    }

    /**
     * Gets the rows of a full or ecs table.
     *
     * @return  the rows, or null for a compressed table.
     */
    public int[][] getTable ()
    {
        return m_table;
    }

    public int[] getEcs ()
    {
        return m_arrays.get ("ecs");
    }

    public int[] getBase ()
    {
        return m_arrays.get ("base");
    }

    public int[] getNext ()
    {
        return m_arrays.get ("next");
    }

    public int[] getCheck ()
    {
        return m_arrays.get ("check");
    }

    public int[] getDefault ()
    {
        return m_arrays.get ("default");
    }

    public int[] getMeta ()
    {
        return m_arrays.get ("meta");
    }

    public int[] getGotoDefault ()
    {
        return m_arrays.get ("gotodefault");
    }

    public int getBaseAdd ()
    {
        return m_baseAdd;
    }

    public int getUsedTerminalCount ()
    {
        return m_usedTerminalCount;
    }

    /**
     * Gets the number of entries of a compressed parser table.
     *
     * @return  the total length of its arrays.
     */
    public int getTotalSize ()
    {
        int total = 0;
        for (String name : new String[]{ "base", "next", "check", "default", "meta", "gotodefault" })
        {
            int[] a = m_arrays.get (name);
            if (a != null)
            {
                total += a.length;
            }
        }
        return total;
    }
}
