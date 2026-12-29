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
package org.yuanheng.cookcc.util;

import java.util.*;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 * @author  Heng Yuan
 */
public class ActionUtilsTest
{
    @Test
    public void testReturnsValue ()
    {
        String[] values = { "return 0;", "return(0);", "a (); return\n1;", "if (a) return -1; b ();", "{return $1;}", "return /* ; */ 5;",
                            "return // ;\n5;", "return \"a\";", "return 'a';", "return; return 1;", "return /5;",
                            // a Unicode escape can hide the word
                            "ret\\u0075rn 1;", "// \\u000a return 1;", "a (\"\\u00e9\");" };
        for (String action : values)
        {
            Assertions.assertTrue (ActionUtils.returnsValue (action), action);
        }
        String[] others = { "", "return", "return;", "return ;", "return /* 1 */ ;", "return // 1\n;", "// return 1;", "/* return 1; */ return;",
                            "a (\"return 1;\");", "returns 1;", "a.return1 (2);", "_return (1);", "$$ = $1;", "a = '\"'; // return 1;", "a = b / c;" };
        for (String action : others)
        {
            Assertions.assertFalse (ActionUtils.returnsValue (action), action);
        }
    }

    @Test
    public void testIsEmpty ()
    {
        for (String action : new String[] { "", " \t\r\n", "// a", "/* $$ = $1; */ // b\n" })
        {
            Assertions.assertTrue (ActionUtils.isEmpty (action), action);
        }
        // a Unicode escape can end a comment
        for (String action : new String[] { ";", "{}", "/* a", "/", "\"\"",
                                              "// \\u000a a ();", "// \u200b", "// a\ra ();", "\u2003", "\u001c" })
        {
            Assertions.assertFalse (ActionUtils.isEmpty (action), action);
        }
    }

    @Test
    public void testPassesValue ()
    {
        for (String action : new String[] { "$$ = $1;", "$$=$1;", " $$\n=\t$1 ; ", "/* a */ $$ = /* $2 */ $1; // b" })
        {
            Assertions.assertTrue (ActionUtils.passesValue (action), action);
        }
        String[] others = { "", "$$ = $1", "$$ = $2;", "$$ = $11;", "$$ == $1;", "$$ += $1;", "$1 = $$;", "$$ = ($1);", "$$ = $1.a;",
                            "$$ = -$1;", "$$ = $1;;",
                            "{ $$ = $1; }", "a = $$ = $1;", "return $1;", "// $$ = $1;",
                            "\"$$ = $1;\"", "$$ = \"$1\";", "$$ = $1; // \\u000a a ();", "$$ = $1; // a\rb ();", "$$\u2003= $1;" };
        for (String action : others)
        {
            Assertions.assertFalse (ActionUtils.passesValue (action), action);
        }
    }

    private static void checkSkip (int expected, String code)
    {
        Assertions.assertEquals (expected, ActionUtils.skipText (code, 0), code);
    }

    @Test
    public void testSkipText ()
    {
        checkSkip (3, "\"a\" b");
        checkSkip (6, "\"\\\"bc\" d");
        checkSkip (4, "'\\''+");
        checkSkip (4, "// a\nb");
        checkSkip (4, "// a");
        checkSkip (4, "// a\rb");
        checkSkip (4, "// a\r\nb");
        checkSkip (7, "/* a */ b");
        Assertions.assertEquals (5, ActionUtils.skipText ("a \"b\" c", 2));
    }

    /**
     * What is not a literal or comment, or does not end, is not skipped.
     */
    @Test
    public void testNoText ()
    {
        for (String code : new String[] { "a \"b\"", " // a", "/ 2", "/", "/* a", "/*/", "\"a", "\"a\n\"", "\"a\r\"", "'", "\"a\\" })
        {
            checkSkip (0, code);
        }
    }

    @Test
    public void testSkipTextBlock ()
    {
        for (String block : new String[] { "\"\"\"\na\"\"\"", "\"\"\" \t\f\r\n  a\n  \"\"\"", "\"\"\"\r\"\"\"", "\"\"\"\n$1 \"a\" \"\"b /* ' // {\n\"\"\"",
                                           "\"\"\"\n\\\"\"\" \"\\\"\" \\\"\"\"\"", "\"\"\"\n\\\\\"\"\"", "\"\"\"\na \\\nb\"\"\"" })
        {
            checkSkip (block.length (), block);
            checkSkip (block.length (), block + " + \"a\"; \"\"\"\n\"\"\"");
            // a fourth quote is not a part of it
            checkSkip (block.length (), block + "\"");
        }
    }

    /**
     * Three quotes that are not a text block are an empty string and one more quote.
     */
    @Test
    public void testNoTextBlock ()
    {
        for (String code : new String[] { "\"\"\"", "\"\"\"\"\"\"", "\"\"\"a\n\"\"\"", "\"\"\" \"\n\"\"\"", "\"\"\"\n", "\"\"\"\na\"\"",
                                          "\"\"\"\na\\\"\"\"", "\"\"\"\na\\" , "\"\"\n\"\"\"", "\"\"\"  " })
        {
            checkSkip (2, code);
        }
        checkSkip (2, "'''\na'''");
    }

