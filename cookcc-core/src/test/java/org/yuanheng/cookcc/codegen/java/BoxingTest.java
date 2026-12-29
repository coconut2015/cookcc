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
package org.yuanheng.cookcc.codegen.java;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import org.yuanheng.cookcc.GeneratedCode;

/**
 * Java 9 deprecated the constructors of Integer and the like for removal, so
 * javac 16 and later warn about each use, and fail with -Werror.  The tests run
 * on Java 8, where javac says nothing, so look at the generated code itself.
 *
 * @author  Heng Yuan
 */
public class BoxingTest
{
    private static final Pattern CONSTRUCTOR =
        Pattern.compile ("new\\s+(Integer|Long|Short|Byte|Character|Boolean|Double|Float)\\s*\\(");

    @TempDir
    File tmp;

    private String generate (String grammar, String... options) throws Exception
    {
        File file = new File (tmp, "grammar.xcc");
        Files.write (file.toPath (), grammar.getBytes (StandardCharsets.UTF_8));
        GeneratedCode.generate (GeneratedCode.parseXml (file), tmp, "Generated", options);
        return new String (Files.readAllBytes (new File (tmp, "Generated.java").toPath ()), StandardCharsets.UTF_8);
    }

    private static void checkConstructors (String code)
    {
        Matcher m = CONSTRUCTOR.matcher (code);
        Assertions.assertFalse (m.find (), () -> "the generated code has " + m.group ());
    }

    @Test
    public void testLexerStates () throws Exception
    {
        for (String table : new String[]{ "ecs", "full", "compressed" })
        {
            String code = generate ("<cookcc><lexer><state name=\"S\"><rule><pattern>a</pattern><action>return 1;</action></rule></state>" +
                                    "<rule><pattern>b</pattern><action>yyPushLexerState (S);</action></rule></lexer></cookcc>",
                                    "-lexertable", table);
            Assertions.assertTrue (code.contains ("_yyLexerStack.push"));
            checkConstructors (code);
        }
    }

    @Test
    public void testCaptureList () throws Exception
    {
        for (String table : new String[]{ "ecs", "compressed" })
        {
            String code = generate ("<cookcc><tokens>A B</tokens><lexer><rule><pattern>a</pattern><action>return A;</action></rule>" +
                                    "<rule><pattern>b</pattern><action>return B;</action></rule>" +
                                    "<rule><pattern><![CDATA[<<EOF>>]]></pattern><action>return 0;</action></rule></lexer>" +
                                    "<parser><ignore list=\"B\" capture=\"B\"/><grammar rule=\"s\"><rhs>A</rhs><action>m = 1;</action></grammar></parser>" +
                                    "<code> int m; </code></cookcc>",
                                    "-parsertable", table);
            Assertions.assertTrue (code.contains ("yyGetInteger"));
            checkConstructors (code);
        }
    }

    /**
     * The code of a grammar is copied as it is.
     */
    @Test
    public void testUserCodeUnchanged () throws Exception
    {
        String code = generate ("<cookcc><lexer><rule><pattern>a</pattern><action>m = new Integer (1);</action></rule></lexer>" +
                                "<code> Integer m; </code></cookcc>");
        Assertions.assertTrue (code.contains ("m = new Integer (1);"));
    }
}
