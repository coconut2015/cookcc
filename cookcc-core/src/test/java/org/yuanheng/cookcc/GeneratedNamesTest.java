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
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.nio.file.Files;
import java.util.List;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * Tests that the names in the generated yyLex () and yyParse () do not clash
 * with those of the grammar.
 *
 * @author  Heng Yuan
 */
public class GeneratedNamesTest
{
    /** Names without a prefix that the generated code used, or that are easy to use there. */
    private static final String[] NAMES =
    {
        "buffer", "lookahead", "matchedLength", "internalBufferEnd", "ch", "lookPos", "refresh", "symbol",
        "captureList", "val", "ast", "i", "count", "length", "state", "token", "value"
    };

    /**
     * The fields of 0.4.3.  They keep their names, since actions of existing
     * grammars may use them.  Only the two parser stacks are gone.
     */
    private static final List<String> OLD_FIELDS = list
    (
        "_yyArgStart", "_yyBOL", "_yyBaseState", "_yyBuffer", "_yyBufferEnd", "_yyBufferSize", "_yyInError",
        "_yyInputStack", "_yyIs", "_yyIsNextBOL", "_yyLength", "_yyLexerStack", "_yyLineNumber",
        "_yyMatchStart", "_yySymbolArray", "_yyTextStart", "_yyValue"
    );

    /** A declaration of a local variable, or of one in a "for". */
    private static final Pattern VARIABLE = Pattern.compile ("^\\s+(?:for \\()?(?:[\\w.]+)(?:<.*>)?(?:\\[\\])* (\\w+)(?: = .*|;)$");

    @TempDir
    public File m_folder;

    private static String rule (String pattern, String action)
    {
        return "<rule><pattern><![CDATA[" + pattern + "]]></pattern><action><![CDATA[" + action + "]]></action></rule>\n";
    }

    private static String grammar (String rule, String rhs, String action)
    {
        return "<grammar rule=\"" + rule + "\"><rhs>" + rhs + "</rhs><action><![CDATA[" + action + "]]></action></grammar>\n";
    }

    /**
     * @param   prolog
     *          the code of lexerprolog and parserprolog.
     * @param   action
     *          code for each action.
     * @param   code
     *          code for the class.
     */
    private GeneratedCode generate (String prolog, String action, String code, String table, String eob, boolean position) throws Exception
    {
        File file = write (prolog, "A A B B C B", action, code, position);
        return GeneratedCode.generate (GeneratedCode.parseXml (file), m_folder, "Names", "-lexertable", table,
                                       "-parsertable", getParserTable (table), "-eob", eob, "-debug");
    }

    private static String getParserTable (String lexerTable)
    {
        return "compressed".equals (lexerTable) ? "compressed" : "ecs";
    }

    private File write (String prolog, String rhs, String action, String code, boolean position) throws Exception
    {
        String text = "<cookcc><tokens>A B C SPACE</tokens>" +
                      "<lexer linemode=\"true\"" + (position ? " position=\"true\"" : "") + ">" +
                      rule ("^a", action + " return A;") + rule ("a", action + " return A;") + rule ("b", action + " return B;") +
                      rule ("c+/d*", action + " return C;") + rule (" +", action + " return SPACE;") +
                      rule (".|\\n", action) + rule ("<<EOF>>", action + " return 0;") + "</lexer>" +
                      "<parser recovery=\"true\"><ignore list=\"SPACE\" capture=\"SPACE\"/>" +
                      grammar ("s", rhs, action + " out.add (\"s\");") + "</parser>" +
                      "<code name=\"lexerprolog\">" + prolog + "</code><code name=\"parserprolog\">" + prolog + "</code>" +
                      "<code><![CDATA[public final java.util.List<String> out = new java.util.ArrayList<String> ();\n" + code + "]]></code></cookcc>";
        File file = new File (m_folder, "names.xcc");
        Files.write (file.toPath (), text.getBytes ("UTF-8"));
        return file;
    }

