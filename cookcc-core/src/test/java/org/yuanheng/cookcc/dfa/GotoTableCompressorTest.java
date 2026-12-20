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
package org.yuanheng.cookcc.dfa;

import java.io.File;
import java.nio.file.Files;
import java.util.ArrayList;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import org.yuanheng.cookcc.GeneratedCode;

/**
 * Tests compressed parser tables where the goto rows start after the end of
 * the table, or are the same for several states.
 *
 * @author  Heng Yuan
 */
public class GotoTableCompressorTest
{
    @TempDir
    public File m_folder;

    private void check (String name, String grammars, String[] good, String[] bad) throws Exception
    {
        for (String table : new String[]{ "ecs", "compressed" })
        {
            File dir = new File (m_folder, name + "-" + table);
            Assertions.assertTrue (dir.mkdir ());
            File file = new File (dir, "goto.xcc");
            String text = "<cookcc><lexer><rule><pattern>.</pattern><action>return yyText ().charAt (0);</action></rule>" +
                          "<rule><pattern>&lt;&lt;EOF>></pattern><action>return 0;</action></rule></lexer>" +
                          "<parser start=\"s\" parseerror=\"false\" table=\"" + table + "\">" + grammars + "</parser>" +
                          "<code>protected boolean yyParseError (int token) { return true; }</code></cookcc>";
            Files.write (file.toPath (), text.getBytes ("UTF-8"));
            GeneratedCode parser = GeneratedCode.generate (GeneratedCode.parseXml (file), dir, "GotoParser");
            for (String input : good)
            {
                Assertions.assertEquals (0, parser.newInstance ().parse (input), table + " " + input);
            }
            for (String input : bad)
            {
                Assertions.assertEquals (1, parser.newInstance ().parse (input), table + " " + input);
            }
        }
    }

    private static String grammar (String name, String... rules)
    {
        StringBuilder builder = new StringBuilder ("<grammar rule=\"" + name + "\">");
        for (String rule : rules)
        {
            builder.append ("<rhs>").append (rule).append ("</rhs><action></action>");
        }
        return builder.append ("</grammar>").toString ();
    }

    /**
     * The only symbols that state 0 goes to have higher numbers than the table
     * has entries.
     */
    @Test
    public void testRowAfterTable () throws Exception
    {
        StringBuilder builder = new StringBuilder ();
        for (int i = 1; i <= 10; ++i)
        {
            builder.append (grammar ("n" + i, "'a'"));
        }
        check ("after", builder + grammar ("s", "n10"), new String[]{ "a" }, new String[]{ "", "b", "aa" });
    }

    private static void checkTooLarge (int states, int entries, int rowLength, String message)
    {
        short[] row = new short[rowLength];
        row[rowLength - 1] = 1;
        ArrayList<short[]> rows = new ArrayList<short[]> ();
        rows.add (row);
        short[] next = new short[entries];
        short[] check = new short[entries];
        IllegalArgumentException ex = Assertions.assertThrows (IllegalArgumentException.class,
            () -> new GotoTableCompressor (rows).compute (new short[states], next, check));
        Assertions.assertTrue (ex.getMessage ().contains (message), ex.getMessage ());
    }

    /**
     * The tables hold short numbers.
     */
    @Test
    public void testTooLarge ()
    {
        checkTooLarge (Short.MAX_VALUE - 1, 10, 5, "states 32768 > 32767");
        checkTooLarge (10, Short.MAX_VALUE, 5, "table entries ");
        // only the empty state at the end does not fit
        checkTooLarge (10, Short.MAX_VALUE - 5, 5, "table entries ");
    }

    /**
     * Two states go to the same states.
     */
    @Test
    public void testSameRows () throws Exception
    {
        StringBuilder builder = new StringBuilder ();
        builder.append (grammar ("s", "p", "'a'", "'b' p"));
        for (int i = 1; i <= 20; ++i)
        {
            builder.append (grammar ("n" + i, "'a'"));
        }
        builder.append (grammar ("p", "'a' x")).append (grammar ("x", "'c'"));
        check ("same", builder.toString (), new String[]{ "a", "ac", "bac" }, new String[]{ "", "ba", "bc", "acc" });
    }
}
