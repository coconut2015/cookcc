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
import java.util.Arrays;
import java.util.List;

import org.yuanheng.cookcc.*;

/**
 * A parser with a rule for each word of three letters, in three forms.
 *
 * @author  Heng Yuan
 */
@CookCCOption
public class Large extends Parser
{
    @CookCCToken
    static enum Token
    {
        A, B, C, D, X, Y, STOP
    }

    @Lexs (patterns = {
        @Lex (pattern = "a", token = "A"),
        @Lex (pattern = "b", token = "B"),
        @Lex (pattern = "c", token = "C"),
        @Lex (pattern = "d", token = "D"),
        @Lex (pattern = "x", token = "X"),
        @Lex (pattern = "y", token = "Y"),
        @Lex (pattern = "[.]", token = "STOP")
    })
    protected String parseLetter ()
    {
        return yyText ();
    }

    @Lex (pattern = "[ \\r\\n]+")
    protected void ignoreWhiteSpace ()
    {
    }

    @Lex (pattern = ".")
    protected void invalidCharacter () throws IOException
    {
        throw new IOException ("Illegal character: " + yyText ());
    }

    @Lex (pattern = "<<EOF>>", token = "$")
    protected void parseEOF ()
    {
    }

    @Rule (lhs = "program", rhs = "items")
    protected int parseProgram ()
    {
        System.out.println ("end");
        return 0;
    }

    @Rules (rules = {
        @Rule (lhs = "items", rhs = ""),
        @Rule (lhs = "items", rhs = "items item")
    })
    protected void parseItems ()
    {
    }

    /**
     * Ends the parser in the middle of the input.
     */
    @Rule (lhs = "item", rhs = "STOP")
    protected int parseStop ()
    {
        System.out.println ("stop");
        return 0;
    }

    @Rule (lhs = "item", rhs = "word", args = "1")
    protected void parseWord (String word)
    {
        System.out.println ("word " + word);
    }

    @Rule (lhs = "item", rhs = "letters", args = "1")
    protected void parseLetters (List<String> letters)
    {
        System.out.println ("letters " + letters);
    }

    @Rules (rules = {
        @Rule (lhs = "word", rhs = "A A A", args = "1 2 3"),
        @Rule (lhs = "word", rhs = "A A B", args = "1 2 3"),
        @Rule (lhs = "word", rhs = "A A C", args = "1 2 3"),
        @Rule (lhs = "word", rhs = "A A D", args = "1 2 3"),
        @Rule (lhs = "word", rhs = "A B A", args = "1 2 3"),
        @Rule (lhs = "word", rhs = "A B B", args = "1 2 3"),
        @Rule (lhs = "word", rhs = "A B C", args = "1 2 3"),
        @Rule (lhs = "word", rhs = "A B D", args = "1 2 3"),
        @Rule (lhs = "word", rhs = "A C A", args = "1 2 3"),
        @Rule (lhs = "word", rhs = "A C B", args = "1 2 3"),
        @Rule (lhs = "word", rhs = "A C C", args = "1 2 3"),
        @Rule (lhs = "word", rhs = "A C D", args = "1 2 3"),
        @Rule (lhs = "word", rhs = "A D A", args = "1 2 3"),
        @Rule (lhs = "word", rhs = "A D B", args = "1 2 3"),
        @Rule (lhs = "word", rhs = "A D C", args = "1 2 3"),
        @Rule (lhs = "word", rhs = "A D D", args = "1 2 3"),
        @Rule (lhs = "word", rhs = "B A A", args = "1 2 3"),
        @Rule (lhs = "word", rhs = "B A B", args = "1 2 3"),
        @Rule (lhs = "word", rhs = "B A C", args = "1 2 3"),
        @Rule (lhs = "word", rhs = "B A D", args = "1 2 3"),
        @Rule (lhs = "word", rhs = "B B A", args = "1 2 3"),
        @Rule (lhs = "word", rhs = "B B B", args = "1 2 3"),
        @Rule (lhs = "word", rhs = "B B C", args = "1 2 3"),
        @Rule (lhs = "word", rhs = "B B D", args = "1 2 3"),
        @Rule (lhs = "word", rhs = "B C A", args = "1 2 3"),
        @Rule (lhs = "word", rhs = "B C B", args = "1 2 3"),
        @Rule (lhs = "word", rhs = "B C C", args = "1 2 3"),
        @Rule (lhs = "word", rhs = "B C D", args = "1 2 3"),
        @Rule (lhs = "word", rhs = "B D A", args = "1 2 3"),
        @Rule (lhs = "word", rhs = "B D B", args = "1 2 3"),
        @Rule (lhs = "word", rhs = "B D C", args = "1 2 3"),
        @Rule (lhs = "word", rhs = "B D D", args = "1 2 3"),
        @Rule (lhs = "word", rhs = "C A A", args = "1 2 3"),
        @Rule (lhs = "word", rhs = "C A B", args = "1 2 3"),
        @Rule (lhs = "word", rhs = "C A C", args = "1 2 3"),
        @Rule (lhs = "word", rhs = "C A D", args = "1 2 3"),
        @Rule (lhs = "word", rhs = "C B A", args = "1 2 3"),
        @Rule (lhs = "word", rhs = "C B B", args = "1 2 3"),
        @Rule (lhs = "word", rhs = "C B C", args = "1 2 3"),
        @Rule (lhs = "word", rhs = "C B D", args = "1 2 3"),
        @Rule (lhs = "word", rhs = "C C A", args = "1 2 3"),
        @Rule (lhs = "word", rhs = "C C B", args = "1 2 3"),
        @Rule (lhs = "word", rhs = "C C C", args = "1 2 3"),
        @Rule (lhs = "word", rhs = "C C D", args = "1 2 3"),
        @Rule (lhs = "word", rhs = "C D A", args = "1 2 3"),
        @Rule (lhs = "word", rhs = "C D B", args = "1 2 3"),
        @Rule (lhs = "word", rhs = "C D C", args = "1 2 3"),
        @Rule (lhs = "word", rhs = "C D D", args = "1 2 3"),
        @Rule (lhs = "word", rhs = "D A A", args = "1 2 3"),
        @Rule (lhs = "word", rhs = "D A B", args = "1 2 3"),
        @Rule (lhs = "word", rhs = "D A C", args = "1 2 3"),
        @Rule (lhs = "word", rhs = "D A D", args = "1 2 3"),
        @Rule (lhs = "word", rhs = "D B A", args = "1 2 3"),
        @Rule (lhs = "word", rhs = "D B B", args = "1 2 3"),
        @Rule (lhs = "word", rhs = "D B C", args = "1 2 3"),
        @Rule (lhs = "word", rhs = "D B D", args = "1 2 3"),
        @Rule (lhs = "word", rhs = "D C A", args = "1 2 3"),
        @Rule (lhs = "word", rhs = "D C B", args = "1 2 3"),
        @Rule (lhs = "word", rhs = "D C C", args = "1 2 3"),
        @Rule (lhs = "word", rhs = "D C D", args = "1 2 3"),
        @Rule (lhs = "word", rhs = "D D A", args = "1 2 3"),
        @Rule (lhs = "word", rhs = "D D B", args = "1 2 3"),
        @Rule (lhs = "word", rhs = "D D C", args = "1 2 3"),
        @Rule (lhs = "word", rhs = "D D D", args = "1 2 3")
    })
    protected String parseWord (String a, String b, String c)
    {
        return a + b + c;
    }

