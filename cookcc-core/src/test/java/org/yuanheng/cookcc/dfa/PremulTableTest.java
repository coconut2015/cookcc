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
import java.util.Arrays;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import org.yuanheng.cookcc.GeneratedCode;
import org.yuanheng.cookcc.OptionMap;
import org.yuanheng.cookcc.codegen.java.JavaCodeGen;
import org.yuanheng.cookcc.doc.Document;
import org.yuanheng.cookcc.interfaces.CodeGen;

/**
 * Tests the flat lexer and parser tables with pre-multiplied row offsets
 * ({@link LexerDFAInfo#getPremulTable}, {@link ParserDFAInfo#getPremulTable ()})
 * and which Java lexers use them.
 *
 * @author  Heng Yuan
 */
public class PremulTableTest
{
    @TempDir
    public File m_folder;

    private static LexerDFAInfo getInfo (String table) throws Exception
    {
        Document doc = GeneratedCode.parseXml (GeneratedCode.grammar ("tokens.xcc"));
        doc.getLexer ().setTable (table);
        return LexerDFAInfo.getLexerDFAInfo (doc, new OptionMap ());
    }

    /**
     * Checks that each row of the flat table is the accept value of the
     * state, followed by the row of the char[][] table.
     */
    private static void checkRows (LexerDFAInfo info, int[][] rows)
    {
        int[] accept = info.getAccept ();
        int[] table = info.getPremulTable ();
        int width = info.getPremulWidth ();
        Assertions.assertEquals (rows.length * width, table.length);
        for (int i = 0; i < rows.length; ++i)
        {
            Assertions.assertEquals (width - 1, rows[i].length);
            Assertions.assertEquals (accept[i], table[i * width], "accept of state " + i);
            for (int j = 0; j < rows[i].length; ++j)
            {
                Assertions.assertEquals (rows[i][j], table[i * width + 1 + j], "state " + i + ", column " + j);
            }
        }
    }

    @Test
    public void testEcs () throws Exception
    {
        LexerDFAInfo info = getInfo ("ecs");
        Assertions.assertEquals (info.getEcsGroupCount () + 1, info.getPremulWidth ());
        checkRows (info, ((ECSTable)info.getDfa ()).getTable ());

        // the character classes skip column 0, which holds the accept value
        int[] ecs = info.getEcs ();
        int[] premulEcs = info.getPremulEcs ();
        Assertions.assertEquals (ecs.length, premulEcs.length);
        for (int i = 0; i < ecs.length; ++i)
        {
            Assertions.assertEquals (ecs[i] + 1, premulEcs[i]);
        }
    }

    @Test
    public void testFull () throws Exception
    {
        LexerDFAInfo info = getInfo ("full");
        // 256 bytes and the end of file, plus the accept value
        Assertions.assertEquals (info.getEof () + 2, info.getPremulWidth ());
        checkRows (info, ((FullTable)info.getDfa ()).getTable ());
    }

    /**
     * Each row of the flat table of a parser is the row of its ecs table.
     */
    @Test
    public void testParser () throws Exception
    {
        Document doc = GeneratedCode.parseXml (GeneratedCode.grammar ("parserstack.xcc"));
        doc.getParser ().setTable ("ecs");
        ParserDFAInfo info = ParserDFAInfo.getParserDFAInfo (doc, new OptionMap ());
        int[][] rows = ((ECSParserTable)info.getDfa ()).getTable ();
        int[] table = info.getPremulTable ();
        int width = info.getPremulWidth ();
        Assertions.assertEquals (rows.length * width, table.length);
        for (int i = 0; i < rows.length; ++i)
        {
            Assertions.assertArrayEquals (rows[i], Arrays.copyOfRange (table, i * width, (i + 1) * width), "state " + i);
        }
    }

    /**
     * The ecs and full lexers use the flat table.  Java code is not generated
     * for a Unicode full lexer.
     */
    @Test
    public void testGeneratedCode () throws Exception
    {
        String[][] premul = { {}, { "-unicode" } };
        for (String[] extra : premul)
        {
            String code = generateTable ("ecs", extra);
            Assertions.assertTrue (code.contains ("s_yyNext = premul ("));
            Assertions.assertFalse (code.contains ("char[][]"));
        }

        String code = generateTable ("full");
        Assertions.assertTrue (code.contains ("s_yyNext = premul ("));
        Assertions.assertFalse (code.contains ("char[][]"));

        IllegalArgumentException ex = Assertions.assertThrows (IllegalArgumentException.class, () -> generateTable ("full", "-unicode"));
        Assertions.assertEquals ("invalid lexer table: full.  A Unicode lexer in Java cannot use the full table; use ecs or compressed.", ex.getMessage ());
    }

    private String generateTable (String table, String... extra) throws Exception
    {
        File dir = File.createTempFile ("dir", "", m_folder);
        Assertions.assertTrue (dir.delete () && dir.mkdir ());
        CodeGen codeGen = new JavaCodeGen ();
        OptionMap optionMap = codeGen.getOptions ();
        optionMap.addOption ("-d", dir.getPath ());
        optionMap.addOption ("-class", "TokenLexer");
        optionMap.addOption ("-lexertable", table);
        for (String option : extra)
        {
            optionMap.addOption (option);
        }
        codeGen.generateOutput (GeneratedCode.parseXml (GeneratedCode.grammar ("tokens.xcc")));
        return new String (Files.readAllBytes (new File (dir, "TokenLexer.java").toPath ()), "UTF-8");
    }
}
