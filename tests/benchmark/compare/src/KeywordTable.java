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
package bench;

/**
 * Finds the number of a keyword from its characters, without creating a
 * String.  The handwritten lexers and those of re2c use it.
 */
public class KeywordTable
{
    private final static int SIZE = 1024;
    private final static String[] s_words = new String[SIZE];
    private final static int[] s_types = new int[SIZE];
    /** The token number of an identifier. */
    public final static int ID = Keywords.WORDS.length + 1;

    static
    {
        for (int i = 0; i < Keywords.WORDS.length; ++i)
        {
            String word = Keywords.WORDS[i];
            int slot = word.hashCode () & (SIZE - 1);
            while (s_words[slot] != null)
            {
                slot = (slot + 1) & (SIZE - 1);
            }
            s_words[slot] = word;
            s_types[slot] = i + 1;
        }
    }

    /**
     * @param   hash
     *          the hash code of the characters, as in String.hashCode ().
     */
    public static int find (char[] buffer, int start, int end, int hash)
    {
        for (int slot = hash & (SIZE - 1); s_words[slot] != null; slot = (slot + 1) & (SIZE - 1))
        {
            String word = s_words[slot];
            if (word.length () == end - start)
            {
                int i = start;
                while (i < end && word.charAt (i - start) == buffer[i])
                {
                    ++i;
                }
                if (i == end)
                {
                    return s_types[slot];
                }
            }
        }
        return ID;
    }

    public static int find (byte[] buffer, int start, int end, int hash)
    {
        for (int slot = hash & (SIZE - 1); s_words[slot] != null; slot = (slot + 1) & (SIZE - 1))
        {
            String word = s_words[slot];
            if (word.length () == end - start)
            {
                int i = start;
                while (i < end && word.charAt (i - start) == buffer[i])
                {
                    ++i;
                }
                if (i == end)
                {
                    return s_types[slot];
                }
            }
        }
        return ID;
    }

    public static int find (char[] buffer, int start, int end)
    {
        int hash = 0;
        for (int i = start; i < end; ++i)
        {
            hash = hash * 31 + buffer[i];
        }
        return find (buffer, start, end, hash);
    }

    public static int find (byte[] buffer, int start, int end)
    {
        int hash = 0;
        for (int i = start; i < end; ++i)
        {
            hash = hash * 31 + buffer[i];
        }
        return find (buffer, start, end, hash);
    }
}
