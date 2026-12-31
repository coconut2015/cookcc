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
package org.yuanheng.cookcc.codegen.xtx;

import java.io.*;
import java.net.URL;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.w3c.dom.Element;
import org.xml.sax.ErrorHandler;
import org.xml.sax.InputSource;
import org.xml.sax.SAXException;
import org.xml.sax.SAXParseException;

import org.yuanheng.cookcc.GeneratedCode;
import org.yuanheng.cookcc.Main;
import org.yuanheng.cookcc.doc.PatternDoc;
import org.yuanheng.cookcc.doc.RuleDoc;
import org.yuanheng.cookcc.exception.FatalErrorException;
import org.yuanheng.cookcc.parser.Token;

/**
 * Tests <code>-lang xtx</code>: the output is valid for xtx.dtd, ids reach
 * it, errors carry where they were found, and the reader checks what it
 * reads.  The tests in tests/xtx compare whole files, and the
 * <code>cookcc.viaxtx</code> test runs check that XTX holds everything the
 * Java code generator needs.
 *
 * @author  Heng Yuan
 */
public class XtxTest
{
    @TempDir
    File m_folder;

    private File writeFile (String name, String content) throws IOException
    {
        File file = new File (m_folder, name);
        Writer writer = new OutputStreamWriter (new FileOutputStream (file), "UTF-8");
        try
        {
            writer.write (content);
        }
        finally
        {
            writer.close ();
        }
        return file;
    }

    private static String readFile (File file) throws IOException
    {
        Reader reader = new InputStreamReader (new FileInputStream (file), "UTF-8");
        try
        {
            StringBuilder b = new StringBuilder ();
            char[] buffer = new char[4096];
            int n;
            while ((n = reader.read (buffer)) > 0)
            {
                b.append (buffer, 0, n);
            }
            return b.toString ();
        }
        finally
        {
            reader.close ();
        }
    }

    /**
     * Runs CookCC with -lang xtx and gives the output.  An error gives the
     * output too: CookCC writes it before it stops.
     */
    private String xtx (File grammar, String... options) throws Exception
    {
        File out = new File (m_folder, grammar.getName () + ".xtx");
        List<String> args = new ArrayList<String> ();
        args.add ("-lang");
        args.add ("xtx");
        args.add ("-o");
        args.add (out.getPath ());
        args.addAll (Arrays.asList (options));
        args.add (grammar.getPath ());
        try
        {
            Main.run (args.toArray (new String[args.size ()]));
        }
        catch (FatalErrorException ex)
        {
            Assertions.assertTrue (ex.isReported (), ex.getMessage ());
        }
        return readFile (out);
    }

    private String lexerGrammar (String pattern)
    {
        return "<?xml version=\"1.0\"?>\n<cookcc><lexer>\n<rule id=\"r\"><pattern>" + pattern +
            "</pattern></rule>\n</lexer></cookcc>\n";
    }

    private Element firstMessage (String xtx, String tag) throws Exception
    {
        Element messages = XtxReader.child (XtxReader.parse (xtx), "messages");
        List<Element> list = XtxReader.children (messages, tag);
        Assertions.assertFalse (list.isEmpty (), xtx);
        return list.get (0);
    }

    /**
     * Validates XTX against xtx.dtd, which is read from the class path.
     */
    private static void validate (String xtx, String name) throws Exception
    {
        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance ();
        factory.setValidating (true);
        DocumentBuilder builder = factory.newDocumentBuilder ();
        builder.setEntityResolver ((publicId, systemId) ->
        {
            Assertions.assertEquals (XtxWriter.SYSTEM_ID, systemId);
            return new InputSource (XtxTest.class.getResourceAsStream ("/xtx.dtd"));
        });
        builder.setErrorHandler (new ErrorHandler ()
        {
            @Override
            public void warning (SAXParseException ex)
            {
            }

            @Override
            public void error (SAXParseException ex) throws SAXException
            {
                throw new SAXException (name + ":" + ex.getLineNumber () + ": " + ex.getMessage ());
            }

            @Override
            public void fatalError (SAXParseException ex) throws SAXException
            {
                error (ex);
            }
        });
        builder.parse (new InputSource (new StringReader (xtx)));
    }

