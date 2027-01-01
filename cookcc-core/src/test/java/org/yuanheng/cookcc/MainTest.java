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
package org.yuanheng.cookcc;

import java.io.*;
import java.nio.file.Files;
import java.util.*;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import org.yuanheng.cookcc.doc.Document;
import org.yuanheng.cookcc.doc.TypeDoc;
import org.yuanheng.cookcc.exception.FatalErrorException;
import org.yuanheng.cookcc.exception.ParserException;
import org.yuanheng.cookcc.lexer.Lexer;

/**
 * Tests that {@link Main#run(String[])} reports errors by throwing instead of exiting the JVM.
 * If it exited, the test JVM would stop and the build would fail.
 *
 * @author  Heng Yuan
 */
public class MainTest
{
    @TempDir
    File m_tempDir;

    private File writeFile (String name, String content) throws IOException
    {
        File file = new File (m_tempDir, name);
        OutputStream os = new FileOutputStream (file);
        try
        {
            os.write (content.getBytes ("UTF-8"));
        }
        finally
        {
            os.close ();
        }
        return file;
    }

    @Test
    public void testUnknownFileType () throws IOException
    {
        File file = writeFile ("grammar.txt", "");
        FatalErrorException ex = Assertions.assertThrows (FatalErrorException.class,
            () -> Main.run (new String[]{ file.getPath () }));
        Assertions.assertEquals ("unknown file type: " + file.getPath (), ex.getMessage ());
        Assertions.assertNull (ex.getCause ());
    }

    @Test
    public void testYaccInputError () throws IOException
    {
        // the yacc reader used to call System.exit on an input error
        File file = writeFile ("grammar.y", "/* E1: unclosed block comment */\n\n/* never closed\n");
        FatalErrorException ex = Assertions.assertThrows (FatalErrorException.class,
            () -> Main.run (new String[]{ file.getPath () }));
        Assertions.assertEquals ("[4]: unclosed block comment", ex.getMessage ());
        Assertions.assertNull (ex.getCause ());
    }

    @Test
    public void testErrorKeepsCause ()
    {
        IllegalArgumentException iae = new IllegalArgumentException ("Invalid table choice: bad");
        FatalErrorException ex = Assertions.assertThrows (FatalErrorException.class,
            () -> Main.error (iae));
        Assertions.assertEquals ("Invalid table choice: bad", ex.getMessage ());
        Assertions.assertSame (iae, ex.getCause ());
    }

    @Test
    public void testErrorWithoutMessage ()
    {
        // an exception without a message is described by its toString ()
        NullPointerException npe = new NullPointerException ();
        FatalErrorException ex = Assertions.assertThrows (FatalErrorException.class,
            () -> Main.error (npe));
        Assertions.assertEquals (npe.toString (), ex.getMessage ());
        Assertions.assertSame (npe, ex.getCause ());
    }

    @Test
    public void testInvalidClassName () throws Exception
    {
        File dir = new File (m_tempDir, "out");
        Assertions.assertTrue (dir.mkdir ());
        String grammar = GeneratedCode.grammar ("calc.xcc").getPath ();
        for (String name : new String[]{ "1x", "a b", "", " Calc", "a..b", ".Calc", "Calc.", "class", "a.new.Calc", "a/Calc", "Calc<T>" })
        {
            FatalErrorException ex = Assertions.assertThrows (FatalErrorException.class,
                () -> Main.run (new String[]{ "-d", dir.getPath (), "-class", name, grammar }), name);
            Assertions.assertEquals ("invalid class name: " + name + ".  It must be a Java class name, such as Calc or org.example.Calc.", ex.getMessage ());
            Assertions.assertEquals (0, dir.list ().length, name);
        }
        for (String name : new String[]{ "Calc", "a.b.Calc", "Outer$Calc", "_calc1", "Caf\u00e9" })
        {
            Main.run (new String[]{ "-d", dir.getPath (), "-class", name, grammar });
            Assertions.assertTrue (new File (dir, name.replace ('.', '/') + ".java").isFile (), name);
        }
    }

