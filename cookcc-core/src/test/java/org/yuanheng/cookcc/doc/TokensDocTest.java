/*
 * Copyright (c) 2008-2026, Heng Yuan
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
package org.yuanheng.cookcc.doc;

import java.io.IOException;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 * @author  Heng Yuan
 */
public class TokensDocTest
{
    @Test
    public void testSetTokens () throws Exception
    {
        TokensDoc tokensDoc = new TokensDoc ();
        tokensDoc.setTokens ("abc def '<' '>' 123 ");
        Assertions.assertArrayEquals (new String[]{ "abc", "def", "'<'", "'>'", "123" }, tokensDoc.getTokens ());
        tokensDoc.setTokens ("abc \\x12 \\123 ");
        Assertions.assertArrayEquals (new String[]{ "abc", "\\x12", "\\123" }, tokensDoc.getTokens ());
    }

    @Test
    public void testAddTokens () throws Exception
    {
        TokensDoc tokensDoc = new TokensDoc ();
        tokensDoc.addTokens ("abc");
        Assertions.assertArrayEquals (new String[]{ "abc" }, tokensDoc.getTokens ());
        tokensDoc.addTokens ("abc def '<' '>' 123 ");
        Assertions.assertArrayEquals (new String[]{ "abc", "abc", "def", "'<'", "'>'", "123" }, tokensDoc.getTokens ());
        tokensDoc.addTokens ("abc \\x12 \\123 ");
        Assertions.assertArrayEquals (new String[]{ "abc", "abc", "def", "'<'", "'>'", "123", "abc", "\\x12", "\\123" }, tokensDoc.getTokens ());
    }

    /**
     * An error in the list is reported, and the tokens already there stay.
     */
    @Test
    public void testAddBadTokens () throws Exception
    {
        TokensDoc tokensDoc = new TokensDoc ();
        tokensDoc.addTokens ("abc '\\n'");
        IOException ex = Assertions.assertThrows (IOException.class, () -> tokensDoc.addTokens ("def #"));
        Assertions.assertEquals ("Invalid character: #", ex.getMessage ());
        // the whole character, also when it is two chars
        ex = Assertions.assertThrows (IOException.class, () -> tokensDoc.addTokens ("def \ud83d\ude00\ud83d\ude00"));
        Assertions.assertEquals ("Invalid character: \ud83d\ude00", ex.getMessage ());
        // half of one on its own is an error too
        ex = Assertions.assertThrows (IOException.class, () -> tokensDoc.addTokens ("def \ud83d"));
        Assertions.assertEquals ("Invalid character: \ud83d", ex.getMessage ());
        ex = Assertions.assertThrows (IOException.class, () -> tokensDoc.addTokens ("def \"a\ude00\\\\\ud83d"));
        Assertions.assertEquals ("Missing \" at the end of token name \"a\ude00\\\\\ud83d", ex.getMessage ());
        ex = Assertions.assertThrows (IOException.class, () -> tokensDoc.addTokens ("\u03b1 def"));
        Assertions.assertEquals ("Invalid character: \u03b1", ex.getMessage ());
        Assertions.assertArrayEquals (new String[]{ "abc", "'\\n'" }, tokensDoc.getTokens ());
    }

    /**
     * A list without tokens adds nothing.
     */
    @Test
    public void testAddNoTokens () throws Exception
    {
        TokensDoc tokensDoc = new TokensDoc ();
        for (String empty : new String[]{ null, " ", "," })
        {
            tokensDoc.addTokens (empty);
            Assertions.assertNull (tokensDoc.getTokens ());
        }
    }
}
