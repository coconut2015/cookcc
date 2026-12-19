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
package org.yuanheng.cookcc;

import static org.yuanheng.cookcc.GeneratedCode.list;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.file.Files;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import org.yuanheng.cookcc.codegen.xml.XmlCodeGen;
import org.yuanheng.cookcc.doc.Document;
import org.yuanheng.cookcc.doc.RuleDoc;
import org.yuanheng.cookcc.input.xml.XmlParser;
import org.yuanheng.cookcc.input.yacc.YaccParser;
import org.yuanheng.cookcc.interfaces.CodeGen;

/**
 * Checks that CookCC reads its input and writes its output in a fixed way,
 * whatever the platform's default encoding is.  .xcc files are decoded as
 * their XML declaration or byte order mark says (UTF-8 if neither is there),
 * .y files as UTF-8; generated Java is plain ASCII, and the other outputs are
 * UTF-8.
 * <p>
 * The non-ASCII characters in this file are written as unicode escapes, so
 * that it compiles with any source encoding.
 *
 * @author  Heng Yuan
 */
public class EncodingTest
{
    /** e with an acute accent, which is in ISO-8859-1. */
    private final static String E_ACUTE = "\u00e9";
    /** Greek alpha to gamma, which are not in ISO-8859-1. */
    private final static String ALPHA = "\u03b1";
    private final static String GAMMA = "\u03b3";
    private final static String OMEGA = "\u03c9";

    @TempDir
    public File m_folder;

    private File write (String name, byte[] bytes) throws IOException
    {
        File file = new File (m_folder, name);
        OutputStream os = new FileOutputStream (file);
        try
        {
            os.write (bytes);
        }
        finally
        {
            os.close ();
        }
        return file;
    }

    /**
     * Builds a lexer grammar whose first pattern and action hold an e acute.
     *
     * @param   declaration
     *          the XML declaration, or an empty string for none.
     * @return  the grammar text.
     */
    private static String latinGrammar (String declaration)
    {
        return declaration
            + "<cookcc>\n"
            + "\t<lexer>\n"
            + "\t\t<rule>\n"
            + "\t\t\t<pattern>\"" + E_ACUTE + "\"+</pattern>\n"
            + "\t\t\t<action>out.add (\"" + E_ACUTE + ":\" + yyLength ());</action>\n"
            + "\t\t</rule>\n"
            + "\t\t<rule>\n"
            + "\t\t\t<pattern>[" + ALPHA + "-" + OMEGA + "]+</pattern>\n"
            + "\t\t\t<action>out.add (\"GREEK:\" + yyText ());</action>\n"
            + "\t\t</rule>\n"
            + "\t\t<rule>\n"
            + "\t\t\t<pattern>.|\\n</pattern>\n"
            + "\t\t\t<action>/* ignore */</action>\n"
            + "\t\t</rule>\n"
            + "\t\t<rule>\n"
            + "\t\t\t<pattern><![CDATA[<<EOF>>]]></pattern>\n"
            + "\t\t\t<action>return 0;</action>\n"
            + "\t\t</rule>\n"
            + "\t</lexer>\n"
            + "\t<code>\n"
            + "\t\tpublic final java.util.List&lt;String&gt; out = new java.util.ArrayList&lt;String&gt; ();\n"
            + "\t</code>\n"
            + "</cookcc>\n";
    }

    private static RuleDoc firstRule (Document doc)
    {
        return doc.getLexer ().getLexerStates ()[0].getRules ()[0];
    }

    private void checkDecoded (Document doc, String name)
    {
        Assertions.assertNotNull (doc, name);
        RuleDoc rule = firstRule (doc);
        Assertions.assertEquals ("\"" + E_ACUTE + "\"+", rule.getPatterns ()[0].getPattern (), name);
        Assertions.assertEquals ("out.add (\"" + E_ACUTE + ":\" + yyLength ());", rule.getAction ().trim (), name);
    }

