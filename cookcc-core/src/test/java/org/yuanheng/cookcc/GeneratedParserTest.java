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
import java.lang.reflect.Method;
import java.util.*;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedClass;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

/**
 * Tests the behavior of generated parsers: precedence and associativity
 * (grammars/calc.xcc) and error recovery (grammars/lines.xcc).  Every test
 * runs with each parser table format, with and without default reductions.
 *
 * @author  Heng Yuan
 */
@ParameterizedClass (name = "{0} table, defaultreduce={1}")
@MethodSource ("parameters")
public class GeneratedParserTest
{
    @TempDir
    public static File s_folder;

    /** The compiled parser for each grammar and parameter combination, generated once. */
    private static final Map<String, GeneratedCode> s_parsers = new HashMap<String, GeneratedCode> ();

    public static List<Arguments> parameters ()
    {
        List<Arguments> list = new ArrayList<Arguments> ();
        for (String table : new String[] { "ecs", "compressed" })
        {
            list.add (Arguments.of (table, Boolean.FALSE));
            list.add (Arguments.of (table, Boolean.TRUE));
        }
        return list;
    }

    private static File newFolder () throws IOException
    {
        File dir = File.createTempFile ("dir", "", s_folder);
        if (!dir.delete () || !dir.mkdir ())
        {
            throw new IOException ("Unable to create folder " + dir);
        }
        return dir;
    }

    private final String m_table;
    private final boolean m_defaultReduce;

    public GeneratedParserTest (String table, Boolean defaultReduce)
    {
        m_table = table;
        m_defaultReduce = defaultReduce.booleanValue ();
    }

    /**
     * Returns a new instance of the parser generated from the grammar for this
     * parameter combination.  The code is generated and compiled once.
     */
    private GeneratedCode parser (String grammar) throws Exception
    {
        String key = grammar + "/" + m_table + "/" + m_defaultReduce;
        GeneratedCode parser = s_parsers.get (key);
        if (parser == null)
        {
            String[] options = m_defaultReduce ? new String[] { "-parsertable", m_table, "-defaultreduce" }
                                               : new String[] { "-parsertable", m_table };
            String className = grammar.substring (0, 1).toUpperCase () + grammar.substring (1, grammar.indexOf ('.')) + "Parser";
            parser = GeneratedCode.generate (GeneratedCode.parseXml (GeneratedCode.grammar (grammar)),
                                             newFolder (), className, options);
            s_parsers.put (key, parser);
        }
        return parser.newInstance ();
    }

    private int calc (String input) throws Exception
    {
        GeneratedCode parser = parser ("calc.xcc");
        Assertions.assertEquals (0, parser.parse (input), "yyParse (\"" + input + "\")");
        return ((Integer)parser.getField ("result")).intValue ();
    }

    private int calcStatus (String input) throws Exception
    {
        return parser ("calc.xcc").parse (input);
    }

    @Test
    public void testSingleNumber () throws Exception
    {
        Assertions.assertEquals (42, calc ("42"));
    }

    @Test
    public void testPrecedence () throws Exception
    {
        Assertions.assertEquals (7, calc ("1 + 2 * 3"));
        Assertions.assertEquals (5, calc ("1 * 2 + 3"));
        Assertions.assertEquals (19, calc ("1 + 2 ^ 3 * 2 + 2"));
    }

    @Test
    public void testParentheses () throws Exception
    {
        Assertions.assertEquals (9, calc ("(1 + 2) * 3"));
        Assertions.assertEquals (2, calc ("((((2))))"));
    }

    @Test
    public void testLeftAssociativity () throws Exception
    {
        Assertions.assertEquals (3, calc ("8 - 3 - 2"));
        Assertions.assertEquals (2, calc ("16 / 4 / 2"));
    }

    @Test
    public void testRightAssociativity () throws Exception
    {
        // 2 ^ (3 ^ 2), not (2 ^ 3) ^ 2 = 64.
        Assertions.assertEquals (512, calc ("2 ^ 3 ^ 2"));
    }

    @Test
    public void testPrecOverride () throws Exception
    {
        // '-' expr uses the precedence of UMINUS, which is higher than '^'.
        Assertions.assertEquals (4, calc ("-2 ^ 2"));
        Assertions.assertEquals (-6, calc ("2 * -3"));
        Assertions.assertEquals (5, calc ("- -5"));
        Assertions.assertEquals (-1, calc ("-3 + 2"));
    }

