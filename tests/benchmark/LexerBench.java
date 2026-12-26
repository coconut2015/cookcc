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
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.Random;

/**
 * Times two generated SQL lexers, a.Sql and b.Sql, on the same 64 MB input
 * and checks that they produce the same tokens.
 * <p>
 * Usage: java LexerBench short|long|&lt;input file&gt; rounds
 */
public class LexerBench
{
    private final static String[] SHORT_WORDS =
    {
        "select", "from", "where", "customer_name", "orders", "id", "=", "<>", "'it''s ok'",
        "12345", "3.14e10", "-- a comment here\n", "\n", "  ", "group", "by", "x1", "(", ")",
        ","
    };

    private final static String[] LONG_WORDS =
    {
        "-- this is a rather long comment line that goes on and on for quite a while to stress the inner loop\n",
        "a_very_long_identifier_name_for_testing_purposes_only_xxxxxxxxxxxxxxxx",
        "'a long string literal with many characters inside it and ''escaped'' quotes'",
        "                                        "
    };

    public static void main (String[] args) throws Exception
    {
        int rounds = Integer.parseInt (args[1]);
        byte[] data;
        if ("short".equals (args[0]) || "long".equals (args[0]))
        {
            String[] words = "long".equals (args[0]) ? LONG_WORDS : SHORT_WORDS;
            StringBuilder sb = new StringBuilder ();
            Random random = new Random (42);
            while (sb.length () < 64 * 1024 * 1024)
            {
                sb.append (words[random.nextInt (words.length)]).append (' ');
            }
            data = sb.toString ().getBytes ("ISO-8859-1");
        }
        else
        {
            data = Files.readAllBytes (Paths.get (args[0]));
        }

        long[] total = new long[2];
        long[] hash = new long[2];
        for (int round = 0; round < rounds; ++round)
        {
            for (int v = 0; v < 2; ++v)
            {
                // alternate the order so that neither lexer always runs first
                int which = (round % 2 == 0) ? v : 1 - v;
                long start = System.nanoTime ();
                long h = 0;
                if (which == 0)
                {
                    a.Sql lexer = new a.Sql ();
                    a.Input.set (lexer, data);
                    int token;
                    while ((token = lexer.yyLex ()) != 0)
                    {
                        h = (h * 1000003 + token) * 1000003 + lexer.yyLength ();
                    }
                }
                else
                {
                    b.Sql lexer = new b.Sql ();
                    b.Input.set (lexer, data);
                    int token;
                    while ((token = lexer.yyLex ()) != 0)
                    {
                        h = (h * 1000003 + token) * 1000003 + lexer.yyLength ();
                    }
                }
                long ms = (System.nanoTime () - start) / 1000000;
                hash[which] = h;
                // skip the first rounds as JIT warm-up
                if (round >= 2)
                {
                    total[which] += ms;
                }
            }
        }
        if (hash[0] != hash[1])
        {
            System.out.println ("MISMATCH: the two lexers produced different tokens");
            System.exit (1);
        }
        int counted = rounds - 2;
        System.out.println ("a " + (total[0] / counted) + " ms, b " + (total[1] / counted) + " ms");
    }
}
