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

import java.io.IOException;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 * Tests the scanner for the comments at the start of a source file.
 *
 * @author  Heng Yuan
 */
public class FileHeaderScannerTest
{
    private static void check (String expected, String source) throws IOException
    {
        Assertions.assertEquals (expected, FileHeaderScanner.getFileHeader (source), source);
    }

    @Test
    public void testEmptyComment () throws IOException
    {
        check ("", "/**/ class A {}\n");
        check ("", "/***/\nclass A {}\n");
        check ("", "/******/class A {} /* later */\n");
        check ("", "/**/");
        check ("", "class A {} /**/ /* later */\n");
        check (" a", "/**/ /* a */ class A {}\n");
        check (" ab\n", "/* a *//**///b\n");
    }

    @Test
    public void testNotEmptyComment () throws IOException
    {
        // the slash is the text of the comment, not its end
        check ("/ a", "/*/ a */ class A {}\n");
        check ("//// a", "/*//// a */ class A {}\n");
        check ("", "/* */ class A {}\n");
        check (" /", "/** / */ class A {}\n");
        check (" a", "/** a **/ class A {}\n");
    }

    @Test
    public void testComments () throws IOException
    {
        check (" one\n two\n", "// one\n\n// two\n/x");
        check ("\n one\n   two\n", "/*\n * one\n *   two\n */\npackage a;\n");
        check ("", "");
        check ("", "package a;\n// later\n");
        check (" not closed", "/* not closed");
    }
}
