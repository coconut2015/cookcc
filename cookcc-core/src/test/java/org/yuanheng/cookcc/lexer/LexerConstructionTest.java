/*
 * Copyright (c) 2026-2027, Heng Yuan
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

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.time.Duration;
import java.util.*;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import org.yuanheng.cookcc.OptionMap;
import org.yuanheng.cookcc.dfa.ECSTable;
import org.yuanheng.cookcc.doc.Document;
import org.yuanheng.cookcc.doc.LexerStateDoc;
import org.yuanheng.cookcc.doc.PatternDoc;
import org.yuanheng.cookcc.exception.LexerException;
import org.yuanheng.cookcc.exception.UnknownNameException;
import org.yuanheng.cookcc.input.xml.XmlParser;

/**
 * Tests the lexer DFA construction and its analysis: DFA minimization,
 * patterns that can never match, states that do not cover all characters,
 * backup, patterns that span lines in line mode, and errors in patterns.
 *
 * @author  Heng Yuan
 */
public class LexerConstructionTest
{
    @TempDir
    public File m_folder;

    private File newFile () throws IOException
    {
        return File.createTempFile ("test", null, m_folder);
    }

    /**
     * Builds a lexer with one rule per pattern, all in the INITIAL state.
     */
    private Lexer build (String... patterns) throws Exception
    {
        return build (false, patterns);
    }

    /**
     * Builds a lexer with one rule per pattern, all in the INITIAL state.
     */
    private Lexer build (boolean lineMode, String... patterns) throws Exception
    {
        StringBuilder rules = new StringBuilder ();
        for (String pattern : patterns)
            rules.append ("<rule><pattern><![CDATA[").append (pattern).append ("]]></pattern><action>return 1;</action></rule>\n");
        return buildRules (lineMode, rules.toString ());
    }

    /**
     * Builds a lexer from the given rule elements.
     */
    private Lexer buildRules (boolean lineMode, String rules) throws Exception
    {
        StringBuilder xml = new StringBuilder ("<?xml version=\"1.0\"?>\n<cookcc>\n<lexer linemode=\"" + lineMode + "\">\n");
        xml.append ("<shortcut name=\"digit\">[0-9]</shortcut>\n");
        xml.append (rules);
        xml.append ("</lexer>\n</cookcc>\n");

        File file = newFile ();
        Writer writer = new OutputStreamWriter (new FileOutputStream (file), "UTF-8");
        writer.write (xml.toString ());
        writer.close ();

        Document doc = XmlParser.parse (file);
        Assertions.assertNotNull (doc);
        return Lexer.getLexer (doc, new OptionMap ());
    }

    private static List<String> patterns (Map<LexerStateDoc, Collection<PatternDoc>> map)
    {
        List<String> list = new ArrayList<String> ();
        if (map != null)
        {
            for (Collection<PatternDoc> patternDocs : map.values ())
                for (PatternDoc patternDoc : patternDocs)
                    list.add (patternDoc.getPattern ());
        }
        return list;
    }

    @Test
    public void testEquivalentPatternsGiveSameMinimalDfa () throws Exception
    {
        // The same language written three ways.  Without minimization, each
        // would give a different number of DFA states.
        int size = build ("(a|b)*abb").getDFA ().size ();
        Assertions.assertEquals (size, build ("[ab]*abb").getDFA ().size ());
        Assertions.assertEquals (size, build ("(a*b*)*abb").getDFA ().size ());
        Assertions.assertEquals (size, build ("(a|b)*a(b|b)b").getDFA ().size ());
    }

    @Test
    public void testRedundantAlternativesAddNoStates () throws Exception
    {
        Assertions.assertEquals (build ("abc").getDFA ().size (), build ("abc|abc|(abc)").getDFA ().size ());
    }

    @Test
    public void testShadowedPatternCannotMatch () throws Exception
    {
        Lexer lexer = build ("[a-z]+", "abc", "[0-9]+");
        Assertions.assertEquals (java.util.Arrays.asList ("abc"), patterns (lexer.getUnusedPatterns ()));
    }

