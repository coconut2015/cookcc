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
import java.nio.file.Files;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * Tests what echo () prints.
 *
 * @author  Heng Yuan
 */
public class LexerEchoTest
{
    @TempDir
    public File m_folder;

    private static String rule (String pattern, String action)
    {
        return "<rule><pattern><![CDATA[" + pattern + "]]></pattern><action><![CDATA[" + action + "]]></action></rule>\n";
    }

    private GeneratedCode lexer (String attributes, String rules, String code, String... options) throws Exception
    {
        File file = new File (m_folder, "lexer.xcc");
        String text = "<cookcc" + attributes + "><lexer>" + rules + "</lexer>" + code + "</cookcc>";
        Files.write (file.toPath (), text.getBytes ("UTF-8"));
        return GeneratedCode.generate (GeneratedCode.parseXml (file), m_folder, "TestLexer", options);
    }

    private static String echo (GeneratedCode lexer, String input) throws Exception
    {
        return new String (echoBytes (lexer.newInstance ().setInput (input), "UTF-8"), "UTF-8");
    }

    /** Gets the bytes that a lexer writes to a System.out with the given encoding. */
    private static byte[] echoBytes (GeneratedCode code, String encoding) throws Exception
    {
        PrintStream stdout = System.out;
        ByteArrayOutputStream bytes = new ByteArrayOutputStream ();
        System.setOut (new PrintStream (bytes, true, encoding));
        try
        {
            code.call ("yyLex");
        }
        finally
        {
            System.out.flush ();
            System.setOut (stdout);
        }
        return bytes.toByteArray ();
    }

    /**
     * An empty token, from an end of file or trailing context, prints nothing.
     */
    @ParameterizedTest
    @CsvSource ({ "false,off", "false,on", "true,off", "true,on" })
    public void testEmpty (String unicode, String eob) throws Exception
    {
        GeneratedCode lexer = lexer (" unicode=\"" + unicode + "\"",
                                     "<state name=\"INITIAL\">" + rule ("a*/b", "echo (); begin (S);") + rule ("c", "yyLess (0); echo (); begin (S);") +
                                     rule ("<<EOF>>", "echo (); return 0;") + "</state>" +
                                     "<state name=\"S\">" + rule ("[bc]", "echo (); begin (INITIAL);") + rule ("<<EOF>>", "echo (); return 0;") + "</state>",
                                     "", "-eob", eob);
        Assertions.assertEquals ("", echo (lexer, ""));
        Assertions.assertEquals ("b", echo (lexer, "b"));
        Assertions.assertEquals ("aabcb", echo (lexer, "aabcb"));
        // the default rule prints what no pattern matches
        Assertions.assertEquals ("null!b", echo (lexer, "null!b"));
    }

    /**
     * A lexer that reads bytes writes the same bytes, whether or not they are
     * text in some encoding, for the default rule and for echo () in an action.
     */
    @ParameterizedTest
    @CsvSource ({ "off,UTF-8", "on,UTF-8", "off,US-ASCII", "on,US-ASCII" })
    public void testBytes (String eob, String encoding) throws Exception
    {
        GeneratedCode lexer = lexer ("", rule ("[a-z]+", "echo ();") + rule ("[\\x80-\\x9f]", "echo ();") + rule ("#", ""), "", "-eob", eob);
        byte[] all = new byte[3 * 256];
        ByteArrayOutputStream expected = new ByteArrayOutputStream ();
        for (int i = 0; i < all.length; ++i)
        {
            all[i] = (byte)(i * 7);
            if (all[i] != '#')
            {
                expected.write (all[i]);
            }
        }
        Assertions.assertArrayEquals (expected.toByteArray (), echoBytes (input (lexer, all), encoding));
        byte[] text = "a\u00e9\u20ac\ud83d\ude00#b".getBytes ("UTF-8");
        Assertions.assertEquals ("a\u00e9\u20ac\ud83d\ude00b", new String (echoBytes (input (lexer, text), encoding), "UTF-8"));
    }

    private static GeneratedCode input (GeneratedCode lexer, byte[] bytes) throws Exception
    {
        GeneratedCode code = lexer.newInstance ();
        code.getInstance ().getClass ().getMethod ("setInput", InputStream.class).invoke (code.getInstance (), new ByteArrayInputStream (bytes));
        return code;
    }

    /**
     * A lexer that reads characters prints them in the encoding of System.out.
     */
    @ParameterizedTest
    @CsvSource ({ "off", "on" })
    public void testUnicode (String eob) throws Exception
    {
        GeneratedCode lexer = lexer (" unicode=\"true\"", rule ("[a-z]+", "echo ();") + rule ("#", ""), "", "-eob", eob);
        String text = "a\u00e9\u20ac\ud83d\ude00#b";
        Assertions.assertArrayEquals ("a\u00e9\u20ac\ud83d\ude00b".getBytes ("UTF-16BE"), echoBytes (lexer.newInstance ().setInput (text), "UTF-16BE"));
    }
}
