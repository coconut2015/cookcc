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
 * The lexer actions in one method, for the template.
 *
 * @author  Heng Yuan
 * @since   1.0.0
 * @see     LexerActions
 */
public class LexerGroup
{
    private final List<LexerCase> m_cases = new ArrayList<LexerCase> ();

    void add (LexerCase c)
    {
        m_cases.add (c);
    }

    public List<LexerCase> getCases ()
    {
        return m_cases;
    }

    /**
     * @return  the number of the first pattern.
     */
    public int getFirst ()
    {
        return m_cases.get (0).getPattern ().getCaseValue ();
    }

    /**
     * @return  the number of the last pattern.
     */
    public int getLast ()
    {
        return m_cases.get (m_cases.size () - 1).getPattern ().getCaseValue ();
    }
}
