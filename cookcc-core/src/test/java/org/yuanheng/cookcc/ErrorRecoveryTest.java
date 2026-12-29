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

import java.io.File;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.time.Duration;
import java.util.List;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Tests that error recovery always ends, also when the parser cannot continue
 * with the token that caused the error.
 *
 * @author  Heng Yuan
 */
public class ErrorRecoveryTest
{
    @TempDir
    public File m_folder;

    private int m_count;
    /** Code for yyParseError () in the parsers. */
    private String m_parseError = "";

    /**
     * Generates a parser whose tokens are the characters of the input.
     *
     * @param   attributes
     *          the attributes of the lexer.
     * @param   grammars
     *          the &lt;grammar&gt; elements.  An action calls <code>add (String)</code>.
     */
    private GeneratedCode parser (String attributes, String grammars) throws Exception
    {
        File dir = new File (m_folder, "parser" + m_count++);
        Assertions.assertTrue (dir.mkdir ());
        File file = new File (dir, "parser.xcc");
        String text = "<cookcc><lexer" + attributes + "><rule><pattern>.|\\n</pattern><action>return yyText ().charAt (0);</action></rule>" +
                      "<rule><pattern>&lt;&lt;EOF>></pattern><action>return 0;</action></rule></lexer><parser>" + grammars + "</parser>" +
                      "<code>public java.util.List&lt;String&gt; out = new java.util.ArrayList&lt;String&gt; (); " +
                      "private void add (String text) { out.add (text); } " +
                      "protected boolean yyParseError (int token) { out.add (\"error \" + (char)(token == 0 ? '$' : token)); " + m_parseError + "return false; }</code></cookcc>";
        Files.write (file.toPath (), text.replace ("<parser>", "<parser parseerror=\"false\">").getBytes ("UTF-8"));
        return GeneratedCode.generate (GeneratedCode.parseXml (file), dir, "RecoveryParser");
    }

    private static void check (GeneratedCode parser, String input, int result, String... out)
    {
        Assertions.assertTimeoutPreemptively (Duration.ofSeconds (10), () ->
        {
            GeneratedCode code = parser.newInstance ();
            int actual = code.parse (input);
            List<String> messages = code.getOut ();
            Assertions.assertEquals (GeneratedCode.list (out), messages, input);
            Assertions.assertEquals (result, actual, input);
        }, input);
    }

    /**
     * A rule with only error, which leaves the token that caused the error.
     */
    @Test
    public void testErrorOnly () throws Exception
    {
        for (String attributes : new String[]{ "", " position=\"true\"" })
        {
            GeneratedCode parser = parser (attributes, "<grammar rule=\"s\"><rhs>'a' 'b'</rhs><action>add (\"ab\");</action>" +
                                                       "<rhs>error</rhs><action>add (\"bad\");</action></grammar>");
            check (parser, "ab", 0, "ab");
            // the token is skipped when it is an error for the second time
            check (parser, "b", 0, "error b", "bad", "error b", "bad");
            check (parser, "bb", 0, "error b", "bad", "error b", "bad", "error b", "bad", "error b", "bad");
            check (parser, "a", 0, "error $", "bad");
            check (parser, "", 0, "error $", "bad");
        }
    }

    /**
     * The end of the input cannot be skipped.
     */
    @Test
    public void testEndOfInput () throws Exception
    {
        GeneratedCode parser = parser ("", "<grammar rule=\"prog\"><rhs>a b</rhs><action>add (\"prog\");</action></grammar>" +
                                           "<grammar rule=\"a\"><rhs>'x'</rhs><action>add (\"x\");</action><rhs>error</rhs><action>add (\"bad\");</action></grammar>" +
                                           "<grammar rule=\"b\"><rhs>'y'</rhs><action>add (\"y\");</action></grammar>");
        check (parser, "xy", 0, "x", "y", "prog");
        check (parser, "zy", 0, "error z", "bad", "error z", "bad", "y", "prog");
        check (parser, "", 1, "error $", "bad", "error $");
        check (parser, "xx", 1, "error x", "bad", "error x", "bad", "error $", "bad", "error $");
    }

