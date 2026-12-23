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
import java.lang.management.ManagementFactory;
import java.nio.charset.StandardCharsets;

import com.sun.management.ThreadMXBean;

/**
 * Prints how many bytes each lexer allocates, from the counter that the JVM has
 * for each thread.  JMH does not see the measured thread on JDK 8.
 * <p>
 * Usage: java bench.Memory input...
 */
public class Memory
{
    public static void main (String[] args) throws IOException
    {
        for (String lexer : Lexers.NAMES)
        {
            print ("small", "", lexer, Inputs.SMALL);
            for (String arg : args)
            {
                print ("scan", arg, lexer, new String (Inputs.load (arg), StandardCharsets.ISO_8859_1));
            }
        }
    }

    private static void print (String mode, String input, String lexer, String text) throws IOException
    {
        byte[] bytes = text.getBytes (StandardCharsets.ISO_8859_1);
        ThreadMXBean threads = (ThreadMXBean)ManagementFactory.getThreadMXBean ();
        long id = Thread.currentThread ().getId ();
        long allocated = 0;
        // the first passes also load the classes and fill the caches
        for (int i = 0; i < 5; ++i)
        {
            long start = threads.getThreadAllocatedBytes (id);
            BenchLexer tokens = Lexers.create (lexer, bytes, text);
            while (tokens.next () != 0)
            {
            }
            allocated = threads.getThreadAllocatedBytes (id) - start;
        }
        System.out.println (mode + "\t" + input + "\t" + lexer + "\t" + allocated);
    }
}
