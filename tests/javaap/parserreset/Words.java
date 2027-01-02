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

import org.yuanheng.cookcc.CookCCOption;
import org.yuanheng.cookcc.CookCCToken;
import org.yuanheng.cookcc.Ignore;
import org.yuanheng.cookcc.Rule;

/**
 * A parser without a lexer, which parses several inputs with one object.
 *
 * @author  Heng Yuan
 */
@CookCCOption
public class Words extends Parser
{
    @CookCCToken
    static enum Token
    {
        WORD, COMMENT, END
    }

    private String m_input;
    private int m_pos;
    private Object m_value;

    private void parse (String input) throws Exception
    {
        m_input = input;
        m_pos = 0;
        System.out.println (input + " -> " + yyParse () + ", " + m_pos + " tokens read");
    }

    @Override
    protected int yyLex ()
    {
        if (m_pos == m_input.length ())
        {
            return 0;
        }
        char ch = m_input.charAt (m_pos++);
        if (ch == '!')
        {
            throw new IllegalStateException ("stopped at " + m_pos);
        }
        m_value = String.valueOf (ch);
        return ch == ';' ? END : ch == '#' ? COMMENT : WORD;
    }

    @Override
    protected Object yyValue ()
    {
        return m_value;
    }

    @Override
    protected boolean yyParseError (int terminal)
    {
        System.out.println ("error at " + m_pos);
        return m_pos == 1;
    }

    @Ignore (list = "COMMENT", capture = "COMMENT")
    @Rule (lhs = "list", rhs = "list WORD WORD END", args = "2 3")
    void pair (String first, String second)
    {
        System.out.println ("pair " + first + second);
        for (int i = 1; i <= 4; ++i)
        {
            if (getCapturedTerminals (i) != null)
            {
                System.out.println ("comment at " + i);
            }
        }
    }

    @Rule (lhs = "list", rhs = "list error END")
    void error ()
    {
        System.out.println ("skipped");
    }

    @Rule (lhs = "list", rhs = "")
    void empty ()
    {
        System.out.println ("start");
    }

    public static void main (String[] args) throws Exception
    {
        Words words = new Words ();
        words.parse ("a#b;cd;");
        // without reset (), the parser is still at the end of the input before
        words.parse ("xy;");
        words.reset ();
        words.parse ("xy;");
        words.reset ();
        // stops at the first token
        words.parse (";ef;");
        words.reset ();
        words.parse ("gh;i;");
        words.reset ();
        // stops in the middle of a rule
        words.parse ("j#");
        words.reset ();
        // the error of the input before is forgotten, so this one is reported
        words.parse (";ef;");
        words.reset ();
        // stops with an exception, after a comment that no token has yet
        try
        {
            words.parse ("#!");
        }
        catch (IllegalStateException ex)
        {
            System.out.println (ex.getMessage ());
        }
        words.reset ();
        words.parse ("kl;");
        words.reset ();
        words.parse ("");
    }
}
