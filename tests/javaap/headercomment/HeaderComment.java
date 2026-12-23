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
public class HeaderComment extends Parser
{
    @Lex (pattern = "[a-z]+")
    void word ()
    {
        System.out.println ("word " + yyText ());
    }

    @Lex (pattern = ".|\\n")
    void other ()
    {
    }

    @Lex (pattern = "<<EOF>>")
    int eof ()
    {
        return 0;
    }

    public static void main (String[] args) throws IOException
    {
        HeaderComment lexer = new HeaderComment ();
        lexer.setInput (new FileInputStream (args[0]));
        lexer.yyLex ();
    }
}
