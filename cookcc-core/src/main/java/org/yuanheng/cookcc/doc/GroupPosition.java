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
    private final int m_offset;
    private final boolean m_fromEnd;
    private final boolean m_wholeChars;
    private final List<GroupScan> m_scans;

    private GroupPosition (int offset, boolean fromEnd, boolean wholeChars, List<GroupScan> scans)
    {
        m_offset = offset;
        m_fromEnd = fromEnd;
        m_wholeChars = wholeChars;
        m_scans = scans;
    }

    /**
     * Creates a position from the start of the match.
     *
     * @param   offset      the distance from the start.
     * @param   wholeChars  whether the distance is in whole characters, not
     *                      in bytes or <code>char</code>s.
     * @return  the position.
     */
    public static GroupPosition atStart (int offset, boolean wholeChars)
    {
        return new GroupPosition (offset, false, wholeChars, Collections.<GroupScan>emptyList ());
    }

    /**
     * Creates a position from the end of the match.
     *
     * @param   offset      the distance back from the end.
     * @param   wholeChars  whether the distance is in whole characters, not
     *                      in bytes or <code>char</code>s.
     * @return  the position.
     */
    public static GroupPosition atEnd (int offset, boolean wholeChars)
    {
        return new GroupPosition (offset, true, wholeChars, Collections.<GroupScan>emptyList ());
    }

    /**
     * Creates the position a fixed distance after this one.
     *
     * @param   length      the distance.
     * @param   wholeChars  whether the distance is in whole characters, not
     *                      in bytes or <code>char</code>s.
     * @return  the new position, or null if the distances cannot be added up.
     */
    public GroupPosition skip (int length, boolean wholeChars)
    {
        if (m_scans.isEmpty ())
        {
            if (m_offset != 0 && m_wholeChars != wholeChars)
            {
                return null;
            }
            return new GroupPosition (m_fromEnd ? m_offset - length : m_offset + length, m_fromEnd, wholeChars, m_scans);
        }
        List<GroupScan> scans = new ArrayList<GroupScan> (m_scans);
        GroupScan last = scans.remove (scans.size () - 1);
        if (last.getSkip () != 0 && last.isWholeChars () != wholeChars)
        {
            return null;
        }
        scans.add (new GroupScan (last.getChars (), last.getSkip () + length, wholeChars));
        return new GroupPosition (m_offset, m_fromEnd, m_wholeChars, scans);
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
        List<GroupScan> scans = new ArrayList<GroupScan> (m_scans);
        scans.add (new GroupScan (chars, 0, false));
        return new GroupPosition (m_offset, m_fromEnd, m_wholeChars, scans);
    }

    public int getOffset ()
    {
        return m_offset;
    }

    public boolean isFromEnd ()
    {
        return m_fromEnd;
    }

    /**
     * Checks if the offset is in whole characters, which can be one or two
     * <code>char</code>s each.
     *
     * @return  true if the offset is in whole characters.
     */
    public boolean isWholeChars ()
    {
        return m_wholeChars;
    }

    public List<GroupScan> getScans ()
    {
        return m_scans;
    }
}
