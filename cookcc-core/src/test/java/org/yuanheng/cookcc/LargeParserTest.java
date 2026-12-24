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
import java.nio.file.Files;
import java.util.*;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * Tests parsers with so many actions that they do not fit into yyParse ().
 *
 * @author  Heng Yuan
 */
public class LargeParserTest
{
    /** HotSpot does not compile a method with more bytecode than this. */
    private final static int LIMIT = 8000;

    @TempDir
    public File m_folder;

    private static String getWord (int number)
    {
        char[] word = new char[5];
        for (int i = word.length - 1; i >= 0; --i)
        {
            word[i] = (char)('a' + number % 4);
            number /= 4;
        }
        return new String (word);
    }

    /**
     * A grammar with a rule for each word of 5 letters.
     *
     * @param   count
     *          the number of words.
     * @param   action
     *          the action for the rule of each word.  @ is the word.
     * @param   rest
     *          more rules, and the code.
     */
    private GeneratedCode generate (int count, String action, String rest, String... options) throws Exception
    {
        StringBuilder text = new StringBuilder ("<cookcc><tokens>A B C D X Y SPACE</tokens><lexer position=\"true\">");
        for (String token : new String[] { "A", "B", "C", "D", "X", "Y" })
        {
            text.append ("<rule><pattern>").append (token.toLowerCase ()).append ("</pattern><action>_yyValue = yyText (); return ")
                .append (token).append (";</action></rule>\n");
        }
        text.append ("<rule><pattern>[ \\n]+</pattern><action>return SPACE;</action></rule>");
        text.append ("<rule><pattern><![CDATA[<<EOF>>]]></pattern><action>return 0;</action></rule></lexer>\n");
        text.append ("<parser start=\"s\"><ignore list=\"SPACE\" capture=\"SPACE\"/>\n<grammar rule=\"word\">\n");
        for (int i = 0; i < count; ++i)
        {
            String word = getWord (i);
            text.append ("<rhs>").append (word.toUpperCase ().replaceAll ("(?<=.)(?=.)", " "));
            text.append ("</rhs><action><![CDATA[").append (action.replace ("@", word)).append ("]]></action>\n");
        }
        text.append ("</grammar>\n").append (rest).append ("</cookcc>");
        File file = new File (m_folder, "large.xcc");
        Files.write (file.toPath (), text.toString ().getBytes ("UTF-8"));
        return GeneratedCode.generate (GeneratedCode.parseXml (file), m_folder, "Large", options);
    }

    private final static String CODE = "<code>public final java.util.List&lt;String> out = new java.util.ArrayList&lt;String> ();</code>";

    private final static String RULES = "<grammar rule=\"s\"><rhs>words</rhs><action>out.add (\"end\"); return 0;</action></grammar>" +
        "<grammar rule=\"words\"><rhs></rhs><rhs>words word</rhs><action>out.add ((String)$2);</action></grammar></parser>" + CODE;

    private TreeMap<String, Integer> getSizes () throws IOException
    {
        return MethodSizes.read (new File (m_folder, "Large.class"));
    }

    // yyParse () and the methods with the actions are below the limit
    private int checkSizes () throws IOException
    {
        TreeMap<String, Integer> sizes = getSizes ();
        int count = 0;
        for (String name : sizes.keySet ())
        {
            if (name.startsWith ("yyActions") || "yyParse".equals (name))
            {
                ++count;
                Assertions.assertTrue (sizes.get (name).intValue () < LIMIT, name + ": " + sizes.get (name));
            }
        }
        return count - 1;
    }

    /**
     * Every rule runs its own action, also the first and the last one of each method.
     */
    @ParameterizedTest
    @ValueSource (strings = { "ecs", "compressed" })
    public void testAllRules (String table) throws Exception
    {
        int count = 1000;
        GeneratedCode code = generate (count, "$$ = \"@ \" + $1 + $2 + $3 + $4 + $5;", RULES, "-parsertable", table);
        Assertions.assertTrue (checkSizes () > 1);
        StringBuilder input = new StringBuilder ();
        List<String> expected = new ArrayList<String> ();
        for (int i = 0; i < count; ++i)
        {
            input.append (getWord (i)).append (i % 3 == 0 ? "\n" : "");
            expected.add (getWord (i) + " " + getWord (i));
        }
        expected.add ("end");
        Assertions.assertEquals (0, code.parse (input.toString ()));
        Assertions.assertEquals (expected, code.getOut ());
    }

    /**
     * A small grammar has its actions in yyParse (), as before.
     */
    @Test
    public void testSmall () throws Exception
    {
        GeneratedCode code = generate (10, "$$ = \"@\";", RULES);
        Assertions.assertEquals (0, checkSizes ());
        Assertions.assertEquals (0, code.parse ("aaaab aaaaa"));
        Assertions.assertEquals (list ("aaaab", "aaaaa", "end"), code.getOut ());
    }

