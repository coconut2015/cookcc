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
package org.yuanheng.cookcc.codegen.yacc;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import org.junit.jupiter.api.io.TempDir;

import org.yuanheng.cookcc.Main;
import org.yuanheng.cookcc.OptionMap;
import org.yuanheng.cookcc.codegen.options.OutputOption;
import org.yuanheng.cookcc.codegen.xml.XmlCodeGen;
import org.yuanheng.cookcc.doc.Document;
import org.yuanheng.cookcc.doc.IgnoreDoc;
import org.yuanheng.cookcc.exception.ParserException;
import org.yuanheng.cookcc.input.xml.XmlParser;
import org.yuanheng.cookcc.input.yacc.YaccParser;
import org.yuanheng.cookcc.interfaces.WarningHandler;
import org.yuanheng.cookcc.parser.Parser;

/**
 * Unit tests for {@link YaccCodeGen} and {@link YaccParser} ignore/capture support.
 *
 * @author  Heng Yuan
 */
public class YaccCodeGenTest
{
    private final static String RESOURCE_PREFIX = "org/yuanheng/cookcc/grammars/yacc/";

    @TempDir
    File m_tempDir;

    @AfterEach
    public void resetOutputOption ()
    {
        new OutputOption ().setOutput (null);
    }

    private File copyResource (String name) throws IOException
    {
        String path = RESOURCE_PREFIX + name;
        InputStream is = YaccCodeGenTest.class.getClassLoader ().getResourceAsStream (path);
        Assertions.assertNotNull (is, "missing test resource: " + path);
        File target = new File (m_tempDir, name);
        try
        {
            FileOutputStream os = new FileOutputStream (target);
            try
            {
                byte[] buffer = new byte[4096];
                int length;
                while ((length = is.read (buffer)) > 0)
                {
                    os.write (buffer, 0, length);
                }
            }
            finally
            {
                os.close ();
            }
        }
        finally
        {
            is.close ();
        }
        return target;
    }

    private File exportYaccFile (String resourceName) throws Exception
    {
        File xccFile = copyResource (resourceName);
        Document doc = XmlParser.parse (xccFile);
        Assertions.assertNotNull (doc, "failed to parse " + resourceName);
        File outFile = new File (m_tempDir, resourceName + ".y");
        YaccCodeGen codeGen = new YaccCodeGen ();
        codeGen.getOptions ().addOption (OutputOption.OPTION_OUTPUT, outFile.getPath ());
        codeGen.generateOutput (doc);
        return outFile;
    }

    private String exportYacc (String resourceName) throws Exception
    {
        File outFile = exportYaccFile (resourceName);
        return new String (Files.readAllBytes (outFile.toPath ()), "UTF-8").replace ("\r\n", "\n");
    }

    private File writeYacc (String name, String content) throws IOException
    {
        File file = new File (m_tempDir, name);
        Files.write (file.toPath (), content.getBytes ("UTF-8"));
        return file;
    }

    @Test
    public void testEbnfGroup () throws Exception
    {
        String yacc = exportYacc ("ebnf_group.xcc");
        Assertions.assertTrue (yacc.contains ("%token A B C\n"), yacc);
        Assertions.assertTrue (yacc.contains ("start\n\t:\tA B C\n\t\t{$$ = $2;}\n\t|\tA B C '('\n\t|\t'(' A ')'\n\t;\n"), yacc);
        Assertions.assertFalse (yacc.contains ("cc_ebnf"), yacc);
    }

    /**
     * Parentheses without an operator are left out in the helper rules too,
     * and a space is a character that yacc knows.  The result can be read
     * again.
     */
    @Test
    public void testEbnfNestedGroup () throws Exception
    {
        File file = exportYaccFile ("ebnf_nested.xcc");
        String yacc = new String (Files.readAllBytes (file.toPath ()), "UTF-8").replace ("\r\n", "\n");
        Assertions.assertTrue (yacc.contains ("start\n\t:\tA cc_ebnf_1\n\t|\tB cc_ebnf_2\n\t|\tC ' ' '\\'' ' '\n\t;\n"), yacc);
        Assertions.assertTrue (yacc.contains (
            "cc_ebnf_1\n\t:\tB C ' '\n"
            + "\t\t{org.yuanheng.cookcc.ASTListNode ast = new org.yuanheng.cookcc.ASTListNode (261, \"@1\", 3);"
            + " ast.add ($1); ast.add ($2); ast.add ($3); $$ = ast;}\n"), yacc);
        Assertions.assertTrue (yacc.contains (
            "cc_ebnf_2\n\t:\tA\n\t\t{$$ = $1;}\n\t|\tB C\n"), yacc);
        Assertions.assertNotNull (YaccParser.parse (file));
    }