    @Test
    public void testSyntaxErrors () throws Exception
    {
        Assertions.assertEquals (1, calcStatus ("1 +"));
        Assertions.assertEquals (1, calcStatus ("(1"));
        Assertions.assertEquals (1, calcStatus (")"));
        Assertions.assertEquals (1, calcStatus ("1 2"));
        Assertions.assertEquals (1, calcStatus (""));
    }

    @Test
    public void testLexerErrorPropagates () throws Exception
    {
        try
        {
            calcStatus ("1 + x");
            Assertions.fail ("Expected an IOException from the lexer action.");
        }
        catch (IOException ex)
        {
            Assertions.assertEquals ("Illegal character: x", ex.getMessage ());
        }
    }

    @Test
    public void testParserCanBeReused () throws Exception
    {
        GeneratedCode parser = parser ("calc.xcc");
        Assertions.assertEquals (0, parser.parse ("1 + 1"));
        Assertions.assertEquals (2, ((Integer)parser.getField ("result")).intValue ());
        // The parser stays in its accepted state until reset () is called.
        parser.call ("reset");
        Assertions.assertEquals (0, parser.parse ("3 * 3"));
        Assertions.assertEquals (9, ((Integer)parser.getField ("result")).intValue ());
    }

    /**
     * A symbol can be empty without an empty rule of its own, if all the
     * symbols in one of its rules can be empty.
     */
    @Test
    public void testEmptySymbols () throws Exception
    {
        for (String input : new String[] { ";;;", "mn;;n;", ";m;mn;", "n;n;;" })
        {
            GeneratedCode parser = parser ("empty.xcc");
            Assertions.assertEquals (0, parser.parse (input), input);
            Assertions.assertEquals (3, ((Integer)parser.getField ("statements")).intValue (), input);
        }
    }

    /**
     * Tokens declared with escapes, such as {@code '\\\\'}, are the same tokens
     * as the characters, with the precedence of their declaration.
     */
    @Test
    public void testEscapedTokens () throws Exception
    {
        GeneratedCode parser = parser ("escapes.xcc");
        Assertions.assertEquals (0, parser.parse ("x\\x'x\\x\nxAx\n"));
        Assertions.assertEquals (list ("((x\\(x'x))\\x)", "(xAx)"), parser.getOut ());
    }

    @Test
    public void testErrorRecovery () throws Exception
    {
        GeneratedCode parser = parser ("lines.xcc");
        Assertions.assertEquals (0, parser.parse ("1 + 1\n2 +\n3\n+ 4\n5 + 5 + 5\n"));
        Assertions.assertEquals (list ("2", "error", "3", "error", "15"), parser.getOut ());
    }

    /**
     * A token value from yyLex that the grammar does not know, such as one
     * above the largest terminal or below zero, is a syntax error, not an
     * ArrayIndexOutOfBoundsException.  The default yyParseError treats it as
     * fatal, like any unhandled terminal.
     */
    @Test
    public void testUnknownTokenValue () throws Exception
    {
        for (String input : new String[] { "1\n#\n", "1\n~\n", "#", "1 + ~\n" })
        {
            int status = parser ("lines.xcc").parse (input);
            Assertions.assertEquals (1, status, input);
        }
    }

    /**
     * Parses the input and returns the lines printed to System.err.
     */
    private List<String> messages (String grammar, String input) throws Exception
    {
        GeneratedCode parser = parser (grammar);
        PrintStream err = System.err;
        ByteArrayOutputStream bytes = new ByteArrayOutputStream ();
        System.setErr (new PrintStream (bytes, true, "UTF-8"));
        try
        {
            parser.parse (input);
        }
        finally
        {
            System.setErr (err);
        }
        String text = bytes.toString ("UTF-8");
        return text.isEmpty () ? list () : Arrays.asList (text.split ("\\r?\\n"));
    }

    @Test
    public void testDefaultMessage () throws Exception
    {
        Assertions.assertEquals (list ("syntax error: unexpected end of input, expecting '(', '-' or NUMBER"),
                                 messages ("calc.xcc", "1 +"));
        // more than five tokens are possible after a number
        Assertions.assertEquals (list ("syntax error: unexpected NUMBER"), messages ("calc.xcc", "(1 2"));
        Assertions.assertEquals (list (), messages ("calc.xcc", "(1 + 2) * 3"));
        // one message for each error when the parser recovers
        Assertions.assertEquals (list ("syntax error: unexpected '\\n', expecting NUMBER",
                                       "syntax error: unexpected '+', expecting NUMBER or end of input"),
                                 messages ("lines.xcc", "1 + 1\n2 +\n3\n+ 4\n5\n"));
        Assertions.assertEquals (list ("syntax error: unexpected token 100000, expecting '\\n' or '+'"),
                                 messages ("lines.xcc", "1#\n"));
    }

