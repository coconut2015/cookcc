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
 * The position of a named group, <code>(?&lt;name&gt;r)</code>, in the text
 * that its pattern matches.  Each end of the group is a fixed distance from
 * either the start or the end of the match.
 *
 * @author  Heng Yuan
 * @since   1.0.0
 */
public class PatternGroup
{
    private final String m_name;
    private final int m_start;
    private final boolean m_startFromEnd;
    private final int m_end;
    private final boolean m_endFromEnd;

    /**
     * @param   name            the name of the group.
     * @param   start           the distance to the start of the group.
     * @param   startFromEnd    whether start is the distance from the end of
     *                          the match instead of from its start.
     * @param   end             the distance to the end of the group.
     * @param   endFromEnd      whether end is the distance from the end of
     *                          the match instead of from its start.
     */
    public PatternGroup (   String  name,
                            int     start,
                            boolean startFromEnd,
                            int     end,
                            boolean endFromEnd)
    {
        m_name = name;
        m_start = start;
        m_startFromEnd = startFromEnd;
        m_end = end;
        m_endFromEnd = endFromEnd;
    }

    public String getName ()
    {
        return m_name;
    }

    public int getStart ()
    {
        return m_start;
    }

    public boolean isStartFromEnd ()
    {
        return m_startFromEnd;
    }

    public int getEnd ()
    {
        return m_end;
    }

    public boolean isEndFromEnd ()
    {
        return m_endFromEnd;
    }
}
