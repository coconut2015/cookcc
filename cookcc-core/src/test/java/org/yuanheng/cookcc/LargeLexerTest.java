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

import org.yuanheng.cookcc.codegen.java.JavaCodeGen;

/**
 * Tests lexers with so many actions that they do not fit into yyLex ().
 *
 * @author  Heng Yuan
 */
public class LargeLexerTest
{
    /** HotSpot does not compile a method with more bytecode than this. */
    private final static int LIMIT = 8000;

    private final static String SPACES = rule ("[ \\n]+", "");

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

    private static String rule (String pattern, String action)
    {
        return "<rule><pattern><![CDATA[" + pattern + "]]></pattern><action><![CDATA[" + action + "]]></action></rule>\n";
    }

    private static String prolog (String code)
    {
        return "<code name=\"lexerprolog\"><![CDATA[" + code + "]]></code>";
    }

    /**
     * A lexer with a rule for each word of 5 letters.
     *
     * @param   count
     *          the number of words.
     * @param   action
     *          the action of each word.  @ is the word and # its number, from 10.
     * @param   rules
     *          more rules, after the words.
     * @param   code
     *          more code sections.
     * @param   attributes
     *          the attributes of the lexer.
     */
    private static String getText (int count, String action, String rules, String code, String attributes)
    {
        StringBuilder text = new StringBuilder ("<cookcc><lexer " + attributes + ">");
        for (int i = 0; i < count; ++i)
        {
            text.append (rule (getWord (i), action.replace ("@", getWord (i)).replace ("#", String.valueOf (i + 10))));
        }
        text.append (rules).append ("</lexer>\n<code>public final java.util.List&lt;String> out = new java.util.ArrayList&lt;String> ();")
            .append (" public int count = 100; Object value; protected boolean yyWrap () { return true; }</code>").append (code).append ("</cookcc>");
        return text.toString ();
    }

    private GeneratedCode generate (int count, String action, String rules, String code, String attributes, String... options) throws Exception
    {
        String text = getText (count, action, rules, code, attributes);
        File file = new File (m_folder, "large.xcc");
        Files.write (file.toPath (), text.getBytes ("UTF-8"));
        return GeneratedCode.generate (GeneratedCode.parseXml (file), m_folder, "Large", options);
    }

    private GeneratedCode generate (int count, String action, String rules, String code) throws Exception
    {
        return generate (count, action, rules, code, "");
    }

    // the tokens up to the end of the input
    private static List<Integer> getTokens (GeneratedCode code, String input) throws Exception
    {
        code.setInput (input);
        List<Integer> tokens = new ArrayList<Integer> ();
        while (true)
        {
            int token = code.call ("yyLex");
            if (token == 0)
            {
                return tokens;
            }
            tokens.add (Integer.valueOf (token));
        }
    }

    // yyLex () and the methods with the actions are below the limit
    private int checkSizes () throws IOException
    {
        TreeMap<String, Integer> sizes = MethodSizes.read (new File (m_folder, "Large.class"));
        int count = 0;
        for (String name : sizes.keySet ())
        {
            if (name.startsWith ("yyLexActions") || "yyLex".equals (name))
            {
                ++count;
                Assertions.assertTrue (sizes.get (name).intValue () < LIMIT, name + ": " + sizes.get (name));
            }
        }
        return count - 1;
    }

    private String getSource () throws IOException
    {
        return new String (Files.readAllBytes (new File (m_folder, "Large.java").toPath ()), "UTF-8");
    }

    /**
     * Every pattern runs its own action, also the first and the last one of each method.
     */
    @ParameterizedTest
    @ValueSource (strings = { "ecs on", "ecs off", "compressed on", "compressed off", "full on", "full off" })
    public void testAllPatterns (String variant) throws Exception
    {
        int count = 1000;
        String[] parts = variant.split (" ");
        GeneratedCode code = generate (count, "value = yyText (); return #;", SPACES, "", "", "-lexertable", parts[0], "-eob", parts[1]);
        Assertions.assertTrue (checkSizes () > 1);
        StringBuilder input = new StringBuilder ();
        List<Integer> expected = new ArrayList<Integer> ();
        for (int i = 0; i < count; ++i)
        {
            input.append (getWord (i)).append (i % 3 == 0 ? "\n" : "");
            expected.add (Integer.valueOf (i + 10));
        }
        Assertions.assertEquals (expected, getTokens (code, input.toString ()));
    }

    /**
     * A small lexer has its actions in yyLex (), as before.
     */
    @Test
    public void testSmall () throws Exception
    {
        GeneratedCode code = generate (100, "value = yyText (); return #;", SPACES, "");
        Assertions.assertEquals (0, checkSizes ());
        Assertions.assertFalse (getSource ().contains ("m_yyNoToken"));
        Assertions.assertEquals (Arrays.asList (11, 10), getTokens (code, "aaaab aaaaa"));
    }