    @Test
    public void testTextBlockActions ()
    {
        String block = "s = \"\"\"\n  return 1; \" /* \n int a;\"\"\";";
        Assertions.assertFalse (ActionUtils.returnsValue (block));
        Assertions.assertTrue (ActionUtils.returnsValue (block + " return 5; /* */"));
        Assertions.assertFalse (ActionUtils.hasName (block, Collections.singleton ("a")));
        Assertions.assertTrue (ActionUtils.hasName (block + " a = 1; /* */", Collections.singleton ("a")));
        checkNames (block);
        checkNames (block + " int b; /* */", "b");
    }

    private static void checkNames (String code, String... names)
    {
        Assertions.assertEquals (new TreeSet<String> (Arrays.asList (names)), new TreeSet<String> (ActionUtils.getDeclaredNames (code)), code);
    }

    @Test
    public void testDeclaredNames ()
    {
        checkNames ("int a = 0;", "a");
        checkNames ("int a, b = 1, c;", "a", "b", "c");
        checkNames ("int a[] = { 1 }; long[] b;", "a", "b");
        checkNames ("final List<String> a = new ArrayList<String> ();", "a");
        checkNames ("Map<String, List<Integer>> a;", "a");
        checkNames ("java.util.List<?> a /* = */ = null;", "a");
        checkNames ("@A (\"x\") String // b\n a;", "a");
        checkNames ("for (String a : list) { }", "a");
        checkNames ("var a = 1;", "a");
        checkNames ("class A { } interface B { } enum C { }", "A", "B", "C");
        checkNames ("char a = ';'; String b = \"int c = 0;\";", "a", "b");
    }

    /**
     * The variable of an instanceof can be used after its statement.
     */
    @Test
    public void testPatternVariables ()
    {
        checkNames ("if (!(o instanceof String a)) { return 1; }", "a");
        checkNames ("if (!(o instanceof final String a)) { return 1; }", "a");
        checkNames ("if (!(o instanceof String a) || a.isEmpty ()) { return 1; }", "a");
        checkNames ("if (!(o instanceof String a && b > 1)) { return 1; }", "a");
        checkNames ("if (!(o instanceof String a & b)) { return 1; }", "a");
        checkNames ("while (!(o instanceof int[] a /* ) */ )) { o = next (); }", "a");
        checkNames ("if (!(o instanceof java.util.List<?> a)) return 1;", "a");
        checkNames ("if (!(o instanceof Map<String, List<int[]>> a)) return 1;", "a");
        checkNames ("if (!(o instanceof A a && p instanceof B b)) return 1;", "a", "b");
        checkNames ("if (!(o instanceof A (int a, List<B> b, C (var c)))) return 1;", "a", "b", "c");
    }

    /**
     * Fields in conditions and arguments are not variables, also with an instanceof
     * before them.
     */
    @Test
    public void testNoPatternVariables ()
    {
        for (String code : new String[] { "if (o instanceof String) a = 1;", "if (o instanceof List<?>) a (b);",
                                          "if (o instanceof A && b > c) d = 1;", "if (o instanceof A || b > c || d) e = 1;",
                                          "if (o instanceof A) a (b, c);", "if (o instanceof A && (b < c) && d > e) f = 1;",
                                          "if (o instanceof A) return (a);",
                                          "assert o instanceof A && b > c & d;", "assert o instanceof A && b > c || d;",
                                          "if (a > b) c = 1;", "a (b, c);", "x (\"o instanceof A a)\");", "// o instanceof A a)" })
        {
            checkNames (code);
        }
    }

    @Test
    public void testNoDeclaredNames ()
    {
        for (String code : new String[] { "", "a", "a = 1;", "a (); b = 2;", "this.a = 1;", "a.b = c;", "a (b);", "// int a = 0;", "/* int a; */",
                                          "a (\"int b;\");", "a (new int[1]);", "a = new String[2];", "if (a) b = 1; else c = 2;", "a[1] = 2;" })
        {
            checkNames (code);
        }
    }

    @Test
    public void testHasName ()
    {
        Set<String> names = new HashSet<String> (Arrays.asList ("a", "b"));
        for (String code : new String[] { "a", "x = a;", "$$ = b + 1;", "f(a)", "a.c ()", "c.a", "\\u0061 = 1;" })
        {
            Assertions.assertTrue (ActionUtils.hasName (code, names), code);
        }
        for (String code : new String[] { "", "c", "ab", "a1", "_a", "\"a\"", "'a'", "// a", "/* a */ c", "$$ = $1;", "\"\\n\"" })
        {
            Assertions.assertFalse (ActionUtils.hasName (code, names), code);
        }
        Assertions.assertFalse (ActionUtils.hasName ("a", new HashSet<String> ()));
        Assertions.assertFalse (ActionUtils.hasName ("\\u0061 = 1;", new HashSet<String> ()));
        // the names are not known
        String wide = new String (Character.toChars (0x10400));
        for (String code : new String[] { "int \\u0061 = 1;", "// \\u000a int a = 1;", "b (\"\\u0022); int a = 1; b (\"\");",
                                          "int " + wide + " = 1;", "int a" + (char)0x200d + " = 1;" })
        {
            Assertions.assertNull (ActionUtils.getDeclaredNames (code), code);
            Assertions.assertTrue (ActionUtils.hasName (code, Collections.singleton ("c")), code);
        }
        Assertions.assertNotNull (ActionUtils.getDeclaredNames ("a (\"\\n\", '\\\\', '\u00e9');\r\n\t"));
    }
}
