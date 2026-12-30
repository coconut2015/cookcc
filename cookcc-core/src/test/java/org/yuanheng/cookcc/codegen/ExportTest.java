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

import java.io.BufferedOutputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.PrintStream;
import java.nio.file.Files;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import org.yuanheng.cookcc.GeneratedCode;
import org.yuanheng.cookcc.Main;
import org.yuanheng.cookcc.exception.FatalErrorException;

/**
 * Tests that the exported grammars have everything that the original has, and
 * how they are written.
 *
 * @author  Heng Yuan
 */
public class ExportTest
{
    private final static String HEAD = "<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n";

    @TempDir
    public File m_folder;

    private File write (String name, String text) throws Exception
    {
        File file = new File (m_folder, name);
        Files.write (file.toPath (), text.getBytes ("UTF-8"));
        return file;
    }

    private static String read (File file) throws Exception
    {
        return new String (Files.readAllBytes (file.toPath ()), "UTF-8").replace ("\r\n", "\n");
    }

    private String export (String lang, File file, String name) throws Exception
    {
        File output = new File (m_folder, name);
        Main.run (new String[]{ "-quiet", "-lang", lang, "-o", output.getPath (), file.getPath () });
        return read (output);
    }

    /**
     * Gets the tables of a grammar, without what differs between two files
     * with the same grammar.  Some of the grammars need Unicode.
     */
    private String getTables (File file) throws Exception
    {
        File output = new File (m_folder, "tables.xtx");
        Main.run (new String[]{ "-quiet", "-unicode", "-lang", "xtx", "-o", output.getPath (), file.getPath () });
        return read (output).replaceAll (" (line|source|actionLine)=\"[^\"]*\"", "");
    }

    /**
     * Each grammar gives the same tables and actions after it was exported.
     */
    @Test
    public void testSameTables () throws Exception
    {
        int count = 0;
        for (File file : GeneratedCode.grammar ("calc.xcc").getParentFile ().listFiles ())
        {
            if (!file.getName ().endsWith (".xcc"))
            {
                continue;
            }
            export ("xcc", file, "copy.xcc");
            Assertions.assertEquals (getTables (file), getTables (new File (m_folder, "copy.xcc")), file.getName ());
            ++count;
        }
        Assertions.assertTrue (count > 10);
    }

    /**
     * An XML parser reads a carriage return that is not escaped as a new line.
     */
    @Test
    public void testCarriageReturn () throws Exception
    {
        File file = write ("cr.xcc", HEAD + "<cookcc><lexer><shortcut name=\"end\">&#13;\\n</shortcut>\n" +
            "<rule><pattern>\"&#13;\"a</pattern><pattern>\"&lt;&#13;&#13;\"b</pattern><pattern>{end}</pattern>\n" +
            "<action>return yyText ().charAt (0);</action></rule></lexer>\n" +
            "</cookcc>\n");
        String text = export ("xcc", file, "copy.xcc");
        Assertions.assertEquals (4, text.split ("&#13;", -1).length - 1, text);
        Assertions.assertFalse (text.contains ("\r"), text);
        String tables = getTables (file);
        Assertions.assertEquals (tables, getTables (new File (m_folder, "copy.xcc")));
    }

    /**
     * XML cannot have form feeds and vertical tabs, which are often in yacc files.
     */
    @Test
    public void testFormFeed () throws Exception
    {
        File file = write ("feed.y", "%{\nint a;\n\f\n%}\n%token A\n\f\n%%\ns : A { a ();\u000bb (); // c\fd\n } ;\n%%\nint b;\n\f\nint c;\n");
        String text = export ("xcc", file, "copy.xcc");
        Assertions.assertTrue (text.contains ("a (); b (); // c d\n"), text);
        Assertions.assertTrue (text.contains ("int b;\n \nint c;"), text);
        // it can be read
        Assertions.assertEquals (text, export ("xcc", new File (m_folder, "copy.xcc"), "copy2.xcc"));
    }

    /**
     * A control character in quotes is a token.  It has to be an escape,
     * wherever it is.
     */
    @Test
    public void testControlTokens () throws Exception
    {
        String rule = "\n%%\ns : 'a' 'b' ;\n";
        String[] grammars = { "%token '#'" + rule,
                              "%left '#'" + rule,
                              "%type <Object> '#'\n%%\ns : 'a' '\\x@' ;\n",
                              "%ignore '#'" + rule,
                              "%ignore '\\x@'\n%capture '#'" + rule,
                              "%left '\\x@'\n%%\ns : 'a' 'b' %prec '#' ;\n",
                              "%%\ns : 'a' '#' ;\n" };
        for (String ch : new String[]{ "\f", "\u000b", "\u0007", "\r" })
        {
            String code = String.format ("%02x", (int)ch.charAt (0));
            for (String grammar : grammars)
            {
                if ("\r".equals (ch) && grammar.startsWith ("%%"))
                {
                    // a rule can only have a carriage return as an escape
                    continue;
                }
                String text = grammar.replace ("@", code);
                File file = write ("token.y", text.replace ("#", ch));
                FatalErrorException ex = Assertions.assertThrows (FatalErrorException.class, () -> export ("xcc", file, "none.xcc"), text);
                Assertions.assertTrue (ex.getMessage ().endsWith ("Write it as '\\x" + code + "' in the grammar."), ex.getMessage ());
                Assertions.assertFalse (new File (m_folder, "none.xcc").exists ());

                File escaped = write ("escaped.y", text.replace ("#", "\\x" + code));
                export ("xcc", escaped, "escaped.xcc");
                Assertions.assertEquals (getTables (escaped), getTables (new File (m_folder, "escaped.xcc")), text);
            }
        }
    }

