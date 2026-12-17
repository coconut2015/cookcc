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
 * Tests the position option of {@link CookCCOption} in a parser.
 *
 * @author  Heng Yuan
 */
@CookCCOption (position = true)
public class Sums extends Parser
{
    @CookCCToken
    static enum Token
    {
        NUMBER,
        @TokenGroup (type = TokenType.LEFT)
        PLUS
    }

    @Lex (pattern = "[0-9]+", token = "NUMBER")
    Integer scanNumber ()
    {
        return Integer.valueOf (yyText ());
    }

    @Lex (pattern = "'+'", token = "PLUS")
    void scanPlus ()
    {
    }

    @Lex (pattern = "[ \\n]+")
    void scanSpace ()
    {
    }

    @Lex (pattern = ".")
    void scanOther ()
    {
        System.out.println (yyLine () + ":" + yyColumn () + " ignore " + yyText ());
    }

    @Lex (pattern = "<<EOF>>", token = "$")
    void scanEof ()
    {
    }

    @Rule (lhs = "start", rhs = "sum", args = "1")
    void parseStart (Integer sum)
    {
        System.out.println ("sum " + sum + " to " + yyGetEndLine (1) + ":" + yyGetEndColumn (1));
    }

    @Rule (lhs = "sum", rhs = "NUMBER", args = "1")
    Integer parseNumber (Integer number)
    {
        return number;
    }

    @Rule (lhs = "sum", rhs = "sum PLUS sum", args = "1 3")
    Integer parseSum (Integer a, Integer b)
    {
        System.out.println (yyGetInputName (0) + ":" + yyGetLine (0) + ":" + yyGetColumn (0) + " to " +
                            yyGetEndLine (0) + ":" + yyGetEndColumn (0) + " + at " +
                            yyGetLine (2) + ":" + yyGetColumn (2) + " offset " + yyGetOffset (2) + " to " + yyGetEndOffset (2));
        return a + b;
    }

    @Override
    protected boolean yyParseError (int terminal)
    {
        System.out.println (yyGetErrorMessage (terminal));
        return true;
    }

    public static void main (String[] args) throws Exception
    {
        Sums parser = new Sums ();
        parser.setInput (new FileInputStream (args[0]), args[0]);
        parser.yyParse ();
    }
}
