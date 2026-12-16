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
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.TreeSet;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import org.yuanheng.cookcc.OptionMap;
import org.yuanheng.cookcc.doc.Document;
import org.yuanheng.cookcc.input.xml.XmlParser;
import org.yuanheng.cookcc.input.yacc.YaccParser;
import org.yuanheng.cookcc.lexer.Lexer;
import org.yuanheng.cookcc.parser.Parser;

/**
 * Tests {@link TableCompressor} and {@link CompressedTable} correctness,
 * compression ratio, and overflow checks.
 *
 * @author  Heng Yuan
 */
public class TableCompressorTest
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
        StringBuilder xml = new StringBuilder ("<?xml version=\"1.0\"?>\n<cookcc>\n<lexer>\n");
        for (String pattern : patterns)
        {
            xml.append ("<rule><pattern><![CDATA[")
                .append (pattern)
                .append ("]]></pattern><action>return 1;</action></rule>\n");
        }
        xml.append ("</lexer>\n</cookcc>\n");

        File file = newFile ();
        Writer writer = new OutputStreamWriter (new FileOutputStream (file), "UTF-8");
        try
        {
            writer.write (xml.toString ());
        }
        finally
        {
            writer.close ();
        }

        Document doc = XmlParser.parse (file);
        Assertions.assertNotNull (doc);
        return Lexer.getLexer (doc, new OptionMap ());
    }

    /**
     * Compresses the lexer's DFA and checks every transition against the
     * generated-code lookup loop.
     */
    private int verifyCompressedTable (Lexer lexer)
    {
        CompressedTable table = new CompressedTable (lexer);
        short[] base = table.getBase ();
        short[] next = table.getNext ();
        short[] check = table.getCheck ();
        short[] defaults = table.getDefault ();
        short[] meta = table.getMeta ();

        DFATable dfa = lexer.getDFA ();
        int numStates = dfa.size ();
        int numGroups = lexer.getECS ().getGroupCount ();
        int maxProbes = TableCompressor.MAX_CHAIN_DEPTH + 3;

        for (int state = 0; state < numStates; ++state)
        {
            short[] row = dfa.getRow (state).getStates ();
            for (int symbol = 0; symbol < numGroups; ++symbol)
            {
                int result;
                int probes;
                if (defaults == null)
                {
                    probes = 1;
                    if (check[symbol + base[state]] == state)
                    {
                        result = next[symbol + base[state]];
                    }
                    else
                    {
                        result = 0;
                    }
                }
                else
                {
                    int cur = state;
                    int e = symbol;
                    probes = 1;
                    while (check[e + base[cur]] != cur)
                    {
                        cur = defaults[cur];
                        ++probes;
                        if (cur >= numStates)
                        {
                            e = (meta == null) ? 0 : meta[e];
                        }
                    }
                    result = next[e + base[cur]];
                }
                Assertions.assertEquals (row[symbol], result, "state=" + state + ", symbol=" + symbol);
                Assertions.assertTrue (probes <= maxProbes,
                    "state=" + state + ", symbol=" + symbol + ", probes=" + probes);
            }
        }

        Assertions.assertTrue (table.getCorrect ());
        Assertions.assertEquals (defaults != null, table.getError ());

        return base.length + next.length + check.length +
            (defaults == null ? 0 : defaults.length) +
            (meta == null ? 0 : meta.length);
    }

    private static DFATable makeTable (int[][] rows)
    {
        DFATable table = new DFATable ();
        for (int[] rowData : rows)
        {
            DFARow row = new DFARow (rowData.length);
            for (int i = 0; i < rowData.length; ++i)
            {
                row.setState (i, rowData[i]);
            }
            table.add (row);
        }
        return table;
    }

    private static void verifyCompressor (DFATable dfa)
    {
        TableCompressor compressor = new TableCompressor (dfa);
        compressor.compute ();

        short[] base = compressor.getBase ();
        short[] next = compressor.getNext ();
        short[] check = compressor.getCheck ();
        short[] defaults = compressor.getDefault ();
        short[] meta = compressor.getMeta ();

        int numStates = dfa.size ();
        int numSymbols = dfa.getRow (0).getStates ().length;
        int maxProbes = TableCompressor.MAX_CHAIN_DEPTH + 3;

        for (int state = 0; state < numStates; ++state)
        {
            short[] row = dfa.getRow (state).getStates ();
            for (int symbol = 0; symbol < numSymbols; ++symbol)
            {
                int result;
                int probes;
                if (defaults == null)
                {
                    probes = 1;
                    if (check[symbol + base[state]] == state)
                    {
                        result = next[symbol + base[state]];
                    }
                    else
                    {
                        result = 0;
                    }
                }
                else
                {
                    int cur = state;
                    int e = symbol;
                    probes = 1;
                    while (check[e + base[cur]] != cur)
                    {
                        cur = defaults[cur];
                        ++probes;
                        if (cur >= numStates)
                        {
                            e = (meta == null) ? 0 : meta[e];
                        }
                    }
                    result = next[e + base[cur]];
                }
                Assertions.assertEquals (row[symbol], result, "state=" + state + ", symbol=" + symbol);
                Assertions.assertTrue (probes <= maxProbes,
                    "state=" + state + ", symbol=" + symbol + ", probes=" + probes);
            }
        }

        Assertions.assertEquals (defaults != null, compressor.getError ());
    }

    private static void collectXccFiles (File dir, List<File> files)
    {
        File[] entries = dir.listFiles ();
        if (entries == null)
        {
            return;
        }
        Arrays.sort (entries);
        for (File entry : entries)
        {
            if (entry.isDirectory ())
            {
                collectXccFiles (entry, files);
            }
            else if (entry.getName ().endsWith (".xcc"))
            {
                files.add (entry);
            }
        }
    }

    private static void collectParserFiles (File dir, List<File> files)
    {
        File[] entries = dir.listFiles ();
        if (entries == null)
        {
            return;
        }
        Arrays.sort (entries);
        for (File entry : entries)
        {
            if (entry.isDirectory ())
            {
                // tests/yacc/errors holds invalid grammars, and YaccParser exits the VM on them
                if (!"errors".equals (entry.getName ()))
                {
                    collectParserFiles (entry, files);
                }
            }
            else if (entry.getName ().endsWith (".xcc") || entry.getName ().endsWith (".y"))
            {
                files.add (entry);
            }
        }
    }

    @Test
    public void testSmallLexers () throws Exception
    {
        verifyCompressedTable (build ("a", "b", "c", ".|\\n"));
        verifyCompressedTable (build ("[a-z]+", "[0-9]+", "[ \\t\\n]+", "."));
        verifyCompressedTable (build ("abc", "abcde", "a(.|\\n)*b", "."));

        String[] keywords = {
            "auto", "break", "case", "char", "const", "continue", "default", "do",
            "double", "else", "enum", "extern", "float", "for", "goto", "if",
            "int", "long", "register", "return", "short", "signed", "sizeof", "static",
            "struct", "switch", "typedef", "union", "unsigned", "void", "volatile", "while"
        };
        List<String> cPatterns = new ArrayList<String> (keywords.length + 5);
        for (String keyword : keywords)
        {
            cPatterns.add ("\"" + keyword + "\"");
        }
        cPatterns.add ("[a-zA-Z_][a-zA-Z0-9_]*");
        cPatterns.add ("[0-9]+");
        cPatterns.add ("\"/*\"");
        cPatterns.add ("[ \\t\\v\\n\\f]");
        cPatterns.add (".");
        verifyCompressedTable (build (cPatterns.toArray (new String[cPatterns.size ()])));
    }

    @Test
    public void testKeywordLexerCompresses () throws Exception
    {
        Random random = new Random (1);
        Set<String> keywords = new TreeSet<String> ();
        while (keywords.size () < 300)
        {
            int len = 3 + random.nextInt (7);
            StringBuilder sb = new StringBuilder (len);
            for (int i = 0; i < len; ++i)
            {
                sb.append ((char)('a' + random.nextInt (26)));
            }
            keywords.add (sb.toString ());
        }

        List<String> patterns = new ArrayList<String> (keywords.size () + 3);
        for (String keyword : keywords)
        {
            patterns.add ("\"" + keyword + "\"");
        }
        patterns.add ("[a-zA-Z_][a-zA-Z0-9_]*");
        patterns.add ("[ \\t\\n]+");
        patterns.add (".");

        Lexer lexer = build (patterns.toArray (new String[patterns.size ()]));
        int compressedSize = verifyCompressedTable (lexer);
        int fullSize = lexer.getDFA ().size () * lexer.getECS ().getGroupCount ();
        Assertions.assertTrue (compressedSize * 100L < fullSize * 15L,
            "compressedSize=" + compressedSize + ", fullSize=" + fullSize);
    }

    @Test
    public void testTestSuiteGrammars ()
    {
        File testsDir = new File ("../tests");
        Assumptions.assumeTrue (testsDir.isDirectory ());

        List<File> files = new ArrayList<File> ();
        collectXccFiles (testsDir, files);

        int checked = 0;
        for (File file : files)
        {
            Document doc;
            Lexer lexer;
            try
            {
                doc = XmlParser.parse (file);
                if (doc == null || doc.getLexer () == null)
                {
                    continue;
                }
                lexer = Lexer.getLexer (doc, new OptionMap ());
            }
            catch (Exception ex)
            {
                continue;
            }
            if (lexer == null)
            {
                continue;
            }
            verifyCompressedTable (lexer);
            ++checked;
        }
        Assertions.assertTrue (checked >= 20, "Expected at least 20 lexers, checked " + checked);
    }

    @Test
    public void testAllRowsEmptyBlocks ()
    {
        int[][] rows = new int[3][20];
        for (int i = 1; i < 20; ++i)
        {
            rows[1][i] = 2;
        }
        for (int i = 2; i < 20; ++i)
        {
            rows[2][i] = 2;
        }
        verifyCompressor (makeTable (rows));
    }

    @Test
    public void testAllZeroTable ()
    {
        verifyCompressor (makeTable (new int[2][5]));
    }

    @Test
    public void testRandomTables ()
    {
        Random random = new Random (1);
        for (int iter = 0; iter < 3000; ++iter)
        {
            int n = 1 + random.nextInt (8);
            int k = 1 + random.nextInt (30);
            int[][] rows = new int[n][k];
            for (int r = 0; r < n; ++r)
            {
                int mode = random.nextInt (3);
                int v = random.nextInt (n);
                for (int c = 0; c < k; ++c)
                {
                    if (mode == 0)
                    {
                        rows[r][c] = random.nextInt (n);
                    }
                    else if (random.nextInt (4) == 0)
                    {
                        rows[r][c] = random.nextInt (n);
                    }
                    else if (mode == 1)
                    {
                        rows[r][c] = v;
                    }
                    else
                    {
                        rows[r][c] = 0;
                    }
                }
            }
            verifyCompressor (makeTable (rows));
        }
    }

    @Test
    public void testParserTables ()
    {
        File testsDir = new File ("../tests");
        Assumptions.assumeTrue (testsDir.isDirectory ());

        List<File> files = new ArrayList<File> ();
        collectParserFiles (testsDir, files);

        int checked = 0;
        boolean sawNegative = false;
        for (File file : files)
        {
            Document doc;
            Parser parser;
            try
            {
                if (file.getName ().endsWith (".y"))
                {
                    doc = YaccParser.parse (file);
                }
                else
                {
                    doc = XmlParser.parse (file);
                }
                if (doc == null || doc.getParser () == null)
                {
                    continue;
                }
                parser = Parser.getParser (doc, new OptionMap ());
            }
            catch (Exception ex)
            {
                continue;
            }
            if (parser == null)
            {
                continue;
            }
            Assertions.assertTrue (new CompressedParserTable (parser).getCorrect (), file.getPath ());
            ++checked;

            if (!sawNegative)
            {
                DFATable dfa = parser.getDFA ();
                for (int state = 0; state < dfa.size () && !sawNegative; ++state)
                {
                    short[] row = dfa.getRow (state).getStates ();
                    for (short entry : row)
                    {
                        if (entry < 0)
                        {
                            sawNegative = true;
                            break;
                        }
                    }
                }
            }
        }
        Assertions.assertTrue (checked >= 20, "Expected at least 20 parsers, checked " + checked);
        Assertions.assertTrue (sawNegative,
            "Expected at least one parser DFA with negative reduce entries");
    }

    @Test
    public void testTableEntriesOverflowGuard ()
    {
        DFATable table = new DFATable ();
        for (int i = 0; i < 20000; ++i)
        {
            DFARow row = new DFARow (3);
            row.setState (0, i);
            row.setState (1, (i + 1) % 20000);
            row.setState (2, (i + 2) % 20000);
            table.add (row);
        }
        try
        {
            new TableCompressor (table).compute ();
            Assertions.fail ("Expected IllegalStateException");
        }
        catch (IllegalStateException ex)
        {
            Assertions.assertTrue (ex.getMessage () != null && ex.getMessage ().contains ("table entries"),
                ex.getMessage ());
        }
    }

    @Test
    public void testOverflowGuard ()
    {
        DFATable table = new DFATable ();
        for (int i = 0; i < 33000; ++i)
        {
            DFARow row = new DFARow (3);
            row.setState (0, 1 + i % 1000);
            row.setState (1, 1 + (i * 7) % 1000);
            row.setState (2, 0);
            table.add (row);
        }
        try
        {
            new TableCompressor (table).compute ();
            Assertions.fail ("Expected IllegalStateException");
        }
        catch (IllegalStateException ex)
        {
            Assertions.assertTrue (ex.getMessage () != null && ex.getMessage ().contains ("states"),
                ex.getMessage ());
        }
    }
}
