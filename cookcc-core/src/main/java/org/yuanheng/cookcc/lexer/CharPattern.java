/*
 * Copyright (c) 2008-2026, Heng Yuan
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
package org.yuanheng.cookcc.lexer;

/**
 * @author  Heng Yuan
 */
class CharPattern implements Pattern
{
    private final int m_char;

    public CharPattern (int ch)
    {
        m_char = ch;
    }

    public int getChar ()
    {
        return m_char;
    }

    public int getLength (CCL ccl, boolean nocase)
    {
        return ccl.getLength (m_char, nocase);
    }

    public int getCharCount ()
    {
        return CCL.isSurrogate (m_char) ? -1 : 1;
    }

    @Override
    public String toString ()
    {
        switch (m_char)
        {
            case '(':
            case ')':
                return "\\" + (char)m_char;
            default:
                return CCL.toString (m_char);
        }
    }

    public NFA constructNFA (NFAFactory factory, NFA start)
    {
        return factory.constructChar (start, m_char);
    }

    public boolean hasSubExpression ()
    {
        return false;
    }
}