    /**
     * The XTX of every test grammar, with each kind of table, is valid for
     * xtx.dtd.
     */
    @Test
    public void testValidForDtd () throws Exception
    {
        URL url = GeneratedCode.class.getResource ("grammars");
        File[] files = new File (url.toURI ()).listFiles ((dir, name) -> name.endsWith (".xcc"));
        Assertions.assertTrue (files.length > 10);
        Arrays.sort (files);
        String[][] tables = { { "-lexertable", "full" }, { "-lexertable", "ecs", "-parsertable", "compressed" },
                              { "-lexertable", "compressed", "-unicode" } };
        for (File file : files)
        {
            for (String[] table : tables)
            {
                String[] options = Arrays.copyOf (table, table.length + 1);
                options[table.length] = "-doctype";
                validate (xtx (file, options), file.getName () + " " + Arrays.toString (table));
            }
        }
    }

    /**
     * An error, and an input error, also give valid XTX.
     */
    @Test
    public void testErrorsValidForDtd () throws Exception
    {
        validate (xtx (writeFile ("bad.xcc", lexerGrammar ("a(")), "-doctype"), "bad.xcc");
        validate (xtx (writeFile ("broken.xcc", "<cookcc><lexer></cookcc>"), "-doctype"), "broken.xcc");
    }

    /**
     * Without -doctype there is no DOCTYPE line.
     */
    @Test
    public void testNoDoctype () throws Exception
    {
        File file = writeFile ("a.xcc", lexerGrammar ("a"));
        Assertions.assertFalse (xtx (file).contains ("<!DOCTYPE"));
        Assertions.assertTrue (xtx (file, "-doctype").contains ("<!DOCTYPE xtx PUBLIC \"" + XtxWriter.PUBLIC_ID + "\" \""
                                                              + XtxWriter.SYSTEM_ID + "\">"));
    }

    /**
     * The number of classes is the length of a row of the table, which has a
     * column for each byte or <code>char</code> and one for the end of the
     * input.  In ecs tables, symbols share columns.
     */
    @Test
    public void testClassCount () throws Exception
    {
        File file = writeFile ("a.xcc", lexerGrammar ("a"));
        checkClassCount (257, file, "-lexertable", "full");
        checkClassCount (65537, file, "-lexertable", "full", "-unicode");
        // a, the end of the input, and everything else
        checkClassCount (3, file, "-lexertable", "ecs");
        // and the two halves of surrogate pairs
        checkClassCount (5, file, "-lexertable", "ecs", "-unicode");
    }

    private void checkClassCount (int count, File file, String... options) throws Exception
    {
        String name = Arrays.toString (options);
        Element lexer = XtxReader.child (XtxReader.parse (xtx (file, options)), "lexer");
        Assertions.assertEquals (String.valueOf (count), XtxReader.child (lexer, "stats").getAttribute ("classes"), name);
        for (Element array : XtxReader.children (lexer, "array"))
        {
            if ("next".equals (array.getAttribute ("name")))
            {
                Assertions.assertEquals (String.valueOf (count), array.getAttribute ("columns"), name);
                return;
            }
        }
        Assertions.fail (name);
    }

    /**
     * A pattern error gives the pattern's id and where in the pattern the
     * error was found, counted in chars from 0.
     */
    @Test
    public void testPatternErrorOffset () throws Exception
    {
        // at the start, at the end, after an entity, at the [ of a character class
        String[][] cases = { { ")a", "0" }, { "ab(", "3" }, { "&lt;&amp;(", "3" }, { "x[a", "1" },
                             { "ab\\", "2" } };
        for (String[] c : cases)
        {
            String xtx = xtx (writeFile ("offset.xcc", lexerGrammar (c[0])));
            Element error = firstMessage (xtx, "error");
            Assertions.assertEquals ("lexer", error.getAttribute ("section"), c[0]);
            Assertions.assertEquals ("pattern", error.getAttribute ("type"), c[0]);
            Assertions.assertEquals ("r", error.getAttribute ("id"), c[0]);
            Assertions.assertEquals (c[1], error.getAttribute ("offset"), c[0]);
            Assertions.assertEquals ("3", error.getAttribute ("line"), c[0]);
            Assertions.assertNull (XtxReader.child (XtxReader.parse (xtx), "lexer"), "nothing else on an error");
        }
    }