    /**
     * Around the sizes where the actions leave yyLex () and where they need one
     * more method, every lexer compiles and works.
     */
    @ParameterizedTest
    @ValueSource (strings = { "return #;", "value = \"@\"; return #;", "value = yyText () + #; return #;",
                              "for (String s : out) { out.size (); } return #;" })
    public void testBoundaries (String action) throws Exception
    {
        TreeSet<Integer> methods = new TreeSet<Integer> ();
        for (int count = 90; count <= 690; count += 20)
        {
            // with all that can make yyLex () larger
            GeneratedCode code = generate (count, action, SPACES + rule ("^x+/y", "return 2;"), "",
                                           "position=\"true\" linemode=\"true\" bol=\"true\" yywrap=\"true\"", "-debug", "-lexertable", "compressed");
            methods.add (Integer.valueOf (checkSizes ()));
            Assertions.assertEquals (Arrays.asList (10, count + 9), getTokens (code, "aaaaa " + getWord (count - 1)));
        }
        Assertions.assertTrue (methods.contains (0) && methods.contains (2), methods.toString ());
    }

    private static String getStringSwitch (int count)
    {
        StringBuilder text = new StringBuilder ("switch (yyText ()) {");
        for (int i = 0; i < count; ++i)
        {
            text.append (" case \"w").append (i).append ("\": return ").append (i + 2000).append (";");
        }
        return text.append (" default: return 1; }").toString ();
    }

    /**
     * One action finds the keywords with a switch on the text.  It has a method of its
     * own if it is too large for yyLex () together with the other actions.
     */
    @Test
    public void testStringSwitch () throws Exception
    {
        GeneratedCode code = generate (100, "return #;", SPACES + rule ("[u-w][0-9]+", getStringSwitch (200)), "");
        Assertions.assertTrue (checkSizes () > 0);
        Assertions.assertEquals (Arrays.asList (2000, 10, 2199, 1, 1, 109), getTokens (code, "w0 aaaaa w199 w200 v1 " + getWord (99)));

        // a small one stays
        code = generate (50, "return #;", SPACES + rule ("[u-w][0-9]+", getStringSwitch (20)), "");
        Assertions.assertEquals (0, checkSizes ());
        Assertions.assertEquals (Arrays.asList (2019, 1), getTokens (code, "w19 w20"));
    }

    /**
     * Many actions have a small switch on a string.
     */
    @Test
    public void testManyStringSwitches () throws Exception
    {
        String action = "switch (yyText ()) { case \"@\": count = 1; break; case \"b\": count = 2; break; case \"c\": count = 3; } return #;";
        for (int count = 20; count <= 260; count += 40)
        {
            GeneratedCode code = generate (count, action, SPACES, "");
            checkSizes ();
            Assertions.assertEquals (Arrays.asList (10, count + 9), getTokens (code, "aaaaa " + getWord (count - 1)));
        }
    }

    /**
     * An action can return a char, leave with break or continue, or do neither.
     * Then the lexer goes on with the next token.
     */
    @ParameterizedTest
    @ValueSource (strings = { "on", "off" })
    public void testLeaving (String eob) throws Exception
    {
        String action = "char c = yyText ().charAt (0); if (c == 'a') return c; if (c == 'b') break; if (c == 'c') continue; out.add (\"@\");";
        GeneratedCode code = generate (1024, action, SPACES, "", "", "-eob", eob);
        Assertions.assertTrue (checkSizes () > 1);
        Assertions.assertEquals (Arrays.asList (97, 97), getTokens (code, "baaaa aaaaa caaaa ddddd daaaa baaaa abcda"));
        Assertions.assertEquals (list ("ddddd", "daaaa"), code.getOut ());
    }

    /**
     * An action can return 0 before the end of the input, and one that did not
     * return anything does not change the next result.
     */
    @Test
    public void testReturnZero () throws Exception
    {
        GeneratedCode code = generate (1024, "if (count == #) return 0; count = #; ", SPACES, "");
        code.setInput ("aaaaa aaaaa aaaab aaaab ddddd");
        Assertions.assertEquals (0, code.call ("yyLex"));
        Assertions.assertEquals (10, code.getField ("count"));
        Assertions.assertEquals (0, code.call ("yyLex"));
        Assertions.assertEquals (11, code.getField ("count"));
        // the end of the input
        Assertions.assertEquals (0, code.call ("yyLex"));
        Assertions.assertEquals (1033, code.getField ("count"));
    }

