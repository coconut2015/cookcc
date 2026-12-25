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

import java.util.concurrent.TimeUnit;

import org.openjdk.jmh.annotations.*;

@State (Scope.Thread)
@BenchmarkMode (Mode.AverageTime)
public class CompareBench
{
    /** 128 scripts of 64 KB are 8 MB. */
    public final static int COUNT = 128;
    public final static int SIZE = 65536;

    @Param ("")
    public String parser;

    private BenchParser m_parser;
    private Script[] m_scripts;

    @Setup
    public void setup ()
    {
        m_parser = Parsers.create (parser);
        String[] texts = Inputs.scripts (COUNT, SIZE);
        m_scripts = new Script[COUNT];
        for (int i = 0; i < COUNT; ++i)
        {
            m_scripts[i] = new Script (texts[i], m_parser.numbers ());
        }
    }

    /** Only the parser, which checks the syntax. */
    @Benchmark
    @OutputTimeUnit (TimeUnit.MILLISECONDS)
    public void none () throws Exception
    {
        for (Script script : m_scripts)
        {
            m_parser.none (script.types, script.values);
        }
    }

    /** The parser, which also builds the tree. */
    @Benchmark
    @OutputTimeUnit (TimeUnit.MILLISECONDS)
    public Node tree () throws Exception
    {
        for (Script script : m_scripts)
        {
            m_parser.tree (script.types, script.values);
        }
        return Tree.s_last;
    }

    /** From the text to the tree. */
    @Benchmark
    @OutputTimeUnit (TimeUnit.MILLISECONDS)
    public Node text () throws Exception
    {
        for (Script script : m_scripts)
        {
            m_parser.text (script.text);
        }
        return Tree.s_last;
    }

    /** From the text of one short statement to the tree, with a new parser. */
    @Benchmark
    @OutputTimeUnit (TimeUnit.NANOSECONDS)
    public Node small () throws Exception
    {
        m_parser.text (Inputs.SMALL);
        return Tree.s_last;
    }
}