    /**
     * Around the sizes where the actions leave yyParse () and where they need
     * one more method, every grammar compiles and works.
     */
    @Test
    public void testBoundaries () throws Exception
    {
        TreeSet<Integer> methods = new TreeSet<Integer> ();
        for (int count = 30; count <= 270; count += 12)
        {
            GeneratedCode code = generate (count, "$$ = \"@\";", RULES);
            methods.add (Integer.valueOf (checkSizes ()));
            String last = getWord (count - 1);
            Assertions.assertEquals (0, code.parse ("aaaaa " + last));
            Assertions.assertEquals (list ("aaaaa", last, "end"), code.getOut ());
        }
        Assertions.assertTrue (methods.containsAll (Arrays.asList (0, 1, 2)), methods.toString ());
    }

    /**
     * A return in an action ends yyParse () with that value, and other actions
     * do not end it.
     */
    @Test
    public void testReturn () throws Exception
    {
        String action = "if (\"@\".equals (\"bbbbb\")) { out.add (\"stop\"); return 0; } if ($1.equals (\"c\")) return -7; $$ = \"@\";";
        GeneratedCode code = generate (1024, action, RULES);
        Assertions.assertTrue (checkSizes () > 1);
        Assertions.assertEquals (0, code.parse ("aaaaa bbbbb aaaaa"));
        Assertions.assertEquals (list ("aaaaa", "stop"), code.getOut ());
        code = code.newInstance ();
        Assertions.assertEquals (-7, code.parse ("aaaaa ddddd cdcdc aaaaa"));
        Assertions.assertEquals (list ("aaaaa", "ddddd"), code.getOut ());
        // a syntax error after actions that did not return
        code = code.newInstance ();
        Assertions.assertEquals (1, code.parse ("aaaaa x"));
    }

    /**
     * An action without a value has none, even if the rule before it had one.
     */
    @Test
    public void testNoValue () throws Exception
    {
        GeneratedCode code = generate (1024, "if (!$1.equals (\"b\")) $$ = \"@\" + $5; else out.add (\"none\");", RULES);
        Assertions.assertTrue (checkSizes () > 1);
        Assertions.assertEquals (0, code.parse ("aaaaa baaaa daaaa"));
        Assertions.assertEquals (list ("aaaaaa", "none", null, "daaaaa", "end"), code.getOut ());
    }

    @Test
    public void testException () throws Exception
    {
        final GeneratedCode code = generate (1024, "if ($1.equals (\"b\")) throw new IOException (\"@\"); $$ = \"@\" + $5;", RULES);
        Assertions.assertTrue (checkSizes () > 1);
        IOException ex = Assertions.assertThrows (IOException.class, () -> code.parse ("aaaaa bcdab"));
        Assertions.assertEquals ("bcdab", ex.getMessage ());
    }

    /**
     * Positions, captured tokens and the error recovery.  The integration tests
     * have the operators of the extended grammar.
     */
    @Test
    public void testFeatures () throws Exception
    {
        String rules = "<grammar rule=\"s\"><rhs>items X</rhs><action>return 3;</action></grammar>" +
            "<grammar rule=\"items\"><rhs></rhs><rhs>items item</rhs><action>out.add ((String)$2);</action></grammar>" +
            "<grammar rule=\"item\"><rhs>word</rhs><action>$$ = $1;</action><rhs>error X</rhs><action>$$ = \"error\";</action></grammar></parser>" + CODE;
        GeneratedCode code = generate (1024, "$$ = \"@ \" + yyGetLine (0) + \".\" + yyGetEndColumn (0) + \" \" + (getCapturedTerminals (2) == null ? 0 : getCapturedTerminals (2).size ());", rules, "-debug");
        Assertions.assertTrue (checkSizes () > 1);
        Assertions.assertEquals (3, code.parse ("a bcda\naaaaa ab x\n cccccx"));
        Assertions.assertEquals (list ("abcda 1.7 1", "aaaaa 2.6 0", "error", "ccccc 3.7 0"), code.getOut ());
    }

    /**
     * The actions can use the local variables of parserprolog, so they stay in
     * yyParse ().
     */
    @Test
    public void testProlog () throws Exception
    {
        GeneratedCode code = generate (400, "$$ = \"@\" + ++count;", RULES + "<code name=\"parserprolog\">int count = 0;</code>");
        Assertions.assertEquals (0, count ("yyActions"));
        Assertions.assertEquals (0, code.parse ("aaaaa baaaa"));
        Assertions.assertEquals (list ("aaaaa1", "baaaa2", "end"), code.getOut ());
        // an empty one has no variables
        generate (400, "$$ = \"@\" + $1;", RULES + "<code name=\"parserprolog\"> \n </code>");
        Assertions.assertTrue (count ("yyActions") > 1);
    }

    private int count (String prefix) throws IOException
    {
        int count = 0;
        for (String name : getSizes ().keySet ())
        {
            count += name.startsWith (prefix) ? 1 : 0;
        }
        return count;
    }

