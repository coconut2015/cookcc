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

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import org.yuanheng.cookcc.doc.GroupPosition;
import org.yuanheng.cookcc.doc.GroupScan;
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
     * The minimum of a repeat range can be the same as its maximum, but not
     * above it.
     */
    @Test
    public void testRepeatRange () throws Exception
    {
        PatternParser parser = new PatternParser (null, CCL.getByteCCL ());
        Assertions.assertEquals ("a{3}", parser.parse (0, 1, "a{3,3}").toString ());
        Assertions.assertEquals ("a{0}", parser.parse (0, 1, "a{0,0}").toString ());
        LexerException ex = Assertions.assertThrows (LexerException.class, () -> parser.parse (0, 1, "a{3,1}"));
        Assertions.assertEquals ("Error on line 1: pattern: a{3,1}, {3,1} has a minimum above its maximum.", ex.toString ());
        // the parser can be used again after the error
        Assertions.assertEquals ("a{1,3}", parser.parse (0, 1, "a{1,3}").toString ());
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
        pattern = parser.parse (0, 1, "' \\t'");
        Assertions.assertEquals ("(\\x20\\t)", pattern.toString ());
    }

    /**
     * Checks (?:r), (?i:r), (?s:r) and comments.
     */
    @Test
    public void testFlags () throws Exception
    {
        Assertions.assertEquals ("(abc)", ccl ("a(?:b)c"));
        Assertions.assertEquals ("(ab)*", ccl ("(?:ab)*"));
        Assertions.assertEquals ("(a(?i:b)c)", ccl ("a(?i:b)c"));
        Assertions.assertEquals ("(?i:(a(?-i:b)))", ccl ("(?i:a(?-i:b))"));
        // a flag after the - wins, like in flex
        Assertions.assertEquals ("(?-i:a)", ccl ("(?i-i:a)"));
        Assertions.assertEquals ("a", ccl ("(?-:a)"));

        // . matches a new line only inside (?s:r), shown as ALL
        Assertions.assertEquals ("(ALL.)", ccl ("(?s:.)."));
        Assertions.assertEquals ("(ALLALL(ALL|b))", ccl ("(?s:(.)(?:.)(.|bc*))").replace ("(bc*)", "b"));
        Assertions.assertEquals ("(ALL.ALL)", ccl ("(?s:.(?-s:.).)"));
        Assertions.assertEquals ("(?i:ALL)", ccl ("(?is:.)"));

        Assertions.assertEquals ("(ab)", ccl ("a(?# a ( comment)b"));
        Assertions.assertEquals ("a+", ccl ("a(?#)+"));
        // not in quotes
        Assertions.assertEquals (ccl ("\\(\\?#a\\)"), ccl ("\"(?#a)\""));
    }

    /**
     * Checks that a comment does not hide the start of the line.
     */
    @Test
    public void testCommentBeforeBOL () throws Exception
    {
        PatternParser parser = new PatternParser (null, CCL.getByteCCL ());
        Assertions.assertTrue (parser.parse (0, 1, "(?#x)(?#y)^a").isBol ());
        Assertions.assertFalse (parser.parse (0, 1, "b(?#x)^a").isBol ());
        Assertions.assertTrue (parser.parse (0, 1, "(?#x\n)^a").isBol ());
    }

    /**
     * Only a ^ at the start of the pattern means the beginning of a line.
     * Anywhere else, also after a new line in the pattern, it is a character.
     */
    @Test
    public void testBOL () throws Exception
    {
        PatternParser parser = new PatternParser (null, CCL.getByteCCL ());
        Assertions.assertTrue (parser.parse (0, 1, "^a").isBol ());
        Assertions.assertTrue (parser.parse (0, 1, "^^a").isBol ());
        for (String pattern : new String[]{ "a\n^b", "\n^b", "a|\n^b", "'\n'^b", "\\^a", "a^", "'^'a", "(^a)" })
        {
            Assertions.assertFalse (parser.parse (0, 1, pattern).isBol (), pattern);
        }
        Assertions.assertEquals (ccl ("a\\n\\^b"), ccl ("a\n^b"));
        Assertions.assertEquals (ccl ("\\^a"), ccl ("^^a"));
        // an error leaves nothing behind
        Assertions.assertThrows (LexerException.class, () -> parser.parse (0, 1, "^["));
        Assertions.assertFalse (parser.parse (0, 1, "a").isBol ());
        Assertions.assertThrows (LexerException.class, () -> parser.parse (0, 1, "(?#a"));
        Assertions.assertTrue (parser.parse (0, 1, "^a").isBol ());
    }

    /**
     * Half of a character above U+FFFF on its own is a character in a
     * pattern.  Only an annotation can have one.
     */
    @Test
    public void testHalfCharacters () throws Exception
    {
        PatternParser parser = new PatternParser (null, CCL.getCharacterCCL ());
        String[][] same =
        {
            { "\ud83d", "\\ud83d" },
            { "a\ude00b", "a\\ude00b" },
            { "\\\ud83d", "\\ud83d" },
            { "'\ud83d'", "\\ud83d" },
            { "\"\\\ude00\"", "\\ude00" },
            { "[a\ud83d]", "[a\\ud83d]" },
            { "[^\\\ude00]", "[^\\ude00]" },
            { "[\ud83d-\ude00]", "[\\ud83d-\\ude00]" },
            { "\ude00\ud83d", "\\ude00\\ud83d" },
            { "a(?#\ud83d)b", "ab" },
            { "a(?#\ud83d\ude00)b", "ab" },
        };
        for (String[] pair : same)
        {
            String expected = parser.parse (0, 1, pair[1]).toString ();
            Assertions.assertEquals (expected, parser.parse (0, 1, pair[0]).toString (), pair[1]);
        }
        Assertions.assertNotEquals (parser.parse (0, 1, "\ud83d").toString (), parser.parse (0, 1, "\ude00").toString ());
        // not in a lexer that reads bytes
        LexerException ex = Assertions.assertThrows (LexerException.class, () -> ccl ("a\ud83d"));
        Assertions.assertTrue (ex.toString ().contains ("Character \ud83d is out of range"), ex.toString ());
        ex = Assertions.assertThrows (LexerException.class, () -> ccl ("a(?#\ud83d"));
        Assertions.assertTrue (ex.toString ().contains ("the comment (?# has no closing )"), ex.toString ());
    }

    /**
     * A syntax error is only in the exception.  The parser prints nothing.
     */
    @Test
    public void testSyntaxError () throws Exception
    {
        PrintStream err = System.err;
        ByteArrayOutputStream bytes = new ByteArrayOutputStream ();
        System.setErr (new PrintStream (bytes, true));
        try
        {
            for (String pattern : new String[]{ "(a", "a|", "*a", "a/", ")" })
            {
                LexerException ex = Assertions.assertThrows (LexerException.class, () -> ccl (pattern), pattern);
                Assertions.assertTrue (ex.toString ().contains (", parse error"), ex.toString ());
            }
        }
        finally
        {
            System.setErr (err);
        }
        Assertions.assertEquals ("", bytes.toString ());
    }

    @Test
    public void testUnsupportedGroups () throws Exception
    {
        String[][] errors =
        {
            { "a(?=b)", "lookahead, (?=r), is not supported.  Use trailing context" },
            { "(?!a)b", "negative lookahead, (?!r), is not supported" },
            { "(?<=a)b", "lookbehind, (?<=r), is not supported" },
            { "(?<!a)b", "lookbehind, (?<!r), is not supported" },
            { "(?>a)", "atomic groups, (?>r), are not supported" },
            { "a(?R)", "recursion, (?R), is not supported" },
            { "(?(1)a|b)", "conditional patterns" },
            { "(?1)", "(?1 is not supported" },
            { "(?|a)", "(?| is not supported" },
            { "(?P<n>a)", "invalid named group" },
            { "(?<na", "invalid named group" },
            { "(?i)a", "(?i) is not supported.  Write (?i:r)" },
            { "(?x:a)", "unknown flag in (?x:r).  The flags are i and s" },
            { "a(?#b", "the comment (?# has no closing )" },
            { "a(?", "(? is not supported" },
            // the whole character, also when it is two chars
            { "(?\ud83d\ude00a)", ", (?\ud83d\ude00 is not supported." },
            { "a(?\ud83d\ude00", ", (?\ud83d\ude00 is not supported." },
            { "(?\u03b1a)", ", (?\u03b1 is not supported." },
            // half of a pair on its own is all there is
            { "(?\ud83da)", ", (?\ud83d is not supported." },
        };
        for (String[] error : errors)
        {
            LexerException ex = Assertions.assertThrows (LexerException.class, () -> ccl (error[0]), error[0]);
            Assertions.assertTrue (ex.toString ().contains (error[1]), ex.toString ());
        }
    }

    private static void append (StringBuilder builder, GroupPosition position)
    {
        builder.append (position.isFromEnd () ? " -" : " ").append (position.getOffset ());
        for (GroupScan scan : position.getScans ())
        {
            builder.append ('[').append (scan.getChars ()).append (']');
            if (scan.getSkip () > 0)
            {
                builder.append (scan.getSkip ());
            }
        }
    }

    private static String groups (String text) throws Exception
    {
        return groups (text, false);
    }

    private static String groups (String text, boolean nocase) throws Exception
    {
        LexerPattern pattern = new PatternParser (null, CCL.getByteCCL ()).parse (0, 1, text, nocase);
        StringBuilder builder = new StringBuilder ();
        for (PatternGroup group : pattern.getGroups ())
        {
            builder.append (group.getName ());
            append (builder, group.getStart ());
            append (builder, group.getEnd ());
            builder.append (';');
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
        // no text, although the length of b* is not known
        Assertions.assertEquals ("x 0 -1;", groups ("(?<x>[a-z]+)(b*){0}[a-z]"));
        Assertions.assertEquals ("x 1 -0;", groups ("a(?<x>b*)$"));
        Assertions.assertEquals ("x 1 -0;", groups ("a(?<x>b*)<<EOF>>"));
    }

    /**
     * Checks groups that the lexer has to search for.  Brackets hold the
     * first and the last character of each range to look for, followed by the
     * distance to add.
     */
    @Test
    public void testScannedGroups () throws Exception
    {
        Assertions.assertEquals ("k 0 0[==];v 0[==]1 -0;", groups ("(?<k>[a-z]+)=(?<v>[0-9]+)"));
        Assertions.assertEquals ("a 0 0[,,];b 0[,,]1 0[;;];c 0[;;]1 -0;",
                                 groups ("(?<a>[a-z]+),(?<b>[0-9]*);(?<c>.+)"));
        // the text between the groups can vary too
        Assertions.assertEquals ("k 0 0[  ==];v 0[09] -0;", groups ("(?<k>[a-z]+)[ ]*=[ ]*(?<v>[0-9]+)"));
        // the part after the group can be empty
        Assertions.assertEquals ("a 0 0[09];b 0[09] -0;", groups ("(?<a>[a-z]+)(?<b>[0-9]*)"));
        // only the end of a+b? is certain, not where the b is
        Assertions.assertEquals ("x 0 0[cc];", groups ("(?<x>a+b?a*)c+"));
        Assertions.assertEquals ("x 0 0[==];", groups ("(?<x>(ab|c)+)=d*"));
        Assertions.assertEquals ("x 0 0[==];y 0[==]1 0[==]3;", groups ("(?<x>a*)=(?<y>bc)d*"));
        // a fixed distance is used when there is one
        Assertions.assertEquals ("x -1 -0;", groups ("a*b*(?<x>c)"));
        Assertions.assertEquals ("k 0 0[==];", groups ("(?<k>a+)=b*/c"));
    }

    private static void checkNotLocated (String msg, String text, boolean nocase) throws Exception
    {
        LexerException ex = Assertions.assertThrows (LexerException.class, () -> groups (text, nocase), text);
        Assertions.assertTrue (ex.toString ().contains (msg), ex.toString ());
    }

    @Test
    public void testNotLocatedGroups () throws Exception
    {
        checkNotLocated ("where group a ends", "(?<a>[a-z]+)(?<b>[a-z0-9]+)", false);
        checkNotLocated ("where group a ends", "(?<a>.+)=(?<b>.+)", false);
        checkNotLocated ("where group b starts", "a*[ab]?(?<b>b+)", false);
        // what follows can start with a character of the group, after a part that can be empty
        checkNotLocated ("where group a ends", "(?<a>a+)=?a+", false);
    }

    /**
     * Checks that nocase is taken into account, both in the group and in what
     * follows it.
     */
    @Test
    public void testNocaseGroups () throws Exception
    {
        Assertions.assertEquals ("a 0 0[XX];", groups ("(?<a>[a-z]+)X[0-9]*", false));
        checkNotLocated ("where group a ends", "(?<a>[a-z]+)X[0-9]*", true);
        Assertions.assertEquals ("a 0 0[XXxx];", groups ("(?<a>[0-9]+)x[0-9]*", true));
        Assertions.assertEquals ("a 0 0[XX];", groups ("(?<a>[a-z]+)(?:X)[0-9]*", false));
        checkNotLocated ("where group a ends", "(?<a>[a-z]+)(?i:X)[0-9]*", false);
        Assertions.assertEquals ("a 0 0[XXxx];", groups ("(?i:(?<a>[0-9]+)x)[0-9]*", false));
        Assertions.assertEquals ("a 0 0[XX];", groups ("(?<a>(?-i:[a-z])+)(?-i:X)[0-9]*", true));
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
