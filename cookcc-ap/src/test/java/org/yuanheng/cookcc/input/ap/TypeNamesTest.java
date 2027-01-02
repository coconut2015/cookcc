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
package org.yuanheng.cookcc.input.ap;

import java.io.*;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Tests the type names for the casts in the generated code.
 *
 * @author  Heng Yuan
 */
public class TypeNamesTest
{
    private final static String CLASSES =
        "import java.lang.annotation.*;\n" +
        "import java.util.*;\n" +
        "@Target (ElementType.TYPE_USE) @interface N { String value () default \"\"; }\n" +
        "class Box<T> { class In<U> { } class Plain { } static class Nested<V> { } }\n" +
        "class Outer { class Inner { } }\n";

    @TempDir
    public File m_folder;

    private static File getPath (Class<?> cl) throws Exception
    {
        return new File (cl.getProtectionDomain ().getCodeSource ().getLocation ().toURI ());
    }

    /**
     * Runs the processor for a method with parameters of the given types.  It
     * runs javac itself, since the compiler classes on the class path of the
     * tests are older than type annotations.
     *
     * @param   types
     *          the types.
     * @return  for each type, its name and the name that the compiler gives.
     */
    private List<String[]> getNames (String... types) throws Exception
    {
        StringBuilder source = new StringBuilder (CLASSES);
        source.append ("class Test { <A extends Number> void test (");
        for (int i = 0; i < types.length; ++i)
        {
            source.append (i == 0 ? "" : ", ").append (types[i]).append (" p").append (i);
        }
        source.append (") { } }\n");
        File file = new File (m_folder, "Test.java");
        Writer writer = new OutputStreamWriter (new FileOutputStream (file), "US-ASCII");
        writer.write (source.toString ());
        writer.close ();

        // the Java home of a JDK 8 is its jre directory
        File bin = new File (System.getProperty ("java.home"), "bin");
        if (!new File (bin, "javac").exists () && !new File (bin, "javac.exe").exists ())
        {
            bin = new File (System.getProperty ("java.home"), "../bin");
        }
        File output = new File (m_folder, "output.txt");
        ProcessBuilder builder = new ProcessBuilder (
            new File (bin, "javac").getPath (), "-proc:only",
            "-processorpath", getPath (TypeNames.class) + File.pathSeparator + getPath (TypeNamesProcessor.class),
            "-processor", TypeNamesProcessor.class.getName (), file.getPath ());
        builder.redirectErrorStream (true);
        builder.redirectOutput (output);
        builder.start ().waitFor ();

        List<String[]> names = new ArrayList<String[]> ();
        StringBuilder text = new StringBuilder ();
        BufferedReader reader = new BufferedReader (new InputStreamReader (new FileInputStream (output)));
        try
        {
            String line;
            while ((line = reader.readLine ()) != null)
            {
                text.append (line).append ('\n');
                // the other lines are the errors for unknown classes
                if (line.indexOf ('\t') > 0)
                {
                    names.add (line.split ("\t"));
                }
            }
        }
        finally
        {
            reader.close ();
        }
        Assertions.assertEquals (types.length, names.size (), text.toString ());
        return names;
    }

    /**
     * Checks types.
     *
     * @param   expected
     *          pairs of a type and its name.
     */
    private void check (String[][] expected) throws Exception
    {
        String[] types = new String[expected.length];
        for (int i = 0; i < types.length; ++i)
        {
            types[i] = expected[i][0];
        }
        List<String[]> names = getNames (types);
        for (int i = 0; i < types.length; ++i)
        {
            Assertions.assertEquals (expected[i][1], names.get (i)[0], types[i]);
        }
    }

    /**
     * Types without annotations have the same names as in the compiler.
     */
    @Test
    public void testSameAsCompiler () throws Exception
    {
        String[] types =
        {
            "boolean", "byte", "short", "int", "long", "char", "float", "double", "Object", "int[]", "String[][]",
            "List", "List<String>", "Map<String, List<Integer[]>>", "List<?>", "List<? extends Number>", "List<? super Integer>",
            "Map.Entry<String, ?>", "Box<String>.In<Integer>", "Box<String>.Plain", "Box.Nested<String>", "Box.In", "Outer.Inner",
            "A", "List<A>"
        };
        for (String[] names : getNames (types))
        {
            Assertions.assertEquals (names[1], names[0]);
        }
    }

    @Test
    public void testAnnotations () throws Exception
    {
        check (new String[][]
        {
            { "@N int", "int" },
            { "@N String", "java.lang.String" },
            { "@N (\"$1 <a> \\\" \") String", "java.lang.String" },
            { "java.lang.@N String", "java.lang.String" },
            { "@N List<@N String>", "java.util.List<java.lang.String>" },
            { "List<@N ? extends @N Number>", "java.util.List<? extends java.lang.Number>" },
            { "List<? super @N Integer>", "java.util.List<? super java.lang.Integer>" },
            { "List<@N ?>", "java.util.List<?>" },
            { "@N String @N [] @N []", "java.lang.String[][]" },
            { "Map.@N Entry<@N String, @N int @N []>", "java.util.Map.Entry<java.lang.String,int[]>" },
            { "@N Box<@N String>.@N In<@N Integer>", "Box<java.lang.String>.In<java.lang.Integer>" },
            { "@N Outer.@N Inner", "Outer.Inner" },
            { "@N A", "A" }
        });
    }

    /**
     * A class that does not exist yet, as when another processor writes it.
     */
    @Test
    public void testUnknownClass () throws Exception
    {
        check (new String[][]
        {
            { "Unknown", "Unknown" },
            { "@N Unknown", "Unknown" },
            { "List<@N Unknown>", "java.util.List<Unknown>" }
        });
    }
}
