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
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.Random;

public class Inputs
{
    /** One statement, for the measurements with many small inputs. */
    public final static String SMALL =
        "select id, customer_name from orders where total >= 12.5 and status <> 'it''s ok' order by id; -- done\n";

    private final static String[] WORDS =
    {
        "select", "from", "where", "customer_name", "orders", "id", "=", "<>", "'it''s ok'",
        "12345", "3.14e10", "-- a comment here\n", "\n", "  ", "group", "by", "x1", "(", ")", ","
    };

    /**
     * @param   name
     *          "sql" for generated SQL with short tokens, or the name of a file.
     */
    public static byte[] load (String name) throws IOException
    {
        if (!"sql".equals (name))
        {
            return Files.readAllBytes (Paths.get (name));
        }
        StringBuilder builder = new StringBuilder ();
        Random random = new Random (42);
        while (builder.length () < 8 * 1024 * 1024)
        {
            builder.append (WORDS[random.nextInt (WORDS.length)]).append (' ');
        }
        return builder.toString ().getBytes (StandardCharsets.ISO_8859_1);
    }
}