    @Test
    public void testException () throws Exception
    {
        final GeneratedCode code = generate (1024, "if (yyText ().charAt (0) == 'b') throw new IOException (\"@\"); return #;", SPACES, "");
        Assertions.assertTrue (checkSizes () > 1);
        code.setInput (" aaaaa bcdab aaaab");
        Assertions.assertEquals (10, code.call ("yyLex"));
        IOException ex = Assertions.assertThrows (IOException.class, () -> code.call ("yyLex"));
        Assertions.assertEquals ("bcdab", ex.getMessage ());
        Assertions.assertEquals (11, code.call ("yyLex"));
    }

    /**
     * An action can call yyLex () for the next token.
     */
    @Test
    public void testNestedCall () throws Exception
    {
        String action = "if (yyText ().charAt (0) == 'b') { int next = yyLex (); out.add (\"@ \" + next); if (next == 11) return 5; } else return #;";
        GeneratedCode code = generate (1024, action, SPACES, "");
        Assertions.assertTrue (checkSizes () > 1);
        Assertions.assertEquals (Arrays.asList (12, 5, 13), getTokens (code, "baaaa aaaaa aaaac baaab  aaaab aaaad"));
        Assertions.assertEquals (list ("baaaa 10", "baaab 11"), code.getOut ());
    }

    /**
     * What comes before an action is in the same method: trailing context, new
     * lines, groups and positions.  So are the default actions.
     */
    @ParameterizedTest
    @ValueSource (strings = { "on", "off" })
    public void testFeatures (String eob) throws Exception
    {
        String rules = SPACES +
            rule ("^x\\n", "out.add (\"line \" + yyLine () + \".\" + yyColumn ());") +
            rule ("x+/y", "out.add (yyText ()); return 1;") +
            rule ("z/y+", "out.add (yyText ()); return 2;") +
            rule ("e*f/f*g", "out.add (yyText ()); return 3;") +
            rule ("(?<name>[h-k]+)=(?<text>[l-n]+)", "out.add (yyText (\"name\") + \":\" + yyText (\"text\"));") +
            rule ("y", "out.add (\"y \" + yyLine () + \".\" + yyColumn ());");
        GeneratedCode code = generate (600, "return #;", rules, "", "position=\"true\" bol=\"true\"", "-eob", eob);
        Assertions.assertTrue (checkSizes () > 1);
        Assertions.assertTrue (getSource ().indexOf ("yyTrailSplit (\"") > getSource ().indexOf (" yyLexActions1 (int yyCase)"));
        Assertions.assertEquals (Arrays.asList (10, 1, 2, 3, 3, 11), getTokens (code, "x\naaaaa xxyzyy eeffg hi=lm\n aaaab"));
        Assertions.assertEquals (list ("line 1.1", "xx", "y 2.9", "z", "y 2.11", "y 2.12", "eef", "f", "hi:lm"), code.getOut ());
    }

    /**
     * The actions that use the local variables of lexerprolog stay in yyLex ().
     */
    @ParameterizedTest
    @ValueSource (strings = { "on", "off" })
    public void testPrologVariables (String eob) throws Exception
    {
        // all of them.  The variable starts again in each call.
        GeneratedCode code = generate (400, "if (++words == 2) return #;", SPACES, prolog ("int words = 0;"), "", "-eob", eob);
        Assertions.assertTrue (getSource ().lastIndexOf ("++words") < getSource ().indexOf (" yyLexActions1 (int yyCase)"));
        Assertions.assertEquals (Arrays.asList (11, 13), getTokens (code, "aaaaa aaaab aaaac aaaad aaaaa"));

        // a few of them, before and after the others
        String rules = SPACES + rule ("x", "++words; continue;") + rule ("y", "if (words > 1) return words; break;") + rule ("z", "out.add (\"z\");");
        code = generate (600, "return #;", rules, prolog ("// count\nint a, words = 0;"), "", "-eob", eob);
        Assertions.assertTrue (checkSizes () > 1);
        int start = getSource ().indexOf (" yyLexActions1 (int yyCase)");
        Assertions.assertTrue (getSource ().lastIndexOf ("words") < start);
        Assertions.assertTrue (getSource ().indexOf ("out.add (\"z\")") > start);
        Assertions.assertEquals (Arrays.asList (3, 10, 609, 2), getTokens (code, "yzxyxxy aaaaa xy " + getWord (599) + " xxyx"));
        Assertions.assertEquals (list ("z"), code.getOut ());
    }

    /**
     * The variable of an instanceof in lexerprolog can be used in the actions too.
     * The code needs Java 16, so this does not compile it.
     */
    @Test
    public void testPrologPatternVariable () throws Exception
    {
        String text = getText (600, "return #;", rule ("x", "out.add (text); break;") + rule ("y", "out.add (\"y\"); break;"),
                               prolog ("if (!(value instanceof String text)) { return 1; }"), "");
        File file = new File (m_folder, "large.xcc");
        Files.write (file.toPath (), text.getBytes ("UTF-8"));
        JavaCodeGen codeGen = new JavaCodeGen ();
        codeGen.getOptions ().addOption ("-d", m_folder.getPath ());
        codeGen.getOptions ().addOption ("-class", "Large");
        codeGen.generateOutput (GeneratedCode.parseXml (file));
        int start = getSource ().indexOf (" yyLexActions1 (int yyCase)");
        Assertions.assertTrue (start > 0);
        Assertions.assertTrue (getSource ().indexOf ("out.add (text)") < start);
        Assertions.assertTrue (getSource ().indexOf ("out.add (\"y\")") > start);
    }

