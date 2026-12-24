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
import java.io.IOException;

import org.yuanheng.cookcc.*;

/**
 * @author  Heng Yuan
 */
@CookCCOption (tokenClass = "Token")
public class Words extends Lexer
{
    @Lex (pattern = "[a-z]+")
    int scanWord ()
    {
        return 256 + Token.WORD.ordinal ();
    }

    @Lex (pattern = "[0-9]+")
    int scanNumber ()
    {
        return 256 + Token.NUMBER.ordinal ();
    }

    @Lex (pattern = ".|\\n")
    void scanIgnore ()
    {
    }

    @Lex (pattern = "<<EOF>>")
    int scanEOF ()
    {
        return 0;
    }

    public static void main (String[] args) throws IOException
    {
        Words words = new Words ();
        words.setInput (new FileInputStream (args[0]));
        int token;
        while ((token = words.yyLex ()) != 0)
        {
            System.out.println (token + ": " + words.yyText ());
        }
    }
}
