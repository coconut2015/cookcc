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
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedClass;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

/**
 * Tests the behavior of a generated lexer (grammars/tokens.xcc).  Every test
 * runs with each lexer table format, with and without Unicode input, since
 * each combination builds and compresses the DFA differently but must scan
 * the same way.
 *
 * @author  Heng Yuan
 */
@ParameterizedClass (name = "{0} table, unicode={1}")
@MethodSource ("parameters")
public class GeneratedLexerTest
{
    private static final String[] TABLES = { "ecs", "full", "compressed" };

    @TempDir
    public static File s_folder;

    /** The compiled lexer for each parameter combination, generated once. */
    private static final Map<String, GeneratedCode> s_lexers = new HashMap<String, GeneratedCode> ();

    public static List<Arguments> parameters ()
    {
        List<Arguments> list = new ArrayList<Arguments> ();
        for (String table : TABLES)
        {
            list.add (Arguments.of (table, Boolean.FALSE));
            // Not full + Unicode: each row of the 16-bit full table is one
            // 65536-character string constant, which is too long for javac (a
            // known limitation, see docs_src/Output-Java.rst).
            if (!"full".equals (table))
            {
                list.add (Arguments.of (table, Boolean.TRUE));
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
    private final boolean m_unicode;

    public GeneratedLexerTest (String table, Boolean unicode)
    {
        m_table = table;
        m_unicode = unicode.booleanValue ();
    }

    /**
     * Returns a new instance of the lexer for this parameter combination.
     * The code is generated and compiled the first time only.
     */
    private GeneratedCode lexer () throws Exception
    {
        String key = m_table + "/" + m_unicode;
        GeneratedCode lexer = s_lexers.get (key);
        if (lexer == null)
        {
            String[] options = m_unicode ? new String[] { "-lexertable", m_table, "-unicode" }
                                         : new String[] { "-lexertable", m_table };
            lexer = GeneratedCode.generate (GeneratedCode.parseXml (GeneratedCode.grammar ("tokens.xcc")),
                                            newFolder (), "TokenLexer", options);
            s_lexers.put (key, lexer);
        }
        return lexer.newInstance ();
    }

    @Test
    public void testKeywordBeatsIdentifierOfSameLength () throws Exception
    {
        Assertions.assertEquals (list ("IF", "ID:iffy", "ID:x1"), lexer ().lex ("if iffy x1"));
    }

    @Test
    public void testLongestMatch () throws Exception
    {
        Assertions.assertEquals (list ("EQ", "ASSIGN", "EQ", "ASSIGN"), lexer ().lex ("== = ==="));
    }

    @Test
    public void testShortcut () throws Exception
    {
        Assertions.assertEquals (list ("NUM:42", "NUM:7"), lexer ().lex ("42 7"));
    }

    @Test
    public void testTrailingContext () throws Exception
    {
        // The trailing "px" counts toward the match length, but is scanned again.
        Assertions.assertEquals (list ("PIXELS:10", "ID:px", "NUM:10", "ID:pt"), lexer ().lex ("10px 10pt"));
    }

    @Test
    public void testBeginningOfLine () throws Exception
    {
        Assertions.assertEquals (list ("DIRECTIVE:#define a", "NL", "ID:x", "CHAR:#", "ID:y"),
                             lexer ().lex ("#define a\nx #y"));
    }

    @Test
    public void testBeginningOfLineAfterNewLine () throws Exception
    {
        Assertions.assertEquals (list ("ID:x", "NL", "DIRECTIVE:#y"), lexer ().lex ("x\n#y"));
    }

    @Test
    public void testLexerStates () throws Exception
    {
        Assertions.assertEquals (list ("ID:a", "ID:b"), lexer ().lex ("a /* if 1\n== */ b"));
    }

    @Test
    public void testEndOfFileInState () throws Exception
    {
        Assertions.assertEquals (list ("ID:a", "UNTERMINATED"), lexer ().lex ("a /* never closed"));
    }

    @Test
    public void testEmptyInput () throws Exception
    {
        Assertions.assertEquals (list (), lexer ().lex (""));
    }

    @Test
    public void testCatchAll () throws Exception
    {
        Assertions.assertEquals (list ("CHAR:?", "CHAR:!", "ID:z"), lexer ().lex ("?!z"));
    }

    @Test
    public void testNonAsciiInput () throws Exception
    {
        if (m_unicode)
        {
            Assertions.assertEquals (list ("ID:a", "CHAR:é", "CHAR:中"), lexer ().lex ("aé中"));
        }
        else
        {
            // A byte lexer sees each byte of the UTF-8 encoding as a character:
            // C3 A9 for U+00E9, then E4 B8 AD for U+4E2D.  Only the count is
            // checked, since yyText () decodes the bytes with the platform's
            // default charset.
            List<String> tokens = lexer ().lex ("é中");
            Assertions.assertEquals (5, tokens.size (), tokens.toString ());
            for (String token : tokens)
            {
                Assertions.assertTrue (token.startsWith ("CHAR:"), token);
            }
        }
    }

    @Test
    public void testLongInput () throws Exception
    {
        // Longer than the default buffer, so the lexer has to refill it.
        StringBuilder input = new StringBuilder ();
        List<String> expected = new ArrayList<String> ();
        for (int i = 0; i < 5000; ++i)
        {
            input.append ("v").append (i).append (" = ").append (i).append ('\n');
            expected.add ("ID:v" + i);
            expected.add ("ASSIGN");
            expected.add ("NUM:" + i);
            expected.add ("NL");
        }
        Assertions.assertEquals (expected, lexer ().lex (input.toString ()));
    }
}
