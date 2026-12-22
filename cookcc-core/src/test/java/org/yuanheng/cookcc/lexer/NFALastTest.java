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

import java.time.Duration;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 * Tests that {@link NFA#last()}, which keeps its results, gives the same end
 * of the {@code next} chain as walking it, whichever state is asked first.
 *
 * @author  Heng Yuan
 * @since   1.0.0
 */
public class NFALastTest
{
    private static final String[] PATTERNS = {
        "a", "abc", "(ab|c)*d{5}x?", "a+b|c*", "([a-z]+)/[0-9]", "(?<w>[a-z]+)!", "(a|b)(c|d)(e|f)"
    };

    /**
     * Gets all the states of the NFA of a pattern.
     */
    private static List<NFA> states (String pattern) throws Exception
    {
        CCL ccl = CCL.getByteCCL ();
        LexerPattern lp = new PatternParser (null, ccl).parse (0, 1, pattern);
        NFA start = lp.constructNFA (new NFAFactory (ccl, false), 1, 1, false);
        IdentityHashMap<NFA, NFA> seen = new IdentityHashMap<NFA, NFA> ();
        List<NFA> list = new ArrayList<NFA> ();
        ArrayDeque<NFA> todo = new ArrayDeque<NFA> ();
        todo.add (start);
        while (!todo.isEmpty ())
        {
            NFA nfa = todo.remove ();
            if (seen.put (nfa, nfa) != null)
            {
                continue;
            }
            list.add (nfa);
            if (nfa.next != null)
            {
                todo.add (nfa.next);
            }
            if (nfa.next2 != null)
            {
                todo.add (nfa.next2);
            }
        }
        return list;
    }

    private static NFA walk (NFA nfa)
    {
        while (nfa.next != null)
        {
            nfa = nfa.next;
        }
        return nfa;
    }

    private static void check (List<NFA> order)
    {
        for (NFA nfa : order)
        {
            Assertions.assertSame (walk (nfa), nfa.last ());
        }
        // again, now that every state has kept its result
        for (NFA nfa : order)
        {
            Assertions.assertSame (walk (nfa), nfa.last ());
        }
    }

    @Test
    public void testFromStart () throws Exception
    {
        for (String pattern : PATTERNS)
        {
            check (states (pattern));
        }
    }

    @Test
    public void testFromEnd () throws Exception
    {
        // the states near the end of the chain first, then the ones before them
        for (String pattern : PATTERNS)
        {
            List<NFA> list = states (pattern);
            Collections.reverse (list);
            check (list);
        }
    }

    @Test
    public void testFromMiddle () throws Exception
    {
        // a state in the middle first, so that the earlier ones stop there
        for (String pattern : PATTERNS)
        {
            List<NFA> list = states (pattern);
            List<NFA> order = new ArrayList<NFA> (list.subList (list.size () / 2, list.size ()));
            order.addAll (list.subList (0, list.size () / 2));
            check (order);
        }
    }

    @Test
    public void testLongChain () throws Exception
    {
        // the case that was quadratic: every state of a long chain
        List<NFA> list = states ("a{20000}");
        Assertions.assertTimeoutPreemptively (Duration.ofSeconds (10), () ->
        {
            NFA end = list.get (0).last ();
            for (NFA nfa : list)
            {
                Assertions.assertSame (end, nfa.last ());
            }
        });
    }
}