    /**
     * An error found after the pattern was read, such as about a named
     * group, is about the whole pattern: it has no offset.
     */
    @Test
    public void testWholePatternErrorHasNoOffset () throws Exception
    {
        String xtx = xtx (writeFile ("group.xcc", lexerGrammar ("(?&lt;a&gt;[a-z]+)(?&lt;b&gt;[a-z0-9]+)")));
        Element error = firstMessage (xtx, "error");
        Assertions.assertEquals ("r", error.getAttribute ("id"));
        Assertions.assertFalse (error.hasAttribute ("offset"), xtx);
    }

    /**
     * An error about a shortcut is where the pattern names the shortcut.
     */
    @Test
    public void testShortcutErrorOffset () throws Exception
    {
        // each shortcut uses the one before it twice, which is too many in the end
        StringBuilder shortcuts = new StringBuilder ("<lexer><shortcut name=\"a0\">x</shortcut>");
        for (int i = 1; i <= 20; ++i)
        {
            shortcuts.append ("<shortcut name=\"a").append (i).append ("\">{a").append (i - 1).append ("}{a").append (i - 1).append ("}</shortcut>");
        }
        String xtx = xtx (writeFile ("shortcuts.xcc", lexerGrammar ("z{a20}").replace ("<lexer>", shortcuts)));
        Assertions.assertTrue (xtx.contains (" refers to itself, or is used too many times"), xtx);
        Assertions.assertEquals ("1", firstMessage (xtx, "error").getAttribute ("offset"), xtx);

        // a shortcut that refers to itself after another one
        xtx = xtx (writeFile ("shortcut.xcc", lexerGrammar ("z{b}").replace ("<lexer>",
            "<lexer><shortcut name=\"a\">x</shortcut><shortcut name=\"b\">{a}{b}</shortcut>")));
        Assertions.assertTrue (xtx.contains ("Shortcut b refers to itself."), xtx);
        Assertions.assertEquals ("1", firstMessage (xtx, "error").getAttribute ("offset"), xtx);

        // the limit is 10000, also without shortcuts in shortcuts
        StringBuilder pattern = new StringBuilder ();
        for (int i = 0; i <= 10000; ++i)
        {
            pattern.append ("{a}");
        }
        xtx = xtx (writeFile ("many.xcc", lexerGrammar (pattern.toString ()).replace ("<lexer>", "<lexer><shortcut name=\"a\">x</shortcut>")));
        Assertions.assertTrue (xtx.contains ("Shortcut a refers to itself, or is used too many times"), xtx);
        Assertions.assertEquals ("30000", firstMessage (xtx, "error").getAttribute ("offset"), xtx);
    }

    /**
     * The text of a shortcut does not count in the position of an error after
     * it, also when one token has text of both.
     */
    @Test
    public void testErrorOffsetAfterShortcut () throws Exception
    {
        String shortcuts = "<lexer>" +
            "<shortcut name=\"a\">x</shortcut>" +
            "<shortcut name=\"long\">[a-z]+(foo|bar)*</shortcut>" +
            "<shortcut name=\"n\">{a}{long}{a}</shortcut>" +
            "<shortcut name=\"quote\">'</shortcut>" +
            "<shortcut name=\"set\">[a</shortcut>" +
            "<shortcut name=\"bad\">x{2,1}</shortcut>" +
            "<shortcut name=\"nbad\">{a}{bad}</shortcut>";
        String[][] cases =
        {
            { "{a}{2,1}", "3" },
            { "{a}{a}{2,1}", "6" },
            { "z{a}b{2,1}", "5" },
            { "{long}{2,1}", "6" },
            { "{n}{n}{2,1}", "6" },
            { "{a}{a}y[b", "7" },
            { "{a}(", "4" },
            { "{a}{nosuch}", "3" },
            // in the text of a shortcut
            { "{a}z{bad}", "4" },
            { "{n}{nbad}{a}", "3" },
            // the quote that starts in the shortcut ends in the pattern
            { "{quote}ab')c{2,1}", "12" },
            { "{quote}ab", "9" },
            // the character class starts in the shortcut
            { "{a}{set}b])c{2,1}", "12" },
            { "{a}{set}b", "3" },
        };
        for (String[] c : cases)
        {
            String xtx = xtx (writeFile ("after.xcc", lexerGrammar (c[0]).replace ("<lexer>", shortcuts)));
            Assertions.assertEquals (c[1], firstMessage (xtx, "error").getAttribute ("offset"), c[0]);
        }
    }

