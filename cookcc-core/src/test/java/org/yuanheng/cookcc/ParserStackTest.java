/*
 * Copyright (c) 2026-2027, Heng Yuan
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
import java.io.IOException;
import java.lang.reflect.Field;
import java.util.HashMap;
import java.util.Map;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedClass;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * Tests the stack of the generated parser (grammars/parserstack.xcc): that it
 * grows, that a parser can go on after yyParse () ended, and that actions cannot
 * read past their rule.
 *
 * @author  Heng Yuan
 */
@ParameterizedClass (name = "{0} table")
@ValueSource (strings = { "ecs", "compressed" })
public class ParserStackTest
{
    /** Around the size that the stack starts with, and after it grew more than once. */
    private static final int[] DEPTHS = { 1, 2, 3, 62, 63, 64, 123, 124, 125, 126, 127, 128, 129, 130, 254, 255, 256, 257, 1000 };

    @TempDir
    public static File s_folder;

    /** The compiled parser for each table format, generated once. */
    private static final Map<String, GeneratedCode> s_parsers = new HashMap<String, GeneratedCode> ();

    private final String m_table;

    public ParserStackTest (String table)
    {
        m_table = table;
    }

    private GeneratedCode parser () throws Exception
    {
        GeneratedCode parser = s_parsers.get (m_table);
        if (parser == null)
        {
            File folder = new File (s_folder, m_table);
            Assertions.assertTrue (folder.mkdir ());
            parser = GeneratedCode.generate (GeneratedCode.parseXml (GeneratedCode.grammar ("parserstack.xcc")),
                                             folder, "StackParser", "-parsertable", m_table);
            s_parsers.put (m_table, parser);
        }
        return parser.newInstance ();
    }

    private static String repeat (String text, int count)
    {
        StringBuilder buffer = new StringBuilder ();
        for (int i = 0; i < count; ++i)
        {
            buffer.append (text);
        }
        return buffer.toString ();
    }

    /**
     * The stack grows when a token is shifted.  Each parenthesis has captured
     * spaces before it.
     */
    @Test
    public void testDeepShift () throws Exception
    {
        for (int depth : DEPTHS)
        {
            GeneratedCode parser = parser ();
            Assertions.assertEquals (0, parser.parse (repeat (" (", depth) + "a" + repeat ("  )", depth) + ";"));
            Assertions.assertEquals ("a" + repeat ("12", depth) + "@2-" + (5 * depth + 2), parser.getField ("result"), "depth " + depth);
        }
    }

    /**
     * The stack grows when an empty rule is reduced.  The value of the last
     * item is read first.
     */
    @Test
    public void testDeepEmptyRule () throws Exception
    {
        for (int depth : DEPTHS)
        {
            GeneratedCode parser = parser ();
            Assertions.assertEquals (0, parser.parse ("[" + repeat (" b", depth) + "]"));
            Assertions.assertEquals (repeat ("b", depth) + "." + repeat ("1", depth) + "@3-" + (2 * depth + 2), parser.getField ("result"), "depth " + depth);
        }
    }

    /**
     * An error deep in the stack removes all of it down to the start.
     */
    @Test
    public void testDeepError () throws Exception
    {
        for (int depth : DEPTHS)
        {
            GeneratedCode parser = parser ();
            Assertions.assertEquals (0, parser.parse (repeat ("(", depth) + ")+;"));
            Assertions.assertEquals ("error@1-" + (depth + 3) + " $ error ';'", parser.getField ("result"), "depth " + depth);
        }
    }

    /**
     * A second call goes on after the action that ended the first one, with
     * the symbols that are still on the stack.
     */
    @Test
    public void testGoOnAfterReturn () throws Exception
    {
        GeneratedCode parser = parser ();
        // the call after a return reduces the same rule again
        Assertions.assertEquals (5, parser.parse ("a; ?"));
        Assertions.assertEquals ("a@1-2", parser.getField ("result"));
        Assertions.assertEquals (5, parser.call ("yyParse"));
    }

    /**
     * An exception from the lexer loses no symbols, so another call goes on
     * after the character that caused it.
     */
    @Test
    public void testGoOnAfterException () throws Exception
    {
        GeneratedCode parser = parser ();
        Assertions.assertThrows (IOException.class, () -> parser.parse ("((a!));"));
        Assertions.assertEquals (0, parser.call ("yyParse"));
        Assertions.assertEquals ("a@1-7", parser.getField ("result"));
    }

    /**
     * The captured tokens before the exception are not lost: they belong to the
     * next token, together with the ones after the exception.
     */
    @Test
    public void testCapturedTokensAfterException () throws Exception
    {
        GeneratedCode parser = parser ();
        Assertions.assertThrows (IOException.class, () -> parser.parse ("  ! (a   !!  );"));
        Assertions.assertThrows (IOException.class, () -> parser.call ("yyParse"));
        Assertions.assertThrows (IOException.class, () -> parser.call ("yyParse"));
        Assertions.assertEquals (0, parser.call ("yyParse"));
        Assertions.assertEquals ("a2132@5-15", parser.getField ("result"));
    }

    /**
     * The tokens captured before an exception are not for the input after
     * reset ().
     */
    @Test
    public void testCapturedTokensAfterReset () throws Exception
    {
        GeneratedCode parser = parser ();
        Assertions.assertThrows (IOException.class, () -> parser.parse ("  !(a);"));
        parser.call ("reset");
        Assertions.assertEquals (0, parser.parse ("(b );"));
        Assertions.assertEquals ("b1@1-5", parser.getField ("result"));
    }

