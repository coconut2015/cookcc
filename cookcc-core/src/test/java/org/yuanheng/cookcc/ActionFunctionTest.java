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

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.file.Files;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import org.yuanheng.cookcc.exception.FatalErrorException;

/**
 * Tests the function attribute of &lt;action&gt;, which puts the action into a
 * method of its own.
 *
 * @author  Heng Yuan
 */
public class ActionFunctionTest
{
    private final static String FUNCTION = " function=\"true\"";

    @TempDir
    public File m_folder;

    private File write (String text) throws IOException
    {
        File file = new File (m_folder, "test.xcc");
        Files.write (file.toPath (), text.getBytes ("UTF-8"));
        return file;
    }

    /**
     * A grammar for a list of sums, such as 1+2;3;
     *
     * @param   attribute
     *          the attribute of the action for a sum.
     * @param   action
     *          the action for a sum.
     */
    private File grammar (String attribute, String action, String code) throws IOException
    {
        return write ("<cookcc><tokens type=\"left\">'+'</tokens><tokens>N</tokens><lexer position=\"true\">\n" +
            "<rule><pattern>[0-9]+</pattern><action>_yyValue = Integer.valueOf (yyText ()); return N;</action></rule>\n" +
            "<rule><pattern>[+;]</pattern><action>return yyText ().charAt (0);</action></rule>\n" +
            "<rule><pattern><![CDATA[<<EOF>>]]></pattern><action>return 0;</action></rule>\n" +
            "<rule><pattern>.|\\n</pattern><action>// ignore</action></rule></lexer>\n" +
            "<parser start=\"s\"><type format=\"((Integer){0})\">e N</type>\n" +
            "<grammar rule=\"s\"><rhs>l</rhs><action>return 7;</action></grammar>\n" +
            "<grammar rule=\"l\"><rhs></rhs><rhs>l e ';'</rhs><action" + FUNCTION + ">out.add (\"\" + $2); // $1</action></grammar>\n" +
            "<grammar rule=\"e\"><rhs>N</rhs><action>$$ = $1;</action>\n" +
            "<rhs>e '+' e</rhs><action" + attribute + "><![CDATA[" + action + "]]></action></grammar></parser>\n" +
            "<code>public final java.util.List&lt;String> out = new java.util.ArrayList&lt;String> ();</code>" + code + "</cookcc>");
    }

    private GeneratedCode generate (File file, String... options) throws Exception
    {
        return GeneratedCode.generate (GeneratedCode.parseXml (file), m_folder, "Test", options);
    }

    private String getSource () throws IOException
    {
        return new String (Files.readAllBytes (new File (m_folder, "Test.java").toPath ()), "UTF-8");
    }

    // the number of methods for actions
    private static int count (String source)
    {
        return source.split ("private void yyAction[0-9]+ \\(\\)", -1).length - 1;
    }

    @ParameterizedTest
    @ValueSource (strings = { "ecs", "compressed" })
    public void testFunction (String table) throws Exception
    {
        GeneratedCode code = generate (grammar (FUNCTION, "int sum = $1 + $3; $$ = sum;", ""), "-parsertable", table);
        Assertions.assertEquals (2, count (getSource ()));
        Assertions.assertEquals (7, code.parse ("1+2+3; 4;\n5+6;"));
        Assertions.assertEquals (list ("6", "4", "11"), code.getOut ());
    }

    @ParameterizedTest
    @ValueSource (strings = { "", " function=\"false\"" })
    public void testNoFunction (String attribute) throws Exception
    {
        GeneratedCode code = generate (grammar (attribute, "$$ = $1 + $3;", ""));
        Assertions.assertEquals (1, count (getSource ()));
        Assertions.assertEquals (7, code.parse ("1+2;"));
        Assertions.assertEquals (list ("3"), code.getOut ());
    }