    @Test
    public void testNoUnusedPatterns () throws Exception
    {
        Lexer lexer = build ("abc", "[a-z]+");
        Assertions.assertTrue (patterns (lexer.getUnusedPatterns ()).isEmpty ());
    }

    @Test
    public void testPatternsThatSpanLines () throws Exception
    {
        // [^a] and . can be a '\n', and the trailing context counts too
        Lexer lexer = build (true, "a\\nb", "[^a]a", "(a|\\n)+b", "c/\\nd", "e\\n$", "f\\n(g)?", "[^h]\\n\\n");
        Assertions.assertEquals (Arrays.asList ("a\\nb", "[^a]a", "(a|\\n)+b", "c/\\nd", "e\\n$", "f\\n(g)?", "[^h]\\n\\n"),
                                 patterns (lexer.getMultiLinePatterns ()));
    }

    @Test
    public void testPatternsThatEndAtTheEndOfALine () throws Exception
    {
        // a '\n' at the end, as the trailing context or not, keeps the text on one line
        Lexer lexer = build (true, "a\\n", "\\n", "b$", "c/\\n", "(d\\n)?", ".|\\n", "[^\\n]+", "x\\n?");
        Assertions.assertTrue (patterns (lexer.getMultiLinePatterns ()).isEmpty ());
        // nor the default rule, which matches a '\n' too
        Assertions.assertTrue (patterns (build (true, "[a-z]").getMultiLinePatterns ()).isEmpty ());
    }

    @Test
    public void testPatternsThatSpanLinesWithoutLineMode () throws Exception
    {
        Assertions.assertTrue (patterns (build (false, "a\\nb", "[^a]a").getMultiLinePatterns ()).isEmpty ());
    }

    @Test
    public void testIncompleteState () throws Exception
    {
        // Neither every character nor the end of the input is covered.
        Lexer lexer = build ("[a-z]+");
        Assertions.assertEquals ("[INITIAL]", names (lexer.getIncompleteStates ()));
        Assertions.assertEquals ("[INITIAL]", names (lexer.getNoEofStates ()));
    }

    @Test
    public void testMissingEofRule () throws Exception
    {
        // Every character is covered, but the end of the input is not.
        Lexer lexer = build ("[a-z]+", ".|\\n");
        Assertions.assertNull (lexer.getIncompleteStates ());
        Assertions.assertEquals ("[INITIAL]", names (lexer.getNoEofStates ()));
        // the same with every byte in one class
        lexer = build ("[\\x00-\\xff]");
        Assertions.assertNull (lexer.getIncompleteStates ());
        Assertions.assertEquals ("[INITIAL]", names (lexer.getNoEofStates ()));
    }

    @Test
    public void testMissingCharacters () throws Exception
    {
        // The end of the input is covered, but not every character.
        Lexer lexer = build ("[a-z]+", "\\n", "<<EOF>>");
        Assertions.assertEquals ("[INITIAL]", names (lexer.getIncompleteStates ()));
        Assertions.assertNull (lexer.getNoEofStates ());
        // the last byte missing
        lexer = build ("[\\x00-\\xfe]", "<<EOF>>");
        Assertions.assertEquals ("[INITIAL]", names (lexer.getIncompleteStates ()));
    }

    @Test
    public void testCompleteState () throws Exception
    {
        Lexer lexer = build ("[a-z]+", ".|\\n", "<<EOF>>");
        Assertions.assertNull (lexer.getIncompleteStates ());
        Assertions.assertNull (lexer.getNoEofStates ());
    }

