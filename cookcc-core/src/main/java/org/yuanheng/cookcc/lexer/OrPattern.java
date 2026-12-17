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
class OrPattern implements Pattern
{
    private static boolean[] getCCL (CCL ccl, Pattern pattern, boolean clone)
    {
        if (pattern instanceof CCLPattern)
        {
            boolean[] c = ((CCLPattern)pattern).getCharSet ();
            if (clone)
                return c.clone ();
            return c;
        }
        else if (pattern instanceof CharPattern)
        {
            boolean[] ccl1 = ccl.EMPTY.clone ();
            ccl1[((CharPattern)pattern).getChar ()] = true;
            return ccl1;
        }
        return null;
    }

    public static ChainPattern getOrPattern (CCL ccl, ChainPattern p1, ChainPattern p2)
    {
        if (p1.size () == 1 &&
            p2.size () == 1)
        {
            Pattern pattern1 = p1.getFirstPattern ();
            Pattern pattern2 = p2.getFirstPattern ();

            boolean[] c1 = getCCL (ccl, pattern1, true);
            boolean[] c2 = getCCL (ccl, pattern2, false);

            if (c1 != null && c2 != null)
            {
                CCL.merge (c1, c2);
                return new ChainPattern (new CCLPattern (c1));
            }
        }

        return new ChainPattern (new OrPattern (p1, p2));
    }

    private final ChainPattern m_left;
    private final ChainPattern m_right;

    private final int m_length;
    private final int m_charCount;

    private OrPattern (ChainPattern left, ChainPattern right)
    {
        m_left = left;
        m_right = right;

        m_length = m_left.getLength () == m_right.getLength () ? m_left.getLength () : -1;
        m_charCount = m_left.getCharCount () == m_right.getCharCount () ? m_left.getCharCount () : -1;
    }

    public int getLength ()
    {
        return m_length;
    }

    public int getCharCount ()
    {
        return m_charCount;
    }

    @Override
    public String toString ()
    {
        return "(" + m_left + "|" + m_right + ")";
    }

    public NFA constructNFA (NFAFactory factory, NFA start)
    {
        start.next = factory.createNFA (start);
        start.next2 = factory.createNFA (start);
        NFA leftEnd = m_left.constructNFA (factory, start.next);
        NFA rightEnd = m_right.constructNFA (factory, start.next2);
        NFA end = factory.createNFA (start);
        leftEnd.next = end;
        rightEnd.next = end;
        return end;
    }

    public boolean hasSubExpression ()
    {
        return m_left.hasSubExpression () || m_right.hasSubExpression ();
    }
}
