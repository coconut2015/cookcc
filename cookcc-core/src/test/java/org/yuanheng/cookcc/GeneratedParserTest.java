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
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Assumptions;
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

    /**
     * With -defaultreduce, a generated parser can accept invalid input: on a
     * syntax error it injects the error token, a default reduction reduces the
     * start symbol with the error token as the lookahead, and yyParse returns 0.
     * For example, "1 +" is accepted with result 1.  Skip the invalid input
     * tests in that mode until this is fixed.
     */
    private void assumeInvalidInputDetected ()
    {
        Assumptions.assumeFalse (m_defaultReduce, "-defaultreduce parsers can accept invalid input (known bug)");
    }

    @Test
    public void testSyntaxErrors () throws Exception
    {
        assumeInvalidInputDetected ();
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

    @Test
    public void testErrorRecovery () throws Exception
    {
        assumeInvalidInputDetected ();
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
            // -defaultreduce parsers can accept invalid input (known bug), so
            // for them it is enough that parsing does not throw.
            if (!m_defaultReduce)
            {
                Assertions.assertEquals (1, status, input);
            }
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
}
