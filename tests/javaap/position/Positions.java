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

import java.io.FileReader;
import java.io.StringReader;

import org.yuanheng.cookcc.*;

/**
 * Tests the position option of {@link CookCCOption}.
 *
 * @author  Heng Yuan
 */
@CookCCOption (unicode = true, position = true)
public class Positions extends Lexer
{
    @Lex (pattern = "[a-z]+")
    void scanWord ()
    {
        print ("word");
    }

    @Lex (pattern = "'/*'[^*]*'*/'")
    void scanComment ()
    {
        print ("comment");
    }

    @Lex (pattern = "'+'")
    void scanPlus ()
    {
        print ("plus");
        yyPushInput (new StringReader ("in\n put"), "plus");
    }

    @Lex (pattern = ".|\\n")
    void scanOther ()
    {
    }

    @Lex (pattern = "<<EOF>>")
    int scanEof ()
    {
        print ("end");
        return 0;
    }

    private void print (String type)
    {
        System.out.println (yyInputName () + ":" + yyLine () + ":" + yyColumn () + "@" + yyOffset () +
                            " to " + yyEndLine () + ":" + yyEndColumn () + "@" + yyEndOffset () + " " + type);
    }

    @Override
    protected boolean yyWrap ()
    {
        if (yyInputStackSize () > 0)
        {
            yyPopInput ();
            return false;
        }
        return true;
    }

    public static void main (String[] args) throws Exception
    {
        Positions lexer = new Positions ();
        lexer.setInput (new FileReader (args[0]), "main");
        lexer.yyLex ();
    }
}
