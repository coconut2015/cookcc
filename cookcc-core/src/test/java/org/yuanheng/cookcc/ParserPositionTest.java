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

import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedClass;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

/**
 * Tests the symbol positions of a parser with the position option
 * (grammars/positions-parser.xcc), with each parser table format.
 *
 * @author  Heng Yuan
 */
@ParameterizedClass (name = "{0} table, defaultreduce={1}")
@MethodSource ("parameters")
public class ParserPositionTest
{
    @TempDir
    public static File s_folder;

    /** The compiled parser for each parameter combination, generated once. */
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

    private final String m_table;
    private final boolean m_defaultReduce;

    public ParserPositionTest (String table, Boolean defaultReduce)
    {
        m_table = table;
        m_defaultReduce = defaultReduce.booleanValue ();
    }

    /**
     * Returns a new instance of the parser for this parameter combination.  The
     * code is generated and compiled the first time only.
     */
    private GeneratedCode parser () throws Exception
    {
        String key = m_table + "-" + m_defaultReduce;
        GeneratedCode parser = s_parsers.get (key);
        if (parser == null)
        {
            File dir = new File (s_folder, key);
            if (!dir.mkdir ())
            {
                throw new IOException ("Unable to create folder " + dir);
            }
            String[] options = m_defaultReduce ? new String[] { "-parsertable", m_table, "-defaultreduce" }
                                               : new String[] { "-parsertable", m_table };
            parser = GeneratedCode.generate (GeneratedCode.parseXml (GeneratedCode.grammar ("positions-parser.xcc")),
                                             dir, "PositionParser", options);
            s_parsers.put (key, parser);
        }
        return parser.newInstance ();
    }

    @SuppressWarnings ("unchecked")
    private static List<Object[]> getSymbols (GeneratedCode parser) throws Exception
    {
        return (List<Object[]>)parser.getField ("symbols");
    }

    /**
     * Gets the positions recorded for a symbol, in the order of the reductions.
     *
     * @param   name    the rule name, followed by the number of a symbol in it if
     *                  it is not for the whole rule.
     */
    private static List<String> getPositions (GeneratedCode parser, String name) throws Exception
    {
        List<String> list = new ArrayList<String> ();
        for (Object[] symbol : getSymbols (parser))
        {
            if (name.equals (symbol[7]))
            {
                list.add (symbol[1] + ":" + symbol[2] + "@" + symbol[3] + "-" + symbol[4] + ":" + symbol[5] + "@" + symbol[6]);
            }
        }
        return list;
    }

    /**
     * Formats the position of a character by counting from the start of the input.
     */
    private static String position (String input, int offset)
    {
        String before = input.substring (0, offset);
        return before.replaceAll ("[^\n]", "").length () + 1 + ":" + (offset - before.lastIndexOf ('\n'));
    }

    /**
     * Checks that the position of each symbol is that of its text in the input.
     */
    private static void check (GeneratedCode parser, String input) throws Exception
    {
        for (Object[] symbol : getSymbols (parser))
        {
            String message = symbol[7] + " in " + input;
            int start = ((Integer)symbol[3]).intValue ();
            int end = ((Integer)symbol[6]).intValue ();
            Assertions.assertEquals (position (input, start), symbol[1] + ":" + symbol[2], message);
            Assertions.assertEquals (position (input, end), symbol[4] + ":" + symbol[5], message);

            String text = input.substring (start, end);
            Assertions.assertEquals (symbol[8], text.replaceAll ("[ \t\n]", ""), message);
            // no white space before or after it
            Assertions.assertEquals (text.trim (), text, message);
            if (start == end && start > 0)
            {
                // an empty symbol is right after the one before it
                Assertions.assertEquals (-1, " \t\n".indexOf (input.charAt (start - 1)), message);
            }
        }
    }

    private static String space (Random random)
    {
        return new String[] { " ", "\n", "\n\n ", "\t" }[random.nextInt (4)];
    }

    private static void addExpr (StringBuilder buffer, Random random, int depth)
    {
        int type = depth == 0 ? 0 : random.nextInt (4);
        if (type == 0)
        {
            buffer.append (new String[] { "a", "bc", "12" }[random.nextInt (3)]);
        }
        else if (type == 1)
        {
            buffer.append ('(').append (space (random));
            addExpr (buffer, random, depth - 1);
            buffer.append (space (random)).append (')');
        }
        else
        {
            addExpr (buffer, random, depth - 1);
            buffer.append (space (random)).append (type == 2 ? '+' : '*').append (space (random));
            addExpr (buffer, random, depth - 1);
        }
    }

