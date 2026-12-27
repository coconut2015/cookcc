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
import java.io.PrintStream;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import org.yuanheng.cookcc.input.yacc.YaccParser;

/**
 * Tests the rules with one symbol that the parser reduces without running an
 * action, since they only pass the value of the symbol or have no value.
 *
 * @author  Heng Yuan
 */
public class PassedValueTest
{
    @TempDir
    public File m_folder;

    private String readGrammar () throws Exception
    {
        return new String (Files.readAllBytes (GeneratedCode.grammar ("passedvalue.xcc").toPath ()), "UTF-8").replace ("\r\n", "\n");
    }

    private GeneratedCode generate (String name, String grammar, String... options) throws Exception
    {
        File file = new File (m_folder, name + ".xcc");
        Files.write (file.toPath (), grammar.getBytes ("UTF-8"));
        return GeneratedCode.generate (GeneratedCode.parseXml (file), m_folder, name, options);
    }

    private String getSource (String name) throws Exception
    {
        return new String (Files.readAllBytes (new File (m_folder, name + ".java").toPath ()), "US-ASCII");
    }

    private static List<String> run (GeneratedCode code, String input) throws Exception
    {
        GeneratedCode parser = code.newInstance ();
        PrintStream err = System.err;
        ByteArrayOutputStream messages = new ByteArrayOutputStream ();
        List<String> result = new ArrayList<String> ();
        System.setErr (new PrintStream (messages, true, "UTF-8"));
        try
        {
            result.add ("" + parser.parse (input));
            parser.call ("addState");
            // go on with the symbols that are still on the stack
            result.add ("" + parser.call ("yyParse"));
            parser.call ("addState");
        }
        finally
        {
            System.setErr (err);
        }
        result.addAll (parser.getOut ());
        result.add (messages.toString ("UTF-8"));
        return result;
    }

    private void compare (String... options) throws Exception
    {
        String grammar = readGrammar ();
        GeneratedCode passing = generate ("Passing", grammar, options);
        // these actions do the same, but are not known to
        String changed = grammar.replace ("$$ = $1;", "$$ = ($1);").replace ("<action></action>", "<action>;</action>");
        GeneratedCode running = generate ("Running", changed, options);
        Assertions.assertTrue (getSource ("Passing").contains ("// expr : expr '+' term"));
        Assertions.assertFalse (getSource ("Passing").contains ("// expr : term"));
        Assertions.assertTrue (getSource ("Running").contains ("// expr : term"));

        Random random = new Random (42);
        String chars = "ab12_++**(());;;[]? \n#";
        int[] results = new int[6];
        for (int i = 0; i < 3000; ++i)
        {
            StringBuilder input = new StringBuilder ();
            for (int length = random.nextInt (30); length > 0; --length)
            {
                input.append (chars.charAt (random.nextInt (chars.length ())));
            }
            List<String> expected = run (running, input.toString ());
            Assertions.assertEquals (expected, run (passing, input.toString ()), input.toString ());
            ++results[Integer.parseInt (expected.get (0))];
        }
        // each way to end was tested
        Assertions.assertTrue (results[0] > 0 && results[1] > 0 && results[5] > 0);
    }

    /**
     * The values, positions, captured tokens, the stack, the error recovery and
     * the debug output are the same as if the actions run.
     */
    @Test
    public void testSameAsActions () throws Exception
    {
        compare ("-parsertable", "ecs");
        compare ("-parsertable", "compressed");
        compare ("-parsertable", "ecs", "-debug");
        compare ("-parsertable", "compressed", "-defaultreduce");
    }

    @ParameterizedTest
    @ValueSource (strings = { "ecs", "compressed" })
    public void testValues (String table) throws Exception
    {
        GeneratedCode code = generate ("Values", readGrammar (), "-parsertable", table);
        Assertions.assertEquals (0, code.parse ("a;1 + b*_;(_);[2a][_];"));
        List<String> values = new ArrayList<String> ();
        for (String line : code.getOut ())
        {
            if (line.indexOf ('@') > 0)
            {
                values.add (line.substring (0, line.indexOf ('@')));
            }
        }
        // the last ';' is an error
        Assertions.assertEquals (list ("a", "(1+(b*null))", "null", "2 a", "last '_", "rule", "null '_", "error ';"), values);
    }

    private static String grammar (String types, String rule, String code)
    {
        return "<cookcc><tokens>A B</tokens><lexer><rule><pattern>a</pattern><action>_yyValue = \"a\"; return A;</action></rule>" +
            "<rule><pattern>b</pattern><action>_yyValue = 1; return B;</action></rule>" +
            "<rule><pattern><![CDATA[<<EOF>>]]></pattern><action>return 0;</action></rule></lexer><parser start=\"s\">" + types +
            "<grammar rule=\"s\"><rhs>v B</rhs><action>out.add (\"\" + $1);</action></grammar><grammar rule=\"v\">" + rule + "</grammar></parser>" +
            "<code>public final java.util.List&lt;String> out = new java.util.ArrayList&lt;String> (); static String twice (Object v) { return \"\" + v + v; }" +
            code + "</code></cookcc>";
    }

