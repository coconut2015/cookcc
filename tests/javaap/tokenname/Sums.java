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
 * Tests {@link TokenName}.
 *
 * @author  Heng Yuan
 */
@CookCCOption
public class Sums extends Parser
{
    @CookCCToken
    static enum Token
    {
        @TokenName ("number") NUMBER, SEMICOLON,
        @TokenName ("\"+\"")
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

    @Lex (pattern = "';'", token = "SEMICOLON")
    void scanSemicolon ()
    {
    }

    @Lex (pattern = "[ \\n]+")
    void scanSpace ()
    {
    }

    @Lex (pattern = ".")
    void scanOther () throws IOException
    {
        throw new IOException ("invalid character " + yyText ());
    }

    @Lex (pattern = "<<EOF>>", token = "$")
    void scanEof ()
    {
    }

    @Rules (rules = {
        @Rule (lhs = "start", rhs = ""),
        @Rule (lhs = "start", rhs = "start error SEMICOLON")
    })
    void parseStart ()
    {
    }

    @Rule (lhs = "start", rhs = "start sum SEMICOLON", args = "2")
    void parseSum (Integer sum)
    {
        System.out.println (sum);
    }

    @Rule (lhs = "sum", rhs = "NUMBER", args = "1")
    Integer parseNumber (Integer number)
    {
        return number;
    }

    @Rule (lhs = "sum", rhs = "sum PLUS sum", args = "1 3")
    Integer parseSum (Integer a, Integer b)
    {
        return a + b;
    }

    @Override
    protected String yyGetTokenName (int token)
    {
        return token == 0 ? "end of file" : super.yyGetTokenName (token);
    }

    @Override
    protected boolean yyParseError (int terminal)
    {
        System.out.println (yyGetErrorMessage (terminal));
        return isUnhandledTerminal (terminal);
    }

    public static void main (String[] args) throws Exception
    {
        Sums parser = new Sums ();
        parser.setInput (new FileInputStream (args[0]));
        parser.yyParse ();
    }
}
