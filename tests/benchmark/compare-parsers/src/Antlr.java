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

import org.antlr.v4.runtime.*;

import antlrsql.SqlLexer;
import antlrsql.SqlNone;
import antlrsql.SqlTree;

public class Antlr extends BenchParser
{
    @Override
    public int[] numbers ()
    {
        return AntlrNumbers.TABLE;
    }

    @Override
    public void none (int[] types, String[] values) throws Exception
    {
        SqlNone parser = new SqlNone (new CommonTokenStream (new AntlrTokens (types, values)));
        prepare (parser);
        parser.script ();
        check (parser.getNumberOfSyntaxErrors () == 0);
    }

    @Override
    public void tree (int[] types, String[] values) throws Exception
    {
        tree (new AntlrTokens (types, values));
    }

    @Override
    public void text (String text) throws Exception
    {
        SqlLexer lexer = new SqlLexer (CharStreams.fromReader (new StringReader (text)));
        tree (lexer);
    }

    private static void tree (TokenSource tokens)
    {
        SqlTree parser = new SqlTree (new CommonTokenStream (tokens));
        prepare (parser);
        parser.script ();
        check (parser.getNumberOfSyntaxErrors () == 0);
    }

    // the grammar builds the tree itself, as with the other tools
    private static void prepare (Parser parser)
    {
        parser.setBuildParseTree (false);
        parser.removeErrorListeners ();
    }
}
