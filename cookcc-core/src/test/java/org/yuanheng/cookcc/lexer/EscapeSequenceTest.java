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

import java.util.*;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 * Tests every escape sequence of a backslash and a letter or a digit, in a
 * pattern, in a quoted string and in a character class.
 *
 * @author  Heng Yuan
 */
public class EscapeSequenceTest
{
    /**
     * The character of each escape, or -1 if the escape is an error.  Letters
     * that are not listed are the letter itself.
     */
    private static final Map<Character, Integer> s_escapes = new HashMap<Character, Integer> ();

    static
    {
        s_escapes.put ('a', 7);
        s_escapes.put ('b', 8);
        s_escapes.put ('e', 27);
        s_escapes.put ('f', 12);
        s_escapes.put ('n', 10);
        s_escapes.put ('r', 13);
        s_escapes.put ('s', 32);
        s_escapes.put ('t', 9);
        s_escapes.put ('v', 11);
        // these need digits
        s_escapes.put ('u', -1);
        s_escapes.put ('x', -1);
        // upper case forms of some of them
        s_escapes.put ('B', 8);
        s_escapes.put ('E', 27);
        s_escapes.put ('F', 12);
        s_escapes.put ('N', 10);
        s_escapes.put ('R', 13);
        s_escapes.put ('S', 32);
        s_escapes.put ('T', 9);
        // octal digits
        for (char ch = '0'; ch <= '7'; ++ch)
        {
            s_escapes.put (ch, ch - '0');
        }
        s_escapes.put ('8', -1);
        s_escapes.put ('9', -1);
    }

    /**
     * Gets the characters that a pattern can match in a byte lexer.
     */
    private static Set<Integer> match (String pattern) throws Exception
    {
        CCL ccl = CCL.getByteCCL ();
        LexerPattern lp = new PatternParser (null, ccl).parse (0, 1, pattern);
        NFA nfa = lp.constructNFA (new NFAFactory (ccl, false), 1, 1, false);
        Set<Integer> set = new TreeSet<Integer> ();
        for (int ch = 0; ch < 256; ++ch)
        {
            if (nfa.canMatch ((char)ch))
            {
                set.add (ch);
            }
        }
        return set;
    }

    private static void check (char ch, String pattern) throws Exception
    {
        Integer expected = s_escapes.get (ch);
        if (expected == null)
        {
            expected = (int)ch;
        }
        if (expected < 0)
        {
            Assertions.assertThrows (Exception.class, () -> match (pattern), pattern);
        }
        else
        {
            Assertions.assertEquals (Collections.singleton (expected), match (pattern), pattern);
        }
    }

    @Test
    public void testEveryEscape () throws Exception
    {
        StringBuilder chars = new StringBuilder ();
        for (char ch = 'a'; ch <= 'z'; ++ch)
        {
            chars.append (ch);
        }
        for (char ch = 'A'; ch <= 'Z'; ++ch)
        {
            chars.append (ch);
        }
        for (char ch = '0'; ch <= '9'; ++ch)
        {
            chars.append (ch);
        }
        for (char ch : chars.toString ().toCharArray ())
        {
            check (ch, "\\" + ch);
            check (ch, "\"\\" + ch + "\"");
            check (ch, "[\\" + ch + "]");
        }
    }

    @Test
    public void testEscapesFollowedByText () throws Exception
    {
        // the escape ends where its digits end
        Assertions.assertEquals (new TreeSet<Integer> (Arrays.asList (7, (int)'b')), match ("\\ab"));
        Assertions.assertEquals (new TreeSet<Integer> (Arrays.asList (11, (int)'x')), match ("[\\vx]"));
        Assertions.assertEquals (new TreeSet<Integer> (Arrays.asList (4, (int)'g')), match ("\\x4g"));
        Assertions.assertEquals (new TreeSet<Integer> (Arrays.asList (0x4f, (int)'g')), match ("[\\x4fg]"));
        Assertions.assertEquals (new TreeSet<Integer> (Arrays.asList (012, (int)'8')), match ("\"\\0128\""));
        // a range between two escapes
        Assertions.assertEquals (new TreeSet<Integer> (Arrays.asList (7, 8, 9, 10, 11)), match ("[\\a-\\v]"));
    }

    private static Set<Integer> range (int... bounds)
    {
        Set<Integer> set = new TreeSet<Integer> ();
        for (int i = 0; i < bounds.length; i += 2)
        {
            for (int ch = bounds[i]; ch <= bounds[i + 1]; ++ch)
            {
                set.add (ch);
            }
        }
        return set;
    }

