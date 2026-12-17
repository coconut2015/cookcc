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

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Where one end of a named group is in the matched text.  It is either a
 * fixed distance from the start or the end of the match, or a distance from
 * the start followed by one or more scans.
 *
 * @author  Heng Yuan
 * @since   1.0.0
 */
public class GroupPosition
{
    /**
     * A search for the next character that is in a set, or for the end of the
     * match if there is none, followed by a fixed distance.
     */
    public static class Scan
    {
        private final String m_chars;
        private final int m_skip;

        private Scan (String chars, int skip)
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

    private final int m_offset;
    private final boolean m_fromEnd;
    private final List<Scan> m_scans;

    private GroupPosition (int offset, boolean fromEnd, List<Scan> scans)
    {
        m_offset = offset;
        m_fromEnd = fromEnd;
        m_scans = scans;
    }

    /**
     * Creates a position from the start of the match.
     *
     * @param   offset  the distance from the start.
     * @return  the position.
     */
    public static GroupPosition atStart (int offset)
    {
        return new GroupPosition (offset, false, Collections.<Scan>emptyList ());
    }

    /**
     * Creates a position from the end of the match.
     *
     * @param   offset  the distance back from the end.
     * @return  the position.
     */
    public static GroupPosition atEnd (int offset)
    {
        return new GroupPosition (offset, true, Collections.<Scan>emptyList ());
    }

    /**
     * Creates the position a fixed distance after this one.
     *
     * @param   length  the distance.
     * @return  the new position.
     */
    public GroupPosition skip (int length)
    {
        if (m_scans.isEmpty ())
        {
            return new GroupPosition (m_fromEnd ? m_offset - length : m_offset + length, m_fromEnd, m_scans);
        }
        List<Scan> scans = new ArrayList<Scan> (m_scans);
        Scan last = scans.remove (scans.size () - 1);
        scans.add (new Scan (last.getChars (), last.getSkip () + length));
        return new GroupPosition (m_offset, m_fromEnd, scans);
    }

    /**
     * Creates the position of the first character, at or after this position,
     * that is in a set.
     *
     * @param   chars   the first and the last character of each range in the
     *                  set.
     * @return  the new position.
     */
    public GroupPosition scan (String chars)
    {
        List<Scan> scans = new ArrayList<Scan> (m_scans);
        scans.add (new Scan (chars, 0));
        return new GroupPosition (m_offset, m_fromEnd, scans);
    }

    public int getOffset ()
    {
        return m_offset;
    }

    public boolean isFromEnd ()
    {
        return m_fromEnd;
    }

    public List<Scan> getScans ()
    {
        return m_scans;
    }
}