    private String parserGrammar (String rhs)
    {
        return "<?xml version=\"1.0\"?>\n<cookcc><tokens>A</tokens>\n<parser>\n<grammar rule=\"s\">\n" + rhs +
            "\n</grammar></parser></cookcc>\n";
    }

    /**
     * A non-terminal without a production is shown at the first right-hand
     * side that uses it, also when it is used inside A*, A+, A? or a group.
     */
    @Test
    public void testMissingProductionHasRhs () throws Exception
    {
        String[] cases = { "<rhs id=\"first\">A t</rhs>\n<rhs id=\"second\">t A</rhs>",
                           "<rhs id=\"first\">A t*</rhs>",
                           "<rhs id=\"first\">A t+</rhs>",
                           "<rhs id=\"first\">A t?</rhs>",
                           "<rhs id=\"first\">A (A t)*</rhs>",
                           "<rhs id=\"first\">A (A | t)</rhs>" };
        for (String c : cases)
        {
            String xtx = xtx (writeFile ("missing.xcc", parserGrammar (c)));
            Element error = firstMessage (xtx, "error");
            Assertions.assertEquals ("parser", error.getAttribute ("section"), c);
            Assertions.assertEquals ("rhs", error.getAttribute ("type"), c);
            Assertions.assertEquals ("first", error.getAttribute ("id"), c);
            Assertions.assertEquals ("5", error.getAttribute ("line"), c);
            Assertions.assertTrue (error.getTextContent ().contains ("Missing production for non-terminal t"), xtx);
        }

        // without an id, the line still says where
        String xtx = xtx (writeFile ("missing.xcc", parserGrammar ("<rhs>A\nt</rhs>")));
        Element error = firstMessage (xtx, "error");
        Assertions.assertFalse (error.hasAttribute ("id"), xtx);
        Assertions.assertEquals ("5", error.getAttribute ("line"), xtx);
    }

    /**
     * A grammar whose non-terminals all have productions has no error.
     */
    @Test
    public void testNoMissingProduction () throws Exception
    {
        String xtx = xtx (writeFile ("complete.xcc", parserGrammar ("<rhs>A t*</rhs>\n</grammar><grammar rule=\"t\"><rhs>A</rhs>")));
        Assertions.assertTrue (XtxReader.children (XtxReader.child (XtxReader.parse (xtx), "messages"), "error").isEmpty (), xtx);
    }

    /**
     * The id of a rule is the id of its patterns that have none; a pattern's
     * own id wins.
     */
    @Test
    public void testIdInheritance () throws Exception
    {
        RuleDoc rule = new RuleDoc (null);
        PatternDoc a = new PatternDoc (false);
        PatternDoc b = new PatternDoc (false);
        b.setCallerId ("b");
        rule.setCallerId ("old");
        rule.addPattern (a);
        rule.addPattern (b);
        Assertions.assertEquals ("old", a.getCallerId ());
        Assertions.assertEquals ("b", b.getCallerId ());
        // a later id of the rule replaces the one the pattern got from it
        rule.setCallerId ("r");
        Assertions.assertEquals ("r", a.getCallerId ());
        Assertions.assertEquals ("b", b.getCallerId ());
    }

    /**
     * Warnings go into the XTX, not to stderr, and -quiet leaves them out.
     */
    @Test
    public void testWarnings () throws Exception
    {
        File file = writeFile ("w.xcc", "<?xml version=\"1.0\"?>\n<cookcc><lexer>\n" +
                               "<rule id=\"a\"><pattern>a</pattern><action>x</action></rule>\n" +
                               "<rule id=\"never\"><pattern>a</pattern><action>y</action></rule>\n" +
                               "</lexer></cookcc>\n");
        PrintStream err = System.err;
        ByteArrayOutputStream bytes = new ByteArrayOutputStream ();
        String xtx;
        try
        {
            System.setErr (new PrintStream (bytes, true, "UTF-8"));
            xtx = xtx (file);
        }
        finally
        {
            System.setErr (err);
        }
        Assertions.assertEquals ("", bytes.toString ("UTF-8"));
        Element messages = XtxReader.child (XtxReader.parse (xtx), "messages");
        boolean found = false;
        for (Element warning : XtxReader.children (messages, "warning"))
        {
            if ("unreachable".equals (warning.getAttribute ("type")))
            {
                Assertions.assertEquals ("lexer", warning.getAttribute ("section"));
                Assertions.assertEquals ("never", warning.getAttribute ("id"));
                Assertions.assertEquals ("4", warning.getAttribute ("line"));
                found = true;
            }
        }
        Assertions.assertTrue (found, xtx);
        Assertions.assertTrue (XtxReader.children (XtxReader.child (XtxReader.parse (xtx (file, "-quiet")), "messages"),
                                                   "warning").isEmpty ());
    }

