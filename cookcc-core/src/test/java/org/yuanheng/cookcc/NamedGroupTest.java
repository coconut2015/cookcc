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
 * Tests named groups in patterns, <code>(?&lt;name&gt;r)</code>, with each
 * kind of lexer table (grammars/groups.xcc).
 *
 * @author  Heng Yuan
 */
public class NamedGroupTest
{
    @TempDir
    public File m_folder;

    private GeneratedCode lexer (String table, String eob) throws Exception
    {
        File dir = new File (m_folder, table + "-" + eob);
        if (!dir.mkdir ())
        {
            throw new IOException ("Unable to create folder " + dir);
        }
        return GeneratedCode.generate (GeneratedCode.parseXml (GeneratedCode.grammar ("groups.xcc")),
                                       dir, "GroupLexer", "-lexertable", table, "-eob", eob);
    }

    @Test
    public void testGroups () throws Exception
    {
        for (String table : new String[]{ "ecs", "full", "compressed" })
        {
            for (String eob : new String[]{ "on", "off" })
            {
                String name = table + " " + eob;
                GeneratedCode lexer = lexer (table, eob);
                Assertions.assertEquals (GeneratedCode.list ("HEX:1f", "HEX:a", "CHAR:z"),
                                         lexer.newInstance ().lex ("\\x1f\\xaz"), name);
                Assertions.assertEquals (GeneratedCode.list ("STR:ab c:6", "STR::2"),
                                         lexer.newInstance ().lex ("\"ab c\"\"\""), name);
                Assertions.assertEquals (GeneratedCode.list ("NUM:12", "CHAR: ", "NUM:345"),
                                         lexer.newInstance ().lex ("#12 345%"), name);
                Assertions.assertEquals (GeneratedCode.list ("TAG:body:b:/>", "TAG:p:p:/>"),
                                         lexer.newInstance ().lex ("<body/><p/>"), name);
                Assertions.assertEquals (GeneratedCode.list ("LABEL:start", "CHAR::"),
                                         lexer.newInstance ().lex ("@start:"), name);
                Assertions.assertEquals (GeneratedCode.list ("LAST:abc:4"),
                                         lexer.newInstance ().lex ("~abc"), name);
                Assertions.assertEquals (GeneratedCode.list ("LESS:less:12", "CHAR:1", "CHAR:2"),
                                         lexer.newInstance ().lex ("less12"), name);
                Assertions.assertEquals (GeneratedCode.list ("CHAR: ", "END:ing"),
                                         lexer.newInstance ().lex (" ending"), name);
                Assertions.assertEquals (GeneratedCode.list ("SET:ab:12:px", "SET:c::", "SET:d:3:"),
                                         lexer.newInstance ().lex ("%ab = 12px;%c=;%d =3;"), name);
                Assertions.assertEquals (GeneratedCode.list ("WORD:ab:c\"d", "WORD:ef:\\"),
                                         lexer.newInstance ().lex ("&ab\"c\"d;&ef\\\\;"), name);
                Assertions.assertEquals (GeneratedCode.list ("NOCASE:12:aXb", "NOCASE:3:"),
                                         lexer.newInstance ().lex ("!12XaXb!3x"), name);
                Assertions.assertEquals (GeneratedCode.list ("bad:The matched pattern has no group named none.",
                                                             "BAD:The matched pattern has no group named none."),
                                         lexer.newInstance ().lex ("badBAD"), name);
            }
        }
    }
}
