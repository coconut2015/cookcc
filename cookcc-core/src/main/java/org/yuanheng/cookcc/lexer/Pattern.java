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
interface Pattern
{
    public boolean hasSubExpression ();

    /**
     * Gets the length of the text that this pattern matches.
     *
     * @param   ccl
     *          the character set of the lexer.
     * @param   nocase
     *          whether the pattern ignores case.  In UTF-8, the other case of a
     *          character can have a different number of bytes.
     * @return  the number of bytes or <code>char</code>s, or -1 if it is not
     *          fixed.
     */
    public int getLength (CCL ccl, boolean nocase);

    /**
     * Gets the number of whole characters in the text that this pattern
     * matches.  In a Unicode lexer, a character above U+FFFF is one character
     * but two <code>char</code>s.  In a UTF-8 lexer, a character has 1 to 4 bytes.
     *
     * @return  the number of characters, or -1 if it is not fixed or if the
     *          pattern can match half of a surrogate pair.
     */
    public int getCharCount ();

    /**
     * Construct NFAs for the existing pattern.
     *
     * @param   factory
     *          The factory used to create new NFA nodes
     * @param   start
     *          The start NFA to work with
     * @return  The end NFA of the generated pattern.
     */
    public NFA constructNFA (NFAFactory factory, NFA start);
}