    /**
     * The end of the input cannot be dropped either, since the lexer would
     * return it again and again.
     */
    @Test
    public void testDropEndOfInput () throws Exception
    {
        for (String attributes : new String[]{ "", " position=\"true\"" })
        {
            String prog = "<grammar rule=\"prog\"><rhs>a 'y'</rhs><action>add (\"prog\");</action></grammar>";
            GeneratedCode parser = parser (attributes, prog + "<grammar rule=\"a\"><rhs>'x'</rhs><action>add (\"x\");</action>" +
                                           "<rhs>error</rhs><action>add (\"bad\"); yyPopLookahead ();</action></grammar>");
            check (parser, "xy", 0, "x", "prog");
            check (parser, "zy", 0, "error z", "bad", "prog");
            check (parser, "zzy", 0, "error z", "bad", "error z", "bad", "prog");
            check (parser, "z", 1, "error z", "bad", "error $", "bad", "error $");
            check (parser, "", 1, "error $", "bad", "error $");
            check (parser, "x", 1, "error $", "bad", "error $");
            // the end can still be what comes after the error
            parser = parser (attributes, "<grammar rule=\"list\"><rhs></rhs><action></action><rhs>list 'a' ';'</rhs><action>add (\"a\");</action>" +
                                         "<rhs>list error</rhs><action>add (\"bad \" + yyPeekLookahead ().token); yyPopLookahead ();</action></grammar>");
            check (parser, "a;a", 0, "a", "error $", "bad 0");
            check (parser, "a;;a;", 0, "error ;", "a", "bad 59", "a");
        }
    }

    /**
     * yyParseError () can drop the token too, but not the end of the input.
     */
    @Test
    public void testDropInParseError () throws Exception
    {
        m_parseError = "yyPopLookahead (); ";
        GeneratedCode parser = parser ("", "<grammar rule=\"prog\"><rhs>a 'y'</rhs><action>add (\"prog\");</action></grammar>" +
                                           "<grammar rule=\"a\"><rhs>'x'</rhs><action>add (\"x\");</action><rhs>error</rhs><action>add (\"bad\");</action></grammar>");
        check (parser, "zy", 0, "error z", "bad", "prog");
        check (parser, "z", 1, "error z", "bad", "error $", "bad", "error $");
        check (parser, "", 1, "error $", "bad", "error $");
    }

    /**
     * After a rule with error, the next rule can recover at the same token.
     */
    @Test
    public void testNextRule () throws Exception
    {
        String prog = "<grammar rule=\"prog\"><rhs>a b</rhs><action>add (\"prog\");</action></grammar>" +
                      "<grammar rule=\"a\"><rhs>'1'</rhs><action>add (\"1\");</action><rhs>error</rhs><action>add (\"bad a\");</action></grammar>";
        GeneratedCode parser = parser ("", prog + "<grammar rule=\"b\"><rhs>'2'</rhs><action>add (\"2\");</action><rhs>error 'x'</rhs><action>add (\"bad b\");</action></grammar>");
        check (parser, "12", 0, "1", "2", "prog");
        check (parser, "x", 0, "error x", "bad a", "error x", "bad b", "prog");
        check (parser, "yx", 0, "error y", "bad a", "error y", "bad b", "prog");
        check (parser, "", 1, "error $", "bad a", "error $");
        parser = parser ("", prog + "<grammar rule=\"b\"><rhs>'2'</rhs><action>add (\"2\");</action><rhs>error</rhs><action>add (\"bad b\");</action></grammar>");
        check (parser, "", 0, "error $", "bad a", "error $", "bad b", "prog");
    }

    /**
     * The list is on the right, so that the number of states grows with each
     * error, and not forever.
     */
    @Test
    public void testRightList () throws Exception
    {
        GeneratedCode parser = parser ("", "<grammar rule=\"list\"><rhs>item list</rhs><action></action><rhs>item '.'</rhs><action>add (\"end\");</action></grammar>" +
                                           "<grammar rule=\"item\"><rhs>'a'</rhs><action>add (\"a\");</action><rhs>error</rhs><action>add (\"bad\");</action></grammar>");
        check (parser, "aa.", 0, "a", "a", "end");
        check (parser, "b.", 0, "error b", "bad", "error b", "bad", "error b", "bad", "end");
        check (parser, "", 1, "error $", "bad", "error $", "bad", "error $");
    }

