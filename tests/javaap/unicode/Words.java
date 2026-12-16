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
import java.io.InputStreamReader;
import java.io.Reader;

import org.yuanheng.cookcc.*;

/**
 * A character mode lexer from annotations: @CookCCOption (unicode = true) and
 * a Lexer that extends CookCCChar.  The patterns escape the backslash of
 * \\u so that CookCC, not javac, reads the escapes.
 *
 * @author  Heng Yuan
 */
@CookCCOption (unicode = true)
public class Words extends Lexer
{
    @Lex (pattern = "[\\u03b1-\\u03c9]+")
    void matchGreek ()
    {
        print ("GREEK");
    }

    @Lex (pattern = "[\\u4e00-\\u9fff]+")
    void matchCJK ()
    {
        print ("CJK");
    }

    @Lex (pattern = "[\\ud800-\\udbff][\\udc00-\\udfff]")
    void matchSupplementary ()
    {
        print ("SUPPLEMENTARY");
    }

    @Lex (pattern = "[a-z]+")
    void matchWord ()
    {
        print ("WORD");
    }

    @Lex (pattern = "[ \\n]")
    void ignore ()
    {
    }

    @Lex (pattern = ".")
    void matchOther ()
    {
        print ("OTHER");
    }

    @Lex (pattern = "<<EOF>>")
    int matchEOF ()
    {
        return 0;
    }

    private void print (String name)
    {
        String text = yyText ();
        StringBuilder builder = new StringBuilder (name);
        builder.append (':');
        for (int i = 0; i < text.length (); ++i)
        {
            builder.append (' ').append (Integer.toHexString (text.charAt (i)));
        }
        System.out.println (builder);
    }

    public static void main (String[] args) throws IOException
    {
        Words words = new Words ();
        Reader reader = new InputStreamReader (new FileInputStream (args[0]), "UTF-8");
        words.setInput (reader);
        words.yyLex ();
        reader.close ();
    }
}
