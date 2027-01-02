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

import static external.Public.Nested;

import java.io.FileInputStream;
import java.util.AbstractMap.SimpleEntry;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import org.yuanheng.cookcc.CookCCOption;
import org.yuanheng.cookcc.CookCCToken;
import org.yuanheng.cookcc.Lex;
import org.yuanheng.cookcc.Rule;

import later.First;

/**
 * Tests {@link Rule} functions that have the same name as other functions.  Java chooses the
 * function by the type arguments, whose classes another annotation processor writes.
 *
 * @author  Heng Yuan
 */
@CookCCOption
public class Arguments extends Parser
{
    private static class Secret<T>
    {
    }

    static class Box<T>
    {
        private class Secret<U>
        {
        }
    }

    static class Both extends AtomicInteger implements Runnable
    {
        private static final long serialVersionUID = 1L;

        @Override
        public void run ()
        {
        }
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

    @Rule (lhs = "start", rhs = "NAME list map deep arrays outer variable secret two box hidden")
    void parseStart ()
    {
    }

    @Rule (lhs = "list", rhs = "")
    List<later.Second<String>> parseList ()
    {
        return new ArrayList<later.Second<String>> ();
    }

    @Rule (lhs = "map", rhs = "list", args = "1")
    void parse (List<later.Second<String>> list)
    {
        System.out.println ("full name " + list.size ());
    }

    void parse (Iterable<String> list)
    {
        System.out.println ("the wrong function");
    }

    // an imported class, one of the same package, wildcards and an existing nested class
    @Rule (lhs = "deep", rhs = "entry", args = "1")
    void parseDeep (SimpleEntry<? extends First<String>, Map<? super Stack<String>, ?>> entry)
    {
        System.out.println ("nested " + entry.getKey ().value);
    }

    void parseDeep (Map.Entry<String, ? extends Object> entry)
    {
        System.out.println ("the wrong function");
    }

    @Rule (lhs = "entry", rhs = "")
    SimpleEntry<First<String>, Map<Object, String>> parseEntry ()
    {
        Map<Object, String> map = new HashMap<Object, String> ();
        return new SimpleEntry<First<String>, Map<Object, String>> (new First<String> ("entry"), map);
    }

    @Rule (lhs = "arrays", rhs = "array", args = "1")
    void parseArrays (HashMap<Collection<int[]>[], String[][]> map)
    {
        System.out.println ("arrays " + map.size ());
    }

    void parseArrays (Map<String, String> map)
    {
        System.out.println ("the wrong function");
    }

    @Rule (lhs = "array", rhs = "")
    HashMap<Collection<int[]>[], String[][]> parseArray ()
    {
        return new HashMap<Collection<int[]>[], String[][]> ();
    }

    // an inner class of a class with type arguments
    @Rule (lhs = "outer", rhs = "task", args = "1")
    void parseOuter (Generic<First<String>>.Inner<Integer> inner)
    {
        System.out.println ("inner " + inner.getClass ().getName ());
    }

    void parseOuter (Map<String, String> map)
    {
        System.out.println ("the wrong function");
    }

    @Rule (lhs = "task", rhs = "")
    Generic<First<String>>.Inner<Integer> parseTask ()
    {
        return new Generic<First<String>> ().new Inner<Integer> ();
    }

    // The generated class does not have V.
    @Rule (lhs = "variable", rhs = "numbers", args = "1")
    <V extends Number & Runnable> void parseVariable (HashMap<First<String>, V> map)
    {
        System.out.println ("variable " + map.size ());
    }

    @Rule (lhs = "numbers", rhs = "")
    Map<?, ?> parseNumbers ()
    {
        return new HashMap<Object, Object> ();
    }

    <K, V> void parseVariable (Map<K, V> map)
    {
        System.out.println ("the wrong function");
    }

    // The first argument fits both functions because of the second bound.
    @Rule (lhs = "two", rhs = "both list", args = "1 2")
    <T extends Number & Runnable> void parseTwo (T value, List<later.Second<String>> list)
    {
        System.out.println ("two " + list.size ());
    }

    void parseTwo (Runnable value, List<String> list)
    {
        System.out.println ("the wrong function");
    }

    @Rule (lhs = "both", rhs = "")
    Object parseBoth ()
    {
        return new Both ();
    }

    // The generated class cannot use a private class.
    @Rule (lhs = "secret", rhs = "secrets", args = "1")
    void parseSecret (List<Secret<First<String>>> list)
    {
        System.out.println ("secret " + list.size ());
    }

    <T> void parseSecret (Iterable<T> list)
    {
        System.out.println ("the wrong function");
    }

    @Rule (lhs = "box", rhs = "secrets", args = "1")
    void parseBox (List<Box<First<String>>.Secret<String>> list)
    {
        System.out.println ("box " + list.size ());
    }

    <T> void parseBox (Iterable<T> list)
    {
        System.out.println ("the wrong function");
    }

    // Nested is a class of a parent class that is not public.
    @Rule (lhs = "hidden", rhs = "secrets", args = "1")
    void parseHidden (List<Nested<First<String>>> list)
    {
        System.out.println ("hidden " + list.size ());
    }

    <T> void parseHidden (Iterable<T> list)
    {
        System.out.println ("the wrong function");
    }

    @Rule (lhs = "secrets", rhs = "")
    List<?> parseSecrets ()
    {
        return new ArrayList<Secret<First<String>>> ();
    }

    public static void main (String[] args) throws Exception
    {
        Arguments parser = new Arguments ();
        parser.setInput (new FileInputStream (args[0]));
        parser.yyParse ();
    }
}
