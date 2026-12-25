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
package bench;

import java.util.ArrayList;
import java.util.Arrays;

/** A text and its tokens, in the numbers of one tool. */
public class Script
{
    public final String text;
    public final int count;
    public final int[] types;
    public final String[] values;

    public Script (String text, int[] numbers)
    {
        this.text = text;
        HandLexer lexer = new HandLexer (text);
        int[] types = new int[text.length () + 2];
        ArrayList<String> values = new ArrayList<String> ();
        int count = 0;
        int type;
        do
        {
            type = lexer.next ();
            values.add (lexer.value (type));
            types[count++] = numbers[type];
        }
        while (type != Tokens.EOF);
        // CUP reads the end of the input twice
        values.add (null);
        types[count++] = numbers[Tokens.EOF];
        this.count = count - 2;
        this.types = Arrays.copyOf (types, count);
        this.values = values.toArray (new String[count]);
    }
}
