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

import org.yuanheng.cookcc.*;

/**
 * A grammar with annotations in the wrong places.
 */
@CookCCOption
@Ignore (list = "WORD")
public class Words extends Lexer
{
    @Shortcut (name = "digit", pattern = "[0-9]")
    final static int DIGITS = 1;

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
    }

    // This one has @CookCCOption, so there is no warning.
    @CookCCOption
    static class Inner extends InnerLexer
    {
        @Lex (pattern = ".|\\n")
        void any ()
        {
        }

        @Lex (pattern = "<<EOF>>")
        int end ()
        {
            return 0;
        }
    }
}

/**
 * CookCC does not read this class.  It has only one warning.
 */
class Base
{
    @Lex (pattern = "[0-9]+")
    @Lex (pattern = "[A-Z]+")
    void number ()
    {
    }

    @Rule (lhs = "s", rhs = "")
    void rule ()
    {
    }
}

@CookCCOption
interface Letters
{
    @Lex (pattern = "a")
    void letter ();
}

@CookCCOption
enum Colors
{
    RED;

    @Lex (pattern = "a")
    void letter ()
    {
    }
}

@CookCCToken
class Tokens
{
    @TokenGroup
    @TokenName ("plus")
    final static int PLUS = 1;
}