    @Test
    public void testLanguagesKeepDefault () throws Exception
    {
        // getLanguages () and the -lang help text used to remove "default" from the shared
        // driver properties, so later runs had no default output language
        String[] expected = new String[]{ "java", "plain", "xcc", "xtx", "yacc" };
        Assertions.assertArrayEquals (expected, Main.getLanguages ());
        Assertions.assertTrue (Main.getOptions ().toString ().contains ("[java, plain, xcc, xtx, yacc]"));
        Assertions.assertArrayEquals (expected, Main.getLanguages ());

        File dir = new File (m_tempDir, "out");
        Assertions.assertTrue (dir.mkdir ());
        Main.run (new String[]{ "-d", dir.getPath (), "-class", "Calc", GeneratedCode.grammar ("calc.xcc").getPath () });
        Assertions.assertTrue (new File (dir, "Calc.java").isFile ());
    }

    /**
     * Runs a grammar with a conflict.
     *
     * @param   options
     *          extra options.
     * @return  what is printed to System.err.
     */
    private String runConflict (String... options) throws Exception
    {
        File file = writeFile ("conflict.y", "%%\nS : 'i' S | 'i' S 'e' S | 'x' ;\n%%\n");
        PrintStream err = System.err;
        ByteArrayOutputStream os = new ByteArrayOutputStream ();
        System.setErr (new PrintStream (os, true, "UTF-8"));
        try
        {
            List<String> args = new ArrayList<String> (Arrays.asList (options));
            args.addAll (Arrays.asList ("-analysisdir", m_tempDir.getPath (), "-d", m_tempDir.getPath (), "-class", "Conflict", file.getPath ()));
            Main.run (args.toArray (new String[args.size ()]));
        }
        finally
        {
            System.setErr (err);
        }
        return os.toString ("UTF-8");
    }

    @Test
    public void testConflictInAnalysis () throws Exception
    {
        String example = "\texample with two meanings: 'i' 'i' S . 'e' S";
        Assertions.assertTrue (runConflict ("-analysis").contains (example));
        checkAnalysis (example);
    }

    @Test
    public void testConflictInAnalysisWithQuiet () throws Exception
    {
        // no warning, but the file still has the example
        Assertions.assertEquals ("", runConflict ("-quiet", "-analysis"));
        checkAnalysis ("\texample with two meanings: 'i' 'i' S . 'e' S");
    }

    private void checkAnalysis (String example) throws Exception
    {
        File[] files = m_tempDir.listFiles ((dir, name) -> name.contains ("parser_analysis"));
        Assertions.assertEquals (1, files.length);
        String analysis = new String (Files.readAllBytes (files[0].toPath ()), "UTF-8");
        Assertions.assertTrue (analysis.contains (example), analysis);
    }

    @Test
    public void testQuietHidesConflicts () throws Exception
    {
        Assertions.assertEquals ("", runConflict ("-quiet"));
    }

    @Test
    public void testUnknownLanguage ()
    {
        // the message used to name the current language instead of the unknown one
        IllegalArgumentException ex = Assertions.assertThrows (IllegalArgumentException.class,
            () -> Main.getCodeGen ("nosuchlanguage"));
        Assertions.assertEquals ("unknown output language: nosuchlanguage", ex.getMessage ());
        ex = Assertions.assertThrows (IllegalArgumentException.class, () -> Main.getCodeGen ("default"));
        Assertions.assertEquals ("unknown output language: default", ex.getMessage ());
    }

    @Test
    public void testOptionsDoNotLeakBetweenRuns () throws Exception
    {
        String grammar = GeneratedCode.grammar ("calc.xcc").getPath ();
        File yacc = new File (m_tempDir, "calc.y");
        Main.run (new String[]{ "-lang", "yacc", "-o", yacc.getPath (), grammar });
        Assertions.assertTrue (yacc.isFile ());

        // a second run without -lang uses the default language again, so -d is known
        File dir = new File (m_tempDir, "out");
        Assertions.assertTrue (dir.mkdir ());
        Main.run (new String[]{ "-d", dir.getPath (), "-class", "Calc", grammar });
        Assertions.assertTrue (new File (dir, "Calc.java").isFile ());
    }

    @Test
    public void testParseOptionsMap () throws Exception
    {
        Map<String, String> options = new HashMap<String, String> ();
        options.put (Main.OPTION_LANG, "yacc");
        Main.parseOptions (options);
        Assertions.assertEquals ("org.yuanheng.cookcc.codegen.yacc.YaccCodeGen", Main.getCodeGen ().getClass ().getName ());
        // the caller's map is not changed
        Assertions.assertEquals ("yacc", options.get (Main.OPTION_LANG));

        // a new set of options starts from the defaults
        Main.parseOptions (new HashMap<String, String> ());
        Assertions.assertEquals ("org.yuanheng.cookcc.codegen.java.JavaCodeGen", Main.getCodeGen ().getClass ().getName ());
    }

