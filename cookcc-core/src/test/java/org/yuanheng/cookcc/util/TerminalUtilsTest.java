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

import java.util.HashMap;
import java.util.Map;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import org.yuanheng.cookcc.exception.ParserException;

/**
 * Checks how {@link TerminalUtils} reads the names of terminals.
 *
 * @author  Heng Yuan
 */
public class TerminalUtilsTest
{
    private static int getValue (String name)
    {
        Map<Integer, String> symbolMap = new HashMap<Integer, String> ();
        int[] value = new int[1];
        String result = TerminalUtils.checkTerminalName (1, name, value, true, symbolMap);
        Assertions.assertEquals (String.valueOf (value[0]), result);
        Assertions.assertEquals (name, symbolMap.get (value[0]));
        return value[0];
    }

    @Test
    public void testCharacters ()
    {
        Assertions.assertEquals ('+', getValue ("'+'"));
        Assertions.assertEquals ('\n', getValue ("'\\n'"));
        Assertions.assertEquals ('\'', getValue ("'\\''"));
        Assertions.assertEquals ('\\', getValue ("'\\\\'"));
        Assertions.assertEquals ('A', getValue ("'\\u0041'"));
        // short escapes, which end at the closing quote
        Assertions.assertEquals (10, getValue ("'\\xa'"));
        Assertions.assertEquals (7, getValue ("'\\7'"));
        Assertions.assertEquals (' ', getValue ("'\\40'"));
        Assertions.assertEquals (255, getValue ("'\\377'"));
    }

    @Test
    public void testBadNames ()
    {
        for (String name : new String[]{ "'", "''", "'a", "'ab'", "'\\'", "'\\nn'", "1a", "a$" })
        {
            ParserException ex = Assertions.assertThrows (ParserException.class, () -> getValue (name), name);
            Assertions.assertEquals ("Error on line 1: Invalid token name: " + name + ".", ex.toString ());
        }
        for (String name : new String[]{ "'\\0'", "'\\x00'", "'\\400'", "'\\u0100'" })
        {
            ParserException ex = Assertions.assertThrows (ParserException.class, () -> getValue (name), name);
            Assertions.assertEquals ("Error on line 1: terminal " + name + " is out of range.", ex.toString ());
        }
    }
}