    @Test
    public void testXmlWithoutDeclarationIsUtf8 () throws Exception
    {
        File file = write ("none.xcc", latinGrammar ("").getBytes ("UTF-8"));
        checkDecoded (XmlParser.parse (file), file.getName ());
    }

    @Test
    public void testXmlUtf8 () throws Exception
    {
        String text = latinGrammar ("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n");
        File file = write ("utf8.xcc", text.getBytes ("UTF-8"));
        checkDecoded (XmlParser.parse (file), file.getName ());
    }

    @Test
    public void testXmlIso88591 () throws Exception
    {
        // Greek is not in ISO-8859-1, so this grammar uses character references for it
        String text = latinGrammar ("<?xml version=\"1.0\" encoding=\"ISO-8859-1\"?>\n")
            .replace (ALPHA, "&#x3b1;").replace (OMEGA, "&#x3c9;");
        File file = write ("latin1.xcc", text.getBytes ("ISO-8859-1"));
        checkDecoded (XmlParser.parse (file), file.getName ());
    }

    @Test
    public void testXmlUtf16 () throws Exception
    {
        String text = latinGrammar ("<?xml version=\"1.0\" encoding=\"UTF-16\"?>\n");
        // Java's UTF-16 encoder writes a byte order mark
        File file = write ("utf16.xcc", text.getBytes ("UTF-16"));
        checkDecoded (XmlParser.parse (file), file.getName ());
    }

    @Test
    public void testGeneratedJavaIsAscii () throws Exception
    {
        File file = write ("lexer.xcc", latinGrammar ("").getBytes ("UTF-8"));
        File dir = new File (m_folder, "java");
        Assertions.assertTrue (dir.mkdir ());
        GeneratedCode lexer = GeneratedCode.generate (XmlParser.parse (file), dir, "EncodingLexer", "-unicode");

        byte[] bytes = Files.readAllBytes (new File (dir, "EncodingLexer.java").toPath ());
        for (int i = 0; i < bytes.length; ++i)
        {
            Assertions.assertTrue (bytes[i] >= 0, "non-ASCII byte at offset " + i);
        }
        String source = new String (bytes, "US-ASCII");
        Assertions.assertTrue (source.contains ("out.add (\"\\u00e9:\" + yyLength ());"), "action not escaped");

        // the character class [alpha-omega] comes through CCLParser, which reads characters
        Assertions.assertEquals (list (E_ACUTE + ":2", "GREEK:" + ALPHA + GAMMA),
                                 lexer.lex (E_ACUTE + E_ACUTE + " " + ALPHA + GAMMA + " x"));
    }

    @Test
    public void testXmlOutputIsUtf8 () throws Exception
    {
        File file = write ("lexer.xcc", latinGrammar ("").getBytes ("UTF-8"));
        File output = new File (m_folder, "copy.xcc");
        CodeGen codeGen = new XmlCodeGen ();
        codeGen.getOptions ().addOption ("-o", output.getPath ());
        codeGen.generateOutput (XmlParser.parse (file));

        String text = new String (Files.readAllBytes (output.toPath ()), "UTF-8");
        Assertions.assertTrue (text.contains (E_ACUTE), "e acute not written as UTF-8");
        checkDecoded (XmlParser.parse (output), output.getName ());
    }

    @Test
    public void testYaccInputIsUtf8 () throws Exception
    {
        String text = "%{\n"
            + "// " + E_ACUTE + "\n"
            + "%}\n"
            + "%%\n"
            + "s : '" + E_ACUTE + "' ;\n"
            + "%%\n";
        File file = write ("latin.y", text.getBytes ("UTF-8"));
        Document doc = YaccParser.parse (file);
        Assertions.assertTrue (doc.getCode ().get ("fileheader").contains ("// " + E_ACUTE), "header not decoded as UTF-8");
        Assertions.assertEquals ("'" + E_ACUTE + "'", doc.getParser ().getGrammars ()[0].getRhs ()[0].getTerms ().trim ());
    }
}
