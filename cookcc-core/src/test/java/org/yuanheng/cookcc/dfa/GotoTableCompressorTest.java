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
import java.util.Arrays;
import java.util.Random;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import org.yuanheng.cookcc.GeneratedCode;

/**
 * Tests the goto part of compressed parser tables.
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

    private static GotoTableCompressor compress (short[] base,
                                                 short[] next,
                                                 short[] check,
                                                 boolean hasDefault,
                                                 short[]... rows)
    {
        GotoTableCompressor table = new GotoTableCompressor (new ArrayList<short[]> (Arrays.asList (rows)));
        table.compute (base, next, check, hasDefault);
        return table;
    }

    /** Looks up every goto that exists, as the generated code does. */
    private static void checkGotos (GotoTableCompressor table, short[]... rows)
    {
        for (int state = 0; state < rows.length; ++state)
        {
            for (int symbol = 0; symbol < rows[state].length; ++symbol)
            {
                if (rows[state][symbol] != 0)
                {
                    int row = table.getBaseAdd () + symbol;
                    int pos = table.getBase ()[row] + state;
                    int next = table.getCheck ()[pos] == row ? table.getNext ()[pos] : table.getDefault ()[symbol];
                    Assertions.assertEquals (rows[state][symbol], next, "state " + state + ", symbol " + symbol);
                }
            }
        }
    }

    /**
     * The default is the most frequent state, the smallest one if there are
     * several, and 0 for a symbol that no state goes to.
     */
    @Test
    public void testDefaults ()
    {
        short[][] rows = { { 5, 9, 0, 7 }, { 6, 8, 0, 0 }, { 6, 0, 0, 7 } };
        GotoTableCompressor table = compress (new short[3], new short[0], new short[0], false, rows);
        Assertions.assertArrayEquals (new short[]{ 6, 8, 0, 7 }, table.getDefault ());
        checkGotos (table, rows);
        // only the two exceptions are in the table
        int used = 0;
        for (short check : table.getCheck ())
        {
            if (check < table.getBaseAdd () + 4)
            {
                ++used;
            }
        }
        Assertions.assertEquals (2, used);
    }

    /**
     * The exceptions fill entries that are not used, and change neither the
     * entries of the action table nor those of its error row, which are used
     * although they have the same check value as the others that are not.
     */
    @Test
    public void testActionTable ()
    {
        short[][] rows = { { 1 }, { 2 }, { 2 } };
        // states 0 to 2, and the error row 3 at entry 4
        short[] base = { 0, 0, 0, 4 };
        short[] next = { 7, 0, 8, 0, 0, 0 };
        short[] check = { 0, 3, 1, 3, 3, 3 };
        GotoTableCompressor table = compress (base, next, check, true, rows);
        checkGotos (table, rows);
        Assertions.assertArrayEquals (new short[]{ 0, 0, 0, 4, 1 }, table.getBase ());
        Assertions.assertArrayEquals (new short[]{ 7, 1, 8, 0, 0, 0 }, table.getNext ());
        Assertions.assertArrayEquals (new short[]{ 0, 4, 1, 5, 3, 3 }, table.getCheck ());

        // without default rows, all entries with the number of rows are unused
        base = new short[]{ 0, 0, 0 };
        next = new short[]{ 7, 8, 9, 0 };
        check = new short[]{ 0, 1, 2, 3 };
        table = compress (base, next, check, false, rows);
        checkGotos (table, rows);
        Assertions.assertArrayEquals (new short[]{ 7, 8, 9, 1, 0, 0 }, table.getNext ());
        Assertions.assertArrayEquals (new short[]{ 0, 1, 2, 3, 4, 4 }, table.getCheck ());
    }

    /**
     * Tables with random states, many of them exceptions.
     */
    @Test
    public void testRandom ()
    {
        Random random = new Random (7);
        for (int i = 0; i < 300; ++i)
        {
            short[][] rows = new short[1 + random.nextInt (40)][1 + random.nextInt (12)];
            int values = 1 + random.nextInt (6);
            for (short[] row : rows)
            {
                for (int symbol = 0; symbol < row.length; ++symbol)
                {
                    row[symbol] = (short)random.nextInt (values);
                }
            }
            checkGotos (compress (new short[rows.length], new short[0], new short[0], false, rows), rows);
        }
    }

    private static void checkTooLarge (int states, int entries, int gotoStates, String message)
    {
        short[][] rows = new short[gotoStates][1];
        rows[gotoStates - 1][0] = 1;
        IllegalArgumentException ex = Assertions.assertThrows (IllegalArgumentException.class,
            () -> compress (new short[states], new short[entries], new short[entries], false, rows));
        Assertions.assertTrue (ex.getMessage ().contains (message), ex.getMessage ());
    }

    /**
     * The tables hold short numbers.
     */
    @Test
    public void testTooLarge ()
    {
        compress (new short[Short.MAX_VALUE - 2], new short[0], new short[0], false, new short[]{ 1 });
        checkTooLarge (Short.MAX_VALUE - 1, 10, 5, "states 32768 > 32767");
        compress (new short[10], new short[0], new short[0], false, new short[Short.MAX_VALUE][1]);
        checkTooLarge (10, 10, Short.MAX_VALUE + 1, "table entries 32768 > 32767");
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
