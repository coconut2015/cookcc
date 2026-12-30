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
 * Included files, where the <<EOF>> action goes back to the file before.
 *
 * @author  Heng Yuan
 */
@CookCCOption
public class Include extends Parser
{
    @CookCCToken
    static enum Token
    {
        WORD
    }

    @Lex (pattern = "^\"#include \"[^\\r\\n]+\\r?\\n?")
    protected void include () throws IOException
    {
        String name = yyText ().substring (9).trim ();
        yyPushInput (new FileInputStream (name));
        setBOL (true);
    }

    @Lex (pattern = "[a-z]+", token = "WORD")
    protected String word ()
    {
        return yyText () + " " + yyInputStackSize ();
    }

    @Lex (pattern = "[ \\r\\n]")
    protected void space ()
    {
    }

    @Lex (pattern = ".")
    protected void other () throws IOException
    {
        throw new IOException ("unexpected " + yyText ());
    }

    @Lex (pattern = "<<EOF>>")
    protected int endOfFile () throws IOException
    {
        if (yyInputStackSize () == 0)
        {
            return 0;
        }
        getInput ().close ();
        yyPopInput ();
        setBOL (true);
        return yyLex ();
    }

    /**
     * The generated yyWrap () calls yyPopInput () itself.
     */
    @Override
    protected boolean yyWrap ()
    {
        return true;
    }

    @Rule (lhs = "words", rhs = "")
    protected void noWords ()
    {
    }

    @Rule (lhs = "words", rhs = "words WORD", args = "2")
    protected void addWord (String word)
    {
        System.out.println (word);
    }

    public static void main (String[] args) throws IOException
    {
        Include parser = new Include ();
        parser.setInput (new FileInputStream (args[0]));
        System.out.println ("result " + parser.yyParse ());
    }
}
