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
package pkg;

import static later.First.Nested;
import static pkg.Fields.Stack;
import static pkg.Fields.later;

import java.io.FileInputStream;
import java.util.ArrayList;
import java.util.List;

import org.yuanheng.cookcc.*;

import later.First;

/**
 * Tests {@link Rule} functions in a package, with parameters whose classes another annotation
 * processor writes.  The grammar has a type variable of its own.
 *
 * @author  Heng Yuan
 */
@CookCCOption
public class Packaged<V> extends Parser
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

    @Rule (lhs = "start", rhs = "stack first recursive second nested", args = "1 2 3 4 5")
    void parseStart (Stack<String> stack, First<V> first, List<First<String>> list, later.Second<V> second, Nested<V> nested)
    {
        System.out.println (stack.value + " " + first.value + " " + list.size () + " " + second.value + " " + later + " " + Stack);
    }

    // The generated parser imports java.util.Stack, which is not this one.
    @Rule (lhs = "start", rhs = "NAME stack", args = "2")
    void parseStart (java.util.Stack<String> stack)
    {
        System.out.println ("the wrong Stack");
    }

    @Rule (lhs = "stack", rhs = "NAME")
    Stack<String> parseStack (String name)
    {
        return new Stack<String> (name);
    }

    @Rule (lhs = "first", rhs = "")
    First<String> parseFirst ()
    {
        return new First<String> ("first");
    }

    // a type variable whose bound has the variable again
    @Rule (lhs = "recursive", rhs = "list", args = "1")
    <T extends First<T>> List<T> parseRecursive (List<T> list)
    {
        return list;
    }

    @Rule (lhs = "list", rhs = "")
    List<First<String>> parseList ()
    {
        return new ArrayList<First<String>> ();
    }

    @Rule (lhs = "second", rhs = "")
    later.Second<String> parseSecond ()
    {
        return new later.Second<String> ("second");
    }

    @Rule (lhs = "nested", rhs = "")
    Nested<String> parseNested ()
    {
        return new Nested<String> ();
    }

    public static void main (String[] args) throws Exception
    {
        Packaged<String> parser = new Packaged<String> ();
        parser.setInput (new FileInputStream (args[0]));
        parser.yyParse ();
    }
}
