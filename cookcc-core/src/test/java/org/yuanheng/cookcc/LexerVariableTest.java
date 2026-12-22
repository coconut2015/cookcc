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

import java.io.File;
import java.nio.file.Files;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * Tests that the variables of the generated yyLex () do not clash with those
 * of the grammar.
 *
 * @author  Heng Yuan
 */
public class LexerVariableTest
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
        String text = "<cookcc><lexer" + attributes + ">" + rules + "</lexer>" + code + "</cookcc>";
        Files.write (file.toPath (), text.getBytes ("UTF-8"));
        return GeneratedCode.generate (GeneratedCode.parseXml (file), m_folder, "TestLexer", options);
    }

    private static final String CODE = "<code><![CDATA[\n" +
                                        "public final java.util.List<String> out = new java.util.ArrayList<String> ();\n" +
                                        "]]></code>";

    /**
     * Local variables of an action.
     */
    @ParameterizedTest
    @CsvSource ({ "ecs,off", "ecs,on", "compressed,off", "compressed,on", "full,off", "full,on" })
    public void testAction (String table, String eob) throws Exception
    {
        GeneratedCode lexer = lexer (" linemode=\"true\"",
                                     rule ("[a-z]+", "String symbol = yyText (); int ch = yyLength (); out.add (symbol + ch);") +
                                     rule (".|\\n", "") + rule ("<<EOF>>", "return 0;"),
                                     CODE, "-lexertable", table, "-eob", eob);
        Assertions.assertEquals (GeneratedCode.list ("ab2", "c1"), lexer.lex ("ab c"));
    }

    /**
     * Local variables for all actions, from the lexerprolog code.
     */
    @ParameterizedTest
    @CsvSource ({ "ecs,off", "ecs,on", "compressed,off", "compressed,on", "full,off", "full,on" })
    public void testProlog (String table, String eob) throws Exception
    {
        GeneratedCode lexer = lexer ("",
                                     rule ("[a-z]+", "symbol += yyLength ();") + rule (".|\\n", "") +
                                     rule ("<<EOF>>", "out.add (String.valueOf (symbol)); return 0;"),
                                     "<code name=\"lexerprolog\">int symbol = 0;</code>" + CODE, "-lexertable", table, "-eob", eob);
        Assertions.assertEquals (GeneratedCode.list ("3"), lexer.lex ("ab c"));
    }
}