    @Test
    public void testIncompleteStatesAreSeparate () throws Exception
    {
        // Each state is checked on its own: INITIAL misses characters,
        // COMMENT misses the end of the input, and DONE has both.
        Lexer lexer = buildRules (false,
            "<rule><pattern>[a-z]+</pattern></rule>\n" +
            "<rule><pattern>\"/*\"</pattern><action>begin (COMMENT);</action></rule>\n" +
            "<rule><pattern>&lt;&lt;EOF&gt;&gt;</pattern><action>return 0;</action></rule>\n" +
            "<rule state=\"COMMENT\"><pattern>\"*/\"</pattern><action>begin (INITIAL);</action></rule>\n" +
            "<rule state=\"COMMENT\"><pattern>.|\\n</pattern></rule>\n" +
            "<rule state=\"DONE\"><pattern>.|\\n</pattern></rule>\n" +
            "<rule state=\"DONE\"><pattern>&lt;&lt;EOF&gt;&gt;</pattern><action>return 0;</action></rule>\n");
        Assertions.assertEquals ("[INITIAL]", names (lexer.getIncompleteStates ()));
        Assertions.assertEquals ("[COMMENT]", names (lexer.getNoEofStates ()));
    }

    @Test
    public void testEofRuleInAllStates () throws Exception
    {
        // one <<EOF>> rule for several states covers each of them
        Lexer lexer = buildRules (false,
            "<rule><pattern>.|\\n</pattern></rule>\n" +
            "<rule state=\"COMMENT\"><pattern>.|\\n</pattern></rule>\n" +
            "<rule state=\"INITIAL,COMMENT\"><pattern>&lt;&lt;EOF&gt;&gt;</pattern><action>return 0;</action></rule>\n");
        Assertions.assertNull (lexer.getIncompleteStates ());
        Assertions.assertNull (lexer.getNoEofStates ());
    }

    /**
     * The sorted names of the lexer states, or null.
     */
    private static String names (Set<LexerStateDoc> states)
    {
        if (states == null)
        {
            return null;
        }
        Set<String> names = new TreeSet<String> ();
        for (LexerStateDoc state : states)
        {
            names.add (state.getName ());
        }
        return names.toString ();
    }

    @Test
    public void testBackup () throws Exception
    {
        // After reading "ab", the lexer must back up to "a" if no "c" follows.
        Lexer lexer = build ("abc", "a", ".|\\n");
        Assertions.assertTrue (lexer.hasBackup ());
    }

    @Test
    public void testNoBackup () throws Exception
    {
        Lexer lexer = build ("[a-z]+", "[0-9]+", ".|\\n");
        Assertions.assertFalse (lexer.hasBackup ());
    }

    /**
     * A rule can be in several states, and back up only in some of them.
     */
    @Test
    public void testBackupStates () throws Exception
    {
        String rest = "<rule state=\"INITIAL,S,T\"><pattern>.|\\n</pattern><action>return 3;</action></rule>\n";
        String abc = "<rule state=\"INITIAL,S,T\"><pattern>abc</pattern><action>return 1;</action></rule>\n";
        String ab = "<pattern>ab</pattern><action>return 2;</action></rule>\n";

        // the first and the last state have the rule that makes it unnecessary
        Assertions.assertEquals (Collections.singletonList ("S: abc"),
                                 getBackup (buildRules (false, abc + "<rule state=\"INITIAL,T\">" + ab + rest)));
        // none of them has it
        Assertions.assertEquals (Arrays.asList ("INITIAL: abc", "S: abc", "T: abc"), getBackup (buildRules (false, abc + rest)));
        // all of them have it
        Lexer lexer = buildRules (false, abc + "<rule state=\"INITIAL,S,T\">" + ab + rest);
        Assertions.assertFalse (lexer.hasBackup ());
        Assertions.assertNull (lexer.getBackupPatterns ());
    }

    private static List<String> getBackup (Lexer lexer)
    {
        List<String> list = new ArrayList<String> ();
        for (Map.Entry<LexerStateDoc, Collection<PatternDoc>> entry : lexer.getBackupPatterns ().entrySet ())
        {
            for (PatternDoc pattern : entry.getValue ())
            {
                list.add (entry.getKey ().getName () + ": " + pattern.getPattern ());
            }
        }
        Collections.sort (list);
        return list;
    }

    @Test
    public void testShortcut () throws Exception
    {
        Assertions.assertEquals (build ("[0-9]+").getDFA ().size (), build ("{digit}+").getDFA ().size ());
    }