    /**
     * A space is written as ' ' in every place, also without helper rules.
     */
    @Test
    public void testSpace () throws Exception
    {
        File file = exportYaccFile ("space.xcc");
        String yacc = new String (Files.readAllBytes (file.toPath ()), "UTF-8").replace ("\r\n", "\n");
        Assertions.assertTrue (yacc.startsWith ("%token A 's' \"\\\\s\"\n%left ' ' \"space\" '\\\\'\n%type <String> ' '\n%start start\n"), yacc);
        Assertions.assertTrue (yacc.contains (
            "start\n\t:\tA A ' '\n\t|\t's' ' ' %prec ' '\n\t|\t' ' '\\\\' 's'\n\t;\n"), yacc);
        Assertions.assertNotNull (YaccParser.parse (file));

        yacc = exportYacc ("space_ignore.xcc");
        Assertions.assertTrue (yacc.contains ("%ignore ' '\n%capture ' '\n"), yacc);
    }

    @Test
    public void testEbnfOptional () throws Exception
    {
        String yacc = exportYacc ("ebnf_opt.xcc");
        Assertions.assertTrue (yacc.contains ("start\n\t:\tA cc_ebnf_1\n\t|\tD cc_ebnf_2\n\t;\n"), yacc);
        Assertions.assertTrue (yacc.contains (
            "cc_ebnf_1\n\t:\n\t\t{$$ = null;}\n\t|\tB\n\t\t{$$ = $1;}\n\t;\n"), yacc);
        Assertions.assertTrue (yacc.contains (
            "cc_ebnf_2\n\t:\n\t\t{$$ = null;}\n\t|\tB C\n"
            + "\t\t{org.yuanheng.cookcc.ASTNode ast = new org.yuanheng.cookcc.ASTNode (263, \"@2\", 7);"
            + " ast.add ($1); ast.add ($2); $$ = ast;}\n\t;\n"), yacc);
    }

    @Test
    public void testEbnfStar () throws Exception
    {
        String yacc = exportYacc ("ebnf_star.xcc");
        Assertions.assertTrue (yacc.contains ("start\n\t:\tA cc_ebnf_1\n\t|\tD cc_ebnf_2\n\t;\n"), yacc);
        Assertions.assertTrue (yacc.contains (
            "cc_ebnf_1\n\t:\n"
            + "\t\t{$$ = new org.yuanheng.cookcc.ASTListNode (262, \"@1\", 3);}\n"
            + "\t|\tcc_ebnf_1 B\n"
            + "\t\t{org.yuanheng.cookcc.ASTListNode ast = (org.yuanheng.cookcc.ASTListNode)$1;"
            + " ast.add ($2); $$ = ast;}\n\t;\n"), yacc);
        Assertions.assertTrue (yacc.contains (
            "cc_ebnf_2\n\t:\n"
            + "\t\t{$$ = new org.yuanheng.cookcc.ASTListNode (263, \"@2\", 6);}\n"
            + "\t|\tcc_ebnf_2 B C\n"
            + "\t\t{org.yuanheng.cookcc.ASTListNode ast = (org.yuanheng.cookcc.ASTListNode)$1;"
            + " ast.add ($2); ast.add ($3); $$ = ast;}\n\t;\n"), yacc);
    }