    /**
     * A variable of lexerprolog can have the name of a field.  The actions must
     * not use the field.
     */
    @Test
    public void testPrologHidesField () throws Exception
    {
        GeneratedCode code = generate (600, "return count;", SPACES, prolog ("int count = 7;"));
        Assertions.assertEquals (Arrays.asList (7), getTokens (code, "aaaaa"));
        // without a variable, it is the field
        code = generate (600, "return count;", SPACES, prolog ("count = 8;"));
        Assertions.assertTrue (checkSizes () > 0);
        Assertions.assertEquals (Arrays.asList (8), getTokens (code, "aaaaa"));
    }

    /**
     * Code that is not known to have no variables keeps all actions.
     */
    @Test
    public void testPrologEscape () throws Exception
    {
        GeneratedCode code = generate (600, "return count;", SPACES, prolog ("int c\\u006funt = 3;"));
        Assertions.assertFalse (getSource ().contains ("yyLexActions"));
        Assertions.assertEquals (Arrays.asList (3), getTokens (code, "aaaaa"));
    }

    /**
     * A long prolog leaves less space for the actions.
     */
    @Test
    public void testPrologSize () throws Exception
    {
        generate (250, "return #;", SPACES, prolog (" \n "));
        Assertions.assertEquals (0, checkSizes ());
        StringBuilder text = new StringBuilder ();
        for (int i = 0; i < 500; ++i)
        {
            text.append ("out.size (); ");
        }
        GeneratedCode code = generate (250, "return #;", SPACES, prolog (text.toString ()));
        Assertions.assertTrue (checkSizes () > 0);
        Assertions.assertEquals (Arrays.asList (10), getTokens (code, "aaaaa"));
    }

    /**
     * Each pattern of a rule has its own copy of the action, and all of them count.
     */
    @Test
    public void testPatternsOfOneRule () throws Exception
    {
        StringBuilder rule = new StringBuilder ("<rule>");
        for (int i = 0; i < 600; ++i)
        {
            rule.append ("<pattern>x").append (getWord (i)).append ("</pattern>");
        }
        rule.append ("<action>value = yyText (); return 4;</action></rule>");
        GeneratedCode code = generate (1, "return #;", SPACES + rule, "");
        Assertions.assertTrue (checkSizes () > 1);
        Assertions.assertEquals (Arrays.asList (4, 10, 4), getTokens (code, "xaaaaa aaaaa x" + getWord (599)));
    }

    /**
     * With many patterns between those of a method, its switch still fits.
     */
    @Test
    public void testSparse () throws Exception
    {
        // only every third word can leave yyLex (), since the others use the variable
        StringBuilder rules = new StringBuilder (SPACES);
        for (int i = 0; i < 450; ++i)
        {
            rules.append (rule ("x" + getWord (i), i % 3 == 0 ? "value = yyText (); return 1;" : "++words;"));
        }
        rules.append (rule ("y", "return words;"));
        GeneratedCode code = generate (1, "return #;", rules.toString (), prolog ("int words = 6;"));
        Assertions.assertTrue (checkSizes () > 0);
        Assertions.assertEquals (Arrays.asList (1, 8, 1), getTokens (code, "xaaaaa xaaaab xaaaac y x" + getWord (447)));
    }

    /**
     * An action that is too large for a method is alone in one.
     */
    @Test
    public void testLargeAction () throws Exception
    {
        StringBuilder action = new StringBuilder ();
        for (int i = 0; i < 1500; ++i)
        {
            action.append ("out.size (); ");
        }
        GeneratedCode code = generate (20, "return #;", SPACES + rule ("x", action + "return 3;") + rule ("y", "return 4;"), "");
        TreeMap<String, Integer> sizes = MethodSizes.read (new File (m_folder, "Large.class"));
        Assertions.assertTrue (sizes.get ("yyLex").intValue () < LIMIT);
        Assertions.assertTrue (sizes.get ("yyLexActions1").intValue () < LIMIT);
        Assertions.assertTrue (sizes.get ("yyLexActions2").intValue () > LIMIT);
        Assertions.assertTrue (sizes.get ("yyLexActions3").intValue () < LIMIT);
        Assertions.assertEquals (Arrays.asList (3, 4, 10), getTokens (code, "x y aaaaa"));
    }
}
