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

import static later.First.Stack;

import java.io.FileInputStream;
import java.util.ArrayList;
import java.util.List;

import org.yuanheng.cookcc.CookCCOption;
import org.yuanheng.cookcc.CookCCToken;
import org.yuanheng.cookcc.Lex;
import org.yuanheng.cookcc.Rule;

import later.*;

/**
 * Tests {@link Rule} functions with a class whose package or outer class CookCC cannot know
 * for certain, such as one of a package that is imported with *.
 *
 * @author  Heng Yuan
 */
@CookCCOption
public class Star extends Parser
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

    @Rule (lhs = "start", rhs = "NAME list full field other", args = "2")
    void parseStart (List<Second<String>> list)
    {
        System.out.println ("list " + list.size ());
    }

    <T> void parseStart (Iterable<T> list)
    {
        System.out.println ("the wrong function");
    }

    // The import does not matter for a full name.
    @Rule (lhs = "full", rhs = "list", args = "1")
    void parseFull (List<later.Second<String>> list)
    {
        System.out.println ("full " + list.size ());
    }

    void parseFull (Iterable<String> list)
    {
        System.out.println ("the wrong function");
    }

    // The static import is a field, not this class.
    @Rule (lhs = "field", rhs = "stacks", args = "1")
    void parseField (List<Stack<String>> list)
    {
        System.out.println ("field " + list.size ());
    }

    <T> void parseField (Iterable<T> list)
    {
        System.out.println ("the wrong function");
    }

    void parseField (String... text)
    {
        System.out.println ("the wrong function");
    }

    void parseField (Object... values)
    {
        System.out.println ("the wrong function");
    }

    // The type argument does not matter, since no other function has any.
    @Rule (lhs = "other", rhs = "stacks", args = "1")
    void parseOther (List<Stack<String>> list)
    {
        System.out.println ("other " + list.size ());
    }

    void parseOther (Object object)
    {
        System.out.println ("the wrong function");
    }

    void parseOther (String... text)
    {
        System.out.println ("the wrong function");
    }

    void parseOther (Object first, Object second)
    {
        System.out.println ("the wrong function");
    }

    @Rule (lhs = "stacks", rhs = "")
    List<Stack<String>> parseStacks ()
    {
        return new ArrayList<Stack<String>> ();
    }

    @Rule (lhs = "list", rhs = "")
    List<Second<String>> parseList ()
    {
        return new ArrayList<Second<String>> ();
    }

    public static void main (String[] args) throws Exception
    {
        Star parser = new Star ();
        parser.setInput (new FileInputStream (args[0]));
        parser.yyParse ();
    }
}
