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

import java.io.StringReader;

public class Byacc extends BenchParser
{
    @Override
    public int[] numbers ()
    {
        return ByaccNumbers.TABLE;
    }

    @Override
    public void none (int[] types, String[] values) throws Exception
    {
        check (new byaccnone.Parser (new ByaccTokens (types, values)).parse ());
    }

    @Override
    public void tree (int[] types, String[] values) throws Exception
    {
        check (new byacctree.Parser (new ByaccTokens (types, values)).parse ());
    }

    @Override
    public void text (String text) throws Exception
    {
        check (new byacctree.Parser (new jflexsql.ByaccLexer (new StringReader (text))).parse ());
    }
}
