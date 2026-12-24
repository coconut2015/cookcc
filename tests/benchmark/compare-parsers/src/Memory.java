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

import java.lang.management.ManagementFactory;

import com.sun.management.ThreadMXBean;

/**
 * Prints how many bytes each parser allocates, from the counter that the JVM has
 * for each thread.  JMH does not see the measured thread on JDK 8.
 */
public class Memory
{
    public static void main (String[] args) throws Exception
    {
        String[] texts = Inputs.scripts (CompareBench.COUNT, CompareBench.SIZE);
        for (String name : Parsers.NAMES)
        {
            BenchParser parser = Parsers.create (name);
            Script[] scripts = new Script[texts.length];
            for (int i = 0; i < texts.length; ++i)
            {
                scripts[i] = new Script (texts[i], parser.numbers ());
            }
            print ("small", name, 20000, () -> parser.text (Inputs.SMALL));
            print ("none", name, 5, () ->
            {
                for (Script script : scripts)
                {
                    parser.none (script.types, script.values);
                }
            });
            print ("tree", name, 5, () ->
            {
                for (Script script : scripts)
                {
                    parser.tree (script.types, script.values);
                }
            });
            print ("text", name, 5, () ->
            {
                for (Script script : scripts)
                {
                    parser.text (script.text);
                }
            });
        }
    }

    private static void print (String mode, String parser, int passes, Run run) throws Exception
    {
        ThreadMXBean threads = (ThreadMXBean)ManagementFactory.getThreadMXBean ();
        long id = Thread.currentThread ().getId ();
        long allocated = 0;
        // the first passes also load the classes and fill the caches, and the JIT
        // compiler can avoid some of the objects later
        for (int i = 0; i < passes; ++i)
        {
            long start = threads.getThreadAllocatedBytes (id);
            run.run ();
            allocated = threads.getThreadAllocatedBytes (id) - start;
        }
        System.out.println (mode + "\t" + parser + "\t" + allocated);
    }
}