    /**
     * A token that is skipped belongs to the error.
     */
    @Test
    public void testPosition () throws Exception
    {
        GeneratedCode parser = parser (" position=\"true\"", "<grammar rule=\"s\"><rhs>'a' 'b'</rhs><action></action>" +
                                       "<rhs>error</rhs><action>add (yyGetColumn (0) + \"-\" + yyGetEndColumn (0));</action></grammar>");
        check (parser, "b", 0, "error b", "1-1", "error b", "1-2");
    }

    /**
     * A list that goes on after each error.
     */
    @Test
    public void testList () throws Exception
    {
        GeneratedCode parser = parser ("", "<grammar rule=\"list\"><rhs></rhs><action></action><rhs>list item</rhs><action></action></grammar>" +
                                           "<grammar rule=\"item\"><rhs>'a' ';'</rhs><action>add (\"a\");</action><rhs>error</rhs><action>add (\"bad\");</action></grammar>");
        check (parser, "a;a;", 0, "a", "a");
        // the error is at the 'a' that can start the next item, so it is kept
        check (parser, "aa;", 0, "error a", "bad", "a");
        check (parser, ";a;", 0, "error ;", "bad", "error ;", "bad", "a");
        check (parser, "a;b", 0, "error b", "a", "bad", "error b", "bad");
    }

    /**
     * The same token can be an error again in a rule further out.  This is not
     * the same place, so the token is kept.
     */
    @Test
    public void testOuterRule () throws Exception
    {
        GeneratedCode parser = parser ("", "<grammar rule=\"s\"><rhs>'[' e ']'</rhs><action>add (\"list\");</action><rhs>error 'x'</rhs><action>add (\"outer\");</action></grammar>" +
                                           "<grammar rule=\"e\"><rhs>'n' 'm'</rhs><action>add (\"nm\");</action><rhs>'n' error</rhs><action>add (\"inner\");</action></grammar>");
        check (parser, "[nm]", 0, "nm", "list");
        check (parser, "[n]", 0, "error ]", "inner", "list");
        check (parser, "[nx", 0, "error x", "inner", "error x", "outer");
        // other tokens are skipped up to the 'x'
        check (parser, "[nyzx", 0, "error y", "inner", "error y", "outer");
        check (parser, "[ny", 1, "error y", "inner", "error y");
    }

    /**
     * The parser reduces the first statement before the error token, since a
     * list could go on with it, but the program cannot.  This is one error, not
     * a second one for the error token.
     */
    @Test
    public void testReduceBeforeError () throws Exception
    {
        for (String attributes : new String[]{ "", " position=\"true\"" })
        {
            GeneratedCode parser = parser (attributes, "<grammar rule=\"prog\"><rhs>stmt</rhs><action>add (\"prog\");</action></grammar>" +
                                                       "<grammar rule=\"stmt\"><rhs>'x' ';'</rhs><action>add (\"x\");</action><rhs>'{' list '}'</rhs><action>add (\"block\");</action>" +
                                                       "<rhs>error ';'</rhs><action>add (\"bad\");</action></grammar>" +
                                                       "<grammar rule=\"list\"><rhs>stmt</rhs><action></action><rhs>list stmt</rhs><action></action></grammar>");
            check (parser, "x;", 0, "x", "prog");
            check (parser, "x;;", 0, "error ;", "x", "bad", "prog");
            check (parser, "{x;}};", 0, "x", "block", "error }", "bad", "prog");
            check (parser, "{x;;}", 0, "error ;", "x", "bad", "block", "prog");
            // two mistakes are still two errors
            check (parser, "{;;}", 0, "error ;", "bad", "error ;", "bad", "block", "prog");
            check (parser, "x;}", 1, "x", "error }");
        }
    }

