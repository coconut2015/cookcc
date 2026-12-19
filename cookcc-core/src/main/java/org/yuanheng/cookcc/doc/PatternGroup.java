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
 * that its pattern matches.
 *
 * @author  Heng Yuan
 * @since   1.0.0
 */
public class PatternGroup
{
    private final String m_name;
    private final GroupPosition m_start;
    private final GroupPosition m_end;

    /**
     * @param   name
     *          the name of the group.
     * @param   start
     *          where the group starts.
     * @param   end
     *          where the group ends.
     */
    public PatternGroup (String name, GroupPosition start, GroupPosition end)
    {
        m_name = name;
        m_start = start;
        m_end = end;
    }

    public String getName ()
    {
        return m_name;
    }

    public GroupPosition getStart ()
    {
        return m_start;
    }

    public GroupPosition getEnd ()
    {
        return m_end;
    }
}
