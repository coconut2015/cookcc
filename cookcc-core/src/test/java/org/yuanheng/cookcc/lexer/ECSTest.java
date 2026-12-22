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
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 * Tests the equivalent character classes.
 *
 * @author  Heng Yuan
 * @since   1.0.0
 */
public class ECSTest
{
    /**
     * Checks the groups against ones worked out from scratch: two characters
     * are in the same group if they are in the same sets, and the groups are
     * numbered in the order of their first characters.
     */
    private static void check (ECS ecs, List<boolean[]> sets, int size)
    {
        Map<String, Integer> numbers = new HashMap<String, Integer> ();
        for (int c = 0; c < size; ++c)
        {
            StringBuilder key = new StringBuilder ();
            for (boolean[] set : sets)
            {
                key.append (set[c] ? '1' : '0');
            }
            Integer number = numbers.get (key.toString ());
            if (number == null)
            {
                number = numbers.size ();
                numbers.put (key.toString (), number);
            }
            Assertions.assertEquals (number.intValue (), ecs.getGroup (c), "character " + c);
        }
        Assertions.assertEquals (numbers.size (), ecs.getGroupCount ());
        int[] lookup = ecs.getLookup ();
        Assertions.assertEquals (numbers.size (), lookup.length);
        for (int i = 0; i < lookup.length; ++i)
        {
            Assertions.assertEquals (i, ecs.getGroup (lookup[i]));
        }
    }

    /**
     * Characters and sets in any order, many of them more than once.
     */
    @Test
    public void testRandomGroups ()
    {
        int size = 12;
        for (int seed = 0; seed < 200; ++seed)
        {
            Random random = new Random (seed);
            ECS ecs = new ECS (size - 1);
            List<boolean[]> sets = new ArrayList<boolean[]> ();
            check (ecs, sets, size);
            for (int i = 0; i < 15; ++i)
            {
                boolean[] set = new boolean[size];
                if (random.nextInt (3) > 0)
                {
                    // the first and the last character come up too
                    int ch = random.nextInt (size);
                    set[ch] = true;
                    ecs.add (ch);
                }
                else
                {
                    for (int c = 0; c < size; ++c)
                    {
                        set[c] = random.nextBoolean ();
                    }
                    ecs.add (set);
                }
                sets.add (set);
                check (ecs, sets, size);
            }
        }
    }

    /**
     * A set of one character does not make a later add of the character wrong,
     * nor the other way around, and other characters are still split.
     */
    @Test
    public void testSingleCharacter ()
    {
        ECS ecs = new ECS (3);
        ecs.add (2);
        ecs.add (2);
        Assertions.assertArrayEquals (new int[]{ 0, 0, 1, 0 }, ecs.getGroups ());
        ecs.add (new boolean[]{ false, true, true, false });
        Assertions.assertArrayEquals (new int[]{ 0, 1, 2, 0 }, ecs.getGroups ());
        ecs.add (2);
        ecs.add (1);
        Assertions.assertArrayEquals (new int[]{ 0, 1, 2, 0 }, ecs.getGroups ());
        ecs.add (3);
        Assertions.assertArrayEquals (new int[]{ 0, 1, 2, 3 }, ecs.getGroups ());
    }

    /**
     * A repeated character does not go over the whole character set of a
     * Unicode lexer each time.
     */
    @Test
    public void testRepeatedCharacter () throws Exception
    {
        final CCL ccl = CCL.getCharacterCCL ();
        final NFAFactory factory = new NFAFactory (ccl, false);
        Assertions.assertTimeoutPreemptively (Duration.ofSeconds (20), () ->
            new PatternParser (null, ccl).parse (0, 1, "(ab){100000}", false).constructNFA (factory, 1, 1, false));
        // a, b and everything else
        Assertions.assertEquals (3, factory.getECS ().getGroupCount ());
    }
}
