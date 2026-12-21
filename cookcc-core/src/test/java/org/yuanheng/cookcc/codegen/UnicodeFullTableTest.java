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
package org.yuanheng.cookcc.codegen;

import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import org.yuanheng.cookcc.GeneratedCode;
import org.yuanheng.cookcc.Main;

/**
 * Tests that Java code cannot be generated for a Unicode lexer with the full
 * table, while the other output languages and the other tables still work.
 *
 * @author  Heng Yuan
 * @since   1.0.0
 */
public class UnicodeFullTableTest
{
    private final static String ERROR = "invalid lexer table: full.  A Unicode lexer in Java cannot use the full table; use ecs or compressed.";

    @TempDir
    public File m_folder;

    /**
     * Runs CookCC on a grammar.
     *
     * @param   grammar
     *          the grammar file.
     * @param   options
     *          the options before the file.
     * @return  the folder of the output.
     */
    private File run (File grammar, String... options) throws Exception
    {
        File dir = File.createTempFile ("dir", "", m_folder);
        Assertions.assertTrue (dir.delete () && dir.mkdir ());
        List<String> args = new ArrayList<String> (Arrays.asList (options));
        args.add ("-d");
        args.add (dir.getPath ());
        args.add (grammar.getPath ());
        Main.run (args.toArray (new String[args.size ()]));
        return dir;
    }

    /**
     * Writes a grammar whose lexer has the given attributes.
     */
    private File writeGrammar (String cookccAttributes, String lexerAttributes) throws Exception
    {
        File file = File.createTempFile ("unicode", ".xcc", m_folder);
        Writer writer = new OutputStreamWriter (new FileOutputStream (file), "UTF-8");
        try
        {
            writer.write ("<?xml version=\"1.0\"?>\n<cookcc" + cookccAttributes + ">\n<lexer" + lexerAttributes + ">\n" +
                          "<rule><pattern>[a-z]+</pattern><action>return 1;</action></rule>\n" +
                          "</lexer>\n</cookcc>\n");
        }
        finally
        {
            writer.close ();
        }
        return file;
    }

    private void assertError (File grammar, String... options)
    {
        Exception ex = Assertions.assertThrows (Exception.class, () -> run (grammar, options));
        Assertions.assertEquals (ERROR, ex.getMessage ());
    }

    @Test
    public void testJavaFromOptions () throws Exception
    {
        File grammar = GeneratedCode.grammar ("tokens.xcc");
        assertError (grammar, "-unicode", "-lexertable", "full");
        // the table name in any letter case
        assertError (grammar, "-unicode", "-lexertable", "FULL");
    }

    @Test
    public void testJavaFromGrammar () throws Exception
    {
        // both in the grammar
        assertError (writeGrammar (" unicode=\"true\"", " table=\"full\""));
        // the table in the grammar, Unicode from the command line
        assertError (writeGrammar ("", " table=\"full\""), "-unicode");
        // Unicode in the grammar, the table from the command line
        assertError (writeGrammar (" unicode=\"true\"", ""), "-lexertable", "full");
    }

    @Test
    public void testJavaOtherTables () throws Exception
    {
        File grammar = GeneratedCode.grammar ("tokens.xcc");
        // a byte lexer can use the full table
        Assertions.assertTrue (new File (run (grammar, "-lexertable", "full"), "Lexer.java").isFile ());
        // and a Unicode lexer the other tables
        for (String table : new String[] { "ecs", "compressed" })
        {
            Assertions.assertTrue (new File (run (grammar, "-unicode", "-lexertable", table), "Lexer.java").isFile (), table);
        }
        // the command line chooses another table than the grammar
        Assertions.assertTrue (new File (run (writeGrammar (" unicode=\"true\"", " table=\"full\""), "-lexertable", "ecs"), "Lexer.java").isFile ());
    }

    @Test
    public void testOtherLanguages () throws Exception
    {
        File grammar = GeneratedCode.grammar ("tokens.xcc");
        // XTX and the plain tables have no limit on the size of a table
        File out = new File (m_folder, "unicode.xtx");
        Main.run (new String[] { "-lang", "xtx", "-unicode", "-lexertable", "full", "-o", out.getPath (), grammar.getPath () });
        String xtx = new String (Files.readAllBytes (out.toPath ()), "UTF-8");
        Assertions.assertTrue (xtx.contains ("table=\"full\" unicode=\"true\""), xtx.substring (0, Math.min (xtx.length (), 500)));

        out = new File (m_folder, "unicode.txt");
        Main.run (new String[] { "-lang", "plain", "-unicode", "-lexertable", "full", "-o", out.getPath (), grammar.getPath () });
        Assertions.assertTrue (out.length () > 65536 * 2);
    }
}
