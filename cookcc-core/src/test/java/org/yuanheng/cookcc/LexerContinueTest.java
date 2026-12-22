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
 * Tests "continue" in a lexer action, which goes on with the next token.
 *
 * @author  Heng Yuan
 */
public class LexerContinueTest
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
                                        "private void add (String text) { out.add (text); }]]></code>";

    /**
     * With and without continue, the tokens are the same.
     */
    @ParameterizedTest
    @CsvSource ({ "ecs,off", "ecs,on", "compressed,off", "compressed,on", "full,off", "full,on" })
    public void testTokens (String table, String eob) throws Exception
    {
        GeneratedCode lexer = lexer (" linemode=\"true\"",
                                     rule ("^[a-z]+", "add (\"BOL:\" + yyText () + getLineNumber ()); if (yyLength () > 1) continue;") +
                                     rule ("[a-z]+", "add (yyText () + getLineNumber ()); if (yyLength () > 1) { continue; } add (\"one\");") +
                                     rule ("[0-9]+/x", "add (\"NUM:\" + yyText ()); continue;") +
                                     rule ("\\0", "add (\"NUL\"); continue;") +
                                     rule ("!!!", "yyLess (1); add (yyText ()); continue;") +
                                     rule (".|\\n", "continue;") +
                                     rule ("<<EOF>>", "add (\"EOF\"); return 0;"),
                                     CODE, "-lexertable", table, "-eob", eob);
        Assertions.assertEquals (GeneratedCode.list ("BOL:abc1", "de1", "f1", "one", "BOL:gh2", "NUM:12", "x2", "one", "EOF"),
                                 lexer.newInstance ().lex ("abc de f\ngh 12x"));
        Assertions.assertEquals (GeneratedCode.list ("NUL", "ab1", "NUL", "NUL", "EOF"), lexer.newInstance ().lex ("\0ab\0\0"));
        Assertions.assertEquals (GeneratedCode.list ("!", "ab1", "EOF"), lexer.newInstance ().lex ("!!!ab"));
        Assertions.assertEquals (GeneratedCode.list ("EOF"), lexer.newInstance ().lex (""));
    }

    /**
     * Positions, with continue in the actions that switch the input too.
     */
    @ParameterizedTest
    @CsvSource ({ "ecs,off", "ecs,on", "compressed,off", "compressed,on", "full,off", "full,on" })
    public void testPositions (String table, String eob) throws Exception
    {
        GeneratedCode lexer = lexer (" position=\"true\"",
                                     rule ("[a-z]+", "add (yyText () + yyLine () + \":\" + yyColumn ()); if (yyLength () > 1) continue;") +
                                     rule ("#", "yyPushInput (new java.io.ByteArrayInputStream (\"x\\nyz\".getBytes ())); continue;") +
                                     rule (".|\\n", "continue;") +
                                     rule ("<<EOF>>", "if (yyInputStackSize () == 0) return 0; yyPopInput (); continue;"),
                                     CODE, "-lexertable", table, "-eob", eob);
        Assertions.assertEquals (GeneratedCode.list ("abc1:1", "de1:5", "f2:1", "x1:1", "yz2:1", "gh2:4"),
                                 lexer.newInstance ().lex ("abc de\nf #gh"));
    }
}