    /**
     * With such a reduction, recovery must still see that it is at the same
     * token in the same place again.
     */
    @Test
    public void testReduceBeforeErrorEnds () throws Exception
    {
        GeneratedCode parser = parser ("", "<grammar rule=\"s\"><rhs>'b' x 'b' error</rhs><action></action><rhs>x x</rhs><action>add (\"xx\");</action>" +
                                           "<rhs>x</rhs><action>add (\"x\");</action><rhs>x 'b'</rhs><action>add (\"xb\");</action></grammar>" +
                                           "<grammar rule=\"x\"><rhs>'c' 'a' s s</rhs><action></action><rhs>error</rhs><action>add (\"bad\");</action></grammar>");
        Assertions.assertTimeoutPreemptively (Duration.ofSeconds (10), () ->
        {
            GeneratedCode code = parser.newInstance ();
            Assertions.assertEquals (0, code.parse ("dd"));
            Assertions.assertFalse (code.getOut ().contains ("error " + (char)1), code.getOut ().toString ());
        });
    }

    /**
     * The parser uses the values 1 to 4 for the error token and for unknown,
     * ignored and captured tokens.  From the lexer, they are unknown tokens.
     */
    @Test
    public void testReservedValues () throws Exception
    {
        String rules = "<grammar rule=\"s\"><rhs>'a' b ';'</rhs><action>add (\"ok\");</action><rhs>error ';'</rhs><action>add (\"bad\");</action></grammar>" +
                       "<grammar rule=\"b\"><rhs></rhs><action></action><rhs>'b'</rhs><action></action></grammar>";
        String[] ignores = { "", "<ignore list=\"' '\"/>", "<ignore list=\"' ' '#'\" capture=\"'#'\"/>" };
        for (String ignore : ignores)
        {
            for (String attributes : new String[]{ "", " position=\"true\"" })
            {
                GeneratedCode parser = parser (attributes, ignore + rules);
                check (parser, "ab;", 0, "ok");
                for (char ch = 1; ch <= 4; ++ch)
                {
                    check (parser, ch + ";", 0, "error " + ch, "bad");
                    check (parser, ch + "" + ch + ";", 0, "error " + ch, "bad");
                    check (parser, "ab" + ch + ";", 0, "error " + ch, "bad");
                    // the parser may reduce the empty b with the character as the lookahead
                    check (parser, "a" + ch + ";", 0, "error " + ch, "bad");
                    check (parser, "ab;" + ch, 1, "error " + ch);
                    check (parser, "" + ch, 1, "error " + ch);
                }
                // 5 is an ordinary character that the grammar does not use
                check (parser, "\u0005;", 0, "error \u0005", "bad");
            }
        }
    }

    /**
     * A token from the lexer with the value of the error token, right after a
     * recovery, is an error of its own.  The parser reduces a with this token as
     * the lookahead, which ends the recovery, as for any other token.
     */
    @Test
    public void testReservedValueInRecovery () throws Exception
    {
        GeneratedCode parser = parser ("", "<grammar rule=\"prog\"><rhs>a 'c'</rhs><action>add (\"prog\");</action><rhs>'d' a error</rhs><action>add (\"d\");</action></grammar>" +
                                           "<grammar rule=\"a\"><rhs>'1' ';'</rhs><action>add (\"a\");</action><rhs>error ';'</rhs><action>add (\"bad\");</action></grammar>");
        check (parser, "1;c", 0, "a", "prog");
        check (parser, "b;c", 0, "error b", "bad", "prog");
        check (parser, "b;\u0001;c", 0, "error b", "bad", "error \u0001", "bad", "prog");
        check (parser, "1;\u0001;c", 0, "error \u0001", "a", "bad", "prog");
        // the same as for a token that the grammar does not use
        check (parser, "b;x;c", 0, "error b", "bad", "error x", "bad", "prog");
    }

