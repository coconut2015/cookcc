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
import java.util.HashMap;
import java.util.Map;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 * Checks readable token names and the strings that hold them.
 *
 * @author  Heng Yuan
 */
public class TokenNamesTest
{
    @Test
    public void testQuote ()
    {
        Assertions.assertEquals ("\"number\"", TokenNames.quote ("number"));
        Assertions.assertEquals ("\"a \\\"b\\\\c\\\"\"", TokenNames.quote ("a \"b\\c\""));
        for (String name : new String[]{ "number", "'<='", "a \"b\\c\"", "\\", "\"", "nombre \u00e9\u4e2d" })
        {
            Assertions.assertEquals (name, TokenNames.unquote (TokenNames.quote (name)));
        }
    }

    @Test
    public void testParseString () throws Exception
    {
        Map<String, String> names = new HashMap<String, String> ();
        String text = "INTEGER \"number\" VARIABLE '\"' \"quote\", LE\n\"'<=' \u4e2d\" '+'";
        Assertions.assertArrayEquals (new String[]{ "INTEGER", "VARIABLE", "'\"'", "LE", "'+'" },
                                      TokenParser.parseString (text, names));
        Map<String, String> expected = new HashMap<String, String> ();
        expected.put ("INTEGER", "number");
        expected.put ("'\"'", "quote");
        expected.put ("LE", "'<=' \u4e2d");
        Assertions.assertEquals (expected, names);
    }

    /**
     * Lists such as the ones in {@code <type>} and {@code <ignore>} only refer to tokens.
     */
    @Test
    public void testNamesNotAllowed ()
    {
        IOException ex = Assertions.assertThrows (IOException.class, () -> TokenParser.parseString ("A \"a\""));
        Assertions.assertEquals ("Token name \"a\" is only allowed where the token is declared", ex.getMessage ());
    }
}