    @Test
    public void testUnknownShortcut () throws Exception
    {
        Assertions.assertThrows (UnknownNameException.class, () -> build ("{nosuchshortcut}"));
    }

    @Test
    public void testVariableLengthTrailingContext () throws Exception
    {
        // The generated lexer finds where the pattern ends with two small DFAs.
        Assertions.assertNotNull (build ("a*/b*", "zx*/xy*", ".|\\n"));
    }

    @Test
    public void testEmptyHeadWarning () throws Exception
    {
        // the text before the trailing context can be empty
        Lexer lexer = build ("a*/b*", ".*/\\n", "(a|b?)/c+", "a+/b*", "a/b", "[a-z]+/x*", "z+");
        List<String> patterns = new ArrayList<String> ();
        for (Collection<PatternDoc> list : lexer.getEmptyHeadPatterns ().values ())
        {
            for (PatternDoc pattern : list)
            {
                patterns.add (pattern.getPattern ());
            }
        }
        Assertions.assertEquals (Arrays.asList ("a*/b*", ".*/\\n", "(a|b?)/c+"), patterns);
        Assertions.assertNull (build ("a+/b*", "a/b", "z*").getEmptyHeadPatterns ());
    }

    @Test
    public void testTrailingContextTableTooLarge () throws Exception
    {
        // 128 separate characters in each of 200 states do not fit in a string
        StringBuilder set = new StringBuilder ("[");
        for (int ch = 0; ch < 256; ch += 2)
        {
            set.append (String.format ("\\x%02x", ch));
        }
        set.append ("]{1,200}/x+");
        LexerException ex = Assertions.assertThrows (LexerException.class, () -> build (set.toString ()));
        Assertions.assertTrue (ex.toString ().contains ("too large"), ex.toString ());
    }

    /**
     * The tables would have 2^31 states, so the error must come before all of
     * them are built.
     */
    @Test
    public void testTrailingContextTooManyStates () throws Exception
    {
        for (String pattern : new String[] { "[ab]*a[ab]{30}/c+", "c+/[ab]{30}a[ab]*" })
        {
            LexerException ex = Assertions.assertThrows (LexerException.class, () -> build (pattern));
            Assertions.assertTrue (ex.toString ().contains ("too large"), ex.toString ());
        }
        Assertions.assertNotNull (build ("[ab]*a[ab]{5}/c+", ".|\\n"));
    }

    @Test
    public void testFixedLengthTrailingContext () throws Exception
    {
        Assertions.assertNotNull (build ("a*/b", "a/b*", ".|\\n"));
    }

    @Test
    public void testUnbalancedParenthesis () throws Exception
    {
        Assertions.assertThrows (LexerException.class, () -> build ("(ab"));
    }

    @Test
    public void testUnterminatedCharacterClass () throws Exception
    {
        Assertions.assertThrows (LexerException.class, () -> build ("[ab"));
    }

    /**
     * The state numbers have 16 bits in the tables.
     */
    @Test
    public void testManyStates () throws Exception
    {
        // 2^15 combinations of the last 15 characters, and a few more
        Lexer lexer = build ("[ab]*a[ab]{14}", ".|\\n");
        int size = lexer.getDFA ().size ();
        Assertions.assertTrue (size > Short.MAX_VALUE, "" + size);
        int max = 0;
        for (int[] row : new ECSTable (lexer).getTable ())
        {
            for (int state : row)
            {
                Assertions.assertTrue (state >= 0 && state < size, "" + state);
                max = Math.max (max, state);
            }
        }
        Assertions.assertEquals (size - 1, max);

        LexerException ex = Assertions.assertThrows (LexerException.class, () -> build ("[ab]*a[ab]{15}", ".|\\n"));
        Assertions.assertEquals ("Error on line 5: pattern: [ab]*a[ab]{15}, the lexer has more than 65536 states, and this is the largest" +
                                 " pattern in the last state.  Use simpler patterns, for example with smaller repeat counts.", ex.toString ());
    }

