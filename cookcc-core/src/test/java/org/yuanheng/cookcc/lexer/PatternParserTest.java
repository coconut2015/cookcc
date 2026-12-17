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

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import org.yuanheng.cookcc.doc.PatternGroup;
import org.yuanheng.cookcc.exception.LexerException;

/**
 * @author  Heng Yuan
 */
public class PatternParserTest
{
    @Test
    public void testPattern () throws Exception
    {
        PatternParser parser = new PatternParser (null, CCL.getByteCCL ());
        LexerPattern pattern;
        pattern = parser.parse (0, 1, ".");
        Assertions.assertEquals (".", pattern.toString ());
        pattern = parser.parse (0, 1, ".|a");
        Assertions.assertEquals (".", pattern.toString ());
        pattern = parser.parse (0, 1, ".|\n");
        Assertions.assertEquals ("(.|\\n)", pattern.toString ());
        pattern = parser.parse (0, 1, "a*b*c*");
        Assertions.assertEquals ("(a*b*c*)", pattern.toString ());
        pattern = parser.parse (0, 1, "abcdefg");
        Assertions.assertEquals ("(abcdefg)", pattern.toString ());
        pattern = parser.parse (0, 1, "a[a-z]{-}[abc]{+}[c]b");
        Assertions.assertEquals ("(a[c-z]b)", pattern.toString ());
        pattern = parser.parse (0, 1, "a*a+a?a{1}a{1,}a{,1}a{1,2}");
        Assertions.assertEquals ("(a*a+a?a{1}a{1,}a{,1}a{1,2})", pattern.toString ());
        pattern = parser.parse (0, 1, "cat|dog");
        Assertions.assertEquals ("((cat)|(dog))", pattern.toString ());
        pattern = parser.parse (0, 1, "cat|d(og)");
        Assertions.assertEquals ("((cat)|(d(og)))", pattern.toString ());
        pattern = parser.parse (0, 1, "ca[t]|d(og)");
        Assertions.assertEquals ("((ca[t])|(d(og)))", pattern.toString ());
        pattern = parser.parse (0, 1, "a*b*|c*d+|e?f{2,3}");
        Assertions.assertEquals ("(((a*b*)|(c*d+))|(e?f{2,3}))", pattern.toString ());
    }

    /**
     * Documents current behaviour: a repeat range whose minimum is above its
     * maximum is accepted instead of being reported as an error.
     */
    @Test
    public void testReversedRepeatRange () throws Exception
    {
        PatternParser parser = new PatternParser (null, CCL.getByteCCL ());
        LexerPattern pattern = parser.parse (0, 1, "a{3,1}");
        Assertions.assertEquals ("a{3,1}", pattern.toString ());
    }

    @Test
    public void testMergePattern () throws Exception
    {
        PatternParser parser = new PatternParser (null, CCL.getByteCCL ());
        LexerPattern pattern;
        pattern = parser.parse (0, 1, "a|b|c|d");
        Assertions.assertEquals ("[a-d]", pattern.toString ());
        pattern = parser.parse (0, 1, "[a-d]|b|c|[x-z]");
        Assertions.assertEquals ("[a-dx-z]", pattern.toString ());
    }

    @Test
    public void testCCLPattern () throws Exception
    {
        PatternParser parser = new PatternParser (null, CCL.getByteCCL ());
        LexerPattern pattern;
        pattern = parser.parse (0, 1, "[a]|[b]");
        Assertions.assertEquals ("[ab]", pattern.toString ());
        //pattern = parser.parse ("[[:alpha:]]");
        //Assert.assertEquals ("[A-Za-z]", pattern.toString ());
        pattern = parser.parse (0, 1, "[a-zA-Z]");
        Assertions.assertEquals ("[A-Za-z]", pattern.toString ());
    }

    private static String ccl (String text) throws Exception
    {
        return new PatternParser (null, CCL.getByteCCL ()).parse (0, 1, text).toString ();
    }

    /**
     * Compares a character class with one that escapes its literal -.
     */
    private static void checkHyphen (String expected, String text) throws Exception
    {
        Assertions.assertEquals (ccl (expected), ccl (text), text);
    }