    private static void checkParse (GeneratedCode code, List<String> out) throws Exception
    {
        checkParse (code, "aa b\nbcb", out);
    }

    private static void checkParse (GeneratedCode code, String input, List<String> out) throws Exception
    {
        Assertions.assertEquals (0, code.parse (input));
        Assertions.assertEquals (out, code.getOut ());
    }

    private static String declare (String type)
    {
        StringBuilder code = new StringBuilder ();
        for (String name : NAMES)
        {
            code.append (type).append (' ').append (name).append (" = 0; ");
        }
        return code.toString ();
    }

    /**
     * Variables of the actions, and those for all actions from the prologs.
     */
    @ParameterizedTest
    @CsvSource ({ "ecs,off,true", "ecs,on,false", "compressed,off,false", "compressed,on,true", "full,off,false", "full,on,true" })
    public void testVariables (String table, String eob, boolean position) throws Exception
    {
        checkParse (generate ("", declare ("int"), "", table, eob, position), list ("s"));
        checkParse (generate (declare ("int"), "", "", table, eob, position), list ("s"));
    }

    /**
     * An action uses a field of the class, not a generated variable.
     */
    @ParameterizedTest
    @CsvSource ({ "ecs,off,true", "ecs,on,false", "compressed,off,false", "compressed,on,true", "full,off,false", "full,on,true" })
    public void testFields (String table, String eob, boolean position) throws Exception
    {
        StringBuilder action = new StringBuilder ();
        for (String name : NAMES)
        {
            action.append ("++").append (name).append ("; ");
        }
        // one action for each of the 8 characters, the end of the input, and the rule for s
        GeneratedCode code = generate ("", action.toString (), declare ("int"), table, eob, position);
        checkParse (code, list ("s"));
        for (String name : NAMES)
        {
            Assertions.assertEquals (Integer.valueOf (10), code.getField (name), name);
        }
    }

    /**
     * A method with the name of the old private one, with captured tokens.
     */
    @ParameterizedTest
    @CsvSource ({ "ecs,on,false" })
    public void testMethod (String table, String eob, boolean position) throws Exception
    {
        checkParse (generate ("", "", "private static Integer getInteger (int n) { return Integer.valueOf (n); }\n", table, eob, position), list ("s"));
    }

    /**
     * A token, a lexer state or a field called "java" hides the package in
     * expressions, so the generated code cannot use java.lang.X.Y there.
     */
    @ParameterizedTest
    @CsvSource ({ "ecs,off", "ecs,on", "compressed,off", "compressed,on", "full,off", "full,on" })
    public void testNameJava (String table, String eob) throws Exception
    {
        checkNameJava ("java", "S", "", table, eob, "-debug");
        checkNameJava ("A", "java", "", table, eob, "-debug");
        checkNameJava ("A", "S", "private String java = \"x\";", table, eob, "-debug");
        if (!"full".equals (table))
        {
            checkNameJava ("java", "S", "", table, eob, "-unicode");
        }
    }

    // yywrap, bol and position add code that uses java.util classes
    private void checkNameJava (String token, String state, String code, String table, String eob, String option) throws Exception
    {
        String text = "<cookcc><tokens>" + token + "</tokens><lexer yywrap=\"true\" bol=\"true\" position=\"true\">" +
                      rule ("^a", "return " + token + ";") + rule ("a", "begin (" + state + ");") +
                      "<state name=\"" + state + "\">" + rule ("b", "begin (INITIAL); return " + token + ";") + "</state>" +
                      "<state name=\"INITIAL," + state + "\">" + rule (".|\\n", "") + rule ("<<EOF>>", "return 0;") + "</state></lexer>" +
                      "<parser>" + grammar ("s", token + " " + token, "out.add (\"s\");") + "</parser>" +
                      "<code><![CDATA[public final List<String> out = new ArrayList<String> ();\n" +
                      "public boolean yyWrap () { return true; }\n" + code + "]]></code>" +
                      "<code name=\"fileheader\">import java.util.*;</code></cookcc>";
        File file = new File (m_folder, "java.xcc");
        Files.write (file.toPath (), text.getBytes ("UTF-8"));
        File dir = Files.createTempDirectory (m_folder.toPath (), "java").toFile ();
        checkParse (GeneratedCode.generate (GeneratedCode.parseXml (file), dir, "Names", "-lexertable", table,
                                            "-parsertable", getParserTable (table), "-eob", eob, option), "aab", list ("s"));
    }

