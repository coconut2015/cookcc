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
package org.yuanheng.cookcc.doc;

/**
 * A search for the next character that is in a set, or for the end of the
 * match if there is none, followed by a fixed distance.
 *
 * @author  Heng Yuan
 * @since   1.0.0
 */
public class GroupScan
{
    private final String m_chars;
    private final int m_skip;

    GroupScan (String chars, int skip)
    {
        m_chars = chars;
        m_skip = skip;
    }

    /**
     * Gets the character set.
     *
     * @return  the first and the last character of each range in the set.
     */
    public String getChars ()
    {
        return m_chars;
    }

    /**
     * Gets the distance to add after the search.
     *
     * @return  the number of characters.
     */
    public int getSkip ()
    {
        return m_skip;
    }
}