    /**
     * Without a value, $$ is null, and return ends only the action.
     */
    @Test
    public void testReturn () throws Exception
    {
        GeneratedCode code = generate (grammar (FUNCTION, "if ($1 == 0) return; $$ = $1 + $3;", ""));
        Assertions.assertEquals (7, code.parse ("0+1; 1+1;"));
        Assertions.assertEquals (list ("null", "2"), code.getOut ());
    }

    /**
     * Returning a value ends the parser, as in an action without the attribute.
     */
    @ParameterizedTest
    @ValueSource (strings = { "", FUNCTION })
    public void testReturnValue (String attribute) throws Exception
    {
        // always, sometimes, and in the middle of an input
        Assertions.assertEquals (5, generate (grammar (attribute, "return 5;", "")).parse ("1+2;"));
        GeneratedCode code = generate (grammar (attribute, "if ($1 == 0) return $3; $$ = $1 + $3; // $1", ""));
        Assertions.assertEquals (7, code.parse ("1+2; 3+4;"));
        Assertions.assertEquals (list ("3", "7"), code.getOut ());
        code = generate (grammar (attribute, "if ($1 == 0) return $3; $$ = $1 + $3;", ""));
        Assertions.assertEquals (9, code.parse ("1+2; 0+9; 3+4;"));
        Assertions.assertEquals (list ("3"), code.getOut ());
        // 0 is a value too
        Assertions.assertEquals (0, generate (grammar (attribute, "return 0;", "")).parse ("1+2;"));
    }

    /**
     * The words in comments, literals and names are not return statements, so
     * that return without a value still compiles.
     */
    @Test
    public void testNoReturnValue () throws Exception
    {
        String action = "/* return 1 */ String return1 = \"return 2\"; if ($1 == 0) return /* early */ ; $$ = return1.length ();";
        GeneratedCode code = generate (grammar (FUNCTION, action, ""));
        Assertions.assertEquals (2, count (getSource ()));
        Assertions.assertEquals (7, code.parse ("0+1; 1+1;"));
        Assertions.assertEquals (list ("null", "8"), code.getOut ());
    }

    @Test
    public void testReturnTypes () throws Exception
    {
        File text = grammar (FUNCTION, "return \"5\";", "");
        AssertionError ex = Assertions.assertThrows (AssertionError.class, () -> generate (text));
        Assertions.assertTrue (ex.getMessage ().contains ("incompatible types"), ex.getMessage ());
        File both = grammar (FUNCTION, "if ($1 == 0) return; return 5;", "");
        ex = Assertions.assertThrows (AssertionError.class, () -> generate (both));
        Assertions.assertTrue (ex.getMessage ().contains ("incompatible types"), ex.getMessage ());
    }

    @Test
    public void testException () throws Exception
    {
        GeneratedCode code = generate (grammar (FUNCTION, "throw new IOException (\"sum \" + $1);", ""));
        IOException ex = Assertions.assertThrows (IOException.class, () -> code.parse ("3+4;"));
        Assertions.assertEquals ("sum 3", ex.getMessage ());
    }

    @Test
    public void testPosition () throws Exception
    {
        GeneratedCode code = generate (grammar (FUNCTION, "$$ = yyGetLine (0) * 100 + yyGetColumn (3);", ""), "-debug");
        Assertions.assertEquals (7, code.parse ("1;\n 2 + 3;"));
        Assertions.assertEquals (list ("1", "206"), code.getOut ());
    }

    /**
     * Only the actions with the attribute cannot use the variables of
     * parserprolog.
     */
    @Test
    public void testProlog () throws Exception
    {
        String prolog = "<code name=\"parserprolog\">int count = 10;</code>";
        GeneratedCode code = generate (grammar ("", "$$ = ++count;", prolog));
        Assertions.assertEquals (7, code.parse ("1+1;1+1;"));
        Assertions.assertEquals (list ("11", "12"), code.getOut ());
        File file = grammar (FUNCTION, "$$ = ++count;", prolog);
        AssertionError ex = Assertions.assertThrows (AssertionError.class, () -> generate (file));
        Assertions.assertTrue (ex.getMessage ().contains ("cannot find symbol"), ex.getMessage ());
    }

