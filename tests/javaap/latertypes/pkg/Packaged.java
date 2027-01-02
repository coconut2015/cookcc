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
import static later.First.java;
import static pkg.Fields.Stack;
import static pkg.Fields.later;

import java.io.FileInputStream;
import java.util.ArrayList;
import java.util.List;

import org.yuanheng.cookcc.*;

import later.First;
import pkg.Collection;

/**
 * Tests {@link Rule} functions in a package, with parameters whose classes another annotation
 * processor writes.  The grammar has type variables of its own.
 *
 * @author  Heng Yuan
 */
@CookCCOption
public class Packaged<V, W extends First<String>, X extends W> extends Parser
{
    /** An inner class, whose full name has the type arguments of the grammar. */
    class Inner<U>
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

    @Rule (lhs = "start", rhs = "stack first recursive second nested both", args = "1 2 3 4 5")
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

    @Rule (lhs = "both", rhs = "task own full outer hidden inherited mine")
    void parseBoth ()
    {
    }

    // The first of these has the bounds of the second one.
    @Rule (lhs = "task", rhs = "run", args = "1 1")
    <S extends T, T extends First<String> & Runnable> void parseTask (S same, T task)
    {
        System.out.print (same.value + " ");
        task.run ();
    }

    @Rule (lhs = "run", rhs = "")
    Task parseRun ()
    {
        return new Task ("task");
    }

    @Rule (lhs = "own", rhs = "first", args = "1")
    void parseOwn (W value)
    {
        System.out.println ("own " + value.value);
    }

    // The bound of X is the W of the class, not the one of the method.
    @Rule (lhs = "hidden", rhs = "first", args = "1")
    <W extends Runnable> void parseHidden (X value)
    {
        System.out.println ("hidden " + value.value);
    }

    // The full name of Inner is Packaged<V, W, X>.Inner.
    @Rule (lhs = "mine", rhs = "list", args = "1")
    void parseInner (List<Inner<First<String>>> list)
    {
        System.out.println ("inner " + list.size ());
    }

    <T> void parseInner (Iterable<T> list)
    {
        System.out.println ("the wrong function");
    }

    // Nested is a class of a parent class that is not public.
    @Rule (lhs = "inherited", rhs = "instance", args = "1")
    void parseInherited (external.Public.Nested<First<String>> nested)
    {
        System.out.println ("inherited " + nested.getClass ().getName ());
    }

    @Rule (lhs = "instance", rhs = "")
    external.Public.Nested<First<String>> parseInstance ()
    {
        return new external.Public.Nested<First<String>> ();
    }

    // later.First.java is not the start of this name.
    @Rule (lhs = "full", rhs = "list", args = "1")
    void parseFull (java.util.List<First<String>> list)
    {
        System.out.println ("full " + list.size ());
    }

    // The generated parser imports java.util.Collection, so this one is imported here.
    @Rule (lhs = "outer", rhs = "inner", args = "1")
    void parseOuter (Collection.Nested<String> nested)
    {
        System.out.println ("outer " + nested.getClass ().getName ());
    }

    @Rule (lhs = "inner", rhs = "")
    Collection.Nested<String> parseInner ()
    {
        return new Collection.Nested<String> ();
    }

    @Rule (lhs = "nested", rhs = "")
    Nested<String> parseNested ()
    {
        return new Nested<String> ();
    }

    public static void main (String[] args) throws Exception
    {
        Packaged<String, First<String>, First<String>> parser = new Packaged<String, First<String>, First<String>> ();
        parser.setInput (new FileInputStream (args[0]));
        parser.yyParse ();
    }
}