    /**
     * Form feeds and vertical tabs that are spaces.
     */
    @Test
    public void testFormFeedInDeclarations () throws Exception
    {
        File file = write ("spaces.y", "%token <String\fx> A\n%type <Object\u000b> s\n%%\ns : 'a'\f'b'\u000b'c' A ;\n");
        String text = export ("xcc", file, "spaces.xcc");
        Assertions.assertTrue (text.contains ("(String x)"), text);
        Assertions.assertTrue (text.contains ("<rhs>'a' 'b' 'c' A</rhs>"), text);
        Assertions.assertEquals (text, export ("xcc", new File (m_folder, "spaces.xcc"), "copy.xcc"));
    }

    /**
     * An error is better than a file that CookCC cannot read.
     */
    @Test
    public void testInvalidCharacters () throws Exception
    {
        File file = write ("control.y", "%token A\n%%\ns : A { a ();\u0001 } ;\n");
        FatalErrorException ex = Assertions.assertThrows (FatalErrorException.class, () -> export ("xcc", file, "none.xcc"));
        Assertions.assertEquals ("XML cannot have the character U+0001, which is after: <action> a ();", ex.getMessage ());
        Assertions.assertFalse (new File (m_folder, "none.xcc").exists ());
        // yacc output can have it
        Assertions.assertTrue (export ("yacc", file, "copy.y").contains ("a ();\u0001 "));
    }

    @Test
    public void testAttributes () throws Exception
    {
        File file = write ("all.xcc", HEAD + "<cookcc main=\"false\" unicode=\"true\">\n" +
            "<tokens>A B SPACE COMMENT</tokens><tokens type=\"left\" id=\"plus\">'+'</tokens>\n" +
            "<lexer table=\"full\" bol=\"true\" linemode=\"true\" position=\"true\" warnbackup=\"true\" yywrap=\"true\">" +
            "<rule><pattern>a</pattern><action>return A;</action></rule></lexer>\n" +
            "<parser start=\"s\" table=\"compressed\" defaultreduce=\"true\" recovery=\"false\" parseerror=\"false\">" +
            "<ignore list=\"SPACE COMMENT\" capture=\"COMMENT\"/>" +
            "<grammar rule=\"s\"><rhs precedence=\"'+'\">A</rhs></grammar></parser></cookcc>\n");
        String text = export ("xcc", file, "copy.xcc");
        for (String part : new String[]{ "<cookcc main=\"false\" unicode=\"true\">",
                                         "<tokens type=\"left\" id=\"plus\">",
                                         "<lexer table=\"full\" bol=\"true\" linemode=\"true\" position=\"true\" warnbackup=\"true\" yywrap=\"true\">",
                                         "<parser start=\"s\" table=\"compressed\" defaultreduce=\"true\" parseerror=\"false\" recovery=\"false\">",
                                         "<ignore list=\"COMMENT SPACE\" capture=\"COMMENT\"/>",
                                         "<rhs precedence=\"'+'\">A</rhs>" })
        {
            Assertions.assertTrue (text.contains (part), part + "\n" + text);
        }
        Assertions.assertEquals (getTables (file), getTables (new File (m_folder, "copy.xcc")));
        // the second export is the same as the first one
        Assertions.assertEquals (text, export ("xcc", new File (m_folder, "copy.xcc"), "copy2.xcc"));
    }

    /**
     * The order of the rules decides reduce/reduce conflicts, so a rule that is
     * continued after another one stays in two parts.
     */
    @Test
    public void testRuleOrder () throws Exception
    {
        File file = write ("order.xcc", HEAD + "<cookcc><parser><grammar rule=\"s\"><rhs>x</rhs></grammar>" +
            "<grammar rule=\"x\"><rhs>'a'</rhs></grammar><grammar rule=\"s\"><rhs>'a'</rhs></grammar>" +
            "<grammar rule=\"s\"><rhs>'b'</rhs></grammar></parser></cookcc>\n");
        String text = export ("xcc", file, "copy.xcc");
        Assertions.assertTrue (text.replaceAll ("\\s*\n\\s*", "").contains ("<grammar rule=\"s\"><rhs>x</rhs></grammar><grammar rule=\"x\"><rhs>'a'</rhs></grammar>" +
                               "<grammar rule=\"s\"><rhs>'a'</rhs><rhs>'b'</rhs></grammar>"), text);
        Assertions.assertEquals (getTables (file), getTables (new File (m_folder, "copy.xcc")));
    }