    @Test
    public void testEbnfPlus () throws Exception
    {
        String yacc = exportYacc ("ebnf_plus.xcc");
        Assertions.assertTrue (yacc.contains ("start\n\t:\tA cc_ebnf_1\n\t|\tD cc_ebnf_2\n\t;\n"), yacc);
        Assertions.assertTrue (yacc.contains (
            "cc_ebnf_1\n\t:\tB\n"
            + "\t\t{org.yuanheng.cookcc.ASTListNode ast = new org.yuanheng.cookcc.ASTListNode (262, \"@1\", 3);"
            + " ast.add ($1); $$ = ast;}\n"
            + "\t|\tcc_ebnf_1 B\n"
            + "\t\t{org.yuanheng.cookcc.ASTListNode ast = (org.yuanheng.cookcc.ASTListNode)$1;"
            + " ast.add ($2); $$ = ast;}\n\t;\n"), yacc);
        Assertions.assertTrue (yacc.contains (
            "cc_ebnf_2\n\t:\tB C\n"
            + "\t\t{org.yuanheng.cookcc.ASTListNode ast = new org.yuanheng.cookcc.ASTListNode (263, \"@2\", 6);"
            + " ast.add ($1); ast.add ($2); $$ = ast;}\n"
            + "\t|\tcc_ebnf_2 B C\n"
            + "\t\t{org.yuanheng.cookcc.ASTListNode ast = (org.yuanheng.cookcc.ASTListNode)$1;"
            + " ast.add ($2); ast.add ($3); $$ = ast;}\n\t;\n"), yacc);
    }

    @Test
    public void testEbnfOr () throws Exception
    {
        String yacc = exportYacc ("ebnf_or.xcc");
        Assertions.assertTrue (yacc.contains ("start\n\t:\tA cc_ebnf_1\n\t;\n"), yacc);
        Assertions.assertTrue (yacc.contains (
            "cc_ebnf_1\n\t:\tB C\n"
            + "\t\t{org.yuanheng.cookcc.ASTNode ast = new org.yuanheng.cookcc.ASTNode (261, \"@1\", 3);"
            + " ast.add ($1); ast.add ($2); $$ = ast;}\n"
            + "\t|\tC\n\t\t{$$ = $1;}\n\t;\n"), yacc);
    }

    /**
     * The helper rules keep their place, since the earlier rule is used in a
     * reduce/reduce conflict.
     */
    @Test
    public void testReduceConflict () throws Exception
    {
        String yacc = exportGrammar ("<grammar rule=\"s\"><rhs>'a'?</rhs><rhs>x</rhs></grammar><grammar rule=\"x\"><rhs>'a'</rhs></grammar>");
        Assertions.assertTrue (yacc.contains ("%%\ns\n\t:\tcc_ebnf_1\n\t;\n\ncc_ebnf_1\n\t:\n\t\t{$$ = null;}\n\t|\t'a'\n\t\t{$$ = $1;}\n\t;\n\n" +
                                              "s\n\t:\tx\n\t;\n\nx\n\t:\t'a'\n\t;\n"), yacc);
        // without the conflict, the rule stays in one part
        yacc = exportGrammar ("<grammar rule=\"s\"><rhs>'a'?</rhs><rhs>x</rhs></grammar><grammar rule=\"x\"><rhs>'b'</rhs></grammar>");
        Assertions.assertTrue (yacc.contains ("%%\ns\n\t:\tcc_ebnf_1\n\t|\tx\n\t;\n\nx\n\t:\t'b'\n\t;\n\ncc_ebnf_1\n"), yacc);
    }

    /**
     * The exported grammar uses the same rule in a conflict when it is read again.
     */
    @Test
    public void testReduceConflictRoundTrip () throws Exception
    {
        String[] grammars =
        {
            "<grammar rule=\"s\"><rhs>'a'?</rhs></grammar><grammar rule=\"s\"><rhs>x</rhs></grammar><grammar rule=\"x\"><rhs>'a'</rhs></grammar>",
            "<grammar rule=\"s\"><rhs>x</rhs></grammar><grammar rule=\"x\"><rhs>'a'</rhs></grammar><grammar rule=\"s\"><rhs>'a'+</rhs></grammar>",
            "<grammar rule=\"s\"><rhs>('a' | 'b')</rhs></grammar><grammar rule=\"s\"><rhs>x</rhs></grammar><grammar rule=\"x\"><rhs>'b'</rhs></grammar>",
        };
        for (String grammar : grammars)
        {
            File xcc = writeYacc ("conflict.xcc", "<cookcc><parser start=\"s\">" + grammar + "</parser></cookcc>");
            File file = writeYacc ("conflict.y", exportGrammar (grammar));
            Assertions.assertEquals (isHelperUsed (XmlParser.parse (xcc)), isHelperUsed (YaccParser.parse (file)), grammar);
        }
    }