    @Rules (rules = {
        @Rule (lhs = "item", rhs = "X A A A", args = "2 3 4"),
        @Rule (lhs = "item", rhs = "X A A B", args = "2 3 4"),
        @Rule (lhs = "item", rhs = "X A A C", args = "2 3 4"),
        @Rule (lhs = "item", rhs = "X A A D", args = "2 3 4"),
        @Rule (lhs = "item", rhs = "X A B A", args = "2 3 4"),
        @Rule (lhs = "item", rhs = "X A B B", args = "2 3 4"),
        @Rule (lhs = "item", rhs = "X A B C", args = "2 3 4"),
        @Rule (lhs = "item", rhs = "X A B D", args = "2 3 4"),
        @Rule (lhs = "item", rhs = "X A C A", args = "2 3 4"),
        @Rule (lhs = "item", rhs = "X A C B", args = "2 3 4"),
        @Rule (lhs = "item", rhs = "X A C C", args = "2 3 4"),
        @Rule (lhs = "item", rhs = "X A C D", args = "2 3 4"),
        @Rule (lhs = "item", rhs = "X A D A", args = "2 3 4"),
        @Rule (lhs = "item", rhs = "X A D B", args = "2 3 4"),
        @Rule (lhs = "item", rhs = "X A D C", args = "2 3 4"),
        @Rule (lhs = "item", rhs = "X A D D", args = "2 3 4"),
        @Rule (lhs = "item", rhs = "X B A A", args = "2 3 4"),
        @Rule (lhs = "item", rhs = "X B A B", args = "2 3 4"),
        @Rule (lhs = "item", rhs = "X B A C", args = "2 3 4"),
        @Rule (lhs = "item", rhs = "X B A D", args = "2 3 4"),
        @Rule (lhs = "item", rhs = "X B B A", args = "2 3 4"),
        @Rule (lhs = "item", rhs = "X B B B", args = "2 3 4"),
        @Rule (lhs = "item", rhs = "X B B C", args = "2 3 4"),
        @Rule (lhs = "item", rhs = "X B B D", args = "2 3 4"),
        @Rule (lhs = "item", rhs = "X B C A", args = "2 3 4"),
        @Rule (lhs = "item", rhs = "X B C B", args = "2 3 4"),
        @Rule (lhs = "item", rhs = "X B C C", args = "2 3 4"),
        @Rule (lhs = "item", rhs = "X B C D", args = "2 3 4"),
        @Rule (lhs = "item", rhs = "X B D A", args = "2 3 4"),
        @Rule (lhs = "item", rhs = "X B D B", args = "2 3 4"),
        @Rule (lhs = "item", rhs = "X B D C", args = "2 3 4"),
        @Rule (lhs = "item", rhs = "X B D D", args = "2 3 4"),
        @Rule (lhs = "item", rhs = "X C A A", args = "2 3 4"),
        @Rule (lhs = "item", rhs = "X C A B", args = "2 3 4"),
        @Rule (lhs = "item", rhs = "X C A C", args = "2 3 4"),
        @Rule (lhs = "item", rhs = "X C A D", args = "2 3 4"),
        @Rule (lhs = "item", rhs = "X C B A", args = "2 3 4"),
        @Rule (lhs = "item", rhs = "X C B B", args = "2 3 4"),
        @Rule (lhs = "item", rhs = "X C B C", args = "2 3 4"),
        @Rule (lhs = "item", rhs = "X C B D", args = "2 3 4"),
        @Rule (lhs = "item", rhs = "X C C A", args = "2 3 4"),
        @Rule (lhs = "item", rhs = "X C C B", args = "2 3 4"),
        @Rule (lhs = "item", rhs = "X C C C", args = "2 3 4"),
        @Rule (lhs = "item", rhs = "X C C D", args = "2 3 4"),
        @Rule (lhs = "item", rhs = "X C D A", args = "2 3 4"),
        @Rule (lhs = "item", rhs = "X C D B", args = "2 3 4"),
        @Rule (lhs = "item", rhs = "X C D C", args = "2 3 4"),
        @Rule (lhs = "item", rhs = "X C D D", args = "2 3 4"),
        @Rule (lhs = "item", rhs = "X D A A", args = "2 3 4"),
        @Rule (lhs = "item", rhs = "X D A B", args = "2 3 4"),
        @Rule (lhs = "item", rhs = "X D A C", args = "2 3 4"),
        @Rule (lhs = "item", rhs = "X D A D", args = "2 3 4"),
        @Rule (lhs = "item", rhs = "X D B A", args = "2 3 4"),
        @Rule (lhs = "item", rhs = "X D B B", args = "2 3 4"),
        @Rule (lhs = "item", rhs = "X D B C", args = "2 3 4"),
        @Rule (lhs = "item", rhs = "X D B D", args = "2 3 4"),
        @Rule (lhs = "item", rhs = "X D C A", args = "2 3 4"),
        @Rule (lhs = "item", rhs = "X D C B", args = "2 3 4"),
        @Rule (lhs = "item", rhs = "X D C C", args = "2 3 4"),
        @Rule (lhs = "item", rhs = "X D C D", args = "2 3 4"),
        @Rule (lhs = "item", rhs = "X D D A", args = "2 3 4"),
        @Rule (lhs = "item", rhs = "X D D B", args = "2 3 4"),
        @Rule (lhs = "item", rhs = "X D D C", args = "2 3 4"),
        @Rule (lhs = "item", rhs = "X D D D", args = "2 3 4")
    })
    protected void parseX (String a, String b, String c)
    {
        System.out.println ("x " + a + b + c);
    }

