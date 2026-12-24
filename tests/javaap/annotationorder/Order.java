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
 * Methods with a single @Lex or @Rule next to a @Lexs or @Rules.
 *
 * @author  Heng Yuan
 */
@CookCCOption
public class Order extends Parser
{
    @CookCCToken
    static enum Token
    {
        A, B
    }

    // x is an A
    @Lex (pattern = "x", token = "A")
    @Lexs (patterns = {
        @Lex (pattern = "x|y", token = "B")
    })
    void scanLexFirst ()
    {
    }

    // 1 is an A
    @Lexs (patterns = {
        @Lex (pattern = "1", token = "A")
    })
    @Lex (pattern = "1|2", token = "B")
    void scanLexsFirst ()
    {
    }

    @Lex (pattern = ".|\\n")
    void scanIgnore ()
    {
    }

    @Lex (pattern = "<<EOF>>", token = "$")
    void scanEOF ()
    {
    }

    // list is the start symbol
    @Rule (lhs = "list", rhs = "item item item item")
    @Rules (rules = {
        @Rule (lhs = "item", rhs = "value")
    })
    void parseList ()
    {
        System.out.println ("list or item");
    }

    @Rule (lhs = "value", rhs = "A")
    void parseA ()
    {
        System.out.println ("A");
    }

    @Rule (lhs = "value", rhs = "B")
    void parseB ()
    {
        System.out.println ("B");
    }

    public static void main (String[] args) throws IOException
    {
        Order order = new Order ();
        order.setInput (new FileInputStream (args[0]));
        System.out.println ("result: " + order.yyParse ());
    }
}
