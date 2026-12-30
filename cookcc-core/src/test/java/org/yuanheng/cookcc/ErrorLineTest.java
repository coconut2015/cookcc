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
import java.nio.file.Files;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import org.yuanheng.cookcc.exception.CookCCException;
import org.yuanheng.cookcc.lexer.Lexer;

/**
 * Tests the line number in error messages.
 *
 * @author  Heng Yuan
 */
public class ErrorLineTest
{
    @TempDir
    public File m_folder;

    @Test
    public void testMessage ()
    {
        Assertions.assertEquals ("Error on line 1: bad.", new CookCCException (1, "bad").toString ());
        Assertions.assertEquals ("Error on line 999: bad.", new CookCCException (999, "bad").toString ());
        Assertions.assertEquals ("Error on line 1000: bad.", new CookCCException (1000, "bad").toString ());
        Assertions.assertEquals ("Error on line 1234567: bad.", new CookCCException (1234567, "bad").toString ());
        // braces and quotes in the text are not part of the message's format
        Assertions.assertEquals ("Error on line 1000: {0} '{1}'.", new CookCCException (1000, "{0} '{1}'").toString ());
        // no line
        Assertions.assertEquals ("Error: bad.", new CookCCException (0, "bad").toString ());
    }

    @Test
    public void testLongGrammar () throws Exception
    {
        StringBuilder text = new StringBuilder ("<cookcc><lexer>");
        for (int i = 1; i < 1503; ++i)
        {
            text.append ('\n');
        }
        text.append ("<rule><pattern>a{nosuch}</pattern><action>return 1;</action></rule></lexer></cookcc>");
        File file = new File (m_folder, "long.xcc");
        Files.write (file.toPath (), text.toString ().getBytes ("UTF-8"));
        CookCCException ex = Assertions.assertThrows (CookCCException.class, () -> Lexer.getLexer (GeneratedCode.parseXml (file), new OptionMap ()));
        Assertions.assertEquals (1503, ex.getLineNumber ());
        Assertions.assertTrue (ex.toString ().startsWith ("Error on line 1503: "), ex.toString ());
    }
}
