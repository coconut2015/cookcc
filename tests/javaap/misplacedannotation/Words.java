/*
 * Copyright (c) 2027, Heng Yuan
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

import org.yuanheng.cookcc.CookCCOption;
import org.yuanheng.cookcc.Lex;
import org.yuanheng.cookcc.Lexs;

/**
 * A grammar with another one nested in it, both without an error.
 *
 * @author  Heng Yuan
 */
@CookCCOption
public class Words extends Lexer
{
    @Lex (pattern = "[a-z]+")
    void word ()
    {
        System.out.println ("word " + yyText ());
    }

    @Lexs (patterns = {
        @Lex (pattern = "."),
        @Lex (pattern = "\\n")
    })
    void other ()
    {
    }

    @Lex (pattern = "<<EOF>>")
    int end ()
    {
        return 0;
    }

    public static void main (String[] args) throws Exception
    {
        Words words = new Words ();
        words.setInput (new FileInputStream (args[0]));
        words.yyLex ();
        Inner inner = new Inner ();
        inner.setInput (new FileInputStream (args[0]));
        inner.yyLex ();
        System.out.println (inner.m_count + " characters");
    }

    @CookCCOption
    static class Inner extends InnerLexer
    {
        private int m_count;

        @Lex (pattern = ".|\\n")
        void any ()
        {
            ++m_count;
        }

        @Lex (pattern = "<<EOF>>")
        int end ()
        {
            return 0;
        }
    }
}
