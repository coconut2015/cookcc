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
package org.yuanheng.cookcc.codegen.java;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import org.yuanheng.cookcc.GeneratedCode;

/**
 * A class with a parser but without a lexer has reset () too, with each of the options that
 * decide which fields it has.
 *
 * @author  Heng Yuan
 */
public class ParserResetTest
{
    private static final String IGNORE = "<ignore list=\"B\" capture=\"B\"/>";

    @TempDir
    File tmp;

    /**
     * Parses the input twice with one object.  The input is a letter for each token.
     */
    private void check (String name, String attributes, String ignore, String input, int expected, String... options) throws Exception
    {
        String grammar = "<cookcc><tokens>A B</tokens>" +
                         "<parser start=\"s\"" + attributes + ">" + ignore + "<grammar rule=\"s\"><rhs>A A</rhs></grammar></parser>" +
                         // the generated class has an empty yyLex (), which a subclass overrides
                         "<code> private Input m_input = null;" +
                         " public int parse () throws java.io.IOException { if (m_input == null) { m_input = new Input (); } return m_input.parse (); }" +
                         " public void restart () { m_input.reset (); }" +
                         " static class Input extends " + name + " { private int m_pos;" +
                         " protected int yyLex () { return m_pos == " + input.length () + " ? 0 : \"" + input + "\".charAt (m_pos++) == 'A' ? A : B; }" +
                         " public int parse () throws java.io.IOException { m_pos = 0; return yyParse () * 10 + m_pos; } } </code></cookcc>";
        File file = new File (tmp, name + ".xcc");
        Files.write (file.toPath (), grammar.getBytes (StandardCharsets.UTF_8));
        GeneratedCode code = GeneratedCode.generate (GeneratedCode.parseXml (file), tmp, name, options);
        Assertions.assertEquals (expected, code.call ("parse"), name);
        code.call ("restart");
        Assertions.assertEquals (expected, code.call ("parse"), name + " after reset ()");
    }

    @Test
    public void testOptions () throws Exception
    {
        for (String table : new String[]{ "ecs", "compressed" })
        {
            check ("Plain_" + table, "", "", "AA", 2, "-parsertable", table);
            check ("NoRecovery_" + table, " recovery=\"false\"", "", "AA", 2, "-parsertable", table);
            check ("Capture_" + table, "", IGNORE, "ABA", 3, "-parsertable", table);
            check ("CaptureNoRecovery_" + table, " recovery=\"false\"", IGNORE, "ABA", 3, "-parsertable", table);
            check ("Options_" + table, "", IGNORE, "ABA", 3, "-parsertable", table, "-unicode", "-debug");
        }
    }

    /**
     * After a syntax error, the same error is found again.
     */
    @Test
    public void testError () throws Exception
    {
        check ("Error", "", "", "AB", 12);
        check ("ErrorNoRecovery", " recovery=\"false\"", "", "AB", 12);
        check ("Unfinished", "", "", "A", 11);
        check ("Empty", "", "", "", 10);
    }
}
