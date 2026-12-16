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
import java.io.IOException;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Tests nocase patterns with characters whose lower case does not map back
 * to them, and with non-ASCII letters in character classes
 * (grammars/nocase.xcc).
 *
 * @author  Heng Yuan
 */
public class NocaseTest
{
    @TempDir
    public File m_folder;

    private GeneratedCode lexer (String table) throws Exception
    {
        File dir = new File (m_folder, table);
        if (!dir.mkdir ())
        {
            throw new IOException ("Unable to create folder " + dir);
        }
        // the grammar has characters beyond \xff, so it needs Unicode input
        return GeneratedCode.generate (GeneratedCode.parseXml (GeneratedCode.grammar ("nocase.xcc")),
                                       dir, "NocaseLexer", "-lexertable", table, "-unicode");
    }

    @Test
    public void testUnicode () throws Exception
    {
        for (String table : new String[]{ "ecs", "compressed" })
        {
            GeneratedCode lexer = lexer (table);
            // U+0130 matches itself, and I, i and the dotless i U+0131 share its case folding
            Assertions.assertEquals (GeneratedCode.list ("I:\u0130", "I:i", "I:I", "I:\u0131"),
                                     lexer.newInstance ().lex ("\u0130iI\u0131"), table);
            // the Kelvin sign U+212A matches itself, k and K
            Assertions.assertEquals (GeneratedCode.list ("K:\u212a", "K:k", "K:K"),
                                     lexer.newInstance ().lex ("\u212akK"), table);
            // a character class folds non-ASCII letters too
            Assertions.assertEquals (GeneratedCode.list ("E:\u00e9", "E:\u00c9", "CHAR:e"),
                                     lexer.newInstance ().lex ("\u00e9\u00c9e"), table);
            Assertions.assertEquals (GeneratedCode.list ("AB:ab", "AB:aB", "AB:AB", "CHAR:x"),
                                     lexer.newInstance ().lex ("abaBABx"), table);
        }
    }
}