    @Test
    public void testLexerWarnings () throws Exception
    {
        // Lexer.warn used to print to System.out and to ignore -quiet
        Lexer lexer = Lexer.getLexer (GeneratedCode.parseXml (GeneratedCode.grammar ("calc.xcc")), new OptionMap ());
        PrintStream out = System.out;
        PrintStream err = System.err;
        ByteArrayOutputStream outBytes = new ByteArrayOutputStream ();
        ByteArrayOutputStream errBytes = new ByteArrayOutputStream ();
        try
        {
            System.setOut (new PrintStream (outBytes, true, "UTF-8"));
            System.setErr (new PrintStream (errBytes, true, "UTF-8"));
            Main.parseOptions (new HashMap<String, String> ());
            lexer.warn ("loud");

            Map<String, String> options = new HashMap<String, String> ();
            options.put (Main.OPTION_QUIET, null);
            Main.parseOptions (options);
            lexer.warn ("quiet");
        }
        finally
        {
            Main.endRun ();
            System.setOut (out);
            System.setErr (err);
        }
        Assertions.assertEquals ("", outBytes.toString ("UTF-8"));
        Assertions.assertEquals (Arrays.asList ("warning: loud"),
            Arrays.asList (errBytes.toString ("UTF-8").split ("\\R")));
    }

    @Test
    public void testTableNamesIgnoreCase () throws Exception
    {
        String grammar = GeneratedCode.grammar ("calc.xcc").getPath ();
        File dir = new File (m_tempDir, "out");
        Assertions.assertTrue (dir.mkdir ());
        Main.run (new String[]{ "-lexertable", "FULL", "-parsertable", "Compressed", "-d", dir.getPath (), "-class", "Calc", grammar });
        Assertions.assertTrue (new File (dir, "Calc.java").isFile ());
    }

    @Test
    public void testInvalidTableNames () throws Exception
    {
        String grammar = GeneratedCode.grammar ("calc.xcc").getPath ();
        FatalErrorException ex = Assertions.assertThrows (FatalErrorException.class,
            () -> Main.run (new String[]{ "-lexertable", "bogus", grammar }));
        Assertions.assertEquals ("invalid lexer table: bogus.  Valid choices are ecs, full, compressed.", ex.getMessage ());
        ex = Assertions.assertThrows (FatalErrorException.class,
            () -> Main.run (new String[]{ "-parsertable", "full", grammar }));
        Assertions.assertEquals ("invalid parser table: full.  Valid choices are ecs, compressed.", ex.getMessage ());
    }

    private String plainTables (String... options) throws Exception
    {
        String grammar = GeneratedCode.grammar ("calc.xcc").getPath ();
        File out = new File (m_tempDir, "tables.txt");
        String[] args = Arrays.copyOf (options, options.length + 5);
        args[options.length] = "-lang";
        args[options.length + 1] = "plain";
        args[options.length + 2] = "-o";
        args[options.length + 3] = out.getPath ();
        args[options.length + 4] = grammar;
        Main.run (args);
        return new String (Files.readAllBytes (out.toPath ()), "UTF-8");
    }

    @Test
    public void testEobOption () throws Exception
    {
        // auto: on for the compressed table only
        Assertions.assertTrue (plainTables ("-lexertable", "compressed").contains ("# nul"));
        Assertions.assertFalse (plainTables ("-lexertable", "ecs").contains ("# nul"));
        Assertions.assertFalse (plainTables ("-lexertable", "full", "-eob", "auto").contains ("# nul"));
        Assertions.assertFalse (plainTables ().contains (": eob"));

        Assertions.assertTrue (plainTables ("-lexertable", "ecs", "-eob", "on").contains ("# nul"));
        Assertions.assertTrue (plainTables ("-lexertable", "full", "-eob", "ON").contains (": eob"));
        Assertions.assertFalse (plainTables ("-lexertable", "compressed", "-eob", "off").contains ("# nul"));

        String grammar = GeneratedCode.grammar ("calc.xcc").getPath ();
        FatalErrorException ex = Assertions.assertThrows (FatalErrorException.class,
            () -> Main.run (new String[]{ "-eob", "maybe", grammar }));
        Assertions.assertEquals ("invalid eob choice: maybe.  Valid choices are auto, on, off.", ex.getMessage ());
    }