    /**
     * Without -lang xtx, warnings still go to stderr.
     */
    @Test
    public void testWarningsOnStderrForJava () throws Exception
    {
        File file = writeFile ("w.xcc", "<?xml version=\"1.0\"?>\n<cookcc><lexer>\n" +
                               "<rule><pattern>a</pattern><action>x</action></rule>\n" +
                               "<rule><pattern>a</pattern><action>y</action></rule>\n" +
                               "</lexer></cookcc>\n");
        PrintStream err = System.err;
        ByteArrayOutputStream bytes = new ByteArrayOutputStream ();
        try
        {
            System.setErr (new PrintStream (bytes, true, "UTF-8"));
            Main.run (new String[]{ "-d", m_folder.getPath (), "-class", "Lexer", file.getPath () });
        }
        finally
        {
            System.setErr (err);
        }
        Assertions.assertTrue (bytes.toString ("UTF-8").contains ("warning: Following patterns can never be matched:"));
    }

    /**
     * A rule needs no action, also just before &lt;&lt;EOF&gt;&gt;.
     */
    @Test
    public void testRuleWithoutAction () throws Exception
    {
        File file = writeFile ("noaction.xcc", "<?xml version=\"1.0\"?>\n<cookcc><lexer>\n" +
                               "<rule><pattern>a</pattern></rule>\n" +
                               "<rule><pattern><![CDATA[<<EOF>>]]></pattern></rule>\n" +
                               "</lexer></cookcc>\n");
        Main.run (new String[]{ "-d", m_folder.getPath (), "-class", "NoAction", file.getPath () });
        Assertions.assertTrue (new File (m_folder, "NoAction.java").isFile ());
        Assertions.assertTrue (XtxReader.children (XtxReader.child (XtxReader.parse (xtx (file)), "messages"),
                                                   "error").isEmpty ());
    }

    /**
     * Parentheses without an operator add no rule and no symbol.
     */
    @Test
    public void testPlainParentheses () throws Exception
    {
        String xtx = xtx (writeFile ("plain.xcc", parserGrammar ("<rhs>A (A 'b')</rhs>\n<rhs>('c' A) 'd'</rhs>\n<rhs>'(' A ')'</rhs>")),
                          "-doctype");
        validate (xtx, "plain");
        List<Element> rules = XtxReader.children (XtxReader.child (XtxReader.parse (xtx), "parser"), "rule");
        Assertions.assertEquals (3, rules.size (), xtx);
        String[] translated = { "A A 'b'", "'c' A 'd'", null };
        for (int i = 0; i < translated.length; ++i)
        {
            Element rule = rules.get (i);
            Assertions.assertEquals ("3", rule.getAttribute ("length"), xtx);
            Assertions.assertFalse (rule.hasAttribute ("internal"), xtx);
            Assertions.assertEquals (translated[i], XtxReader.attr (rule, "translated"), xtx);
        }
    }

    /**
     * The Java code is the same with and without the trip through XTX, with
     * each kind of table.
     */
    @Test
    public void testRoundTrip () throws Exception
    {
        String[] names = { "calc.xcc", "groups.xcc", "trailsplit.xcc", "names.xcc", "positions-parser.xcc" };
        String[][] tables = { {}, { "-lexertable", "full", "-defaultreduce" },
                              { "-lexertable", "compressed", "-parsertable", "compressed" },
                              { "-lexertable", "compressed", "-parsertable", "compressed", "-defaultreduce", "-unicode" } };
        for (String name : names)
        {
            for (String[] table : tables)
            {
                roundTrip (name, table);
            }
        }
    }