    /**
     * Like in flex, a - is literal at either end of a character class.
     */
    @Test
    public void testCCLHyphen () throws Exception
    {
        checkHyphen ("[+\\-]", "[+-]");
        checkHyphen ("[+\\-]", "[-+]");
        checkHyphen ("[\\-]", "[-]");
        checkHyphen ("[^a\\-]", "[^-a]");
        checkHyphen ("[^a\\-]", "[^a-]");
        checkHyphen ("[^\\-]", "[^-]");
        checkHyphen ("[abc\\-]", "[a-c-]");
        checkHyphen ("[abc\\-]", "[-a-c]");
        checkHyphen ("[[:alpha:]\\-]", "[[:alpha:]-]");
        checkHyphen ("[[:alpha:]\\-]", "[-[:alpha:]]");
        // a - can also be the start or the end of a range
        checkHyphen ("[+,\\-]", "[+--]");
        checkHyphen ("[\\-.\\/]", "[--\\/]");
        checkHyphen ("[abcxyz]", "[a-cx-z]");
    }

    @Test
    public void testCCLBadHyphen () throws Exception
    {
        for (String text : new String[]{ "[a-z-9]", "[a-c-e]", "[[:alpha:]-z]", "[a-[:digit:]]" })
        {
            LexerException ex = Assertions.assertThrows (LexerException.class, () -> ccl (text), text);
            Assertions.assertTrue (ex.toString ().contains ("a - must be between two characters"), ex.toString ());
        }
    }

    @Test
    public void testQuotePattern () throws Exception
    {
        PatternParser parser = new PatternParser (null, CCL.getByteCCL ());
        LexerPattern pattern;
        pattern = parser.parse (0, 1, "'a'");
        Assertions.assertEquals ("a", pattern.toString ());
        pattern = parser.parse (0, 1, "\"a\"");
        Assertions.assertEquals ("a", pattern.toString ());
        pattern = parser.parse (0, 1, "'ab'");
        Assertions.assertEquals ("(ab)", pattern.toString ());
        pattern = parser.parse (0, 1, "\"ab\"");
        Assertions.assertEquals ("(ab)", pattern.toString ());
        pattern = parser.parse (0, 1, "\"'ab'\"");
        Assertions.assertEquals ("(\\'ab\\')", pattern.toString ());
        pattern = parser.parse (0, 1, "'\"ab\"'");
        Assertions.assertEquals ("(\\\"ab\\\")", pattern.toString ());
        pattern = parser.parse (0, 1, "'\\s\\t'");
        Assertions.assertEquals ("(\\s\\t)", pattern.toString ());
    }

    private static String groups (String text) throws Exception
    {
        LexerPattern pattern = new PatternParser (null, CCL.getByteCCL ()).parse (0, 1, text);
        StringBuilder builder = new StringBuilder ();
        for (PatternGroup group : pattern.getGroups ())
        {
            builder.append (group.getName ())
                   .append (group.isStartFromEnd () ? " -" : " ").append (group.getStart ())
                   .append (group.isEndFromEnd () ? " -" : " ").append (group.getEnd ()).append (';');
        }
        return builder.toString ();
    }

    /**
     * Checks where the named groups are.  A distance with a minus sign is
     * from the end of the match.
     */
    @Test
    public void testNamedGroups () throws Exception
    {
        PatternParser parser = new PatternParser (null, CCL.getByteCCL ());
        Assertions.assertEquals ("(a(?<x>b*)c)", parser.parse (0, 1, "a(?<x>b*)c").toString ());

        Assertions.assertEquals ("", groups ("a(b)c"));
        Assertions.assertEquals ("x 0 -0;", groups ("(?<x>a*)"));
        Assertions.assertEquals ("x 1 3;", groups ("a(?<x>bc)d*"));
        Assertions.assertEquals ("x -3 -1;", groups ("a*(?<x>bc)d"));
        Assertions.assertEquals ("x 1 -2;", groups ("a(?<x>b*)cd"));
        Assertions.assertEquals ("x 2 3;", groups ("a(b(?<x>c))d*"));
        Assertions.assertEquals ("x 1 -0;y 2 3;", groups ("a(?<x>b(?<y>c)d*)"));
        Assertions.assertEquals ("x 2 4;", groups ("(ab|cd)(?<x>ef|gh)i*"));
        Assertions.assertEquals ("x 1 -0;", groups ("a(?<x>b*)/cd"));
        Assertions.assertEquals ("x 1 -0;", groups ("a(?<x>b*)$"));
        Assertions.assertEquals ("x 1 -0;", groups ("a(?<x>b*)<<EOF>>"));
    }

    /**
     * Checks that text that looks like a group, but is in quotes or in a
     * character class, is not one.
     */
    @Test
    public void testNotGroups () throws Exception
    {
        Assertions.assertEquals ("", groups ("\"(?<x>\"a"));
        Assertions.assertEquals ("", groups ("'(?<x>'a"));
        Assertions.assertEquals ("", groups ("[(?<x>]a"));
        Assertions.assertEquals ("", groups ("\\(\\?<x>a"));
    }
}
