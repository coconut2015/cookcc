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
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Arrays;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import org.yuanheng.cookcc.GeneratedCode;
import org.yuanheng.cookcc.OptionMap;
import org.yuanheng.cookcc.doc.Document;

/**
 * Tests the run-length encoding of the character map of a lexer.
 *
 * @author  Heng Yuan
 */
public class RunLengthsTest
{
    @TempDir
    public File m_folder;

    /**
     * Expands runs in the same way as the generated code.
     */
    private static int[] expand (int[] runs)
    {
        int size = 0;
        for (int i = 0; i < runs.length; i += 2)
        {
            size += runs[i];
        }
        int[] table = new int[size];
        int start = 0;
        for (int i = 0; i < runs.length; i += 2)
        {
            Arrays.fill (table, start, start + runs[i], runs[i + 1]);
            start += runs[i];
        }
        return table;
    }

    @Test
    public void testRuns ()
    {
        int[] table = new int[2000];
        Arrays.fill (table, 5, 1999, 7);
        table[1999] = 65535;
        Assertions.assertArrayEquals (new int[] { 5, 0, 1994, 7, 1, 65535 }, RunLengths.encode (table));
    }

    /**
     * The length of a run has to fit in a char.
     */
    @Test
    public void testLongRuns ()
    {
        int[] table = new int[65535];
        Arrays.fill (table, 3);
        Assertions.assertArrayEquals (new int[] { 65535, 3 }, RunLengths.encode (table));

        table = new int[65537];
        Arrays.fill (table, 3);
        int[] runs = RunLengths.encode (table);
        Assertions.assertArrayEquals (new int[] { 65535, 3, 2, 3 }, runs);
        Assertions.assertArrayEquals (table, expand (runs));
    }

    /**
     * Tables that runs do not make smaller are stored as is.
     */
    @Test
    public void testNotSmaller ()
    {
        Assertions.assertNull (RunLengths.encode (new int[0]));
        Assertions.assertNull (RunLengths.encode (new int[] { 1 }));

        // the map of a byte lexer: too short to pay for the code that expands it
        int[] table = new int[257];
        Arrays.fill (table, 1);
        Assertions.assertNull (RunLengths.encode (table));

        // no two neighbors are the same
        table = new int[65537];
        for (int i = 0; i < table.length; ++i)
        {
            table[i] = 1 + i % 2;
        }
        Assertions.assertNull (RunLengths.encode (table));

        // runs of two are as large as the table
        for (int i = 0; i < table.length; ++i)
        {
            table[i] = 1 + i / 2 % 2;
        }
        Assertions.assertNull (RunLengths.encode (table));
    }

    /**
     * Generates a lexer and checks that its character map is the one computed
     * from the grammar.
     */
    private void checkMap (String name, String pattern, String table, boolean unicode, boolean runs) throws Exception
    {
        File grammar = new File (m_folder, name + ".xcc");
        String xml = "<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n<cookcc" + (unicode ? " unicode=\"true\"" : "") + ">\n" +
                     "<lexer table=\"" + table + "\">\n<rule><pattern>" + pattern + "</pattern><action>return 1;</action></rule>\n" +
                     "</lexer>\n</cookcc>\n";
        Files.write (grammar.toPath (), xml.getBytes (StandardCharsets.UTF_8));

        GeneratedCode code = GeneratedCode.generate (GeneratedCode.parseXml (grammar), m_folder, name);
        String source = new String (Files.readAllBytes (new File (m_folder, name + ".java").toPath ()), StandardCharsets.UTF_8);
        Assertions.assertEquals (runs, source.contains ("s_yyEcs = expand ("), name);
        Assertions.assertEquals (runs, source.contains ("char[] expand (char[] runs)"), name);

        Document doc = GeneratedCode.parseXml (grammar);
        LexerDFAInfo info = LexerDFAInfo.getLexerDFAInfo (doc, new OptionMap ());
        int[] expected = "ecs".equals (table) ? info.getPremulEcs () : info.getEcs ();
        Class<?> tables = Class.forName (name + "$YYLexerTables", true, code.getInstance ().getClass ().getClassLoader ());
        Field field = tables.getDeclaredField ("s_yyEcs");
        field.setAccessible (true);
        char[] actual = (char[])field.get (null);
        Assertions.assertEquals (unicode ? 65537 : 257, actual.length);
        Assertions.assertEquals (expected.length, actual.length);
        for (int i = 0; i < expected.length; ++i)
        {
            Assertions.assertEquals (expected[i], actual[i], name + ", character " + i);
        }
    }

    @Test
    public void testGeneratedMap () throws Exception
    {
        for (String table : new String[] { "ecs", "compressed" })
        {
            checkMap ("Ascii_" + table, "[a-z]+", table, true, true);
            // the first and the last character, and one class for all of them
            checkMap ("Ends_" + table, "[\\0\\uffff]", table, true, true);
            checkMap ("All_" + table, "[\\0-\\uffff]", table, true, true);
            checkMap ("Ranges_" + table, "[\\u0400-\\u04ff\\u4e00-\\u9fa5]+", table, true, true);
        }
    }

    @Test
    public void testGeneratedMapWithoutRuns () throws Exception
    {
        // every second character is in the pattern
        StringBuilder pattern = new StringBuilder ("[");
        for (int i = 0x100; i < 0xd800; i += 2)
        {
            pattern.append (String.format ("\\u%04x", i));
        }
        pattern.append (']');
        for (String table : new String[] { "ecs", "compressed" })
        {
            checkMap ("Alternating_" + table, pattern.toString (), table, true, false);
            checkMap ("Bytes_" + table, "[a-z]+", table, false, false);
        }
    }
}
