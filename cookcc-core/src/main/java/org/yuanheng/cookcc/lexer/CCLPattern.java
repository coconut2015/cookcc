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
public class CCLPattern implements Pattern
{
    private final boolean[] m_charSet;
    private final int m_length;
    private final int m_charCount;

    public CCLPattern (boolean[] ccl)
    {
        m_charSet = ccl;

        boolean one = false;
        boolean two = false;
        boolean surrogate = false;
        // the last element is for the end of the input
        for (int i = 0; i < ccl.length - 1; ++i)
        {
            if (ccl[i])
            {
                one |= i <= Character.MAX_VALUE;
                two |= i > Character.MAX_VALUE;
                surrogate |= CCL.isSurrogate (i);
            }
        }
        m_length = !two ? 1 : one ? -1 : 2;
        m_charCount = surrogate ? -1 : 1;
    }

    public int getLength ()
    {
        return m_length;
    }

    public int getCharCount ()
    {
        return m_charCount;
    }

    public boolean[] getCharSet ()
    {
        return m_charSet;
    }

    @Override
    public String toString ()
    {
        if (m_charSet.length <= 257)
        {
            return CCL.getByteCCL ().toString (m_charSet);
        }
        return CCL.getCharacterCCL ().toString (m_charSet);
    }

    public NFA constructNFA (NFAFactory factory, NFA start)
    {
        return factory.constructSet (start, m_charSet);
    }

    public boolean hasSubExpression ()
    {
        return false;
    }
}
