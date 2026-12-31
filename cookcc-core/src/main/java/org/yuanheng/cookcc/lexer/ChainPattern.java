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

import java.util.ArrayList;
import java.util.List;

/**
 * @author  Heng Yuan
 */
class ChainPattern implements Pattern
{
    private final ArrayList<Pattern> m_patterns = new ArrayList<Pattern> ();

    private int m_charCount;

    public ChainPattern (Pattern pattern)
    {
        m_patterns.add (pattern);
        m_charCount = pattern.getCharCount ();
    }

    public List<Pattern> getPatterns ()
    {
        return m_patterns;
    }

    public int size ()
    {
        return m_patterns.size ();
    }

    public Pattern getFirstPattern ()
    {
        return m_patterns.get (0);
    }

    public void addPattern (Pattern pattern)
    {
        m_patterns.add (pattern);
        m_charCount = add (m_charCount, pattern.getCharCount ());
    }

    private static int add (int length1, int length2)
    {
        return length1 == -1 || length2 == -1 ? -1 : length1 + length2;
    }

    public int getLength (CCL ccl, boolean nocase)
    {
        int length = 0;
        for (Pattern pattern : m_patterns)
        {
            length = add (length, pattern.getLength (ccl, nocase));
        }
        return length;
    }

    public int getCharCount ()
    {
        return m_charCount;
    }

    @Override
    public String toString ()
    {
        if (m_patterns.size () == 1)
            return m_patterns.get (0).toString ();
        StringBuffer buffer = new StringBuffer ();
        buffer.append ("(");
        for (Pattern pattern : m_patterns)
        {
            buffer.append (pattern);
        }
        buffer.append (")");
        return buffer.toString ();
    }

    public NFA constructNFA (NFAFactory factory, NFA start)
    {
        for (Pattern pattern : m_patterns)
        {
            start = pattern.constructNFA (factory, start);
        }
        return start;
    }

    public boolean hasSubExpression ()
    {
        for (Pattern pattern : m_patterns)
        {
            if (pattern.hasSubExpression ())
            {
                return true;
            }
        }
        return false;
    }
}
