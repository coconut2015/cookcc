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
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * Tests that {@link CookCCByte} and {@link CookCCChar}, which stand in for the
 * generated class until there is one, have the same methods as generated classes.
 *
 * @author  Heng Yuan
 */
public class BaseClassTest
{
    private static final String LEXER = "<lexer yywrap=\"true\" position=\"true\" bol=\"true\" linemode=\"true\"><rule><pattern>(?&lt;name&gt;a)</pattern><action>return A;</action></rule>" +
                                        "<rule><pattern><![CDATA[<<EOF>>]]></pattern><action>return 0;</action></rule></lexer>";
    private static final String PARSER = "<parser start=\"s\"><grammar rule=\"s\"><rhs>A</rhs><action>x ();</action><rhs>s error</rhs><action>x ();</action></grammar>" +
                                         "<ignore list=\"I\" capture=\"I\"/></parser>";

    @TempDir
    public File m_folder;

    private static String describe (Method method)
    {
        StringBuilder builder = new StringBuilder (method.getReturnType ().getSimpleName ());
        builder.append (' ').append (method.getName ()).append (" (");
        for (Class<?> type : method.getParameterTypes ())
        {
            builder.append (type.getSimpleName ()).append (' ');
        }
        return builder.append (')').toString ();
    }

    private static int access (Method method)
    {
        return method.getModifiers () & (Modifier.PUBLIC | Modifier.PROTECTED | Modifier.PRIVATE);
    }

    /**
     * Checks that the base class has all methods of the generated class.
     *
     * @return  the methods of the generated class.
     */
    private Set<String> check (Class<?> base, String grammar, String... options) throws Exception
    {
        String text = "<cookcc main=\"false\"><tokens>A \"an a\" I</tokens>" + grammar + "<code>void x () { } protected boolean yyWrap () { return true; }</code></cookcc>";
        File file = new File (m_folder, "base.xcc");
        Files.write (file.toPath (), text.getBytes ("UTF-8"));
        Class<?> generated = GeneratedCode.generate (GeneratedCode.parseXml (file), m_folder, "BaseClass", options).getInstance ().getClass ();
        Set<String> names = new HashSet<String> ();
        for (Method method : generated.getDeclaredMethods ())
        {
            // yyRefreshBuffer () is not for grammars
            if (Modifier.isPrivate (method.getModifiers ()) || access (method) == 0 ||
                method.isSynthetic () || "yyRefreshBuffer".equals (method.getName ()))
            {
                continue;
            }
            String name = describe (method);
            names.add (name);
            Method found = null;
            for (Method m : base.getDeclaredMethods ())
            {
                if (describe (m).equals (name))
                {
                    found = m;
                }
            }
            Assertions.assertNotNull (found, base.getSimpleName () + " has no " + name);
            // these two are public in a class without a parser
            if (!"yyValue".equals (method.getName ()) && !"yyLex".equals (method.getName ()))
            {
                Assertions.assertEquals (access (method), access (found), name);
            }
            Assertions.assertEquals (Modifier.isStatic (method.getModifiers ()), Modifier.isStatic (found.getModifiers ()), name);
        }
        return names;
    }

    private void checkAll (Class<?> base, String... options) throws Exception
    {
        Set<String> names = check (base, LEXER + PARSER, options);
        names.addAll (check (base, LEXER, options));
        names.addAll (check (base, PARSER, options));
        // The other way: the base class has nothing that is never generated.
        // Grammars written as annotations get two more for state names.
        names.addAll (Arrays.asList ("void begin (String )", "void yyPushLexerState (String )"));
        for (Method method : base.getDeclaredMethods ())
        {
            Assertions.assertTrue (method.isSynthetic () || names.contains (describe (method)), "Never generated: " + describe (method));
        }
    }

    @ParameterizedTest (name = "{0}")
    @ValueSource (strings = { "ecs", "compressed" })
    public void testByte (String table) throws Exception
    {
        checkAll (CookCCByte.class, "-lexertable", table, "-parsertable", table, "-debug");
    }

    @ParameterizedTest (name = "{0}")
    @ValueSource (strings = { "ecs", "compressed" })
    public void testChar (String table) throws Exception
    {
        checkAll (CookCCChar.class, "-unicode", "-lexertable", table, "-parsertable", table, "-debug");
    }

    /**
     * A class that extends the generated class can use the token that caused the error.
     */
    @Test
    public void testLookahead () throws Exception
    {
        Class<?> state = CookCCByte.class.getDeclaredMethod ("yyPeekLookahead").getReturnType ();
        Assertions.assertTrue (Modifier.isProtected (state.getModifiers ()));
        Assertions.assertEquals (int.class, state.getField ("token").getType ());
        Assertions.assertEquals (Object.class, state.getField ("value").getType ());
    }
}
