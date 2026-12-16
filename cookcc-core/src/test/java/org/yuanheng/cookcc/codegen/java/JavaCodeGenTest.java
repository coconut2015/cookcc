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
package org.yuanheng.cookcc.codegen.java;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 * Tests the parts of JavaCodeGen that the generated code tests do not reach
 * directly.  The non-ASCII characters in this file are written as unicode
 * escapes, so that it compiles with any source encoding.
 *
 * @author  Heng Yuan
 */
public class JavaCodeGenTest
{
    @Test
    public void testToAscii ()
    {
        String ascii = "int a = 1; // \\n \\\\ \t\r\n";
        Assertions.assertSame (ascii, JavaCodeGen.toAscii (ascii));
        Assertions.assertEquals ("\"\\u00e9\"", JavaCodeGen.toAscii ("\"\u00e9\""));
        Assertions.assertEquals ("a\\u00ffb\\u03b1\\u4e2d", JavaCodeGen.toAscii ("a\u00ffb\u03b1\u4e2d"));
        // a character outside the BMP is two chars, each escaped
        Assertions.assertEquals ("\\ud83d\\ude00", JavaCodeGen.toAscii ("\ud83d\ude00"));
        // a non-ASCII character at the very start
        Assertions.assertEquals ("\\u0080x", JavaCodeGen.toAscii ("\u0080x"));
    }
}
