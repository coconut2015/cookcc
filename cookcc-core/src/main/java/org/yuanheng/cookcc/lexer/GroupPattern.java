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
package org.yuanheng.cookcc.lexer;

/**
 * A named group, <code>(?&lt;name&gt;r)</code>.  It matches the same text as
 * <code>r</code>.  {@link GroupLocator} works out where the text of the group
 * is in the match.
 *
 * @author  Heng Yuan
 * @since   1.0.0
 */
class GroupPattern implements Pattern
{
    private final String m_name;
    private final ChainPattern m_pattern;

    public GroupPattern (String name, ChainPattern pattern)
    {
        m_name = name;
        m_pattern = pattern;
    }

    public String getName ()
    {
        return m_name;
    }

    public ChainPattern getPattern ()
    {
        return m_pattern;
    }

    @Override
    public int getLength (CCL ccl, boolean nocase)
    {
        return m_pattern.getLength (ccl, nocase);
    }

    @Override
    public int getCharCount ()
    {
        return m_pattern.getCharCount ();
    }

    @Override
    public NFA constructNFA (NFAFactory factory, NFA start)
    {
        return m_pattern.constructNFA (factory, start);
    }

    @Override
    public boolean hasSubExpression ()
    {
        return true;
    }

    @Override
    public String toString ()
    {
        return "(?<" + m_name + ">" + m_pattern + ")";
    }
}
