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

import java.io.FileInputStream;

import org.yuanheng.cookcc.*;

/**
 * Tests named groups, <code>(?&lt;name&gt;r)</code>, in {@link Lex} patterns.
 *
 * @author  Heng Yuan
 */
@CookCCOption
public class Escapes extends Lexer
{
    @Lex (pattern = "'\\\\x'(?<hex>[a-fA-F0-9]{1,2})")
    void scanHex ()
    {
        System.out.println ("hex " + Integer.parseInt (yyText ("hex"), 16));
    }

    @Lexs (patterns = {
        @Lex (pattern = "'#'(?<name>[a-z]+)"),
        @Lex (pattern = "(?<name>[a-z]+)'='")
    })
    void scanName ()
    {
        System.out.println ("name " + yyText ("name"));
    }

    @Lex (pattern = ".|\\n")
    void scanOther ()
    {
    }

    @Lex (pattern = "<<EOF>>")
    int scanEof ()
    {
        return 0;
    }

    public static void main (String[] args) throws Exception
    {
        Escapes lexer = new Escapes ();
        lexer.setInput (new FileInputStream (args[0]));
        lexer.yyLex ();
    }
}