    /**
     * Actions whose bytecode is large for the length of their code.  Together,
     * they are also larger than the 64 KB that Java allows for a method.
     */
    @ParameterizedTest
    @ValueSource (strings =
    {
        "int a=1,b=2,c=3; String s=\"\"+a+b+c+a+b+c+a+b+c+a+b+c; $$ = s;",
        "Object[] a={1,2,3,4,5,6,7,8,9,10,11,12,13,14,15,16}; $$ = \"\" + a.length;",
        "long a=1L,b=2L; a+=b; a*=b; a-=b; b=a/b%a; a<<=2; a^=b; $$ = String.valueOf (a>b&&a!=b||a==b?a:b);",
        "try { out.size (); } finally { out.size (); } for (int i=0;i<2;++i) { out.size (); } synchronized (this) { $$ = \"@\" + $2; }",
        "$$ = $1; $$ = $2; $$ = $3; $$ = $4; $$ = $5; $$ = $1; $$ = $2; $$ = $3; $$ = $4; $$ = \"@\";"
    })
    public void testDenseActions (String action) throws Exception
    {
        GeneratedCode code = generate (1024, action, RULES);
        Assertions.assertTrue (checkSizes () > 1);
        Assertions.assertEquals (0, code.parse ("ddddd aaaaa"));
        Assertions.assertEquals (3, code.getOut ().size ());
    }

    /**
     * One action that is larger than a group is in a method of its own.
     */
    @Test
    public void testLargeAction () throws Exception
    {
        StringBuilder action = new StringBuilder ("if (\"@\".equals (\"aaaab\")) { ");
        for (int i = 0; i < 700; ++i)
        {
            action.append ("out.size (); ");
        }
        GeneratedCode code = generate (4, action.append ("} $$ = \"@\";").toString (), RULES);
        Assertions.assertTrue (count ("yyActions") >= 4);
        Assertions.assertEquals (0, code.parse ("aaaab aaaaa aaaad"));
        Assertions.assertEquals (list ("aaaab", "aaaaa", "aaaad", "end"), code.getOut ());
    }

    private boolean hasIntegerMethod () throws IOException
    {
        String source = new String (Files.readAllBytes (new File (m_folder, "Large.java").toPath ()), "UTF-8");
        return source.contains ("private Integer yyActions");
    }

    /**
     * A few actions that return a value stay in yyParse (), so that the other
     * methods need no result.  Too many of them go to the other methods too.
     */
    @Test
    public void testReturnMethods () throws Exception
    {
        generate (1000, "$$ = \"@ return 1\"; // return 2", RULES);
        Assertions.assertTrue (checkSizes () > 1);
        Assertions.assertFalse (hasIntegerMethod ());
        generate (1000, "if ($1.equals (\"b\")) return 2; $$ = \"@\";", RULES);
        Assertions.assertTrue (checkSizes () > 1);
        Assertions.assertTrue (hasIntegerMethod ());
    }

    /**
     * The rules that return are between the others, and each runs its own action.
     */
    @Test
    public void testMixedReturns () throws Exception
    {
        StringBuilder rules = new StringBuilder ("<grammar rule=\"word\">");
        for (int i = 0; i < 6; ++i)
        {
            String word = getWord (i * 5).substring (1);
            rules.append ("<rhs>X ").append (word.toUpperCase ().replaceAll ("(?<=.)(?=.)", " ")).append ("</rhs><action>return ").append (10 + i).append (";</action>");
            rules.append ("<rhs>Y ").append (word.toUpperCase ().replaceAll ("(?<=.)(?=.)", " ")).append ("</rhs><action>$$ = \"y").append (i).append ("\";</action>");
        }
        rules.append ("</grammar>").append (RULES);
        GeneratedCode code = generate (600, "$$ = \"@\";", rules.toString ());
        Assertions.assertTrue (checkSizes () > 1);
        Assertions.assertFalse (hasIntegerMethod ());
        for (int i = 0; i < 6; ++i)
        {
            String word = getWord (i * 5).substring (1);
            code = code.newInstance ();
            Assertions.assertEquals (10 + i, code.parse ("aaaaa y" + word + " x" + word + " aaaaa"));
            Assertions.assertEquals (list ("aaaaa", "y" + i), code.getOut ());
        }
    }

    /**
     * An action with function="true" keeps a method of its own in a large grammar.
     */
    @Test
    public void testFunction () throws Exception
    {
        String rules = "<grammar rule=\"word\"><rhs>X A</rhs><action function=\"true\">$$ = \"own\";</action>" +
            "<rhs>X B</rhs><action function=\"true\">if (out.size () > 2) return 4; $$ = \"b\";</action></grammar>" + RULES;
        GeneratedCode code = generate (600, "$$ = \"@\";", rules);
        Assertions.assertTrue (checkSizes () > 1);
        Assertions.assertEquals (4, code.parse ("xa xb aaaab xb aaaaa"));
        Assertions.assertEquals (list ("own", "b", "aaaab"), code.getOut ());
    }
}
