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
 * Uses the token that caused a syntax error.
 *
 * @author  Heng Yuan
 */
@CookCCOption
public class Recovery extends Parser
{
    @CookCCToken
    static enum Token
    {
        WORD, NUMBER, ADD
    }

    @Lex (pattern = "[a-z]+", token = "WORD")
    String word ()
    {
        return yyText ();
    }

    @Lex (pattern = "[0-9]+", token = "NUMBER")
    String number ()
    {
        return yyText ();
    }

    @Lex (pattern = "\"+\"", token = "ADD")
    void add ()
    {
    }

    @Lex (pattern = ".|\\n")
    void space ()
    {
    }

    @Lex (pattern = "<<EOF>>", token = "$")
    void end ()
    {
    }

    @Rule (lhs = "list", rhs = "")
    void start ()
    {
    }

    @Rule (lhs = "list", rhs = "list WORD", args = "2")
    void word (String word)
    {
        System.out.println ("word " + word);
    }

    @Rule (lhs = "list", rhs = "list ADD NUMBER", args = "3")
    void add (String number)
    {
        System.out.println ("add " + number);
    }

    @Rule (lhs = "list", rhs = "list error")
    void error ()
    {
        YYParserState bad = yyPeekLookahead ();
        System.out.println ("skip " + getSymbolName (bad.token) + " " + bad.value);
        System.out.println ("stack " + yyGetStateString ());
        yyPopLookahead ();
    }

    @Override
    protected boolean yyParseError (int terminal)
    {
        return false;
    }

    public static void main (String[] args) throws IOException
    {
        Recovery parser = new Recovery ();
        parser.setInput (new FileInputStream (args[0]));
        System.out.println (parser.yyParse ());
    }
}
