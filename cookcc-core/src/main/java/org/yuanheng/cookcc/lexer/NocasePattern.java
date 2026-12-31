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
 * A part of a pattern that ignores case, <code>(?i:r)</code>, or that does
 * not, <code>(?-i:r)</code>, whatever the rest of the pattern does.
 *
 * @author  Heng Yuan
 * @since   1.0.0
 */
class NocasePattern implements Pattern
{
    private final ChainPattern m_pattern;
    private final boolean m_nocase;

    public NocasePattern (ChainPattern pattern, boolean nocase)
    {
        m_pattern = pattern;
        m_nocase = nocase;
    }

    public ChainPattern getPattern ()
    {
        return m_pattern;
    }

    public boolean isNocase ()
    {
        return m_nocase;
    }

    @Override
    public int getLength (CCL ccl, boolean nocase)
    {
        return m_pattern.getLength (ccl, m_nocase);
    }

    @Override
    public int getCharCount ()
    {
        return m_pattern.getCharCount ();
    }

    @Override
    public NFA constructNFA (NFAFactory factory, NFA start)
    {
        // the states created from start copy its setting
        boolean nocase = start.nocase;
        start.nocase = m_nocase;
        NFA end = m_pattern.constructNFA (factory, start);
        end.nocase = nocase;
        return end;
    }

    @Override
    public boolean hasSubExpression ()
    {
        return m_pattern.hasSubExpression ();
    }

    @Override
    public String toString ()
    {
        return (m_nocase ? "(?i:" : "(?-i:") + m_pattern + ")";
    }
}