    private void roundTrip (String name, String[] table) throws Exception
    {
        File grammar = GeneratedCode.grammar (name);
        File direct = new File (m_folder, "direct");
        File via = new File (m_folder, "via");
        direct.mkdirs ();
        via.mkdirs ();
        List<String> args = new ArrayList<String> (Arrays.asList (table));
        args.addAll (Arrays.asList ("-class", "Lexer", grammar.getPath ()));
        List<String> directArgs = new ArrayList<String> (Arrays.asList ("-d", direct.getPath ()));
        directArgs.addAll (args);
        List<String> viaArgs = new ArrayList<String> (Arrays.asList ("-d", via.getPath ()));
        viaArgs.addAll (args);
        Main.run (directArgs.toArray (new String[directArgs.size ()]));
        String old = System.getProperty (XtxRoundTrip.PROP_VIAXTX);
        System.setProperty (XtxRoundTrip.PROP_VIAXTX, "true");
        try
        {
            Main.run (viaArgs.toArray (new String[viaArgs.size ()]));
        }
        finally
        {
            if (old == null)
            {
                System.clearProperty (XtxRoundTrip.PROP_VIAXTX);
            }
            else
            {
                System.setProperty (XtxRoundTrip.PROP_VIAXTX, old);
            }
        }
        Assertions.assertEquals (readFile (new File (direct, "Lexer.java")), readFile (new File (via, "Lexer.java")),
                                 name + " " + Arrays.toString (table));
    }

    /**
     * A reader rejects a newer XTX version, and arrays whose size or values
     * do not match their attributes.
     */
    @Test
    public void testReaderChecks () throws Exception
    {
        Assertions.assertThrows (IllegalArgumentException.class,
            () -> XtxReader.parse ("<xtx version=\"" + (XtxWriter.VERSION + 1) + "\"><messages/></xtx>"));
        Assertions.assertThrows (IllegalArgumentException.class,
            () -> XtxReader.parse ("<other version=\"1\"/>"));
        Element ok = XtxReader.parse ("<xtx version=\"1\"><p><array name=\"a\" size=\"3\" min=\"0\" max=\"5\">0 5 1</array></p></xtx>");
        Assertions.assertArrayEquals (new int[]{ 0, 5, 1 }, XtxReader.arrays (XtxReader.child (ok, "p")).get ("a"));
        String[] bad = { "size=\"2\" min=\"0\" max=\"5\">0 5 1", "size=\"3\" min=\"1\" max=\"5\">0 5 1",
                         "size=\"3\" min=\"0\" max=\"4\">0 5 1", "size=\"0\" min=\"0\" max=\"0\">" };
        for (String b : bad)
        {
            Element root = XtxReader.parse ("<xtx version=\"1\"><p><array name=\"a\" " + b + "</array></p></xtx>");
            if (b.startsWith ("size=\"0\""))
            {
                // an empty array is fine
                Assertions.assertEquals (0, XtxReader.arrays (XtxReader.child (root, "p")).get ("a").length);
                continue;
            }
            Assertions.assertThrows (IllegalArgumentException.class, () -> XtxReader.arrays (XtxReader.child (root, "p")), b);
        }
    }

    /**
     * Character tokens are written as the grammar writes them.
     */
    @Test
    public void testTokenName ()
    {
        Assertions.assertEquals ("'+'", XtxWriter.getTokenName (new Token ("43", 0, 43, null, null)));
        Assertions.assertEquals ("'\\x27'", XtxWriter.getTokenName (new Token ("39", 0, 39, null, null)));
        Assertions.assertEquals ("'\\x5c'", XtxWriter.getTokenName (new Token ("92", 0, 92, null, null)));
        Assertions.assertEquals ("'\\x0a'", XtxWriter.getTokenName (new Token ("10", 0, 10, null, null)));
        Assertions.assertEquals ("'\\xff'", XtxWriter.getTokenName (new Token ("255", 0, 255, null, null)));
        Assertions.assertEquals ("NUM", XtxWriter.getTokenName (new Token ("NUM", 0, 256, null, null)));
    }

    /**
     * Options of other languages are errors, not silently ignored.
     */
    @Test
    public void testJavaOptionRejected () throws Exception
    {
        File file = writeFile ("a.xcc", lexerGrammar ("a"));
        FatalErrorException ex = Assertions.assertThrows (FatalErrorException.class,
            () -> Main.run (new String[]{ "-lang", "xtx", "-class", "Foo", file.getPath () }));
        Assertions.assertEquals ("-class is not an option of CookCC or of -lang xtx.", ex.getMessage ());
        Assertions.assertFalse (ex.isReported ());
    }
}
