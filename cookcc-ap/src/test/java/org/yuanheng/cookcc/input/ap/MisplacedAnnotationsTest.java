/*
 * Copyright (c) 2027, Heng Yuan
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
package org.yuanheng.cookcc.input.ap;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Tests the search for annotations of CookCC in a source file.
 *
 * @author  Heng Yuan
 */
public class MisplacedAnnotationsTest
{
    @TempDir
    Path m_dir;

    private void check (String expected, String source) throws IOException
    {
        Path file = m_dir.resolve ("A.java");
        Files.write (file, source.getBytes (StandardCharsets.UTF_8));
        Assertions.assertEquals (expected, MisplacedAnnotations.find (file.toFile ()), source);
    }

    @Test
    public void testFound () throws IOException
    {
        check ("@CookCCOption", "@CookCCOption\npublic class A {}\n");
        check ("@CookCCOption", "public @CookCCOption class A {}\n");
        check ("@Lex", "class A { @Lex(pattern = \"a\") void a () {} }");
        check ("@Rule", "class A { @Deprecated @ org . yuanheng.cookcc.Rule (lhs = \"a\", rhs = \"\") void a () {} }");
        check ("@LexContainer", "class A { @LexContainer ({}) void a () {} }");
        check ("@RuleContainer", "class A { @RuleContainer ({}) void a () {} }");
        check ("@TokenGroup", "enum A { @TokenGroup B }");
    }

    @Test
    public void testFoundAfterText () throws IOException
    {
        check ("@Lex", "class A { String s = \"/*\"; @Lex void a () {} }");
        check ("@Lex", "class A { String s = \"\\\\\"; @Lex void a () {} String t = \"\"; }");
        check ("@Lex", "class A { String s = \"a\\\"b\"; @Lex void a () {} }");
        check ("@Lex", "class A { char c = '\"'; @Lex void a () {} char d = '\"'; }");
        check ("@Lex", "class A { char c = '\\''; @Lex void a () {} char d = '\\''; }");
        check ("@Lex", "class A { /* don't \" */ @Lex void a () {} }");
        check ("@Lex", "// it's \"\nclass A { @Lex void a () {} }");
    }

    @Test
    public void testNotFound () throws IOException
    {
        check (null, "");
        check (null, "/**\n * @Lex\n @Lex */\nclass A {}\n");
        check (null, "class A {} // @Lex\n//@Rule");
        check (null, "class A { String s = \"@Lex\", t = \"\\\"@Lex\", u = \"\\\\\" + \"@Lex\"; }");
        check (null, "class A { String s = \"\"\"\n@Lex \"a\"\n\"\"\"; }");
        check (null, "@Lexer @RuleSet @Generated class A { int Lex; }");
        Assertions.assertNull (MisplacedAnnotations.find (new File (m_dir.toFile (), "Missing.java")));
    }

    /**
     * Generated classes have tables in very long strings.
     */
    @Test
    public void testLongString () throws IOException
    {
        StringBuilder buffer = new StringBuilder ("class A { String s = \"");
        for (int i = 0; i < 100000; ++i)
        {
            buffer.append ("\\0\\\\\\\"a@Lex");
        }
        buffer.append ("\"; ");
        check (null, buffer + "}");
        check ("@Lex", buffer + "@Lex void a () {} }");
    }
}