    /**
     * Every token in the capture list is kept with the next token, in order.
     */
    @Test
    public void testCaptureList () throws Exception
    {
        GeneratedCode parser = parser ("capture.xcc");
        Assertions.assertEquals (0, parser.parse ("a (x) b {y} c # d {p} (q)# e f"));
        Assertions.assertEquals (list ("a", "b(x)", "c{y}", "d#", "e{p}(q)#", "f"), parser.getOut ());
    }

    /**
     * The messages show the readable names of tokens, and list a name that two
     * tokens share once.
     */
    @Test
    public void testTokenNames () throws Exception
    {
        Assertions.assertEquals (list (), messages ("names.xcc", "1 + 2.5\n"));
        Assertions.assertEquals (list ("syntax error: unexpected '\\n', expecting number",
                                       "syntax error: unexpected \"plus\" sign, expecting number or end of input"),
                                 messages ("names.xcc", "1 +\n+ 2\n"));
    }

    /**
     * Parses the input up to its end, without telling the parser that it ended:
     * the lexer throws an exception on the "?" after it.
     *
     * @return  the parser, or null if it found a syntax error.
     */
    private GeneratedCode parsePrefix (String input) throws Exception
    {
        GeneratedCode parser = parser ("calc.xcc");
        PrintStream err = System.err;
        System.setErr (new PrintStream (new ByteArrayOutputStream ()));
        try
        {
            parser.parse (input + "?");
            return null;
        }
        catch (IOException ex)
        {
            return parser;
        }
        finally
        {
            System.setErr (err);
        }
    }

    /**
     * Checks yyGetExpectedTokens against the parser itself: a token is
     * expected if the parser can read it after the same input.
     */
    @Test
    public void testExpectedTokens () throws Exception
    {
        String operators = "()*+-/^";
        for (String input : new String[] { "", "1", "(", "(1", "(1 + 2", "((1 * -2) ^ 3", "1 + ", "-", "- 1", "(1)", "((1))", "1 - (2", "2 ^ 3 * 1" })
        {
            List<Integer> expected = new ArrayList<Integer> ();
            if (messages ("calc.xcc", input).isEmpty ())
            {
                expected.add (0);
            }
            for (char ch : operators.toCharArray ())
            {
                if (parsePrefix (input + " " + ch) != null)
                {
                    expected.add ((int)ch);
                }
            }
            if (parsePrefix (input + " 1") != null)
            {
                expected.add (256);    // NUMBER
            }

            Object instance = parsePrefix (input).getInstance ();
            Method method = instance.getClass ().getDeclaredMethod ("yyGetExpectedTokens");
            method.setAccessible (true);
            List<Integer> tokens = new ArrayList<Integer> ();
            for (int token : (int[])method.invoke (instance))
            {
                tokens.add (token);
            }
            Assertions.assertEquals (expected, tokens, input);
        }
    }

    @Test
    public void testNoErrors () throws Exception
    {
        GeneratedCode parser = parser ("lines.xcc");
        Assertions.assertEquals (0, parser.parse ("1\n2 + 3\n"));
        Assertions.assertEquals (list ("1", "5"), parser.getOut ());
    }

    @Test
    public void testEmptyInputIsValid () throws Exception
    {
        GeneratedCode parser = parser ("lines.xcc");
        Assertions.assertEquals (0, parser.parse (""));
        Assertions.assertEquals (list (), parser.getOut ());
    }

    /**
     * The end of the input has to follow the start symbol, also if the action
     * of its rule returns before the parser reads any further.
     */
    @Test
    public void testStartRuleReturns () throws Exception
    {
        Assertions.assertEquals (7, parser ("startreturn.xcc").parse ("a"));
        Assertions.assertEquals (7, parser ("startreturn.xcc").parse ("aaa"));
        for (String input : new String[] { "", "b", "ab", "aab", "aba" })
        {
            Assertions.assertEquals (1, parser ("startreturn.xcc").parse (input), "yyParse (\"" + input + "\")");
        }
    }
}