    @Test
    public void testEmpty () throws Exception
    {
        GeneratedCode code = generate (grammar (FUNCTION, "", ""));
        Assertions.assertEquals (7, code.parse ("1+1;"));
        Assertions.assertEquals (list ("null"), code.getOut ());
    }

    /**
     * Two actions that are too large to be in yyParse () together, but not in
     * methods of their own.
     */
    @Test
    public void testLargeActions () throws Exception
    {
        StringBuilder action = new StringBuilder ("int sum = $1 + $3;");
        for (int i = 0; i < 4000; ++i)
        {
            action.append (" sum += i[").append (i).append ("];");
        }
        action.append (" $$ = sum;");
        String field = "<code>private final int[] i = new int[4000];</code>";
        // the other action for a sum
        String minus = "<rhs>N N</rhs><action" + FUNCTION + ">" + action.toString ().replace ("$3", "$2") + "</action></grammar></parser>";
        File file = grammar (FUNCTION, action.toString (), field);
        String text = new String (Files.readAllBytes (file.toPath ()), "UTF-8").replace ("</grammar></parser>", minus);
        GeneratedCode code = generate (write (text));
        Assertions.assertEquals (7, code.parse ("1+2; 3 4;"));
        Assertions.assertEquals (list ("3", "7"), code.getOut ());

        // without the attribute, only parserprolog keeps them in yyParse ()
        String plain = text.replace (FUNCTION, "");
        code = generate (write (plain));
        Assertions.assertEquals (7, code.parse ("1+2; 3 4;"));
        Assertions.assertEquals (list ("3", "7"), code.getOut ());
        String prolog = "<code name=\"parserprolog\">int count = 0;</code></cookcc>";
        AssertionError ex = Assertions.assertThrows (AssertionError.class, () -> generate (write (plain.replace ("</cookcc>", prolog))));
        Assertions.assertTrue (ex.getMessage ().contains ("code too large"), ex.getMessage ());
    }

    /**
     * -lang xcc keeps the attribute.
     */
    @Test
    public void testExport () throws Exception
    {
        File file = grammar (FUNCTION, "$$ = $1 + $3;", "");
        PrintStream out = System.out;
        ByteArrayOutputStream buffer = new ByteArrayOutputStream ();
        System.setOut (new PrintStream (buffer, true, "UTF-8"));
        try
        {
            Main.run (new String[]{ "-lang", "xcc", file.getPath () });
        }
        finally
        {
            System.setOut (out);
        }
        String text = buffer.toString ("UTF-8");
        Assertions.assertEquals (2, text.split ("<action function=\"true\">", -1).length - 1, text);
        GeneratedCode code = generate (write (text));
        Assertions.assertEquals (2, count (getSource ()));
        Assertions.assertEquals (7, code.parse ("1+2;"));
        Assertions.assertEquals (list ("3"), code.getOut ());
    }

    @Test
    public void testLexerAction () throws Exception
    {
        File file = write ("<cookcc><lexer><rule><pattern>a</pattern>\n<action function=\"true\">return 1;</action></rule></lexer></cookcc>");
        FatalErrorException ex = Assertions.assertThrows (FatalErrorException.class, () -> GeneratedCode.parseXml (file));
        Assertions.assertEquals (file.getPath () + ":2: the function attribute is only for an <action> of a <grammar>", ex.getMessage ());
    }

    @Test
    public void testUnknownAttribute () throws Exception
    {
        File file = grammar (" functions=\"true\"", "$$ = $1;", "");
        FatalErrorException ex = Assertions.assertThrows (FatalErrorException.class, () -> GeneratedCode.parseXml (file));
        Assertions.assertTrue (ex.getMessage ().endsWith ("invalid attribute functions=\"true\" in <action>"), ex.getMessage ());
    }
}