    @Test
    public void testInvalidTableNameInGrammar () throws Exception
    {
        // a table name from the grammar file, not the command line, used to
        // end in a FreeMarker error
        String text = new String (Files.readAllBytes (GeneratedCode.grammar ("calc.xcc").toPath ()), "UTF-8");
        text = text.replace ("<lexer>", "<lexer table=\"Full\">").replace ("<parser ", "<parser table=\"bogus\" ");
        File grammar = writeFile ("calc.xcc", text);
        File dir = new File (m_tempDir, "out");
        Assertions.assertTrue (dir.mkdir ());
        FatalErrorException ex = Assertions.assertThrows (FatalErrorException.class,
            () -> Main.run (new String[]{ "-d", dir.getPath (), "-class", "Calc", grammar.getPath () }));
        Assertions.assertEquals ("invalid parser table: bogus.  Valid choices are ecs, compressed.", ex.getMessage ());
        Assertions.assertTrue (ex.getCause () instanceof IllegalArgumentException);
    }

    @Test
    public void testAnalysisDir () throws Exception
    {
        String grammar = GeneratedCode.grammar ("calc.xcc").getPath ();
        File dir = new File (m_tempDir, "out");
        File analysisDir = new File (m_tempDir, "analysis");
        Assertions.assertTrue (dir.mkdir ());
        Assertions.assertTrue (analysisDir.mkdir ());
        Main.run (new String[]{ "-analysis", "-lexeranalysis", "-analysisdir", analysisDir.getPath (),
                                "-d", dir.getPath (), "-class", "Calc", grammar });
        Assertions.assertTrue (new File (analysisDir, Main.LEXER_ANALYSIS_FILE).isFile ());
        Assertions.assertTrue (new File (analysisDir, Main.PARSER_ANALYSIS_FILE).isFile ());
    }

    @Test
    public void testAnalysisOfLargePattern () throws Exception
    {
        // one state per character, which is too deep for a recursive method
        File file = writeFile ("large.xcc", "<cookcc><lexer><rule><pattern>(x{30000}|y)z</pattern></rule></lexer></cookcc>");
        Main.run (new String[]{ "-quiet", "-lexeranalysis", "-analysisdir", m_tempDir.getPath (),
                                "-d", m_tempDir.getPath (), "-class", "Large", file.getPath () });
        String analysis = new String (Files.readAllBytes (new File (m_tempDir, Main.LEXER_ANALYSIS_FILE).toPath ()), "UTF-8");
        Assertions.assertTrue (analysis.split ("'x'", -1).length > 30000, "states for x");
        Assertions.assertTrue (analysis.contains ("'y'") && analysis.contains ("'z'"));
        Assertions.assertTrue (new File (m_tempDir, "Large.java").isFile ());
    }

    @Test
    public void testUserErrors ()
    {
        Assertions.assertTrue (Main.isUserError (new IllegalArgumentException ("out does not exist")));
        Assertions.assertTrue (Main.isUserError (new ParserException (0, "Missing production")));
        Assertions.assertTrue (Main.isUserError (new FileNotFoundException ("a.xcc")));
        Assertions.assertFalse (Main.isUserError (new NullPointerException ()));
    }

    @Test
    public void testErrorWithQuiet () throws Exception
    {
        // -quiet used to hide errors too
        File file = writeFile ("grammar.txt", "");
        FatalErrorException ex = Assertions.assertThrows (FatalErrorException.class,
            () -> Main.run (new String[]{ "-quiet", file.getPath () }));
        Assertions.assertEquals ("unknown file type: " + file.getPath (), ex.getMessage ());
    }