    /**
     * The next token is already read when an action ends the parser.  Another
     * call goes on with it, with its value, position and captured tokens.
     */
    @Test
    public void testNextTokenAfterReturn () throws Exception
    {
        GeneratedCode parser = parser ();
        Assertions.assertEquals (6, parser.parse ("#  a"));
        Assertions.assertNull (parser.getField ("result"));
        Assertions.assertEquals (0, parser.call ("yyParse"));
        Assertions.assertEquals ("a@4-5 2", parser.getField ("result"));
    }

    @Test
    public void testNextTokenAfterException () throws Exception
    {
        GeneratedCode parser = parser ();
        Assertions.assertThrows (IOException.class, () -> parser.parse ("*  a"));
        Assertions.assertNull (parser.getField ("result"));
        Assertions.assertEquals (0, parser.call ("yyParse"));
        Assertions.assertEquals ("a@4-5 2", parser.getField ("result"));
    }

    /**
     * The tokens after the one that was already read are not lost either.
     */
    @Test
    public void testMoreTokensAfterReturn () throws Exception
    {
        GeneratedCode parser = parser ();
        Assertions.assertEquals (6, parser.parse ("#a b;"));
        Assertions.assertEquals (0, parser.call ("yyParse"));
        Assertions.assertEquals ("b@4-5", parser.getField ("result"));
    }

    /**
     * An action can drop the next token.  The parser reads another one, which
     * it shifts right away or finds to be an error.
     */
    @Test
    public void testDroppedNextToken () throws Exception
    {
        GeneratedCode parser = parser ();
        Assertions.assertEquals (0, parser.parse ("&a b"));
        Assertions.assertEquals ("b@4-5 1", parser.getField ("result"));

        GeneratedCode other = parser ();
        Assertions.assertEquals (0, other.parse ("&a );"));
        Assertions.assertEquals ("error@1-5 $ error ';'", other.getField ("result"));
    }

    /**
     * debugParser () can be overridden, so it finds the next token too, and the
     * parser can go on after it threw an exception.
     */
    @Test
    public void testNextTokenInDebugParser () throws Exception
    {
        File folder = new File (s_folder, m_table + "debug");
        Assertions.assertTrue (folder.mkdir ());
        GeneratedCode parser = GeneratedCode.generate (GeneratedCode.parseXml (GeneratedCode.grammar ("debugparser.xcc")),
                                                       folder, "DebugParser", "-debug", "-parsertable", m_table);
        parser.call ("peek");
        Assertions.assertEquals ("a b a@3 1 b@4", parser.getField ("m_result"));
        GeneratedCode other = parser.newInstance ();
        other.call ("stopOnce");
        Assertions.assertEquals ("stopped 0 a b a@3 1 b@4", other.getField ("m_result"));
    }

    /**
     * After reset (), nothing is left of an input that ended in the middle.
     */
    @Test
    public void testReset () throws Exception
    {
        GeneratedCode parser = parser ();
        for (String input : new String[] { repeat ("(", 300), "((a;b", "?", "[a b" })
        {
            Assertions.assertNotEquals (0, parser.parse (input), input);
            parser.call ("reset");
            Assertions.assertEquals (0, parser.parse ("(b);"), input);
            Assertions.assertTrue (parser.getField ("result").toString ().startsWith ("b@"), input);
            parser.call ("reset");
        }
    }

    /**
     * The parser does not keep the values of symbols that are not on the stack
     * any more, whether they were reduced or removed by the error recovery.
     */
    @Test
    public void testValuesReleased () throws Exception
    {
        for (String input : new String[] { "[ a b c d]?", "( ( (a) ) );?", "( a b ) ;?", "[ a b );?", "a ; b;?" })
        {
            GeneratedCode parser = parser ();
            Assertions.assertEquals (5, parser.parse (input), input);
            int top = ((Integer)getPrivate (parser, "m_yyTop")).intValue ();
            for (String name : new String[] { "m_yyValues", "m_yyCaptures", "m_yyStarts", "m_yyEnds" })
            {
                Object[] array = (Object[])getPrivate (parser, name);
                for (int i = top + 1; i < array.length; ++i)
                {
                    Assertions.assertNull (array[i], input + " " + name + " " + i);
                }
            }
            parser.call ("reset");
            for (String name : new String[] { "m_yyTokenValue", "m_yyTokenCaptures", "m_yyTokenStart", "m_yyTokenEnd" })
            {
                Assertions.assertNull (getPrivate (parser, name), input + " " + name);
            }
            for (String name : new String[] { "m_yyValues", "m_yyCaptures", "m_yyStarts", "m_yyEnds" })
            {
                for (Object value : (Object[])getPrivate (parser, name))
                {
                    Assertions.assertNull (value, input + " " + name);
                }
            }
        }
    }

    private static Object getPrivate (GeneratedCode parser, String name) throws Exception
    {
        Field field = parser.getInstance ().getClass ().getDeclaredField (name);
        field.setAccessible (true);
        return field.get (parser.getInstance ());
    }

    /**
     * An action can change the next token, and the parser goes on with the
     * new one.
     */
    @Test
    public void testChangedLookahead () throws Exception
    {
        for (String input : new String[] { "%x", "%y" })
        {
            GeneratedCode parser = parser ();
            Assertions.assertEquals (0, parser.parse (input), input);
            Assertions.assertEquals ("y", parser.getField ("result"), input);
        }
    }

    /**
     * A symbol after the last one of the rule is an error, although the stack
     * can have old entries there.
     */
    @Test
    public void testSymbolAfterRule () throws Exception
    {
        for (String input : new String[] { "$a", "^a", "~a" })
        {
            GeneratedCode parser = parser ();
            IndexOutOfBoundsException error = Assertions.assertThrows (IndexOutOfBoundsException.class, () -> parser.parse ("((((c))));" + input));
            Assertions.assertEquals ("symbol 3 of a rule with 2", error.getMessage (), input);
        }
    }
}
