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

import java.util.ArrayDeque;
import java.util.IdentityHashMap;
import java.util.Set;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 * Tests that the copies of a character set share its arrays, so that a
 * repeated character class takes little memory, also in a Unicode lexer.
 *
 * @author  Heng Yuan
 * @since   1.0.0
 */
public class CCLPartsTest
{
    /**
     * Gets the distinct sets that the states of the NFA of a pattern use.
     */
    private static Set<boolean[]> sets (CCL ccl, String pattern, boolean nocase) throws Exception
    {
        NFAFactory factory = new NFAFactory (ccl, false);
        LexerPattern lp = new PatternParser (null, ccl).parse (0, 1, pattern, nocase);
        NFA start = lp.constructNFA (factory, 1, 1, nocase);
        IdentityHashMap<NFA, NFA> seen = new IdentityHashMap<NFA, NFA> ();
        IdentityHashMap<boolean[], boolean[]> sets = new IdentityHashMap<boolean[], boolean[]> ();
        ArrayDeque<NFA> todo = new ArrayDeque<NFA> ();
        todo.add (start);
        while (!todo.isEmpty ())
        {
            NFA nfa = todo.remove ();
            if (seen.put (nfa, nfa) != null)
            {
                continue;
            }
            if (nfa.charSet != null)
            {
                sets.put (nfa.charSet, nfa.charSet);
            }
            if (nfa.next != null)
            {
                todo.add (nfa.next);
            }
            if (nfa.next2 != null)
            {
                todo.add (nfa.next2);
            }
        }
        return sets.keySet ();
    }

    @Test
    public void testSharedSets () throws Exception
    {
        // one set for all the copies
        Assertions.assertEquals (1, sets (CCL.getByteCCL (), "[a-z]{100}", false).size ());
        Assertions.assertEquals (1, sets (CCL.getCharacterCCL (), "[a-z]{100}", false).size ());
        // a letter with its other case, without and inside a class
        Assertions.assertEquals (1, sets (CCL.getCharacterCCL (), "k{100}", true).size ());
        Assertions.assertEquals (1, sets (CCL.getCharacterCCL (), "[k]{100}", true).size ());
        // the single characters, and the two halves of the surrogate pairs
        Assertions.assertEquals (3, sets (CCL.getCharacterCCL (), "[a\\u{10000}-\\u{103FF}]{100}", false).size ());
        // two different classes
        Assertions.assertEquals (2, sets (CCL.getCharacterCCL (), "([a-z][0-9]){50}", false).size ());
    }

    @Test
    public void testNocaseAndCaseKeptApart () throws Exception
    {
        // the same class, with and without nocase, gives different sets
        CCL ccl = CCL.getByteCCL ();
        NFAFactory factory = new NFAFactory (ccl, false);
        boolean[] chars = ccl.EMPTY.clone ();
        chars['a'] = true;
        NFA plain = factory.createNFA ();
        factory.constructSet (plain, chars);
        NFA nocase = factory.createNFA ();
        nocase.nocase = true;
        factory.constructSet (nocase, chars);
        Assertions.assertTrue (plain.charSet['a']);
        Assertions.assertFalse (plain.charSet['A']);
        Assertions.assertTrue (nocase.charSet['a']);
        Assertions.assertTrue (nocase.charSet['A']);
        // the set passed in is not changed
        Assertions.assertFalse (chars['A']);
    }
}
