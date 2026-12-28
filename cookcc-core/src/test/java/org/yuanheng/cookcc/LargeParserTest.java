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
        return getWord (number, 5);
    }

    private static String getWord (int number, int length)
    {
        char[] word = new char[length];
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
        return generate (count, 5, action, rest, options);
    }

    private GeneratedCode generate (int count,
                                    int length,
                                    String action,
                                    String rest,
                                    String... options) throws Exception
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
            String word = getWord (i, length);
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
     * With many rules, the numbers in the switch of a method count too, also if
     * its actions are short.
     */
    @ParameterizedTest
    @ValueSource (ints = { 1000, 1400, 2500 })
    public void testManyRules (int count) throws Exception
    {
        for (String action : new String[] { "out.add (\"@\");", "$$ = \"@\";", "return 5;" })
        {
            GeneratedCode code = generate (count, 6, action, RULES);
            Assertions.assertTrue (checkSizes () > 1);
            int result = code.parse ("aaaaaa " + getWord (count - 1, 6));
            Assertions.assertEquals (action.startsWith ("return") ? 5 : 0, result);
            Assertions.assertEquals (action.startsWith ("return") ? 0 : action.startsWith ("$$") ? 3 : 5, code.getOut ().size ());
        }
    }

    /**
     * With numbers of other rules in between, the methods still are below the limit.
     */
    @Test
    public void testSparseRules () throws Exception
    {
        StringBuilder rules = new StringBuilder ("<grammar rule=\"word\">");
        for (int i = 0; i < 450; ++i)
        {
            rules.append ("<rhs>X ").append (getWord (i).toUpperCase ().replaceAll ("(?<=.)(?=.)", " "));
            rules.append ("</rhs><action>").append (i % 3 == 0 ? "$$ = \"x\";" : "++count;").append ("</action>");
        }
        rules.append ("<rhs>Y</rhs><action>return count;</action></grammar>");
        GeneratedCode code = generate (1, "$$ = \"@\";", rules + RULES + prolog ("int count = 6;"));
        Assertions.assertTrue (checkSizes () > 0);
        Assertions.assertEquals (8, code.parse ("xaaaaa xaaaab xaaaac x" + getWord (447) + " y"));
        Assertions.assertEquals (list ("x", null, null, "x"), code.getOut ());
    }

    /**
     * Most rules have one token and pass its value or have none, so the parser
     * needs no code for them.  The others have actions, and gaps between their
     * numbers, which count in yyParse () and in the other methods.
     */
    @ParameterizedTest
    @ValueSource (strings = { "", "out.add (\"@\");", "out.size (); out.size (); out.add (\"@\");" })
    public void testGaps (String action) throws Exception
    {
        for (int count = 400; count <= 1600; count += 300)
        {
            StringBuilder tokens = new StringBuilder ();
            StringBuilder patterns = new StringBuilder ();
            StringBuilder rules = new StringBuilder ();
            for (int i = 0; i < count; ++i)
            {
                String token = "K" + i;
                tokens.append (token).append (' ');
                patterns.append ("<rule><pattern>").append (token).append (";</pattern><action>return ").append (token).append (";</action></rule>");
                String rhs = i % 4 == 0 ? token + " " + token : token;
                String code = i % 4 == 0 ? action.replace ("@", token) : i % 2 == 0 ? "" : "$$ = $1;";
                rules.append ("<rhs>").append (rhs).append ("</rhs><action>").append (code).append ("</action>");
            }
            String text = "<cookcc><tokens>" + tokens + "</tokens><lexer><rule><pattern>[0-9]+</pattern></rule>" + patterns +
                "<rule><pattern><![CDATA[<<EOF>>]]></pattern><action>return 0;</action></rule></lexer><parser start=\"s\">" +
                "<grammar rule=\"s\"><rhs>words</rhs><action>return 7;</action></grammar><grammar rule=\"words\"><rhs></rhs><rhs>words word</rhs></grammar>" +
                "<grammar rule=\"word\">" + rules + "</grammar></parser>" + CODE + "</cookcc>";
            File file = new File (m_folder, "large.xcc");
            Files.write (file.toPath (), text.getBytes ("UTF-8"));
            GeneratedCode code = GeneratedCode.generate (GeneratedCode.parseXml (file), m_folder, "Large");
            checkSizes ();
            String last = "K" + (count - 4) / 4 * 4;
            Assertions.assertEquals (7, code.parse ("K0;K0;K1;K2;K3;" + last + ";" + last + ";"));
            Assertions.assertEquals (action.isEmpty () ? list () : list ("K0", last), code.getOut ());
        }
    }

    /**
     * A return that is written with a Unicode escape ends the parser too.
     */
    @Test
    public void testEscapedReturn () throws Exception
    {
        String rules = "<grammar rule=\"word\"><rhs>X</rhs><action>ret\\u0075rn 17;</action></grammar>" + RULES;
        // so many actions that return that they do not fit into yyParse ()
        for (String action : new String[] { "$$ = \"@\";", "if ($1.equals (\"b\")) ret\\u0075rn 3; $$ = \"@\";" })
        {
            GeneratedCode code = generate (1000, action, rules);
            Assertions.assertTrue (checkSizes () > 1);
            Assertions.assertEquals (17, code.parse ("aaaaa x"));
            Assertions.assertEquals (list ("aaaaa"), code.getOut ());
        }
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

    private static String prolog (String code)
    {
        return "<code name=\"parserprolog\"><![CDATA[" + code + "]]></code>";
    }

    /**
     * The actions that use the local variables of parserprolog stay in yyParse ().
     */
    @Test
    public void testPrologVariables () throws Exception
    {
        // all of them
        GeneratedCode code = generate (400, "$$ = \"@\" + ++count;", RULES + prolog ("int count = 0;"));
        Assertions.assertEquals (0, code.parse ("aaaaa baaaa"));
        Assertions.assertEquals (list ("aaaaa1", "baaaa2", "end"), code.getOut ());
        String source = new String (Files.readAllBytes (new File (m_folder, "Large.java").toPath ()), "UTF-8");
        Assertions.assertTrue (source.lastIndexOf ("++count") < source.indexOf (" yyActions1 (int yyRuleState)"));

        // a few of them, between the others
        String rules = "<grammar rule=\"word\"><rhs>X A</rhs><action>$$ = \"x\" + ++count + names;</action>" +
            "<rhs>X B</rhs><action>names.add (\"b\"); $$ = \"b\";</action><rhs>Y</rhs><action>if (count == 1) return 9; $$ = \"y\";</action></grammar>" + RULES;
        String variables = "// words\nfinal java.util.List<String> names = new java.util.ArrayList<String> (); int a, count = 0;";
        code = generate (600, "$$ = \"@\";", rules + prolog (variables));
        Assertions.assertTrue (checkSizes () > 1);
        Assertions.assertEquals (9, code.parse ("aaaaa y xb aaaab xa y aaaaa"));
        Assertions.assertEquals (list ("aaaaa", "y", "b", "aaaab", "x1[b]"), code.getOut ());
    }

    /**
     * A variable of parserprolog can have the name of a field.  The actions
     * must not use the field.
     */
    @Test
    public void testPrologHidesField () throws Exception
    {
        String rules = RULES.replace (CODE, CODE.replace ("</code>", " private String text = \"field\";</code>"));
        Assertions.assertNotEquals (RULES, rules);
        GeneratedCode code = generate (400, "$$ = \"@\" + text;", rules + prolog ("String text = \"local\";"));
        Assertions.assertEquals (0, code.parse ("aaaaa"));
        Assertions.assertEquals (list ("aaaaalocal", "end"), code.getOut ());
        // without a variable, it is the field
        code = generate (400, "$$ = \"@\" + text;", rules + prolog ("text = \"set\";"));
        Assertions.assertTrue (checkSizes () > 1);
        Assertions.assertEquals (0, code.parse ("aaaaa"));
        Assertions.assertEquals (list ("aaaaaset", "end"), code.getOut ());
    }

    /**
     * The format of a type can use a variable too.
     */
    @Test
    public void testPrologFormat () throws Exception
    {
        String rules = "<type format=\"(prefix + {0})\">A</type>" + RULES;
        GeneratedCode code = generate (600, "$$ = \"@\" + $1;", rules + prolog ("String prefix = \"-\";"));
        Assertions.assertEquals (0, code.parse ("aaaab bcdab"));
        Assertions.assertEquals (list ("aaaab-a", "bcdabb", "end"), code.getOut ());
        // $$ has no format
        generate (600, "$$ = \"@\";", rules + prolog ("String prefix = \"-\";"));
        Assertions.assertTrue (checkSizes () > 1);
        // a format for numbers that no action uses
        String number = "<type format=\"(Integer)({0,number})\">s</type>" + RULES;
        generate (600, "$$ = \"@\";", number + prolog ("int count = 0;"));
        Assertions.assertTrue (checkSizes () > 1);
    }

    /**
     * The rule that CookCC adds for ? does not use the variables or formats.
     */
    @Test
    public void testPrologHelperRule () throws Exception
    {
        String rules = "<type format=\"(prefix + {0})\">A X</type><grammar rule=\"word\"><rhs>X? Y</rhs>" +
            "<action>$$ = prefix + yyGetValue (1);</action></grammar>" + RULES;
        GeneratedCode code = generate (600, "$$ = \"@\";", rules + prolog ("String prefix = \"-\";"));
        Assertions.assertTrue (checkSizes () > 1);
        String source = new String (Files.readAllBytes (new File (m_folder, "Large.java").toPath ()), "UTF-8");
        int start = source.indexOf (" yyActions1 (int yyRuleState)");
        Assertions.assertTrue (source.indexOf ("// internally generated optional rule") > start);
        Assertions.assertTrue (source.indexOf ("prefix + yyGetValue (1)") < start);
        Assertions.assertEquals (0, code.parse ("y aaaab xy"));
        Assertions.assertEquals (list ("-null", "aaaab", "-x", "end"), code.getOut ());
    }

    /**
     * Code that is not known to have no variables keeps all actions.
     */
    @Test
    public void testPrologEscape () throws Exception
    {
        GeneratedCode code = generate (400, "$$ = \"@\" + count;", RULES + prolog ("int c\\u006funt = 3;"));
        Assertions.assertEquals (0, count ("yyActions"));
        Assertions.assertEquals (0, code.parse ("aaaaa"));
        Assertions.assertEquals (list ("aaaaa3", "end"), code.getOut ());
    }

    /**
     * An empty one has no variables, and a long one leaves less space for the actions.
     */
    @Test
    public void testPrologSize () throws Exception
    {
        generate (400, "$$ = \"@\" + $1;", RULES + prolog (" \n "));
        Assertions.assertTrue (checkSizes () > 1);
        StringBuilder text = new StringBuilder ();
        for (int i = 0; i < 500; ++i)
        {
            text.append ("out.size (); ");
        }
        generate (90, "$$ = \"@\";", RULES);
        Assertions.assertEquals (0, checkSizes ());
        GeneratedCode code = generate (90, "$$ = \"@\";", RULES + prolog (text.toString ()));
        Assertions.assertEquals (1, checkSizes ());
        Assertions.assertEquals (0, code.parse ("aaaaa"));
        Assertions.assertEquals (list ("aaaaa", "end"), code.getOut ());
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
        "for (String s : out) { out.size (); }",
        "out.size (); out.size (); out.size (); out.size ();",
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
}
