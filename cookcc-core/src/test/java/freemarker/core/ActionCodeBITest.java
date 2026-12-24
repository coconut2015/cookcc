/*
 * Copyright (c) 2008-2026, Heng Yuan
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
package freemarker.core;

import static freemarker.core.TemplateTestHelper.*;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 * @author  Heng Yuan
 */
public class ActionCodeBITest
{
    @Test
    public void testActionParser () throws Exception
    {
        Assertions.assertArrayEquals (new String[]{"abc", "$", "def", "1", "hij" }, ActionCodeBI.parseActionCode ("abc$$def$1hij"));
        Assertions.assertArrayEquals (new String[]{ "", "$", "def", "1", "hij" }, ActionCodeBI.parseActionCode ("$$def$1hij"));
    }

    @Test
    public void testNoDelimiters ()
    {
        Assertions.assertArrayEquals (new String[]{ "abc" }, ActionCodeBI.parseActionCode ("abc"));
        Assertions.assertArrayEquals (new String[0], ActionCodeBI.parseActionCode (""));
    }

    @Test
    public void testDelimiterAtEnd ()
    {
        Assertions.assertArrayEquals (new String[]{ "abc", "$" }, ActionCodeBI.parseActionCode ("abc$$"));
        Assertions.assertArrayEquals (new String[]{ "x = ", "2" }, ActionCodeBI.parseActionCode ("x = $2"));
    }

    @Test
    public void testAdjacentDelimiters ()
    {
        // Even indexes are always code, odd indexes always delimiters, so an
        // empty code string separates adjacent delimiters.
        Assertions.assertArrayEquals (new String[]{ "", "1", "", "2" }, ActionCodeBI.parseActionCode ("$1$2"));
        Assertions.assertArrayEquals (new String[]{ "", "$", "", "1", ";" }, ActionCodeBI.parseActionCode ("$$$1;"));
    }

    @Test
    public void testMultiDigitIndex ()
    {
        Assertions.assertArrayEquals (new String[]{ "f(", "10", ", ", "2", ")" }, ActionCodeBI.parseActionCode ("f($10, $2)"));
    }

    @Test
    public void testLoneDollarIsCode ()
    {
        Assertions.assertArrayEquals (new String[]{ "a$b" }, ActionCodeBI.parseActionCode ("a$b"));
        Assertions.assertArrayEquals (new String[]{ "$" }, ActionCodeBI.parseActionCode ("$"));
    }

    @Test
    public void testBuiltInInTemplate () throws Exception
    {
        // The same pattern that templates/java/class.ftl uses for parser actions.
        String source = "<#list action?actioncode() as a><#if a_index % 2 == 0>${a}<#elseif a == \"$\">VAL<#else>ARG(${a})</#if></#list>";
        Assertions.assertEquals ("VAL = ARG(1) + ARG(3);", render (source, model ("action", "$$ = $1 + $3;")));
    }

    @Test
    public void testBuiltInReturnsSequence () throws Exception
    {
        Assertions.assertEquals ("5", render ("${action?actioncode()?size}", model ("action", "abc$$def$1hij")));
    }

    @Test
    public void testBuiltInRejectsNonBeanString () throws Exception
    {
        // A string literal is a SimpleScalar, not a beans-wrapped StringModel.
        String message = renderError ("${\"abc\"?actioncode()?size}", model ());
        assertContains ("string", message);
    }

    @Test
    public void testBuiltInRejectsNumber () throws Exception
    {
        String message = renderError ("${n?actioncode()?size}", model ("n", Integer.valueOf (1)));
        assertContains ("string", message);
    }

    private static void checkCode (String code)
    {
        Assertions.assertArrayEquals (new String[]{ code }, ActionCodeBI.parseActionCode (code));
        // the values around it are still found
        Assertions.assertArrayEquals (new String[]{ "", "1", " " + code + "\n", "$" }, ActionCodeBI.parseActionCode ("$1 " + code + "\n$$"));
    }

    @Test
    public void testLiteralsAndComments ()
    {
        checkCode ("\"cost $1 and $$\"");
        checkCode ("\"a \\\" $1\"");
        checkCode ("\"\\\\\" + \"$1\"");
        checkCode ("'\"' + \"$1\" + '\\'' + '$'");
        checkCode ("\"/* \" + \"$1 */\"");
        checkCode ("\"\"");
        checkCode ("// $1 \" '");
        checkCode ("/* $1\n * don't $$ */");
        checkCode ("/**/");
    }

    @Test
    public void testOutsideOfLiterals ()
    {
        Assertions.assertArrayEquals (new String[]{ "\"$1\" + ", "1", " + \"$2\"" }, ActionCodeBI.parseActionCode ("\"$1\" + $1 + \"$2\""));
        Assertions.assertArrayEquals (new String[]{ "", "1", " / ", "2" }, ActionCodeBI.parseActionCode ("$1 / $2"));
        Assertions.assertArrayEquals (new String[]{ "'a' + ", "1", " + 'b'" }, ActionCodeBI.parseActionCode ("'a' + $1 + 'b'"));
        Assertions.assertArrayEquals (new String[]{ "// a\n", "1" }, ActionCodeBI.parseActionCode ("// a\n$1"));
        Assertions.assertArrayEquals (new String[]{ "/* a */", "1" }, ActionCodeBI.parseActionCode ("/* a */$1"));
    }

    /**
     * Not valid Java code, but the values must not get lost.
     */
    @Test
    public void testUnfinished ()
    {
        Assertions.assertArrayEquals (new String[]{ "\" ", "1" }, ActionCodeBI.parseActionCode ("\" $1"));
        Assertions.assertArrayEquals (new String[]{ "' ", "1", "\n'" }, ActionCodeBI.parseActionCode ("' $1\n'"));
        Assertions.assertArrayEquals (new String[]{ "/* ", "1" }, ActionCodeBI.parseActionCode ("/* $1"));
        Assertions.assertArrayEquals (new String[]{ "\"\\" }, ActionCodeBI.parseActionCode ("\"\\"));
        Assertions.assertArrayEquals (new String[]{ "/" }, ActionCodeBI.parseActionCode ("/"));
    }

    @Test
    public void testLongLiteral ()
    {
        StringBuilder code = new StringBuilder ("\"");
        for (int i = 0; i < 100000; ++i)
        {
            code.append ("$1\\n");
        }
        checkCode (code.append ('"').toString ());
    }

    @Test
    public void testReturnsValue ()
    {
        String[] values = { "return 0;", "return(0);", "a (); return\n1;", "if (a) return -1; b ();", "{return $1;}", "return /* ; */ 5;",
                            "return // ;\n5;", "return \"a\";", "return 'a';", "return; return 1;", "return /5;" };
        for (String action : values)
        {
            Assertions.assertTrue (ActionCodeBI.returnsValue (action), action);
        }
        String[] others = { "", "return", "return;", "return ;", "return /* 1 */ ;", "return // 1\n;", "// return 1;", "/* return 1; */ return;",
                            "a (\"return 1;\");", "returns 1;", "a.return1 (2);", "_return (1);", "$$ = $1;", "a = '\"'; // return 1;", "a = b / c;" };
        for (String action : others)
        {
            Assertions.assertFalse (ActionCodeBI.returnsValue (action), action);
        }
    }
}