    /**
     * The POSIX classes are built from escapes too; a range after an escape
     * such as [\x0-\x1f] used to lose its hyphen.
     */
    @Test
    public void testPosixClasses () throws Exception
    {
        Assertions.assertEquals (range (0, 0x1f, 0x7f, 0x7f), match ("[[:cntrl:]]"));
        Assertions.assertEquals (range (0, 0x7f), match ("[[:ascii:]]"));
        Assertions.assertEquals (range (9, 13, ' ', ' '), match ("[[:space:]]"));
        Assertions.assertEquals (range (' ', ' ', 9, 9), match ("[[:blank:]]"));
        Assertions.assertEquals (range ('!', '/', ':', '@', '[', '`', '{', '~'), match ("[[:punct:]]"));
        Assertions.assertEquals (range ('!', '~'), match ("[[:graph:]]"));
        Assertions.assertEquals (range (' ', '~'), match ("[[:print:]]"));
        Assertions.assertEquals (range ('0', '9', 'A', 'F', 'a', 'f'), match ("[[:xdigit:]]"));
        Assertions.assertEquals (range ('0', '9', 'A', 'Z', '_', '_', 'a', 'z'), match ("[[:word:]]"));
        // ASCII only
        Assertions.assertEquals (range ('A', 'Z', 'a', 'z'), match ("[[:alpha:]]"));
    }

    /**
     * [:^name:] is every character that is not in the class, the line feed
     * included.
     */
    @Test
    public void testNegatedPosixClasses () throws Exception
    {
        for (String name : new String[]{ "lower", "upper", "ascii", "alpha", "digit", "alnum", "punct", "graph", "print",
                                         "blank", "cntrl", "xdigit", "space", "word" })
        {
            Set<Integer> expected = range (0, 255);
            expected.removeAll (match ("[[:" + name + ":]]"));
            Assertions.assertEquals (expected, match ("[[:^" + name + ":]]"), name);
            Assertions.assertEquals (expected, match ("[^[:" + name + ":]]"), name);
        }
        Assertions.assertTrue (match ("[[:^alpha:]]").contains ((int)'\n'));
        Assertions.assertFalse (match ("[[:^space:]]").contains ((int)'\n'));
        Assertions.assertEquals (range ('\n', '\n', 'a', 'a'), match ("[[:^alpha:]a]{-}[\\0-\\x09\\x0b-`b-\\xff]"));

        // not half of a character in a Unicode lexer
        boolean[] set = CCL.getCharacterCCL ().getPosixCCL ("[:^alpha:]");
        Assertions.assertTrue (set['\n']);
        Assertions.assertTrue (set[0x1f600]);
        Assertions.assertFalse (set[0xd83d]);
        Assertions.assertFalse (set[set.length - 1]);
    }

    @Test
    public void testEsc () throws Exception
    {
        int[] pos = new int[1];
        Assertions.assertEquals (7, CCL.esc ("\\abc", pos));
        Assertions.assertEquals (2, pos[0]);

        // a character that is not a digit is not part of the escape
        pos[0] = 0;
        Assertions.assertEquals (4, CCL.esc ("\\x4g", pos));
        Assertions.assertEquals (3, pos[0]);
        pos[0] = 0;
        Assertions.assertEquals (0x12, CCL.esc ("\\u12g", pos));
        Assertions.assertEquals (4, pos[0]);
        pos[0] = 0;
        Assertions.assertEquals (1, CCL.esc ("\\18", pos));
        Assertions.assertEquals (2, pos[0]);
        pos[0] = 0;
        Assertions.assertEquals (1, CCL.esc ("\\1-", pos));
        Assertions.assertEquals (2, pos[0]);
        pos[0] = 0;
        Assertions.assertEquals (012, CCL.esc ("\\128", pos));
        Assertions.assertEquals (3, pos[0]);
        pos[0] = 0;
        Assertions.assertEquals (0123, CCL.esc ("\\1234", pos));
        Assertions.assertEquals (4, pos[0]);
        pos[0] = 0;
        Assertions.assertEquals (0x12, CCL.esc ("\\x123", pos));
        Assertions.assertEquals (4, pos[0]);
        pos[0] = 0;
        Assertions.assertEquals (0x1234, CCL.esc ("\\u12345", pos));
        Assertions.assertEquals (6, pos[0]);

        Assertions.assertThrows (Exception.class, () -> CCL.esc ("\\xg", new int[1]));
        Assertions.assertThrows (Exception.class, () -> CCL.esc ("\\u", new int[1]));
        Assertions.assertThrows (Exception.class, () -> CCL.esc ("\\", new int[1]));
    }
}
