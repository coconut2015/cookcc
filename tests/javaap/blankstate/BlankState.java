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
import org.yuanheng.cookcc.Lex;

/**
 * @author  Heng Yuan
 */
@CookCCOption
public class BlankState extends Lexer
{
    @Lex (pattern = "a", state = "")
    void empty ()
    {
        System.out.println ("empty " + yyText ());
    }

    @Lex (pattern = "b", state = " , ")
    void separators ()
    {
        System.out.println ("separators " + yyText ());
        begin ("OTHER");
    }

    // a blank state is only INITIAL, and separators around a name are skipped
    @Lex (pattern = "c", state = " , OTHER,")
    void other ()
    {
        System.out.println ("other " + yyText ());
        begin ("INITIAL");
    }

    @Lex (pattern = ".|\\n", state = "INITIAL, OTHER")
    void rest ()
    {
        if (!"\n".equals (yyText ()))
        {
            System.out.println ("rest " + yyText ());
        }
    }

    @Lex (pattern = "<<EOF>>", state = "INITIAL OTHER")
    int eof ()
    {
        return 0;
    }

    public static void main (String[] args) throws IOException
    {
        BlankState lexer = new BlankState ();
        lexer.setInput (new FileInputStream (args[0]));
        lexer.yyLex ();
    }
}
