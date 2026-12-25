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
package org.yuanheng.cookcc.codegen.plain;

import java.io.File;
import java.nio.file.Files;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import org.yuanheng.cookcc.Main;

/**
 * Tests the sizes in the generated code, which are the numbers of entries in
 * the arrays.
 *
 * @author  Heng Yuan
 */
public class TableSizeTest
{
    @TempDir
    public File m_folder;

    private String generate (String patterns, String lang) throws Exception
    {
        File input = new File (m_folder, "test.xcc");
        File output = new File (m_folder, "java".equals (lang) ? "Lexer.java" : "test.txt");
        StringBuilder rules = new StringBuilder ();
        for (String pattern : patterns.split (" "))
        {
            rules.append ("<rule><pattern>").append (pattern).append ("</pattern><action>return 1;</action></rule>");
        }
        Files.write (input.toPath (), ("<cookcc><lexer table=\"compressed\">" + rules + "</lexer></cookcc>").getBytes ("UTF-8"));
        if ("java".equals (lang))
        {
            Main.run (new String[]{ "-quiet", "-d", m_folder.getPath (), input.getPath () });
        }
        else
        {
            Main.run (new String[]{ "-quiet", "-lang", lang, "-o", output.getPath (), input.getPath () });
        }
        return new String (Files.readAllBytes (output.toPath ()), "UTF-8").replace ("\r\n", "\n");
    }

    /**
     * Counts the entries of an array in the plain output.
     */
    private static int count (String text, String name)
    {
        Matcher matcher = Pattern.compile ("^# " + name + "\n([-0-9,]*)$", Pattern.MULTILINE).matcher (text);
        return matcher.find () ? matcher.group (1).split (",").length : 0;
    }

    private static int getTotal (String text)
    {
        Matcher matcher = Pattern.compile ("compressed table = ([0-9]+)").matcher (text);
        Assertions.assertTrue (matcher.find (), text);
        return Integer.parseInt (matcher.group (1));
    }

    /**
     * Checks one lexer.
     *
     * @param   patterns
     *          the patterns, separated by spaces.
     * @param   hasDefault
     *          whether the table needs the default array.
     * @param   hasMeta
     *          whether the table needs the meta array.
     */
    private void check (String patterns, boolean hasDefault, boolean hasMeta) throws Exception
    {
        String text = generate (patterns, "plain");
        int total = 0;
        for (String name : new String[]{ "ecs", "base", "next", "check" })
        {
            int size = count (text, name);
            Assertions.assertTrue (size > 0, name);
            total += size;
        }
        Assertions.assertEquals (hasDefault, count (text, "default") > 0, patterns);
        Assertions.assertEquals (hasMeta, count (text, "meta") > 0, patterns);
        total += count (text, "default") + count (text, "meta");
        Assertions.assertEquals (total, getTotal (text), patterns);
        // the comment in the Java code has the same number
        Assertions.assertEquals (total, getTotal (generate (patterns, "java")), patterns);
    }

    @Test
    public void testCompressed () throws Exception
    {
        check (".|\\n", false, false);
        check ("a", true, false);
        check ("while when [a-z]+ [0-9]+ .", true, true);
    }
}
