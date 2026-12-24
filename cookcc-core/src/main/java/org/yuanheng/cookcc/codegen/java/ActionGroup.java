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
package org.yuanheng.cookcc.codegen.java;

import java.util.ArrayList;
import java.util.List;

/**
 * The parser actions that go into one method of the generated class.
 *
 * @author  Heng Yuan
 * @since   1.0.0
 * @see     ParserActions
 */
public class ActionGroup
{
    private final List<ActionCase> m_cases = new ArrayList<ActionCase> ();
    private boolean m_returnsValue;

    void add (ActionCase c)
    {
        m_cases.add (c);
        m_returnsValue |= c.isReturningValue ();
    }

    public List<ActionCase> getCases ()
    {
        return m_cases;
    }

    /**
     * @return  whether one of the actions returns a value.
     */
    public boolean isReturnsValue ()
    {
        return m_returnsValue;
    }

    /**
     * @return  the number of the first rule.
     */
    public int getFirst ()
    {
        return m_cases.get (0).getRhs ().getCaseValue ();
    }

    /**
     * @return  the number of the last rule.
     */
    public int getLast ()
    {
        return m_cases.get (m_cases.size () - 1).getRhs ().getCaseValue ();
    }
}
