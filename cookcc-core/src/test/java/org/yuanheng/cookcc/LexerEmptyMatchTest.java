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

import java.io.*;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedClass;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.yuanheng.cookcc.doc.Document;

/**
 * Tests that an empty match does not change whether ^ matches at the next token
 * (grammars/bolempty.xcc), with and without line mode, Unicode input and the
 * end-of-buffer check.
 *
 * @author  Heng Yuan
 */
@ParameterizedClass (name = "linemode={0}, unicode={1}, eob={2}")
@MethodSource ("parameters")
public class LexerEmptyMatchTest
{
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
                list.add (Arguments.of (lineMode, unicode, "off"));
                list.add (Arguments.of (lineMode, unicode, "on"));
            }
        }
        return list;
    }

    private final boolean m_lineMode;
    private final boolean m_unicode;
    private final String m_eob;

    public LexerEmptyMatchTest (Boolean lineMode, Boolean unicode, String eob)
    {
        m_lineMode = lineMode.booleanValue ();
        m_unicode = unicode.booleanValue ();
        m_eob = eob;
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

    /**
     * Returns a new instance of the lexer for this parameter combination.
     * The code is generated and compiled the first time only.
     */
    private GeneratedCode lexer () throws Exception
    {
        String key = m_lineMode + "/" + m_unicode + "/" + m_eob;
        GeneratedCode lexer = s_lexers.get (key);
        if (lexer == null)
        {
            Document doc = GeneratedCode.parseXml (GeneratedCode.grammar ("bolempty.xcc"));
            doc.getLexer ().setLineMode (m_lineMode);
            List<String> options = new ArrayList<String> ();
            options.add ("-lexertable");
            options.add ("ecs");
            options.add ("-eob");
            options.add (m_eob);
            if (m_unicode)
            {
                options.add ("-unicode");
            }
            lexer = GeneratedCode.generate (doc, newFolder (), "EmptyMatchLexer", options.toArray (new String[options.size ()]));
            s_lexers.put (key, lexer);
        }
        return lexer.newInstance ();
    }

    /**
     * Writes an include file.
     *
     * @param   text
     *          the ASCII content of the file.
     * @return  the absolute path of the file.
     */
    private static String includeFile (String text) throws IOException
    {
        File file = File.createTempFile ("include", ".txt", s_folder);
        OutputStream os = new FileOutputStream (file);
        try
        {
            os.write (text.getBytes ("US-ASCII"));
        }
        finally
        {
            os.close ();
        }
        return file.getAbsolutePath ();
    }

    private List<String> lex (String input, int bufferSize) throws Exception
    {
        GeneratedCode lexer = lexer ();
        Object instance = lexer.getInstance ();
        if (bufferSize > 0)
        {
            instance.getClass ().getMethod ("setBufferSize", int.class).invoke (instance, Integer.valueOf (bufferSize));
        }
        return lexer.lex (input);
    }

    private void check (List<String> expected, String input) throws Exception
    {
        // small buffers move the text before the empty match out of the buffer
        for (int bufferSize : new int[] { 0, 1, 2, 3, 5 })
        {
            Assertions.assertEquals (expected, lex (input, bufferSize), "buffer " + bufferSize);
        }
    }

    @Test
    public void testEmptyTrailingContextHead () throws Exception
    {
        check (list ("HEAD:0", "BOL", "x", "EOF"), "#x");
        check (list ("x", "NL", "HEAD:0", "BOL", "x", "y", "z", "EOF"), "x\n#xyz");
        check (list ("NL", "NL", "HEAD:0", "BOL", "NL", "HEAD:0", "BOL", "EOF"), "\n\n#\n#");
    }

    @Test
    public void testNotAtLineStart () throws Exception
    {
        check (list ("1", "HEAD:0", "MID", "EOF"), "1#");
        check (list ("NL", "1", "HEAD:0", "MID", "HEAD:0", "MID", "EOF"), "\n1##");
        // the text is not empty
        check (list ("HEAD:2", "MID", "EOF"), "ab#");
        check (list ("NL", "HEAD:2", "MID", "EOF"), "\nab#");
    }

    @Test
    public void testSetBOLBeforeEmptyMatch () throws Exception
    {
        // setBOL (false) of the token before still holds
        check (list ("NOTBOL", "HEAD:0", "MID", "EOF"), "!\n#");
        check (list ("NOTBOL", "HEAD:0", "MID", "NL", "HEAD:0", "BOL", "EOF"), "!\n#\n#");
    }

    @Test
    public void testYyLessZero () throws Exception
    {
        check (list ("LESS", "BOL?", "HEAD:0", "MID", "EOF"), "?#");
        check (list ("NL", "LESS", "BOL?", "HEAD:0", "MID", "EOF"), "\n?#");
        check (list ("1", "LESS", "MID?", "HEAD:0", "MID", "EOF"), "1?#");
        check (list ("NOTBOL", "LESS", "MID?", "HEAD:0", "MID", "EOF"), "!\n?#");
    }

    @Test
    public void testPopInputAtEOF () throws Exception
    {
        // the last token of the file decides, not the empty <<EOF>>
        check (list ("PUSH", "1", "NL", "POP", "HEAD:0", "BOL", "NL", "EOF"), "<" + includeFile ("1\n") + ">#\n");
        check (list ("PUSH", "1", "NL", "1", "POP", "HEAD:0", "MID", "EOF"), "<" + includeFile ("1\n1") + ">#");
        // an empty file: the token before the include decides
        check (list ("PUSH", "POP", "HEAD:0", "MID", "EOF"), "<" + includeFile ("") + ">#");
        check (list ("PUSH", "NOTBOL", "POP", "HEAD:0", "MID", "EOF"), "<" + includeFile ("!\n") + ">#");
        String inner = includeFile ("1\n");
        check (list ("PUSH", "PUSH", "1", "NL", "POP", "POP", "HEAD:0", "BOL", "EOF"), "<" + includeFile ("<" + inner + ">") + ">#");
    }

    @Test
    public void testLineNumber () throws Exception
    {
        if (!m_lineMode)
        {
            return;
        }
        // an empty match after a new line does not count the line again
        GeneratedCode lexer = lexer ();
        lexer.lex ("1\n#\n?#\n");
        Assertions.assertEquals (Integer.valueOf (4),
                                 lexer.getInstance ().getClass ().getMethod ("getLineNumber").invoke (lexer.getInstance ()));
    }
}
