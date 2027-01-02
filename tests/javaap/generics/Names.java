/*
 * Copyright (c) 2026-2027, Heng Yuan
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
import java.util.ArrayList;
import java.util.List;

import org.yuanheng.cookcc.*;

/**
 * Tests {@link Rule} functions with generic parameter types.
 *
 * @author  Heng Yuan
 */
@CookCCOption
public class Names extends Parser
{
    @CookCCToken
    static enum Token
    {
        NAME
    }

    @Lex (pattern = "[a-z]+", token = "NAME")
    String scanName ()
    {
        return yyText ();
    }

    @Lex (pattern = ".|\\n")
    void scanOther ()
    {
    }

    @Lex (pattern = "<<EOF>>", token = "$")
    void scanEof ()
    {
    }

    @Rule (lhs = "start", rhs = "first names marks", args = "1 2 3")
    <T, S extends String & Comparable<String>> void parseStart (T first, List<T> names, S[] marks)
    {
        // String has the other bound of S, so the cast to String[] is enough
        System.out.println (names.size () + " names after " + first + ": " + names + marks[0] + marks[1]);
    }

    @Rule (lhs = "marks", rhs = "")
    String[] parseMarks ()
    {
        return new String[] { "!", "?" };
    }

    @Rule (lhs = "first", rhs = "NAME", args = "1")
    <T extends CharSequence & Comparable<T>> T parseFirst (T name)
    {
        return name;
    }

    /** Not a rule: a cast to only one of the bounds would call this. */
    Object parseFirst (Object name)
    {
        throw new IllegalStateException ();
    }

    @Rule (lhs = "names", rhs = "NAME", args = "1")
    List<String> parseNames (String name)
    {
        List<String> names = new ArrayList<String> ();
        names.add (name);
        return names;
    }

    @Rule (lhs = "names", rhs = "names NAME", args = "1 2")
    <T> List<T> parseNames (List<T> names, T name)
    {
        names.add (name);
        return names;
    }

    public static void main (String[] args) throws Exception
    {
        Names parser = new Names ();
        parser.setInput (new FileInputStream (args[0]));
        parser.yyParse ();
    }
}
