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
package org.yuanheng.cookcc.input.ap;

import java.io.IOException;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.yuanheng.cookcc.util.FileHeaderScanner;

/**
 * Tests the file header of a generated class.
 *
 * @author  Heng Yuan
 */
public class ClassVisitorTest
{
    // keeps javac from reading a Unicode escape in this file
    private final static String ESCAPE = "\\" + "u";

    /**
     * Checks the header that is written for a source file, and that it stays
     * the same when the generated file is the source.
     *
     * @param   expected
     *          the expected header.
     * @param   source
     *          the source file up to its first code.
     */
    private static void check (String expected, String source) throws IOException
    {
        String header = ClassVisitor.generateFileHeader (FileHeaderScanner.getFileHeader (source + "class A {}\n"));
        Assertions.assertEquals (expected, header);
        Assertions.assertEquals (header, ClassVisitor.generateFileHeader (FileHeaderScanner.getFileHeader (header + "\n\nclass A {}\n")));
    }

    @Test
    public void testCommentEndInText () throws IOException
    {
        check ("/* src/** /*.java\n */", "// src/**/*.java\n");
        check ("/* a\n * b * / c * / d\n */", "// a\n// b */ c */ d\n");
        check ("/* a* /\n */", "// a*/\n");
    }

    @Test
    public void testLineOfSlashes () throws IOException
    {
        check ("/*////\n * Box\n * ////\n */", "//////\n// Box\n//////\n");
        check ("/*/\n * /\n */", "///\n///\n");
    }

    @Test
    public void testUnicodeEscapes () throws IOException
    {
        String star = ESCAPE + "002a";
        String slash = ESCAPE + "u002F";
        check ("/* " + star + " /\n */", "// " + star + "/\n");
        check ("/* * " + slash + "\n */", "// *" + slash + "\n");
        check ("/* " + star + " " + slash + "\n */", "// " + star + slash + "\n");
        check ("/* a\n * " + slash + "\n */", "// a\n//" + slash + "\n");
    }

    /**
     * javac gives the text of a Javadoc comment without the stars.
     */
    @Test
    public void testClassHeader ()
    {
        Assertions.assertEquals ("/**\n * Text.\n * /\n * // more\n */", ClassVisitor.generateClassHeader (" Text.\n/\n// more\n"));
        Assertions.assertEquals ("/**\n * " + ESCAPE + "002f\n */", ClassVisitor.generateClassHeader (ESCAPE + "002f\n"));
        Assertions.assertEquals ("/**\n * a / b\n *\n * c\n */", ClassVisitor.generateClassHeader (" a / b\n\n c\n"));
        Assertions.assertEquals ("/**\n * a " + ESCAPE + "002a / b\n */", ClassVisitor.generateClassHeader (" a " + ESCAPE + "002a/ b\n"));
        Assertions.assertEquals ("", ClassVisitor.generateClassHeader (null));
    }

    @Test
    public void testOtherTextIsKept () throws IOException
    {
        check ("/*\n * Copyright / 2026\n *\n *   a * b / c ** d // e /* f\n */",
            "/*\n * Copyright / 2026\n *\n *   a * b / c ** d // e /* f\n */\n");
        // a slash that is not at the start of the line
        check ("/* a\n * /b/\n */", "// a\n// /b/\n");
        check ("", "");
        check ("", "\n\n");
    }
}
