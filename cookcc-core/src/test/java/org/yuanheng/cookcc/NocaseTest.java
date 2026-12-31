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
package org.yuanheng.cookcc;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Tests nocase patterns with characters whose lower case does not map back
 * to them, and with non-ASCII letters in character classes
 * (grammars/nocase.xcc), characters whose other case has more than one
 * character (grammars/nocase-single.xcc), and character sets that are negated
 * (grammars/nocase-negated.xcc).
 *
 * @author  Heng Yuan
 */
public class NocaseTest
{
    @TempDir
    public File m_folder;

    private GeneratedCode lexer (String table) throws Exception
    {
        File dir = new File (m_folder, table);
        if (!dir.mkdir ())
        {
            throw new IOException ("Unable to create folder " + dir);
        }
        // the grammar has characters beyond \xff, so it needs Unicode input
        return GeneratedCode.generate (GeneratedCode.parseXml (GeneratedCode.grammar ("nocase.xcc")),
                                       dir, "NocaseLexer", "-lexertable", table, "-unicode");
    }

    @Test
    public void testUnicode () throws Exception
    {
        for (String table : new String[]{ "ecs", "compressed" })
        {
            GeneratedCode lexer = lexer (table);
            // U+0130 matches itself, and I, i and the dotless i U+0131 share its case folding
            Assertions.assertEquals (GeneratedCode.list ("I:\u0130", "I:i", "I:I", "I:\u0131"),
                                     lexer.newInstance ().lex ("\u0130iI\u0131"), table);
            // the Kelvin sign U+212A matches itself, k and K
            Assertions.assertEquals (GeneratedCode.list ("K:\u212a", "K:k", "K:K"),
                                     lexer.newInstance ().lex ("\u212akK"), table);
            // a character class folds non-ASCII letters too
            Assertions.assertEquals (GeneratedCode.list ("E:\u00e9", "E:\u00c9", "CHAR:e"),
                                     lexer.newInstance ().lex ("\u00e9\u00c9e"), table);
            Assertions.assertEquals (GeneratedCode.list ("AB:ab", "AB:aB", "AB:AB", "CHAR:x"),
                                     lexer.newInstance ().lex ("abaBABx"), table);
        }
    }

    /**
     * One character never matches two, even if its other case has two in
     * Unicode.  The user guide lists these characters.
     */
    @Test
    public void testSingleCharacters () throws Exception
    {
        for (String table : new String[]{ "ecs", "compressed" })
        {
            File dir = new File (m_folder, "single" + table);
            Assertions.assertTrue (dir.mkdir ());
            GeneratedCode lexer = GeneratedCode.generate (GeneratedCode.parseXml (GeneratedCode.grammar ("nocase-single.xcc")),
                                                          dir, "SingleLexer", "-lexertable", table, "-unicode");
            // sharp s, small and capital, and ss, also with the long s
            Assertions.assertEquals (GeneratedCode.list ("SHARP:\u00df", "SHARP:\u1e9e", "SS:ss", "SS:SS", "SS:sS", "SS:\u017fs", "CHAR:s"),
                                     lexer.newInstance ().lex ("\u00df\u1e9essSSsS\u017fss"), table);
            // ss does not match a sharp s, also if no other rule does
            Assertions.assertEquals (GeneratedCode.list ("ONLYSS:=sS", "CHAR:=", "SHARP:\u00df", "CHAR:=", "SHARP:\u1e9e"),
                                     lexer.newInstance ().lex ("=sS=\u00df=\u1e9e"), table);
            // a named class has ASCII letters, and with nocase what matches them
            Assertions.assertEquals (GeneratedCode.list ("CLASS:+k", "CLASS:+\u212a", "CHAR:+", "ACUTE:\u00e9", "CASECLASS:-k", "CHAR:-", "CHAR:\u212a"),
                                     lexer.newInstance ().lex ("+k+\u212a+\u00e9-k-\u212a"), table);
            // the ligature fi is not the two letters
            Assertions.assertEquals (GeneratedCode.list ("LIGATURE:\ufb01", "CHAR:f", "I:i", "CHAR:F", "I:I"),
                                     lexer.newInstance ().lex ("\ufb01fiFI"), table);
            Assertions.assertEquals (GeneratedCode.list ("SIGMA:\u03c3", "SIGMA:\u03a3", "SIGMA:\u03c2"),
                                     lexer.newInstance ().lex ("\u03c3\u03a3\u03c2"), table);
            // a letter and its accent are two characters
            Assertions.assertEquals (GeneratedCode.list ("ACUTE:\u00e9", "ACUTE:\u00c9", "CHAR:e", "CHAR:\u0301", "I:\u0130", "I:\u0131", "I:i", "CHAR:\u0307"),
                                     lexer.newInstance ().lex ("\u00e9\u00c9e\u0301\u0130\u0131i\u0307"), table);
            Assertions.assertEquals (GeneratedCode.list ("STREET:Stra\u00dfe", "STREET:STRA\u1e9eE", "STREET:STRASSE"),
                                     lexer.newInstance ().lex ("Stra\u00dfeSTRA\u1e9eESTRASSE"), table);
        }
    }

    /**
     * A negated set that ignores case matches neither case of its letters.
     */
    @Test
    public void testNegated () throws Exception
    {
        for (String option : new String[]{ "-nogenerated", "-unicode" })
        {
            File dir = new File (m_folder, "negated" + option);
            Assertions.assertTrue (dir.mkdir ());
            GeneratedCode lexer = GeneratedCode.generate (GeneratedCode.parseXml (GeneratedCode.grammar ("nocase-negated.xcc")),
                                                          dir, "NegatedLexer", option);
            for (String text : new String[]{ "1b", "1B", "1\n" })
            {
                Assertions.assertEquals (GeneratedCode.list ("CCL:" + text), lexer.newInstance ().lex (text), option);
            }
            Assertions.assertEquals (GeneratedCode.list ("UPPER:2b", "POSIX:3-", "ESCAPE:4-", "MINUS:5a", "MINUS:5C", "FLAG:6bA",
                                                         "NOFLAG:7Ab", "SHORTCUT:8B", "SHORTCUT2:9b"),
                                     lexer.newInstance ().lex ("2b3-4-5a5C6bA7Ab8B9b"), option);
            Assertions.assertEquals (GeneratedCode.list ("INSIDE:0-"), lexer.newInstance ().lex ("0-"), option);
            if ("-unicode".equals (option))
            {
                // the Kelvin sign U+212A is a K too
                for (String text : new String[]{ "3\u212a", "4\u212a", "0\u212a" })
                {
                    Assertions.assertEquals (GeneratedCode.list ("CHAR:" + text.charAt (0), "CHAR:\u212a"), lexer.newInstance ().lex (text), text);
                }
            }
            for (String text : new String[]{ "0k", "0K", "1a", "1A", "2a", "2A", "3a", "3A", "4k", "4K", "4_", "5b", "5B", "6Ab", "6ba", "7ab", "7bA", "8a", "8A", "9a", "9A" })
            {
                List<String> expected = new ArrayList<String> ();
                for (int i = 0; i < text.length (); ++i)
                {
                    expected.add ("CHAR:" + text.charAt (i));
                }
                Assertions.assertEquals (expected, lexer.newInstance ().lex (text), option + " " + text);
            }
        }
    }
}
