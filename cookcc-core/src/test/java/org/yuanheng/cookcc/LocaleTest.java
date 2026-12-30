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

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.InputStream;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * Tests that the output does not depend on the language of the system.
 *
 * @author  Heng Yuan
 */
public class LocaleTest
{
    private static final String[] ENGLISH = { "en", "US", "" };
    // Thai digits, in every Java version
    private static final String[] THAI = { "th", "TH", "TH" };
    // 1.234 for 1,234, and a dotless i
    private static final String[] TURKISH = { "tr", "TR", "" };

    @TempDir
    public File m_folder;

    /**
     * Runs CookCC in a JVM of its own, since the language is read when the JVM starts.
     *
     * @param   grammar
     *          the grammar file.
     * @param   locale
     *          the language, country and variant.
     * @param   options
     *          the options of CookCC.
     * @return  the output.
     */
    private static String run (File grammar, String[] locale, String... options) throws Exception
    {
        List<String> command = new ArrayList<String> ();
        command.add (new File (System.getProperty ("java.home"), "bin/java").getPath ());
        command.add ("-Duser.language=" + locale[0]);
        command.add ("-Duser.country=" + locale[1]);
        command.add ("-Duser.variant=" + locale[2]);
        command.addAll (Arrays.asList ("-cp", System.getProperty ("java.class.path"), "org.yuanheng.cookcc.Main", "-quiet"));
        command.addAll (Arrays.asList (options));
        command.add (grammar.getPath ());
        Process process = new ProcessBuilder (command).redirectErrorStream (true).start ();
        process.getOutputStream ().close ();
        ByteArrayOutputStream output = new ByteArrayOutputStream ();
        InputStream is = process.getInputStream ();
        byte[] buffer = new byte[4096];
        int length;
        while ((length = is.read (buffer)) > 0)
        {
            output.write (buffer, 0, length);
        }
        Assertions.assertEquals (0, process.waitFor (), output.toString ("UTF-8"));
        return output.toString ("UTF-8");
    }

    @ParameterizedTest (name = "{0}")
    @ValueSource (strings = { "plain", "xcc", "xtx", "yacc" })
    public void testOutput (String lang) throws Exception
    {
        File grammar = GeneratedCode.grammar ("calc.xcc");
        String expected = run (grammar, ENGLISH, "-lang", lang);
        Assertions.assertFalse (expected.isEmpty ());
        Assertions.assertEquals (expected, run (grammar, THAI, "-lang", lang));
        Assertions.assertEquals (expected, run (grammar, TURKISH, "-lang", lang));
    }

    /**
     * Generates a Java class.  It goes to a file, not to the standard output.
     */
    private String java (String table, String... locale) throws Exception
    {
        File folder = new File (m_folder, table + locale[0]);
        Assertions.assertTrue (folder.mkdir ());
        run (GeneratedCode.grammar ("calc.xcc"), locale, "-lexertable", table, "-parsertable", table, "-d", folder.getPath (), "-class", "Calc");
        return new String (Files.readAllBytes (new File (folder, "Calc.java").toPath ()), "UTF-8");
    }

    @ParameterizedTest (name = "{0}")
    @ValueSource (strings = { "ecs", "compressed" })
    public void testJava (String table) throws Exception
    {
        String expected = java (table, ENGLISH);
        Assertions.assertTrue (expected.contains ("INITIAL = 0;"));
        Assertions.assertEquals (expected, java (table, THAI));
        Assertions.assertEquals (expected, java (table, TURKISH));
    }
}
