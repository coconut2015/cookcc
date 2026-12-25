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

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.PrintStream;
import java.nio.file.Files;
import java.util.List;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * Tests the flat ecs table of the generated parser, which stores each state as
 * its row offset.  A parser with compressed tables, which stores the state
 * numbers, has to take the same steps.
 *
 * @author  Heng Yuan
 */
public class ParserFlatTableTest
{
    /** The letters of the words. */
    private final static int LETTERS = 8;

    @TempDir
    public File m_folder;

    private static String getWord (int number)
    {
        char[] word = new char[4];
        for (int i = word.length - 1; i >= 0; --i)
        {
            word[i] = (char)('a' + number % LETTERS);
            number /= LETTERS;
        }
        return new String (word);
    }

    /**
     * Generates a parser with a rule for each word.  A wrong word is skipped up
     * to the next semicolon.
     */
    private GeneratedCode generate (int count, String table) throws Exception
    {
        StringBuilder text = new StringBuilder ("<cookcc><lexer><rule><pattern>.</pattern><action>return yyText ().charAt (0);</action></rule>");
        text.append ("<rule><pattern><![CDATA[<<EOF>>]]></pattern><action>return 0;</action></rule></lexer><parser start=\"s\" parseerror=\"false\">");
        text.append ("<grammar rule=\"s\"><rhs>items '.'</rhs><action>return 3;</action></grammar>");
        text.append ("<grammar rule=\"items\"><rhs></rhs><rhs>items word ';'</rhs><action>out.add ((String)$2);</action>" +
                     "<rhs>items error ';'</rhs><action>out.add (\"skipped\");</action></grammar>");
        text.append ("<grammar rule=\"word\">");
        for (int i = 0; i < count; ++i)
        {
            String word = getWord (i);
            text.append ("<rhs>");
            for (char ch : word.toCharArray ())
            {
                text.append (" '").append (ch).append ("'");
            }
            text.append ("</rhs><action>$$ = \"").append (word).append ("\";</action>");
        }
        text.append ("</grammar></parser><code>public java.util.List&lt;String> out = new java.util.ArrayList&lt;String> (); ");
        text.append ("protected boolean yyParseError (int token) { out.add (\"expected\" + java.util.Arrays.toString (yyGetExpectedTokens ())); return false; }</code></cookcc>");

        File dir = new File (m_folder, table);
        Assertions.assertTrue (dir.mkdir ());
        File file = new File (dir, "words.xcc");
        Files.write (file.toPath (), text.toString ().getBytes ("UTF-8"));
        return GeneratedCode.generate (GeneratedCode.parseXml (file), dir, "Words", "-debug", "-parsertable", table);
    }

    /** Parses the input and gets the steps that -debug prints. */
    private static String getSteps (GeneratedCode parser, String input, int result) throws Exception
    {
        PrintStream err = System.err;
        ByteArrayOutputStream bytes = new ByteArrayOutputStream ();
        System.setErr (new PrintStream (bytes, true, "UTF-8"));
        try
        {
            Assertions.assertEquals (result, parser.parse (input));
        }
        finally
        {
            System.setErr (err);
        }
        StringBuilder steps = new StringBuilder ();
        for (String line : bytes.toString ("UTF-8").split ("\r?\n"))
        {
            if (line.startsWith ("parser: "))
            {
                steps.append (line).append ('\n');
            }
        }
        return steps.toString ();
    }

    /**
     * The entries are shorts if there are at most 32767 of them, and otherwise ints.
     */
    @ParameterizedTest (name = "{0} words, {1}")
    @CsvSource ({ "20, short", "2600, int" })
    public void testSameSteps (int count, String type) throws Exception
    {
        GeneratedCode flat = generate (count, "ecs");
        GeneratedCode compressed = generate (count, "compressed");
        String source = new String (Files.readAllBytes (new File (m_folder, "ecs/Words.java").toPath ()), "UTF-8");
        String tables = source.substring (source.indexOf ("class YYParserTables"));
        Assertions.assertTrue (tables.contains ("private final static " + type + "[] s_yyNext = premul ("));
        Assertions.assertFalse (source.contains ("char[][]"));

        // the last word has the states with the largest offsets
        String last = getWord (count - 1);
        check (flat, compressed, "aaaa;" + last + ";aaab;.", 3, "aaaa", last, "aaab");
        check (flat, compressed, ".", 3);

        // an error in the middle of the last word, and a word that is over, but
        // not followed by a semicolon
        List<String> out = check (flat, compressed, last.substring (0, 3) + "?;" + last + ";aaaaa;aaab;.", 3, (String[])null);
        Assertions.assertTrue (out.get (0).startsWith ("expected["), out.get (0));
        Assertions.assertEquals (GeneratedCode.list ("skipped", last, "expected[59]", "skipped", "aaab"), out.subList (1, out.size ()));

        // the end of the input
        check (flat, compressed, last.substring (0, 2), 1, (String[])null);
    }

    private static List<String> check (GeneratedCode flat, GeneratedCode compressed, String input, int result, String... expected) throws Exception
    {
        GeneratedCode parser1 = flat.newInstance ();
        GeneratedCode parser2 = compressed.newInstance ();
        String steps = getSteps (parser1, input, result);
        Assertions.assertFalse (steps.isEmpty ());
        Assertions.assertEquals (getSteps (parser2, input, result), steps, input);
        Assertions.assertEquals (parser2.getOut (), parser1.getOut (), input);
        if (expected != null)
        {
            Assertions.assertEquals (GeneratedCode.list (expected), parser1.getOut (), input);
        }
        return parser1.getOut ();
    }
}
