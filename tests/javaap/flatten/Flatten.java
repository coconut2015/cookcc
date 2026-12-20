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

import org.yuanheng.cookcc.CookCCOption;
import org.yuanheng.cookcc.CookCCToken;
import org.yuanheng.cookcc.Lex;
import org.yuanheng.cookcc.Rule;

/**
 * @author  Heng Yuan
 */
@CookCCOption
public class Flatten extends Parser
{
    @CookCCToken
    static enum Token
    {
        NAME, NUMBER
    }

    @Lex (pattern = "[a-z]+", token = "NAME")
    String scanName ()
    {
        return yyText ();
    }

    @Lex (pattern = "[0-9]+", token = "NUMBER")
    Integer scanNumber ()
    {
        return Integer.valueOf (yyText ());
    }

    @Lex (pattern = "[ \\t\\r\\n]+")
    void ignoreSpace ()
    {
    }

    @Lex (pattern = ".")
    int scanSymbol ()
    {
        return yyText ().charAt (0);
    }

    @Lex (pattern = "<<EOF>>", token = "$")
    void scanEof ()
    {
    }

    @Rule (lhs = "file", rhs = "")
    void parseEmpty ()
    {
    }

    @Rule (lhs = "file", rhs = "file stmt")
    void parseFile ()
    {
    }

    @Rule (lhs = "stmt", rhs = "(NAME '=') NUMBER ';'", args = "1 3")
    void parseStart (String name, Integer number)
    {
        System.out.println ("start " + name + " " + number);
    }

    @Rule (lhs = "stmt", rhs = "NAME (':' NUMBER) ';'", args = "1 3")
    void parseMiddle (String name, Integer number)
    {
        System.out.println ("middle " + name + " " + number);
    }

    @Rule (lhs = "stmt", rhs = "NUMBER (NAME (NUMBER ';'))", args = "1 2 3")
    void parseEnd (Integer first, String name, Integer second)
    {
        System.out.println ("end " + first + " " + name + " " + second);
    }

    public static void main (String[] args) throws IOException
    {
        Flatten parser = new Flatten ();
        parser.setInput (new FileInputStream (args[0]));
        parser.yyParse ();
    }
}
