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
package org.yuanheng.cookcc.dfa;

import java.util.Arrays;

/**
 * Run-length encoding for tables that are stored as string constants in the
 * generated code.  In the character map of a Unicode lexer, most of the 65537
 * entries are usually the same.
 *
 * @author  Heng Yuan
 * @since   1.0.0
 */
public class RunLengths
{
    /** The longest run that fits in a char. */
    private final static int MAX_RUN = 65535;
    /** The approximate size, in bytes, of the generated method that expands the runs. */
    private final static int EXPAND_SIZE = 256;

    private RunLengths ()
    {
    }

    /**
     * Encodes a table as pairs of the length of a run and its value.
     *
     * @param   table
     *          the values, each from 0 to 65535.
     * @return  the runs, or null if they do not make the class file smaller.
     */
    public static int[] encode (int[] table)
    {
        int[] runs = new int[table.length * 2];
        int size = 0;
        int start = 0;
        while (start < table.length)
        {
            int end = start + 1;
            while (end < table.length && table[end] == table[start] && end - start < MAX_RUN)
            {
                ++end;
            }
            runs[size++] = end - start;
            runs[size++] = table[start];
            start = end;
        }
        runs = Arrays.copyOf (runs, size);
        return getConstantSize (runs) + EXPAND_SIZE < getConstantSize (table) ? runs : null;
    }

    /**
     * Gets the size of the values as characters of a string constant in a
     * class file, which uses modified UTF-8.
     *
     * @param   values
     *          the values.
     * @return  the size in bytes.
     */
    private static int getConstantSize (int[] values)
    {
        int size = 0;
        for (int value : values)
        {
            size += value > 0 && value < 0x80 ? 1 : value < 0x800 ? 2 : 3;
        }
        return size;
    }
}
