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

import java.nio.charset.StandardCharsets;

/**
 * Prints the time in microseconds from the start of main () to the end of the
 * first short statement: loading the classes and tables, and the first tokens.
 */
public class Startup
{
    public static void main (String[] args) throws Exception
    {
        byte[] bytes = Inputs.SMALL.getBytes (StandardCharsets.ISO_8859_1);
        long start = System.nanoTime ();
        BenchLexer lexer = Lexers.create (args[0], bytes, Inputs.SMALL);
        int count = 0;
        while (lexer.next () != 0)
        {
            ++count;
        }
        long time = System.nanoTime () - start;
        System.out.println (count == 0 ? "no tokens" : String.valueOf (time / 1000));
    }
}