    /**
     * A pattern far beyond the limit fails quickly and is named in the error.
     * Building the states of one long pattern used to take quadratic time:
     * about a minute for a{500}{500}.
     */
    @Test
    public void testTooManyStatesNamesPattern () throws Exception
    {
        String end = ", the lexer has more than 65536 states, and this is the largest pattern in the last state." +
                     "  Use simpler patterns, for example with smaller repeat counts.";
        // the rules are on lines 5 and 6
        LexerException ex = Assertions.assertTimeoutPreemptively (Duration.ofSeconds (30), () ->
            Assertions.assertThrows (LexerException.class, () -> build ("x", "a{500}{500}")));
        Assertions.assertEquals ("Error on line 6: pattern: a{500}{500}" + end, ex.toString ());

        // patterns that share their states: the largest one, whatever the order
        ex = Assertions.assertThrows (LexerException.class, () -> build ("a{70000}", "x", "a{70000}b"));
        Assertions.assertEquals ("Error on line 7: pattern: a{70000}b" + end, ex.toString ());
        ex = Assertions.assertThrows (LexerException.class, () -> build ("a{70000}b", "[a-z]+", "a{70000}"));
        Assertions.assertEquals ("Error on line 5: pattern: a{70000}b" + end, ex.toString ());

        // a long pattern is cut
        ex = Assertions.assertThrows (LexerException.class, () -> build ("a{70000}0123456789012345678901234567890123456789012345678901234567890123456789"));
        Assertions.assertEquals ("Error on line 5: pattern: a{70000}0123456789012345678901234567890123456789012345678901..." + end,
                                 ex.toString ());

        // but not in the middle of a character that is two chars.  Each
        // comment starts at a different place before the cut at 60 chars.
        String start = "a{70000}(?#0123456789012345678901234567890123456789";
        String[][] cuts =
        {
            { "1234567\ud83d\ude0089", "1234567\ud83d\ude00..." },
            { "12345678\ud83d\ude009", "12345678..." },
            { "123456789\ud83d\ude00", "123456789..." },
        };
        for (String[] cut : cuts)
        {
            ex = Assertions.assertThrows (LexerException.class, () -> build (start + cut[0] + ")"));
            Assertions.assertEquals ("Error on line 5: pattern: " + start + cut[1] + end, ex.toString ());
        }
    }

    /**
     * The lexer can have at most a million NFA states, so that a pattern such
     * as a{1000}{1000}{1000} fails quickly instead of using up the memory.
     * The limit is for all the patterns together.
     */
    @Test
    public void testTooManyNFAStates () throws Exception
    {
        String end = ", the lexer needs more than 1000000 NFA states with this pattern." +
                     "  Use simpler patterns, for example with smaller repeat counts.";
        LexerException ex = Assertions.assertTimeoutPreemptively (Duration.ofSeconds (30), () ->
            Assertions.assertThrows (LexerException.class, () -> build ("x", "a{1000}{1000}{1000}")));
        Assertions.assertEquals ("Error on line 6: pattern: a{1000}{1000}{1000}" + end, ex.toString ());

        // each pattern is within the limit, but not all three together
        ex = Assertions.assertThrows (LexerException.class, () -> build ("a{400000}", "b{400000}", "c{400000}"));
        Assertions.assertEquals ("Error on line 7: pattern: c{400000}" + end, ex.toString ());

        // just under it, the DFA limit comes first
        ex = Assertions.assertThrows (LexerException.class, () -> build ("a{999000}"));
        Assertions.assertTrue (ex.toString ().contains ("the lexer has more than 65536 states"), ex.toString ());
    }

    /**
     * A long pattern just under the limit still works, and quickly.
     */
    @Test
    public void testLongPatternUnderLimit () throws Exception
    {
        Lexer lexer = Assertions.assertTimeoutPreemptively (Duration.ofSeconds (30), () -> build ("a{60000}", ".|\\n"));
        Assertions.assertTrue (lexer.getDFA ().size () > 60000, "" + lexer.getDFA ().size ());
    }
}
