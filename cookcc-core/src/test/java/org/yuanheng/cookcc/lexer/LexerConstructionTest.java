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

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.io.Writer;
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
        StringBuilder xml = new StringBuilder ("<?xml version=\"1.0\"?>\n<cookcc>\n<lexer linemode=\"" + lineMode + "\">\n");
        xml.append ("<shortcut name=\"digit\">[0-9]</shortcut>\n");
        for (String pattern : patterns)
            xml.append ("<rule><pattern><![CDATA[").append (pattern).append ("]]></pattern><action>return 1;</action></rule>\n");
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
        Lexer lexer = build ("[a-z]+");
        Assertions.assertNotNull (lexer.getIncompleteStates ());
        Assertions.assertEquals ("INITIAL", lexer.getIncompleteStates ().iterator ().next ().getName ());
    }

    @Test
    public void testMissingEofRuleIsIncomplete () throws Exception
    {
        // Every character is covered, but end of file is not.
        Lexer lexer = build ("[a-z]+", ".|\\n");
        Assertions.assertNotNull (lexer.getIncompleteStates ());
    }

    @Test
    public void testCompleteState () throws Exception
    {
        Lexer lexer = build ("[a-z]+", ".|\\n", "<<EOF>>");
        Assertions.assertNull (lexer.getIncompleteStates ());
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

        IllegalArgumentException ex = Assertions.assertThrows (IllegalArgumentException.class, () -> build ("[ab]*a[ab]{15}", ".|\\n"));
        Assertions.assertTrue (ex.getMessage ().startsWith ("The lexer has more than 65536 states."), ex.getMessage ());
    }
}