    @Test
    public void testRunsOnThreadsAreSeparate () throws Exception
    {
        // the options of a run on one thread don't affect a run on another
        Map<String, String> options = new HashMap<String, String> ();
        options.put (Main.OPTION_LANG, "yacc");
        Main.parseOptions (options);
        try
        {
            final String[] other = new String[1];
            Thread thread = new Thread ()
            {
                @Override
                public void run ()
                {
                    try
                    {
                        Main.parseOptions (new HashMap<String, String> ());
                        other[0] = Main.getCodeGen ().getClass ().getName ();
                        Main.endRun ();
                    }
                    catch (Exception ex)
                    {
                        other[0] = ex.toString ();
                    }
                }
            };
            thread.start ();
            thread.join ();
            Assertions.assertEquals ("org.yuanheng.cookcc.codegen.java.JavaCodeGen", other[0]);
            Assertions.assertEquals ("org.yuanheng.cookcc.codegen.yacc.YaccCodeGen", Main.getCodeGen ().getClass ().getName ());
        }
        finally
        {
            Main.endRun ();
        }
    }

    @Test
    public void testParallelRuns () throws Exception
    {
        // several runs at the same time, each with its own output language
        final String grammar = GeneratedCode.grammar ("calc.xcc").getPath ();
        final int count = 8;
        final Throwable[] errors = new Throwable[count];
        Thread[] threads = new Thread[count];
        for (int i = 0; i < count; ++i)
        {
            final int index = i;
            threads[i] = new Thread ()
            {
                @Override
                public void run ()
                {
                    try
                    {
                        File dir = new File (m_tempDir, "out" + index);
                        if (!dir.mkdir ())
                        {
                            throw new IOException ("Unable to create " + dir);
                        }
                        if ((index % 2) == 0)
                        {
                            Main.run (new String[]{ "-lang", "yacc", "-o", new File (dir, "calc.y").getPath (), grammar });
                        }
                        else
                        {
                            Main.run (new String[]{ "-d", dir.getPath (), "-class", "Calc", grammar });
                        }
                    }
                    catch (Throwable t)
                    {
                        errors[index] = t;
                    }
                }
            };
        }
        for (Thread thread : threads)
        {
            thread.start ();
        }
        for (Thread thread : threads)
        {
            thread.join ();
        }
        for (int i = 0; i < count; ++i)
        {
            Assertions.assertNull (errors[i], "run " + i + " failed");
            File dir = new File (m_tempDir, "out" + i);
            Assertions.assertTrue (new File (dir, (i % 2) == 0 ? "calc.y" : "Calc.java").isFile ());
        }
        // all the Java outputs are the same
        String first = new String (Files.readAllBytes (new File (m_tempDir, "out1/Calc.java").toPath ()), "UTF-8");
        for (int i = 3; i < count; i += 2)
        {
            String text = new String (Files.readAllBytes (new File (m_tempDir, "out" + i + "/Calc.java").toPath ()), "UTF-8");
            Assertions.assertEquals (first, text);
        }
    }

    @Test
    public void testXmlExportRoundTrip () throws Exception
    {
        // the -lang xcc output used to have unescaped attributes and a raw "]]>"
        File y = writeFile ("expr.y", "%token <Integer> NUM\n"
            + "%type <java.util.List<Integer>> list\n"
            + "%%\n"
            + "list : list NUM { int[] a = { 1 }; int[] b = { 0 }; if (a[b[0]]>0) { $1.add ($2); } $$ = $1; }\n"
            + "     | NUM { java.util.List<Integer> l = new java.util.ArrayList<Integer> (); l.add ($1); $$ = l; }\n"
            + "     ;\n"
            + "%%\n");
        File xcc = new File (m_tempDir, "expr.xcc");
        Main.run (new String[]{ "-lang", "xcc", "-o", xcc.getPath (), y.getPath () });
        String text = new String (Files.readAllBytes (xcc.toPath ()), "UTF-8");
        Assertions.assertTrue (text.contains ("format=\"((java.util.List&lt;Integer&gt;){0})\""), text);

        // the exported grammar reads back, with the same type and action
        Document doc = GeneratedCode.parseXml (xcc);
        String format = null;
        for (TypeDoc type : doc.getParser ().getTypes ())
        {
            if (Arrays.asList (type.getSymbols ()).contains ("list"))
            {
                format = type.getFormat ().toPattern ();
            }
        }
        Assertions.assertEquals ("((java.util.List<Integer>){0})", format);
        String action = doc.getParser ().getGrammars ()[0].getRhs ()[0].getAction ();
        Assertions.assertTrue (action.contains ("if (a[b[0]]>0)"), action);
    }
}
