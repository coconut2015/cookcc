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
 * A pattern for the bytes that are not part of a UTF-8 character.  Patterns
 * in a grammar are characters, so they cannot name these bytes.  It matches
 * one byte; a character that is complete is longer, so it is matched instead.
 *
 * @author  Heng Yuan
 * @since   1.0.0
 */
class MalformedPattern implements Pattern
{
    @Override
    public boolean hasSubExpression ()
    {
        return false;
    }

    @Override
    public int getLength (CCL ccl, boolean nocase)
    {
        return 1;
    }

    @Override
    public int getCharCount ()
    {
        return -1;
    }

    @Override
    public NFA constructNFA (NFAFactory factory, NFA start)
    {
        boolean[] bytes = new boolean[factory.getCCL ().MAX_SYMBOL + 1];
        for (int i = CCL.UTF8_SINGLE; i < factory.getCCL ().MAX_SYMBOL; ++i)
        {
            bytes[i] = true;
        }
        factory.setNFA (start, NFA.ISCCL, bytes);
        start.next = factory.createNFA (start);
        return start.next;
    }

    @Override
    public String toString ()
    {
        return "[\\x80-\\xff]";
    }
}