    /**
     * Gets which rule the only conflict of a grammar uses.
     *
     * @param   doc
     *          the grammar.
     * @return  true for a helper rule, or false for x.
     */
    private static boolean isHelperUsed (Document doc) throws Exception
    {
        final List<String> warnings = new ArrayList<String> ();
        Main.setWarningHandler (new WarningHandler ()
        {
            @Override
            public void warn (String message, long lineNumber)
            {
                warnings.add (message);
            }
        });
        try
        {
            Assertions.assertEquals (1, Parser.getParser (doc, new OptionMap ()).getReduceConflict ());
        }
        finally
        {
            Main.setWarningHandler (null);
        }
        Assertions.assertEquals (1, warnings.size (), warnings.toString ());
        String used = warnings.get (0).split ("\n")[1].trim ();
        Assertions.assertTrue (used.startsWith ("used:"), used);
        return !used.contains (" x :");
    }

    private String exportGrammar (String grammar) throws Exception
    {
        File xcc = writeYacc ("grammar.xcc", "<cookcc><parser start=\"s\">" + grammar + "</parser></cookcc>");
        File outFile = new File (m_tempDir, "grammar.y");
        YaccCodeGen codeGen = new YaccCodeGen ();
        codeGen.getOptions ().addOption (OutputOption.OPTION_OUTPUT, outFile.getPath ());
        codeGen.generateOutput (XmlParser.parse (xcc));
        return new String (Files.readAllBytes (outFile.toPath ()), "UTF-8").replace ("\r\n", "\n");
    }

    @Test
    public void testEbnfNameCollision () throws Exception
    {
        String yacc = exportYacc ("ebnf_collision.xcc");
        Assertions.assertTrue (yacc.contains ("start\n\t:\tcc_ebnf_1 cc_ebnf_1__\n\t;\n"), yacc);
        Assertions.assertTrue (yacc.contains (
            "cc_ebnf_1__\n\t:\n\t\t{$$ = null;}\n\t|\tB\n\t\t{$$ = $1;}\n\t;\n"), yacc);
    }

    @Test
    public void testTokenGroups () throws Exception
    {
        String yacc = exportYacc ("tokens_groups.xcc");
        Assertions.assertTrue (yacc.startsWith (
            "%token NUM ID\n"
            + "%left '+' '-'\n"
            + "%nonassoc MID\n"
            + "%right POW\n"
            + "%nonassoc EQ\n"
            + "%start expr\n"
            + "%%\n"), yacc);
    }

    /**
     * Readable token names survive an export to XML and back to yacc.
     */
    @Test
    public void testTokenNames () throws Exception
    {
        String tokens = "%token NUM \"number\" ID STR \"a \\\"b\\\\c\\\" ]]> \u00e9\"\n"
            + "%left LE \"'<='\" '+' \"plus\"\n";
        File file = writeYacc ("names.y", tokens + "%%\nexpr : NUM | ID | STR | expr LE expr | expr '+' expr ;\n");

        File xccFile = new File (m_tempDir, "names.xcc");
        XmlCodeGen xmlCodeGen = new XmlCodeGen ();
        xmlCodeGen.getOptions ().addOption (OutputOption.OPTION_OUTPUT, xccFile.getPath ());
        xmlCodeGen.generateOutput (YaccParser.parse (file));

        File outFile = new File (m_tempDir, "names-out.y");
        YaccCodeGen yaccCodeGen = new YaccCodeGen ();
        yaccCodeGen.getOptions ().addOption (OutputOption.OPTION_OUTPUT, outFile.getPath ());
        yaccCodeGen.generateOutput (XmlParser.parse (xccFile));
        String yacc = new String (Files.readAllBytes (outFile.toPath ()), "UTF-8").replace ("\r\n", "\n");
        Assertions.assertTrue (yacc.startsWith (tokens), yacc);
    }

