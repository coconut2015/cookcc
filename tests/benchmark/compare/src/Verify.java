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

import java.io.IOException;
import java.nio.charset.StandardCharsets;

/**
 * Checks that all of the lexers return the same tokens: the numbers, the
 * lengths and the text.
 * <p>
 * Usage: java bench.Verify input...
 */
public class Verify
{
    public static void main (String[] args) throws InterruptedException
    {
        // java.util.regex uses the stack for each '' in a string
        Thread thread = new Thread (null, () -> run (args), "verify", 1L << 29);
        thread.start ();
        thread.join ();
        if (!s_same)
        {
            System.exit (1);
        }
    }

    private static boolean s_same;

    private static void run (String[] args)
    {
        try
        {
            s_same = compareAll (args);
        }
        catch (IOException ex)
        {
            ex.printStackTrace ();
        }
    }

    private static boolean compareAll (String[] args) throws IOException
    {
        boolean same = compare ("edge cases", EDGES);
        same &= compare ("small", Inputs.SMALL);
        for (String arg : args)
        {
            same &= compare (arg, new String (Inputs.load (arg), StandardCharsets.ISO_8859_1));
        }
        return same;
    }

    private final static String EDGES = edges ();

    private static String edges ()
    {
        StringBuilder builder = new StringBuilder ("a.b 1.e 1.e+ 1.5e+3x 1..2 .5 - -- - x\n'a''b\n'' ' 'a'b'\n"
            + "<=>=<>!=||::<>=!|: selects select SELECT _select\r\n\t@#$%^&*()[]{}\\\"`~?;\u0000 a\u0000b\n");
        // tokens around and above the size of the buffers
        for (int length : new int[] { 4090, 4095, 4096, 4097, 8191, 8192, 16384, 40000 })
        {
            for (char c : new char[] { 'a', '1', ' ', '-' })
            {
                for (int i = 0; i < length; ++i)
                {
                    builder.append (c);
                }
                builder.append ('\n');
            }
            builder.append ('\'');
            for (int i = 0; i < length; ++i)
            {
                builder.append (i % 7 == 0 ? "''" : "s");
            }
            builder.append ("'\n");
        }
        return builder.append ("'end").toString ();
    }

    private static boolean compare (String input, String text) throws IOException
    {
        byte[] bytes = text.getBytes (StandardCharsets.ISO_8859_1);
        boolean same = true;
        for (int i = 1; i < Lexers.NAMES.length; ++i)
        {
            BenchLexer expected = Lexers.create (Lexers.NAMES[0], bytes, text);
            BenchLexer actual = Lexers.create (Lexers.NAMES[i], bytes, text);
            int offset = 0;
            int count = 0;
            while (true)
            {
                int type = expected.next ();
                int other = actual.next ();
                if (type != other || (type != 0 && (expected.length () != actual.length () || !expected.text ().equals (actual.text ()))))
                {
                    System.out.println ("MISMATCH " + input + " " + Lexers.NAMES[i] + " at " + offset + ": token " + type
                        + " of " + expected.length () + " characters, not " + other + " of " + actual.length ());
                    same = false;
                    break;
                }
                if (type == 0)
                {
                    break;
                }
                offset += expected.length ();
                ++count;
            }
            if (i == Lexers.NAMES.length - 1 && same)
            {
                System.out.println (input + ": " + count + " tokens, " + offset + " of " + text.length ()
                    + " characters, the same in all " + Lexers.NAMES.length + " lexers");
            }
        }
        return same;
    }
}
