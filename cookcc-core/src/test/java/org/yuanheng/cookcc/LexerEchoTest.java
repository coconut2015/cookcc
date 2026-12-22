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

    private String echo (GeneratedCode lexer, String input) throws Exception
    {
        PrintStream stdout = System.out;
        ByteArrayOutputStream bytes = new ByteArrayOutputStream ();
        System.setOut (new PrintStream (bytes, true, "UTF-8"));
        try
        {
            lexer.newInstance ().setInput (input).call ("yyLex");
        }
        finally
        {
            System.out.flush ();
            System.setOut (stdout);
        }
        return bytes.toString ("UTF-8");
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
}