    /**
     * A lexer can return the error token to start the error recovery, also with
     * the default yyParseError, which stops for a token that the grammar does
     * not use.
     */
    @Test
    public void testErrorTokenFromLexer () throws Exception
    {
        for (String table : new String[]{ "ecs", "compressed" })
        {
            File dir = new File (m_folder, "lexer" + table);
            Assertions.assertTrue (dir.mkdir ());
            File file = new File (dir, "parser.xcc");
            String text = "<cookcc><lexer><rule><pattern>[a;]</pattern><action>return yyText ().charAt (0);</action></rule>" +
                          "<rule><pattern>#</pattern><action>return 1;</action></rule>" +
                          "<rule><pattern>[2-4]</pattern><action>return yyText ().charAt (0) - '0';</action></rule>" +
                          "<rule><pattern>.|\\n</pattern><action>return yyText ().charAt (0);</action></rule>" +
                          "<rule><pattern>&lt;&lt;EOF>></pattern><action>return 0;</action></rule></lexer>" +
                          "<parser table=\"" + table + "\"><grammar rule=\"s\"><rhs>t</rhs><rhs>s t</rhs></grammar>" +
                          "<grammar rule=\"t\"><rhs>'a' ';'</rhs><action>out.add (\"good\");</action><rhs>error ';'</rhs><action>out.add (\"bad\");</action></grammar></parser>" +
                          "<code>public java.util.List&lt;String&gt; out = new java.util.ArrayList&lt;String&gt; ();</code></cookcc>";
            Files.write (file.toPath (), text.getBytes ("UTF-8"));
            GeneratedCode parser = GeneratedCode.generate (GeneratedCode.parseXml (file), dir, "LexerErrorParser");
            check (parser, "a;#;a;", 0, "good", "bad", "good");
            check (parser, "#;", 0, "bad");
            check (parser, "a#;a;", 0, "bad", "good");
            check (parser, "a###;a;", 0, "bad", "good");
            // the recovery reaches the end of the input
            check (parser, "a;#", 1, "good");
            // the grammar does not use these at all
            for (String input : new String[]{ "x", "2", "3", "4" })
            {
                check (parser, input + ";a;", 1);
            }
        }
    }

    /**
     * Without recovery, and with the default message.
     */
    @Test
    public void testReservedValuesMessage () throws Exception
    {
        for (String table : new String[]{ "ecs", "compressed" })
        {
            for (String recovery : new String[]{ "true", "false" })
            {
                File dir = new File (m_folder, table + recovery);
                Assertions.assertTrue (dir.mkdir ());
                File file = new File (dir, "parser.xcc");
                String text = "<cookcc><lexer><rule><pattern>.|\\n</pattern><action>return yyText ().charAt (0);</action></rule>" +
                              "<rule><pattern>&lt;&lt;EOF>></pattern><action>return 0;</action></rule></lexer>" +
                              "<parser table=\"" + table + "\" recovery=\"" + recovery + "\"><grammar rule=\"s\"><rhs>'a'</rhs></grammar></parser>" +
                              (recovery.equals ("true") ? "<code>public String message; " +
                              "protected boolean isUnhandledTerminal2 (int token) { message = yyGetErrorMessage (token); return isUnhandledTerminal (token); }</code>" : "") +
                              "</cookcc>";
                Files.write (file.toPath (), text.getBytes ("UTF-8"));
                GeneratedCode parser = GeneratedCode.generate (GeneratedCode.parseXml (file), dir, "ReservedParser");
                Assertions.assertEquals (0, parser.newInstance ().parse ("a"));
                for (char ch = 1; ch <= 4; ++ch)
                {
                    Assertions.assertEquals (1, parser.newInstance ().parse ("" + ch));
                    Assertions.assertEquals (1, parser.newInstance ().parse (ch + "a"));
                    Assertions.assertEquals (1, parser.newInstance ().parse ("a" + ch));
                    if (recovery.equals ("true"))
                    {
                        GeneratedCode code = parser.newInstance ();
                        Method method = code.getInstance ().getClass ().getDeclaredMethod ("isUnhandledTerminal2", int.class);
                        method.setAccessible (true);
                        // 1 is the error token, so the default yyParseError lets the parser recover
                        Assertions.assertEquals (ch != 1, method.invoke (code.getInstance (), (int)ch));
                        Assertions.assertEquals ("syntax error: unexpected '\\x" + (int)ch + "'", code.getField ("message"));
                    }
                }
            }
        }
    }
}