    @Test
    public void testTypes () throws Exception
    {
        String yacc = exportYacc ("types.xcc");
        Assertions.assertTrue (yacc.startsWith (
            "%token NUM ID COUNT\n"
            + "%type <Integer> NUM expr\n"
            + "%type <String> ID\n"
            + "/* type format \"((Integer){0}).intValue ()\": COUNT */\n"
            + "%start expr\n"
            + "%%\n"), yacc);
    }

    @Test
    public void testIgnoreAndCaptureExport () throws Exception
    {
        String yacc = exportYacc ("ignore_capture.xcc");
        Assertions.assertTrue (yacc.startsWith (
            "%token SPACE COMMENT NUM\n"
            + "%type <Integer> NUM expr\n"
            + "%ignore COMMENT SPACE\n"
            + "%capture COMMENT\n"
            + "%start expr\n"
            + "%%\n"), yacc);
    }

    @Test
    public void testYaccParserReadsIgnoreAndCapture () throws Exception
    {
        File exported = exportYaccFile ("ignore_capture.xcc");
        Document doc = YaccParser.parse (exported);
        IgnoreDoc ignore = doc.getParser ().getIgnore ();
        Assertions.assertNotNull (ignore);
        Assertions.assertArrayEquals (new String[]{ "COMMENT", "SPACE" }, ignore.getList ());
        Assertions.assertArrayEquals (new String[]{ "COMMENT" }, ignore.getCapture ());

        File ignoreOnly = writeYacc ("ignore_only.y",
            "%token SPACE NUM\n"
            + "%ignore SPACE\n"
            + "%%\n"
            + "expr : NUM ;\n"
            + "%%\n");
        Document doc2 = YaccParser.parse (ignoreOnly);
        IgnoreDoc ignore2 = doc2.getParser ().getIgnore ();
        Assertions.assertNotNull (ignore2);
        Assertions.assertArrayEquals (new String[]{ "SPACE" }, ignore2.getList ());
        Assertions.assertNull (ignore2.getCapture ());
    }

    @Test
    public void testYaccParserCaptureWithoutIgnoreErrors () throws Exception
    {
        final File file = writeYacc ("capture_no_ignore.y",
            "%token COMMENT NUM\n"
            + "%capture COMMENT\n"
            + "%%\n"
            + "expr : NUM ;\n"
            + "%%\n");
        ParserException ex = Assertions.assertThrows (ParserException.class, new Executable ()
        {
            @Override
            public void execute () throws Throwable
            {
                YaccParser.parse (file);
            }
        });
        Assertions.assertTrue (ex.toString ().contains ("%capture needs an %ignore list"), ex.toString ());
    }

    @Test
    public void testYaccParserMultipleIgnoreErrors () throws Exception
    {
        final File file = writeYacc ("multi_ignore.y",
            "%token SPACE COMMENT NUM\n"
            + "%ignore SPACE\n"
            + "%ignore COMMENT\n"
            + "%%\n"
            + "expr : NUM ;\n"
            + "%%\n");
        ParserException ex = Assertions.assertThrows (ParserException.class, new Executable ()
        {
            @Override
            public void execute () throws Throwable
            {
                YaccParser.parse (file);
            }
        });
        Assertions.assertTrue (ex.toString ().contains ("multiple %ignore lines"), ex.toString ());
    }

    @Test
    public void testYaccParserMultipleCaptureErrors () throws Exception
    {
        final File file = writeYacc ("multi_capture.y",
            "%token SPACE COMMENT NUM\n"
            + "%ignore SPACE COMMENT\n"
            + "%capture SPACE\n"
            + "%capture COMMENT\n"
            + "%%\n"
            + "expr : NUM ;\n"
            + "%%\n");
        ParserException ex = Assertions.assertThrows (ParserException.class, new Executable ()
        {
            @Override
            public void execute () throws Throwable
            {
                YaccParser.parse (file);
            }
        });
        Assertions.assertTrue (ex.toString ().contains ("multiple %capture lines"), ex.toString ());
    }
}
