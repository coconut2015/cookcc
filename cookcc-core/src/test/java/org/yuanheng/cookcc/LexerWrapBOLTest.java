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
 * Tests setBOL () called from yyWrap () after yyPopInput () (grammars/bolwrap.xcc),
 * with and without line mode, Unicode input and the end-of-buffer check.
 *
 * @author  Heng Yuan
 */
@ParameterizedClass (name = "linemode={0}, unicode={1}, eob={2}")
@MethodSource ("parameters")
public class LexerWrapBOLTest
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

    public LexerWrapBOLTest (Boolean lineMode, Boolean unicode, String eob)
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
            Document doc = GeneratedCode.parseXml (GeneratedCode.grammar ("bolwrap.xcc"));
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
            lexer = GeneratedCode.generate (doc, newFolder (), "WrapBOLLexer", options.toArray (new String[options.size ()]));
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
        return lex (input, bufferSize, null);
    }

    /**
     * Returns the tokens of the input.
     *
     * @param   input
     *          the input.
     * @param   bufferSize
     *          the size of the buffer, or 0 for the default.
     * @param   next
     *          the file for a word after "=", or null.
     * @return  the tokens.
     */
    private List<String> lex (String input, int bufferSize, String next) throws Exception
    {
        GeneratedCode lexer = lexer ();
        Object instance = lexer.getInstance ();
        if (bufferSize > 0)
        {
            instance.getClass ().getMethod ("setBufferSize", int.class).invoke (instance, Integer.valueOf (bufferSize));
        }
        instance.getClass ().getField ("next").set (instance, next);
        return lexer.lex (input);
    }

    @Test
    public void testIncludeEndingWithNewLine () throws Exception
    {
        // the end of the file is reached while the lexer looks past its last '\n'
        String file = includeFile ("#one\n");
        for (int bufferSize : new int[] { 0, 1, 2, 3 })
        {
            Assertions.assertEquals (list ("BOL:one", "NL", "MID:two", "NL", "EOF"),
                                     lex ("<mid " + file + ">#two\n", bufferSize), "buffer " + bufferSize);
            Assertions.assertEquals (list ("BOL:one", "NL", "BOL:two", "NL", "EOF"),
                                     lex ("<nl " + file + ">#two\n", bufferSize), "buffer " + bufferSize);
        }
    }

    @Test
    public void testIncludeWithoutNewLine () throws Exception
    {
        String file = includeFile ("#one");
        Assertions.assertEquals (list ("BOL:one", "MID:two", "EOF"), lex ("<mid " + file + ">#two", 0));
        Assertions.assertEquals (list ("BOL:one", "BOL:two", "EOF"), lex ("<nl " + file + ">#two", 0));
    }

    @Test
    public void testEmptyInclude () throws Exception
    {
        // the end of the file is reached at the start of a token
        String file = includeFile ("");
        Assertions.assertEquals (list ("MID:two", "NL", "EOF"), lex ("<mid " + file + ">#two\n", 0));
        Assertions.assertEquals (list ("WORD:a", "BOL:two", "NL", "EOF"), lex ("a<nl " + file + ">#two\n", 0));
    }

    @Test
    public void testNestedIncludes () throws Exception
    {
        String inner = includeFile ("#in\n");
        String outer = includeFile ("<mid " + inner + ">#out\n");
        Assertions.assertEquals (list ("BOL:in", "NL", "MID:out", "NL", "BOL:main", "EOF"),
                                 lex ("<nl " + outer + ">#main", 0));
    }

    @Test
    public void testWithoutSetBOL () throws Exception
    {
        // without setBOL (), ^ goes by the last token before the switch
        String file = includeFile ("#one\n");
        Assertions.assertEquals (list ("MID:one", "NL", "BOL:two", "NL", "EOF"), lex ("<plain " + file + ">#two\n", 0));
        Assertions.assertEquals (list ("BOL:one", "NL", "BOL:two", "NL", "EOF"), lex ("<keep " + file + ">#two\n", 0));
    }

    @Test
    public void testTokenAcrossTheEnd () throws Exception
    {
        // "ab" goes on with "cd" after the include, so setBOL () is for the
        // token after "abcd"
        String file = includeFile ("ab");
        Assertions.assertEquals (list ("WORD:abcd", "BOL:x", "EOF"), lex ("<nl " + file + ">cd#x", 0));
        Assertions.assertEquals (list ("WORD:abcd", "MID:x", "EOF"), lex ("<mid " + file + ">cd#x", 0));
    }

    /**
     * Checks with several buffer sizes.  "MODE" in the input and the expected
     * tokens stands for "nl" and "BOL", or "mid" and "MID".
     */
    private void checkModes (List<String> expected, String input) throws Exception
    {
        for (boolean bol : new boolean[] { true, false })
        {
            List<String> list = new ArrayList<String> ();
            for (String token : expected)
            {
                list.add (token.replace ("MODE", bol ? "BOL" : "MID"));
            }
            for (int bufferSize : new int[] { 0, 1, 2, 3, 7 })
            {
                Assertions.assertEquals (list, lex (input.replace ("MODE", bol ? "nl" : "mid"), bufferSize), "buffer " + bufferSize);
            }
        }
    }

    @Test
    public void testTextLeftInTheInclude () throws Exception
    {
        // "1" looks past the end of the file and leaves "#in", which is not
        // the first token after the include
        checkModes (list ("NUM:1", "MID:in", "MODE:two", "EOF"), "<MODE " + includeFile ("1#in") + ">#two");
        checkModes (list ("NUM:1", "MID:in", "NL", "MODE:two", "EOF"), "<MODE " + includeFile ("1#in\n") + ">#two");
        checkModes (list ("LESS", "MID:in", "MODE:two", "EOF"), "<MODE " + includeFile ("%#in") + ">#two");
        // the number goes on after the include
        checkModes (list ("NUM:1#in;", "MODE:two", "EOF"), "<MODE " + includeFile ("1#i") + ">n;#two");
    }

    @Test
    public void testIncludeInTextLeft () throws Exception
    {
        // the text left in the file includes another file
        String inner = includeFile ("#one\n");
        checkModes (list ("NUM:1", "BOL:one", "NL", "MID:in", "MODE:two", "EOF"),
                    "<MODE " + includeFile ("1<mid " + inner + ">#in") + ">#two");
        checkModes (list ("NUM:1", "BOL:one", "NL", "BOL:in", "MODE:two", "EOF"),
                    "<MODE " + includeFile ("1<nl " + inner + ">#in") + ">#two");
        // both files end at the same place: the outer one ends last
        checkModes (list ("NUM:1", "BOL:one", "NL", "MODE:two", "EOF"),
                    "<MODE " + includeFile ("1<mid " + inner + ">") + ">#two");
        checkModes (list ("NUM:1", "BOL:one", "NL", "MODE:two", "EOF"),
                    "<MODE " + includeFile ("1<nl " + inner + ">") + ">#two");
    }

    @Test
    public void testSetBOLInAction () throws Exception
    {
        // the file ends after the token, so yyWrap () decides, whether the
        // lexer looked past the end or not
        checkModes (list ("SETBOL", "MODE:two", "EOF"), "<MODE " + includeFile ("@") + ">#two");
        checkModes (list ("NUM:1", "SETBOL", "MODE:two", "EOF"), "<MODE " + includeFile ("1@") + ">#two");
        // the token goes on after the file, so its action decides
        checkModes (list ("SETBOL", "BOL:two", "EOF"), "<MODE " + includeFile ("@a") + ">b#two");
    }

    /**
     * "=ab" starts in the inner file and stops exactly at the end of the outer
     * one, and its action pushes another file.
     */
    private void checkPushAfterTwoEnds (String in, String two, String innerMode, String outerMode) throws Exception
    {
        String inner = includeFile ("=a");
        String outer = includeFile ("<" + innerMode + " " + inner + ">b");
        String next = includeFile ("#in");
        for (int bufferSize : new int[] { 0, 1, 2, 3, 7 })
        {
            Assertions.assertEquals (list ("PUSH:ab", in + ":in", two + ":two", "EOF"),
                                     lex ("<" + outerMode + " " + outer + ">#two", bufferSize, next),
                                     innerMode + ", " + outerMode + ", buffer " + bufferSize);
        }
    }

    @Test
    public void testPushAfterTwoEnds () throws Exception
    {
        // one setBOL (): the inner file ends in the token, so it is for the
        // next token, and the outer one ends after it, so it is for "#two"
        checkPushAfterTwoEnds ("BOL", "MID", "nl", "keep");
        checkPushAfterTwoEnds ("MID", "MID", "mid", "keep");
        checkPushAfterTwoEnds ("MID", "BOL", "keep", "nl");
        checkPushAfterTwoEnds ("MID", "MID", "keep", "mid");
    }

    /**
     * A known limit: with setBOL () for both files, only the last one is kept,
     * so "#in" does not get the one of the inner file.  This test only records
     * what the lexer does.  If that is ever changed, "nl" for the inner file
     * should give "BOL:in".
     */
    @Test
    public void testPushAfterTwoEndsWithSetBOL () throws Exception
    {
        checkPushAfterTwoEnds ("MID", "MID", "nl", "mid");
        checkPushAfterTwoEnds ("MID", "BOL", "nl", "nl");
        checkPushAfterTwoEnds ("MID", "BOL", "mid", "nl");
        checkPushAfterTwoEnds ("MID", "MID", "mid", "mid");
    }

    @Test
    public void testResetBuffer () throws Exception
    {
        // Drops the rest of both inputs, with what yyWrap () set for it.  The
        // default buffer holds all of the input; a small one may not.
        String file = includeFile ("1!#in");
        Assertions.assertEquals (list ("NUM:1", "RESET", "EOF"), lex ("<nl " + file + ">#two", 0));
        Assertions.assertEquals (list ("NUM:1", "RESET", "EOF"), lex ("<mid " + file + ">#two", 0));
    }
}