    @Rules (rules = {
        @Rule (lhs = "letters", rhs = "Y A A A", args = "2 3 4"),
        @Rule (lhs = "letters", rhs = "Y A A B", args = "2 3 4"),
        @Rule (lhs = "letters", rhs = "Y A A C", args = "2 3 4"),
        @Rule (lhs = "letters", rhs = "Y A A D", args = "2 3 4"),
        @Rule (lhs = "letters", rhs = "Y A B A", args = "2 3 4"),
        @Rule (lhs = "letters", rhs = "Y A B B", args = "2 3 4"),
        @Rule (lhs = "letters", rhs = "Y A B C", args = "2 3 4"),
        @Rule (lhs = "letters", rhs = "Y A B D", args = "2 3 4"),
        @Rule (lhs = "letters", rhs = "Y A C A", args = "2 3 4"),
        @Rule (lhs = "letters", rhs = "Y A C B", args = "2 3 4"),
        @Rule (lhs = "letters", rhs = "Y A C C", args = "2 3 4"),
        @Rule (lhs = "letters", rhs = "Y A C D", args = "2 3 4"),
        @Rule (lhs = "letters", rhs = "Y A D A", args = "2 3 4"),
        @Rule (lhs = "letters", rhs = "Y A D B", args = "2 3 4"),
        @Rule (lhs = "letters", rhs = "Y A D C", args = "2 3 4"),
        @Rule (lhs = "letters", rhs = "Y A D D", args = "2 3 4"),
        @Rule (lhs = "letters", rhs = "Y B A A", args = "2 3 4"),
        @Rule (lhs = "letters", rhs = "Y B A B", args = "2 3 4"),
        @Rule (lhs = "letters", rhs = "Y B A C", args = "2 3 4"),
        @Rule (lhs = "letters", rhs = "Y B A D", args = "2 3 4"),
        @Rule (lhs = "letters", rhs = "Y B B A", args = "2 3 4"),
        @Rule (lhs = "letters", rhs = "Y B B B", args = "2 3 4"),
        @Rule (lhs = "letters", rhs = "Y B B C", args = "2 3 4"),
        @Rule (lhs = "letters", rhs = "Y B B D", args = "2 3 4"),
        @Rule (lhs = "letters", rhs = "Y B C A", args = "2 3 4"),
        @Rule (lhs = "letters", rhs = "Y B C B", args = "2 3 4"),
        @Rule (lhs = "letters", rhs = "Y B C C", args = "2 3 4"),
        @Rule (lhs = "letters", rhs = "Y B C D", args = "2 3 4"),
        @Rule (lhs = "letters", rhs = "Y B D A", args = "2 3 4"),
        @Rule (lhs = "letters", rhs = "Y B D B", args = "2 3 4"),
        @Rule (lhs = "letters", rhs = "Y B D C", args = "2 3 4"),
        @Rule (lhs = "letters", rhs = "Y B D D", args = "2 3 4"),
        @Rule (lhs = "letters", rhs = "Y C A A", args = "2 3 4"),
        @Rule (lhs = "letters", rhs = "Y C A B", args = "2 3 4"),
        @Rule (lhs = "letters", rhs = "Y C A C", args = "2 3 4"),
        @Rule (lhs = "letters", rhs = "Y C A D", args = "2 3 4"),
        @Rule (lhs = "letters", rhs = "Y C B A", args = "2 3 4"),
        @Rule (lhs = "letters", rhs = "Y C B B", args = "2 3 4"),
        @Rule (lhs = "letters", rhs = "Y C B C", args = "2 3 4"),
        @Rule (lhs = "letters", rhs = "Y C B D", args = "2 3 4"),
        @Rule (lhs = "letters", rhs = "Y C C A", args = "2 3 4"),
        @Rule (lhs = "letters", rhs = "Y C C B", args = "2 3 4"),
        @Rule (lhs = "letters", rhs = "Y C C C", args = "2 3 4"),
        @Rule (lhs = "letters", rhs = "Y C C D", args = "2 3 4"),
        @Rule (lhs = "letters", rhs = "Y C D A", args = "2 3 4"),
        @Rule (lhs = "letters", rhs = "Y C D B", args = "2 3 4"),
        @Rule (lhs = "letters", rhs = "Y C D C", args = "2 3 4"),
        @Rule (lhs = "letters", rhs = "Y C D D", args = "2 3 4"),
        @Rule (lhs = "letters", rhs = "Y D A A", args = "2 3 4"),
        @Rule (lhs = "letters", rhs = "Y D A B", args = "2 3 4"),
        @Rule (lhs = "letters", rhs = "Y D A C", args = "2 3 4"),
        @Rule (lhs = "letters", rhs = "Y D A D", args = "2 3 4"),
        @Rule (lhs = "letters", rhs = "Y D B A", args = "2 3 4"),
        @Rule (lhs = "letters", rhs = "Y D B B", args = "2 3 4"),
        @Rule (lhs = "letters", rhs = "Y D B C", args = "2 3 4"),
        @Rule (lhs = "letters", rhs = "Y D B D", args = "2 3 4"),
        @Rule (lhs = "letters", rhs = "Y D C A", args = "2 3 4"),
        @Rule (lhs = "letters", rhs = "Y D C B", args = "2 3 4"),
        @Rule (lhs = "letters", rhs = "Y D C C", args = "2 3 4"),
        @Rule (lhs = "letters", rhs = "Y D C D", args = "2 3 4"),
        @Rule (lhs = "letters", rhs = "Y D D A", args = "2 3 4"),
        @Rule (lhs = "letters", rhs = "Y D D B", args = "2 3 4"),
        @Rule (lhs = "letters", rhs = "Y D D C", args = "2 3 4"),
        @Rule (lhs = "letters", rhs = "Y D D D", args = "2 3 4")
    })
    protected List<String> parseY (String a, String b, String c)
    {
        return Arrays.asList (a, b, c);
    }

    public static void main (String[] args) throws IOException
    {
        Large parser = new Large ();
        parser.setInput (new FileInputStream (args[0]));
        System.exit (parser.yyParse ());
    }
}
