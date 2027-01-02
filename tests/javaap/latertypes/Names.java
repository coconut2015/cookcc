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

import org.yuanheng.cookcc.*;

import later.First;
import later.Second;

/**
 * Tests {@link Rule} functions with parameters whose classes another annotation
 * processor writes.
 *
 * @author  Heng Yuan
 */
@CookCCOption
public class Names extends Parser
{
    @Target (ElementType.TYPE_USE)
    @interface Mark
    {
    }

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

    @Rule (lhs = "start", rhs = "names last", args = "1 2")
    void parseStart (List<First<String>> names, Second last)
    {
        for (First<String> name : names)
        {
            System.out.println (name.value);
        }
        System.out.println ("last: " + last.value);
    }

    @Rule (lhs = "names", rhs = "name", args = "1")
    List<First<String>> parseNames (First<String> name)
    {
        List<First<String>> names = new ArrayList<First<String>> ();
        names.add (name);
        return names;
    }

    @Rule (lhs = "names", rhs = "names name", args = "1 2")
    <T extends First<String>> List<T> parseNames (List<T> names, T name)
    {
        names.add (name);
        return names;
    }

    @Rule (lhs = "name", rhs = "NAME")
    First<String> parseName (String name)
    {
        return new First<String> (name);
    }

    @Rule (lhs = "last", rhs = "array same nested", args = "1 2 3")
    <T, S extends Second<String>> Second<String> parseLast (S[] array, Same<T> same, later.First.@Mark Nested<? super @Mark String> nested)
    {
        return new Second<String> (array[0].value + same.value);
    }

    @Rule (lhs = "array", rhs = "")
    Second<String>[] parseArray ()
    {
        @SuppressWarnings ("unchecked")
        Second<String>[] array = new Second[] { new Second<String> ("no") };
        return array;
    }

    @Rule (lhs = "same", rhs = "")
    Same<String> parseSame ()
    {
        return new Same<String> ("ne");
    }

    @Rule (lhs = "nested", rhs = "")
    First.Nested<Object> parseNested ()
    {
        return new First.Nested<Object> ();
    }

    public static void main (String[] args) throws Exception
    {
        Names parser = new Names ();
        parser.setInput (new FileInputStream (args[0]));
        parser.yyParse ();
    }
}
