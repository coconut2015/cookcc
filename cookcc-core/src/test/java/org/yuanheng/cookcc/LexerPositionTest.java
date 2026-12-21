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

import java.io.*;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedClass;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.yuanheng.cookcc.doc.Document;

/**
 * Tests the token positions of a lexer with the position option
 * (grammars/positions.xcc), with different tables, line modes and inputs.
 *
 * @author  Heng Yuan
 */
@ParameterizedClass (name = "table={0}, eob={1}, linemode={2}, unicode={3}")
@MethodSource ("parameters")
public class LexerPositionTest
{
    private static final String MAIN = "main";

    /** The pieces that the random inputs are made of. */
    private static final String[] PIECES =
    {
        "ab", "c", " ", "\n", "\n\n", "\t", "\r\n", "\r", "12", "3\n", "4\nd", "%%5", "%%\n\n6", "%%",
        "<a\nb\n>", "<\n", ">", "@\nx", "@xy", "@\n\n\n", "@", ";", "#"
    };

    @TempDir
    public static File s_folder;

    /** The compiled lexer for each parameter combination, generated once. */
    private static final Map<String, GeneratedCode> s_lexers = new HashMap<String, GeneratedCode> ();

    public static List<Arguments> parameters ()
    {
        List<Arguments> list = new ArrayList<Arguments> ();
        for (Boolean lineMode : new Boolean[] { Boolean.FALSE, Boolean.TRUE })
        {
            for (Boolean unicode : new Boolean[] { Boolean.FALSE, Boolean.TRUE })
            {
                list.add (Arguments.of ("ecs", "off", lineMode, unicode));
                list.add (Arguments.of ("compressed", "on", lineMode, unicode));
            }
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
    private final String m_eob;
    private final boolean m_lineMode;
    private final boolean m_unicode;
    /** The content of each input by its name. */
    private final Map<String, String> m_inputs = new HashMap<String, String> ();

    public LexerPositionTest (String table, String eob, Boolean lineMode, Boolean unicode)
    {
        m_table = table;
        m_eob = eob;
        m_lineMode = lineMode.booleanValue ();
        m_unicode = unicode.booleanValue ();
    }

    /**
     * Returns a new instance of the lexer for this parameter combination.
     * The code is generated and compiled the first time only.
     */
    private GeneratedCode lexer () throws Exception
    {
        String key = m_table + "/" + m_eob + "/" + m_lineMode + "/" + m_unicode;
        GeneratedCode lexer = s_lexers.get (key);
        if (lexer == null)
        {
            Document doc = GeneratedCode.parseXml (GeneratedCode.grammar ("positions.xcc"));
            doc.getLexer ().setLineMode (m_lineMode);
            List<String> options = new ArrayList<String> ();
            options.add ("-lexertable");
            options.add (m_table);
            options.add ("-eob");
            options.add (m_eob);
            if (m_unicode)
            {
                options.add ("-unicode");
            }
            lexer = GeneratedCode.generate (doc, newFolder (), "PositionLexer", options.toArray (new String[options.size ()]));
            s_lexers.put (key, lexer);
        }
        return lexer.newInstance ();
    }

    /**
     * Calls a public method of the lexer.
     */
    private static Object invoke (GeneratedCode lexer, String name, Class<?>[] types, Object... args) throws Exception
    {
        Object instance = lexer.getInstance ();
        return instance.getClass ().getMethod (name, types).invoke (instance, args);
    }

    private void setInput (GeneratedCode lexer, String text, String name) throws Exception
    {
        Object input;
        if (m_unicode)
        {
            input = new StringReader (text);
        }
        else
        {
            input = new ByteArrayInputStream (text.getBytes ("ISO-8859-1"));
        }
        invoke (lexer, "setInput", new Class<?>[] { m_unicode ? Reader.class : InputStream.class, String.class }, input, name);
    }

    @SuppressWarnings ("unchecked")
    private static List<Object[]> getTokens (GeneratedCode lexer) throws Exception
    {
        return (List<Object[]>)lexer.getField ("tokens");
    }

    @SuppressWarnings ("unchecked")
    private static List<Object[]> getAfter (GeneratedCode lexer) throws Exception
    {
        return (List<Object[]>)lexer.getField ("after");
    }

    /**
     * Gets the current token from the lexer in the form that the grammar records it.
     */
    private static String currentToken (GeneratedCode lexer) throws Exception
    {
        Class<?>[] none = new Class<?>[0];
        StringBuilder buffer = new StringBuilder ();
        for (String method : new String[] { "yyInputName", "yyLine", "yyColumn", "yyOffset", "yyEndLine", "yyEndColumn", "yyEndOffset" })
        {
            buffer.append (invoke (lexer, method, none)).append (' ');
        }
        return buffer.toString ();
    }

    private static String toString (Object[] token)
    {
        StringBuilder buffer = new StringBuilder ();
        for (int i = 0; i < 7; ++i)
        {
            buffer.append (token[i]).append (' ');
        }
        return buffer.toString ();
    }

    /**
     * Writes the included files and scans MAIN to its end.
     *
     * @param   bufferSize
     *          the buffer size, or 0 for the default one.
     * @return  the lexer at the end of the input.
     */
    private GeneratedCode scan (int bufferSize) throws Exception
    {
        File dir = newFolder ();
        for (Map.Entry<String, String> entry : m_inputs.entrySet ())
        {
            OutputStream os = new FileOutputStream (new File (dir, entry.getKey ()));
            try
            {
                os.write (entry.getValue ().getBytes ("ISO-8859-1"));
            }
            finally
            {
                os.close ();
            }
        }

        GeneratedCode lexer = lexer ();
        lexer.getInstance ().getClass ().getField ("dir").set (lexer.getInstance (), dir);
        if (bufferSize > 0)
        {
            invoke (lexer, "setBufferSize", new Class<?>[] { int.class }, Integer.valueOf (bufferSize));
        }
        setInput (lexer, m_inputs.get (MAIN), MAIN);
        int token;
        do
        {
            token = lexer.call ("yyLex");
            // the position stays available after yyLex () returns
            List<Object[]> tokens = getTokens (lexer);
            Assertions.assertEquals (toString (tokens.get (tokens.size () - 1)), currentToken (lexer));
        }
        while (token != 0);
        return lexer;
    }

    /**
     * Formats the position of a character by counting from the start of its input.
     */
    private String position (String name, int offset)
    {
        String before = m_inputs.get (name).substring (0, offset);
        int line = 1;
        for (int i = 0; i < offset; ++i)
        {
            if (before.charAt (i) == '\n')
            {
                ++line;
            }
        }
        return line + " " + (offset - before.lastIndexOf ('\n')) + " " + offset + " ";
    }

    private void pushInput (ArrayDeque<Object[]> chars, String name)
    {
        for (int i = m_inputs.get (name).length () - 1; i >= 0; --i)
        {
            chars.push (new Object[] { name, Integer.valueOf (i) });
        }
    }

    /**
     * Checks the recorded tokens against positions counted from the inputs.
     */
    private void check (GeneratedCode lexer) throws Exception
    {
        // the characters left, each with its input and offset
        ArrayDeque<Object[]> chars = new ArrayDeque<Object[]> ();
        pushInput (chars, MAIN);
        List<Object[]> after = getAfter (lexer);
        int changes = 0;
        for (Object[] token : getTokens (lexer))
        {
            String text = (String)token[7];
            String start = MAIN + " " + position (MAIN, m_inputs.get (MAIN).length ());
            String end = position (MAIN, m_inputs.get (MAIN).length ());
            for (int i = 0; i < text.length (); ++i)
            {
                Object[] ch = chars.pop ();
                String name = (String)ch[0];
                int offset = ((Integer)ch[1]).intValue ();
                Assertions.assertEquals (m_inputs.get (name).charAt (offset), text.charAt (i));
                if (i == 0)
                {
                    start = name + " " + position (name, offset);
                }
                // a token ends right after its last character
                end = position (name, offset + 1);
            }
            Assertions.assertEquals (start + end, toString (token), text + " in " + m_inputs);
            if (text.length () > 2 && text.startsWith ("#"))
            {
                // changing the input in the action does not change the position
                // of the token
                Assertions.assertEquals (start + end, toString (after.get (changes++)), text + " in " + m_inputs);
            }

            if (text.length () > 2 && text.startsWith ("#") && !"#end;".equals (text))
            {
                pushInput (chars, text.substring (1, text.length () - 1));
            }
        }
        Assertions.assertTrue (chars.isEmpty ());
        Assertions.assertEquals (after.size (), changes);
    }

    private static String randomText (Random random, String... more)
    {
        StringBuilder buffer = new StringBuilder ();
        for (int n = random.nextInt (12); n > 0; --n)
        {
            int i = random.nextInt (PIECES.length + more.length);
            buffer.append (i < PIECES.length ? PIECES[i] : more[i - PIECES.length]);
        }
        return buffer.toString ();
    }

    @Test
    public void testPositions () throws Exception
    {
        m_inputs.put (MAIN, "ab\n\tcd 12\ne");
        List<Object[]> tokens = getTokens (scan (0));
        Assertions.assertEquals ("main 1 1 0 1 3 2 ", toString (tokens.get (0)));
        Assertions.assertEquals ("main 1 3 2 2 1 3 ", toString (tokens.get (1)));
        // a tab is one column
        Assertions.assertEquals ("main 2 1 3 2 2 4 ", toString (tokens.get (2)));
        Assertions.assertEquals ("main 2 2 4 2 4 6 ", toString (tokens.get (3)));
        // the end of the input
        Assertions.assertEquals ("main 3 2 11 3 2 11 ", toString (tokens.get (tokens.size () - 1)));
    }

    @Test
    public void testIncludes () throws Exception
    {
        m_inputs.put (MAIN, "a\n b #inner;c\n#empty;d\n #empty;");
        m_inputs.put ("inner", "x\n#empty;y\nz");
        m_inputs.put ("empty", "");
        GeneratedCode lexer = scan (0);
        check (lexer);
        // "z" is at the end of the included file, and "c" right after the include
        boolean found = false;
        for (Object[] token : getTokens (lexer))
        {
            if ("zc".equals (token[7]))
            {
                Assertions.assertEquals ("inner 3 1 11 2 12 13 ", toString (token));
                found = true;
            }
        }
        Assertions.assertTrue (found);
        Assertions.assertEquals (GeneratedCode.list ("main:2:4", "inner:2:1", "main:3:1", "main:4:2"), lexer.getField ("starts"));
    }

    @Test
    public void testPopInputBeforeTheEnd () throws Exception
    {
        // what is left of the included file in the buffer keeps its own position,
        // also when another file is included from it
        m_inputs.put (MAIN, "a #inner;b\nc");
        m_inputs.put ("inner", "\n#end;x\n#last;y\nz");
        m_inputs.put ("last", "\n\nq");
        check (scan (0));
    }

    @Test
    public void testSetInput () throws Exception
    {
        GeneratedCode lexer = lexer ();
        setInput (lexer, "\n\nab", "first");
        while (lexer.call ("yyLex") != 0)
        {
            continue;
        }
        Assertions.assertEquals ("first 3 3 4 3 3 4 ", currentToken (lexer));

        // each input starts at line 1
        setInput (lexer, "\ncd", "second");
        Assertions.assertEquals (1, lexer.call ("yyLex"));
        Assertions.assertEquals ("second 2 1 1 2 3 3 ", currentToken (lexer));

        // the name is optional
        lexer.setInput ("ef");
        lexer.call ("yyLex");
        Assertions.assertEquals ("null 1 1 0 1 3 2 ", currentToken (lexer));
    }

    @Test
    public void testResetBuffer () throws Exception
    {
        // the characters that are dropped were read from the input
        GeneratedCode lexer = lexer ();
        setInput (lexer, "ab\n\ncd", MAIN);
        lexer.call ("yyLex");
        lexer.call ("yyResetBuffer");
        Assertions.assertEquals (1, lexer.call ("yyLine"));
        Assertions.assertEquals (0, lexer.call ("yyLex"));
        Assertions.assertEquals ("main 3 3 6 3 3 6 ", currentToken (lexer));
    }

    @Test
    public void testReset () throws Exception
    {
        GeneratedCode lexer = lexer ();
        setInput (lexer, "\n\nab cd", MAIN);
        lexer.call ("yyLex");
        lexer.call ("reset");
        Assertions.assertEquals ("main 1 1 0 1 1 0 ", currentToken (lexer));
    }

    @Test
    public void testResetAfterSetInput () throws Exception
    {
        // the characters still in the buffer are from the old input, and reset ()
        // drops them
        GeneratedCode lexer = lexer ();
        setInput (lexer, "ab cd", "first");
        Assertions.assertEquals (1, lexer.call ("yyLex"));
        setInput (lexer, "\nef", "second");
        lexer.call ("reset");
        Assertions.assertEquals ("second 1 1 0 1 1 0 ", currentToken (lexer));
        Assertions.assertEquals (1, lexer.call ("yyLex"));
        Assertions.assertEquals ("second 2 1 1 2 3 3 ", currentToken (lexer));

        // with no new input, the name stays
        lexer.call ("reset");
        Assertions.assertEquals ("second 1 1 0 1 1 0 ", currentToken (lexer));
    }

    @Test
    public void testRandomInputs () throws Exception
    {
        Random random = new Random (97);
        for (int i = 0; i < 200; ++i)
        {
            // "#end;" only with all characters in the buffer, since it drops the rest
            int bufferSize = new int[] { 0, 1, 2, 7 }[i % 4];
            String end = bufferSize == 0 ? "#end;" : ";";
            m_inputs.clear ();
            m_inputs.put ("f3", randomText (random));
            m_inputs.put ("f2", randomText (random, "#f3;", "#f3;", end));
            m_inputs.put ("f1", randomText (random, "#f2;", "#f3;", "#f2;", end));
            m_inputs.put (MAIN, randomText (random, "#f1;", "#f2;", "#f1;", "#f3;"));
            check (scan (bufferSize));
        }
    }
}