    /**
     * What is not set in the grammar is not in the output either.
     */
    @Test
    public void testNoAttributes () throws Exception
    {
        File file = write ("none.xcc", HEAD + "<cookcc><tokens>A</tokens><lexer><rule><pattern>a</pattern><action>return A;</action></rule></lexer>" +
            "<parser><grammar rule=\"s\"><rhs>A</rhs></grammar></parser></cookcc>\n");
        String text = export ("xcc", file, "copy.xcc");
        Assertions.assertTrue (text.contains ("\n<cookcc>\n"), text);
        Assertions.assertTrue (text.contains ("\t<lexer>\n"), text);
        Assertions.assertTrue (text.contains ("\t<parser>\n"), text);
        Assertions.assertTrue (text.contains ("<rhs>A</rhs>"), text);
        Assertions.assertFalse (text.contains ("<ignore"), text);
    }

    /**
     * A comment at the end of an action must not hide the } after it.
     */
    @Test
    public void testYaccComment () throws Exception
    {
        File file = write ("comment.xcc", HEAD + "<cookcc><tokens>A B</tokens><parser><grammar rule=\"s\">" +
            "<rhs>A</rhs><action>$$ = $1; // first</action><rhs>B</rhs><action>$$ = null;</action></grammar></parser></cookcc>\n");
        String text = export ("yacc", file, "comment.y");
        Assertions.assertTrue (text.contains ("{$$ = $1; // first\n}"), text);
        Assertions.assertTrue (text.contains ("{$$ = null;}"), text);
        String copy = export ("xcc", new File (m_folder, "comment.y"), "comment2.xcc");
        Assertions.assertTrue (copy.contains ("<rhs>B</rhs>"), copy);
    }

    /**
     * Without -o, the output is in UTF-8 and the console stays open.
     */
    @Test
    public void testConsole () throws Exception
    {
        File file = write ("console.xcc", HEAD + "<cookcc><tokens>A</tokens><lexer><rule><pattern>a</pattern><action>return A; /* \u20ac */</action></rule></lexer>" +
            "<parser><grammar rule=\"s\"><rhs>A</rhs><action>/* \u20ac */</action></grammar></parser></cookcc>\n");
        PrintStream old = System.out;
        for (String lang : new String[]{ "plain", "xcc", "xtx", "yacc" })
        {
            ByteArrayOutputStream bytes = new ByteArrayOutputStream ();
            PrintStream out = new PrintStream (new BufferedOutputStream (bytes));
            System.setOut (out);
            try
            {
                Main.run (new String[]{ "-quiet", "-lang", lang, file.getPath () });
                System.out.print ("more");
                System.out.flush ();
            }
            finally
            {
                System.setOut (old);
            }
            Assertions.assertFalse (out.checkError (), lang);
            String text = new String (bytes.toByteArray (), "UTF-8").replace ("\r\n", "\n");
            Assertions.assertEquals (export (lang, file, "console.out") + "more", text, lang);
            if ("xcc".equals (lang) || "yacc".equals (lang))
            {
                Assertions.assertTrue (text.contains ("/* \u20ac */"), lang);
            }
        }
    }

    private static void checkError (String message, String... args)
    {
        FatalErrorException ex = Assertions.assertThrows (FatalErrorException.class, () -> Main.run (args));
        Assertions.assertEquals (message, ex.getMessage ());
    }

    @Test
    public void testArguments () throws Exception
    {
        File file = GeneratedCode.grammar ("calc.xcc");
        String output = new File (m_folder, "calc.out").getPath ();
        checkError ("-lang plain must come before the options of the output language.", "-public", "-lang", "plain", file.getPath ());
        checkError ("unexpected argument after the input file: -quiet.  Options must come before the file.", "-lang", "plain", "-o", output, file.getPath (), "-quiet");
        checkError ("unexpected argument after the input file: other.xcc.  Options must come before the file.", "-lang", "plain", "-o", output, file.getPath (), "other.xcc");
        Assertions.assertFalse (new File (output).exists ());
        // options that are not for a language can be anywhere before the file
        Main.run (new String[]{ "-quiet", "-lang", "plain", "-o", output, "-unicode", file.getPath () });
        Assertions.assertTrue (new File (output).exists ());
        // the same language again
        Main.run (new String[]{ "-d", m_folder.getPath (), "-lang", "java", "-class", "Calc1", "-quiet", file.getPath () });
        Assertions.assertTrue (new File (m_folder, "Calc1.java").exists ());
    }
}