    /**
     * Skips the tests of invalid input, which GeneratedParserTest skips too.
     */
    private void assumeNoDefaultReduce ()
    {
        Assumptions.assumeFalse (m_defaultReduce, "-defaultreduce parsers can accept invalid input (known bug)");
    }

    @Test
    public void testSymbols () throws Exception
    {
        GeneratedCode parser = parser ();
        Assertions.assertEquals (0, parser.parse ("x = 1;\n\n  static y =\n 2 + 3;\n"));
        Assertions.assertEquals (GeneratedCode.list ("1:1@0-1:7@6", "3:3@10-4:8@28"), getPositions (parser, "decl"));
        Assertions.assertEquals (GeneratedCode.list ("1:5@4-1:6@5", "4:2@22-4:3@23", "4:6@26-4:7@27", "4:2@22-4:7@27"), getPositions (parser, "expr"));
        // "public" is missing: an empty spot after the symbol before it
        Assertions.assertEquals (GeneratedCode.list ("1:1@0-1:1@0", "1:7@6-1:7@6"), getPositions (parser, "decl 1"));
        Assertions.assertEquals (GeneratedCode.list ("1:1@0-1:1@0", "3:3@10-3:9@16"), getPositions (parser, "decl 2"));
    }

    @Test
    public void testRandomInputs () throws Exception
    {
        Random random = new Random (97);
        for (int i = 0; i < 200; ++i)
        {
            StringBuilder buffer = new StringBuilder ();
            for (int n = random.nextInt (4); n > 0; --n)
            {
                buffer.append (random.nextBoolean () ? space (random) : "");
                buffer.append (random.nextBoolean () ? "public" + space (random) : "");
                buffer.append (random.nextBoolean () ? "static" + space (random) : "");
                buffer.append ("x").append (space (random)).append ("=");
                addExpr (buffer, random, 3);
                buffer.append (space (random)).append (";");
            }
            String input = buffer.toString ();
            GeneratedCode parser = parser ();
            Assertions.assertEquals (0, parser.parse (input), input);
            check (parser, input);
        }
    }

    @Test
    public void testErrors () throws Exception
    {
        assumeNoDefaultReduce ();
        GeneratedCode parser = parser ();
        Assertions.assertEquals (0, parser.parse ("a = 1;\n b = 2\n + ) c;\nd = ;e = 3;"));

        @SuppressWarnings ("unchecked")
        List<String> errors = (List<String>)parser.getField ("errors");
        Assertions.assertEquals (2, errors.size ());
        Assertions.assertTrue (errors.get (0).startsWith ("line 3, column 4: syntax error: unexpected ')'"), errors.get (0));
        Assertions.assertTrue (errors.get (1).startsWith ("line 4, column 5: syntax error: unexpected ';'"), errors.get (1));

        // what the parser had read of the rule and what it skipped, up to the ";"
        Assertions.assertEquals (GeneratedCode.list ("2:2@8-3:7@20", "4:1@22-4:4@25"), getPositions (parser, "error 1"));
        Assertions.assertEquals (GeneratedCode.list ("2:2@8-3:8@21", "4:1@22-4:6@27"), getPositions (parser, "error"));
        Assertions.assertEquals (GeneratedCode.list ("1:1@0-1:7@6", "4:6@27-4:12@33"), getPositions (parser, "decl"));
    }

    @Test
    public void testErrorAtTheStart () throws Exception
    {
        assumeNoDefaultReduce ();
        // nothing is skipped
        GeneratedCode parser = parser ();
        Assertions.assertEquals (0, parser.parse ("\n ;"));
        Assertions.assertEquals (GeneratedCode.list ("2:2@2-2:2@2"), getPositions (parser, "error 1"));
        Assertions.assertEquals (GeneratedCode.list ("2:2@2-2:3@3"), getPositions (parser, "error"));
    }

    @Test
    public void testInputName () throws Exception
    {
        assumeNoDefaultReduce ();
        GeneratedCode parser = parser ();
        Object instance = parser.getInstance ();
        instance.getClass ().getMethod ("setInput", InputStream.class, String.class)
                .invoke (instance, new ByteArrayInputStream ("a = 1; b".getBytes ("US-ASCII")), "test.txt");
        Assertions.assertEquals (1, parser.call ("yyParse"));
        for (Object[] symbol : getSymbols (parser))
        {
            Assertions.assertEquals ("test.txt", symbol[0]);
        }
        Assertions.assertEquals (GeneratedCode.list ("test.txt: line 1, column 9: syntax error: unexpected end of input, expecting '='"),
                                 parser.getField ("errors"));
    }
}
