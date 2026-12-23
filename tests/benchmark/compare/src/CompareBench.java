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
import java.util.concurrent.TimeUnit;

import org.openjdk.jmh.annotations.*;

@State (Scope.Thread)
@BenchmarkMode (Mode.AverageTime)
public class CompareBench
{
    @Param ("")
    public String lexer;

    @Param ("sql")
    public String input;

    private byte[] m_bytes;
    private String m_text;
    private byte[] m_smallBytes;

    @Setup
    public void setup () throws IOException
    {
        m_bytes = Inputs.load (input);
        m_text = new String (m_bytes, StandardCharsets.ISO_8859_1);
        m_smallBytes = Inputs.SMALL.getBytes (StandardCharsets.ISO_8859_1);
    }

    /** The number and the length of each token. */
    @Benchmark
    @OutputTimeUnit (TimeUnit.MILLISECONDS)
    public long scan () throws IOException
    {
        return tokens (Lexers.create (lexer, m_bytes, m_text));
    }

    /** Also the text of each token as a String. */
    @Benchmark
    @OutputTimeUnit (TimeUnit.MILLISECONDS)
    public long scanText () throws IOException
    {
        BenchLexer tokens = Lexers.create (lexer, m_bytes, m_text);
        long hash = 0;
        for (int type = tokens.next (); type != 0; type = tokens.next ())
        {
            String text = tokens.text ();
            hash = hash * 31 + type + text.length () + text.charAt (0);
        }
        return hash;
    }

    /** One short statement, with a new lexer. */
    @Benchmark
    @OutputTimeUnit (TimeUnit.NANOSECONDS)
    public long small () throws IOException
    {
        return tokens (Lexers.create (lexer, m_smallBytes, Inputs.SMALL));
    }

    private static long tokens (BenchLexer tokens) throws IOException
    {
        long hash = 0;
        for (int type = tokens.next (); type != 0; type = tokens.next ())
        {
            hash = hash * 31 + type + tokens.length ();
        }
        return hash;
    }
}
