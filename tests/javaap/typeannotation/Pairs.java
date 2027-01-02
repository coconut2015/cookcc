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

import java.io.FileInputStream;
import java.lang.annotation.ElementType;
import java.lang.annotation.Target;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.yuanheng.cookcc.*;

/**
 * Tests {@link Rule} and {@link Lex} functions whose types have annotations.
 *
 * @author  Heng Yuan
 */
@CookCCOption
public class Pairs extends Parser
{
    /** The value looks like one in an action. */
    @Target (ElementType.TYPE_USE)
    @interface Nullable
    {
        String value () default "$1";
    }

    @CookCCToken
    static enum Token
    {
        NAME, END
    }

    @Lex (pattern = "[a-z]+", token = "NAME")
    @Nullable String scanName ()
    {
        return yyText ();
    }

    @Lex (pattern = "[.;]")
    @Nullable int scanSymbol ()
    {
        return yyText ().charAt (0);
    }

    @Lex (pattern = "[^a-z.;:]")
    void scanOther ()
    {
    }

    @Lex (pattern = "<<EOF>>", token = "$")
    void scanEof ()
    {
    }

    @Rule (lhs = "start", rhs = "list '.'", args = "1")
    void parseStart (@Nullable ("$2") List<@Nullable String> names)
    {
        System.out.println ("names: " + names);
    }

    /** The result is that of yyParse (). */
    @Rule (lhs = "start", rhs = "list ';'", args = "1")
    @Nullable int parseStop (List<? extends @Nullable CharSequence> names)
    {
        System.out.println ("stop: " + names);
        return 7;
    }

    @Rule (lhs = "list", rhs = "NAME?", args = "1")
    List<@Nullable String> parseList (@Nullable String name)
    {
        List<String> names = new ArrayList<String> ();
        names.add (name);
        return names;
    }

    @Rule (lhs = "list", rhs = "list count", args = "1 2")
    <T extends @Nullable Object> List<T> parseList (@Nullable List<T> names, Map.@Nullable Entry<@Nullable String, Integer> @Nullable [] counts)
    {
        System.out.println (counts[0].getKey () + " has " + counts[0].getValue () + " letters");
        return names;
    }

    @Rule (lhs = "count", rhs = "END NAME", args = "2")
    Map.Entry<?, ?>[] parseCount (String name)
    {
        return new Map.Entry<?, ?>[] { new java.util.AbstractMap.SimpleEntry<String, Integer> (name, name.length ()) };
    }

    @Lex (pattern = ":", token = "END")
    void scanEnd ()
    {
    }

    public static void main (String[] args) throws Exception
    {
        Pairs parser = new Pairs ();
        parser.setInput (new FileInputStream (args[0]));
        System.out.println (parser.yyParse ());
        for (String text : new String[] { "ann:bob.", ";" })
        {
            parser = new Pairs ();
            parser.setInput (new java.io.ByteArrayInputStream (text.getBytes ("US-ASCII")));
            System.out.println (parser.yyParse ());
        }
    }
}