    /**
     * All variables of yyLex () and yyParse () start with "yy", also ones that
     * are added later.  The grammar has a helper rule of each kind.
     */
    @ParameterizedTest
    @CsvSource ({ "ecs,off,true", "ecs,on,false", "compressed,off,false", "compressed,on,true", "full,off,false", "full,on,true" })
    public void testPrefix (String table, String eob, boolean position) throws Exception
    {
        File file = write ("", "A* B+ C? (A | B)", "", "", position);
        Main.run (new String[] { "-class", "Names", "-d", m_folder.getPath (), "-lexertable", table,
                                 "-parsertable", getParserTable (table), "-eob", eob, "-debug", file.getPath () });
        String source = new String (Files.readAllBytes (new File (m_folder, "Names.java").toPath ()), "UTF-8").replace ("\r", "");
        for (String method : new String[] { "int yyLex () throws", "int yyParse () throws" })
        {
            int start = source.indexOf (method);
            Assertions.assertTrue (start > 0, method);
            int count = 0;
            TreeSet<String> names = new TreeSet<String> ();
            for (String line : source.substring (start, source.indexOf ("\n\t}\n", start)).split ("\n"))
            {
                Matcher matcher = VARIABLE.matcher (line);
                if (matcher.matches () && !line.trim ().startsWith ("return ") && !line.trim ().startsWith ("continue "))
                {
                    ++count;
                    if (!matcher.group (1).startsWith ("yy"))
                    {
                        names.add (matcher.group (1));
                    }
                }
            }
            Assertions.assertTrue (count > 8, "found only " + count + " variables in " + method);
            Assertions.assertEquals (new TreeSet<String> (), names, method);
        }
    }

    /**
     * Fields start with "m_yy" and tables with "s_yy".  The exceptions are
     * the fields of 0.4.3, which must all be there.
     */
    @ParameterizedTest
    @CsvSource ({ "ecs,off,true", "ecs,on,false", "compressed,off,false", "compressed,on,true", "full,off,false", "full,on,true" })
    public void testFieldPrefix (String table, String eob, boolean position) throws Exception
    {
        Class<?> generated = generate ("", "", "", table, eob, position).getInstance ().getClass ();
        TreeSet<String> names = new TreeSet<String> ();
        int fields = 0;
        for (Field field : generated.getDeclaredFields ())
        {
            // the rest are the constants of the tokens and states, and "out"; JaCoCo adds a synthetic one
            if (Modifier.isPrivate (field.getModifiers ()) && !field.isSynthetic ())
            {
                ++fields;
                if (!field.getName ().startsWith (Modifier.isStatic (field.getModifiers ()) ? "s_yy" : "m_yy"))
                {
                    names.add (field.getName ());
                }
            }
        }
        Assertions.assertTrue (fields > 15, "found only " + fields + " fields");
        Assertions.assertEquals (new TreeSet<String> (OLD_FIELDS), names);

        int tables = 0;
        for (Class<?> nested : generated.getDeclaredClasses ())
        {
            Assertions.assertTrue (nested.getSimpleName ().startsWith ("YY") || "Generated".equals (nested.getSimpleName ()), nested.getName ());
            for (Field field : nested.getDeclaredFields ())
            {
                if (Modifier.isStatic (field.getModifiers ()) && !field.isSynthetic ())
                {
                    ++tables;
                    Assertions.assertTrue (field.getName ().startsWith ("s_yy"), nested.getName () + "." + field.getName ());
                }
            }
        }
        Assertions.assertTrue (tables > 5, "found only " + tables + " tables");
    }
}