    private void check (boolean passed, String value, String types, String action) throws Exception
    {
        GeneratedCode code = generate ("Rule", grammar (types, "<rhs>A</rhs><action>" + action + "</action>", ""));
        Assertions.assertEquals (0, code.parse ("ab"), action);
        Assertions.assertEquals (list (value), code.getOut (), action);
        Assertions.assertEquals (passed, getSource ("Rule").contains ("s_yyPass"), types + action);
    }

    @Test
    public void testPassedActions () throws Exception
    {
        check (true, "a", "", "$$ = $1;");
        check (true, "a", "", "\n\t$$=$1 ; // $$ = null;\n");
        check (true, "null", "", "");
        check (true, "null", "", " /* $$ = $1; */ ");
        check (true, "a", "<type format=\"((String){0})\">v</type>", "$$ = $1;");
    }

    /**
     * An action that does anything else runs.
     */
    @Test
    public void testOtherActions () throws Exception
    {
        check (false, "a", "", "$$ = $1; ;");
        check (false, "ax", "", "$$ = $1 + \"x\";");
        check (false, "a", "", "$$ = $1; out.size ();");
        check (false, "a", "", "Object x = $1; $$ = x;");
        check (false, "null", "", ";");
        check (false, "null", "", "$$ = null;");
        // the new line ends the comment
        check (false, "z", "", "// \\u000a _yyValue = \"z\";");
        check (false, "z", "", "$$ = $1; //&#13; _yyValue = \"z\";");
        check (false, "z", "", "//&#13; _yyValue = \"z\";");
        // the format changes the value, or is a cast that can fail
        check (false, "a", "<type format=\"((String){0})\">A v</type>", "$$ = $1;");
        check (false, "aaaa", "<type format=\"twice ({0})\">A v</type>", "$$ = $1;");
        check (false, "a", "<type format=\"((String){0})\">A</type>", "$$ = $1;");
        check (false, "a", "<type format=\"((String){0})\">A</type><type format=\"((Object){0})\">v</type>", "$$ = $1;");
    }

    @Test
    public void testCastFails () throws Exception
    {
        // also if the value of v is not used with its type
        for (String symbols : new String[] { "A", "A v" })
        {
            String types = "<type format=\"((Integer){0})\">" + symbols + "</type>";
            String grammar = grammar (types, "<rhs>A</rhs><action>$$ = $1;</action>", "").replace ("<rhs>v B</rhs>", "<rhs>v? B</rhs>");
            final GeneratedCode code = generate ("Rule", grammar);
            Assertions.assertThrows (ClassCastException.class, () -> code.parse ("ab"));
        }
    }

    /**
     * Only a rule with one symbol can pass its value.
     */
    @Test
    public void testOtherSizes () throws Exception
    {
        GeneratedCode code = generate ("Rule", grammar ("", "<rhs>A A</rhs><action>$$ = $1;</action><rhs></rhs><action></action>", ""));
        Assertions.assertFalse (getSource ("Rule").contains ("s_yyPass"));
        Assertions.assertEquals (0, code.parse ("aab"));
        Assertions.assertEquals (list ("a"), code.getOut ());
        code = code.newInstance ();
        Assertions.assertEquals (0, code.parse ("b"));
        Assertions.assertEquals (list ("null"), code.getOut ());
    }

    /**
     * If every rule passes its value, the class still compiles.
     */
    @Test
    public void testOnlyPassed () throws Exception
    {
        String grammar = grammar ("", "", "");
        int start = grammar.indexOf ("<grammar");
        int end = grammar.indexOf ("</parser>");
        for (String action : new String[] { "", "$$ = $1;" })
        {
            String rules = "<grammar rule=\"s\"><rhs>v</rhs><action>" + action + "</action></grammar><grammar rule=\"v\"><rhs>A</rhs><action>" + action + "</action></grammar>";
            GeneratedCode code = generate ("Rule", grammar.substring (0, start) + rules + grammar.substring (end));
            Assertions.assertEquals (0, code.parse ("a"));
            code = code.newInstance ();
            Assertions.assertEquals (1, code.parse ("b"));
        }
    }

    @Test
    public void testYacc () throws Exception
    {
        // without a lexer, a subclass gives the tokens
        String grammar = "%token A B\n%start s\n%%\ns : v B { out.add (\"\" + $1); } ;\nv : w { $$ = $1; } | B ;\nw : A { $$ = $1; } ;\n%%\n" +
            "public final static java.util.List<String> out = new java.util.ArrayList<String> ();\n" +
            "public int test () throws IOException\n{\n    int result = 0;\n    for (final String input : new String[] { \"ab\", \"bb\" })\n    {\n" +
            "        result += new Yacc ()\n        {\n            private int m_pos;\n" +
            "            protected int yyLex () { return m_pos == input.length () ? 0 : input.charAt (m_pos++) == 'a' ? A : B; }\n" +
            "            protected Object yyValue () { return input.substring (0, m_pos); }\n        }.yyParse ();\n    }\n    return result;\n}\n";
        File file = new File (m_folder, "passed.y");
        Files.write (file.toPath (), grammar.getBytes ("UTF-8"));
        GeneratedCode code = GeneratedCode.generate (YaccParser.parse (file), m_folder, "Yacc");
        Assertions.assertTrue (getSource ("Yacc").contains ("s_yyPass"));
        Assertions.assertEquals (0, code.call ("test"));
        Assertions.assertEquals (list ("a", "null"), code.getOut ());
    }
}
