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
package org.yuanheng.cookcc.codegen.java;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

import org.yuanheng.cookcc.doc.GrammarDoc;
import org.yuanheng.cookcc.doc.RhsDoc;

import freemarker.core.ActionCodeBI;

/**
 * The parser actions that go into one method of the generated class.
 * <p>
 * HotSpot does not compile a method with more than 8000 bytes of bytecode, so
 * that it runs several times slower, and a method cannot have more than 64 KB.
 * Thus, yyParse () has the actions of a small grammar only.  Those of a larger
 * one are in several methods.
 *
 * @author  Heng Yuan
 */
public class ActionGroup
{
    /** The largest estimated size of the actions in yyParse (), which has other code too. */
    final static int MAX_INLINE = 4500;
    /** The largest estimated size of the actions in a method of their own. */
    final static int MAX_GROUP = 6000;

    // a switch has two labels of up to 8 bytes for each rule
    private final static int LABELS = 16;
    // for the rules that the extended grammar operators add, with positions
    private final static int HELPER = 120;

    /**
     * Divides the actions of a grammar into methods.
     *
     * @param   grammars
     *          the rules, which have their numbers.
     * @param   prolog
     *          the parserprolog code, or null.
     * @return  the methods in the order of the rule numbers.  The list is empty
     *          if the actions belong in yyParse (): if they are small, or if
     *          they can use the local variables of the parserprolog code.
     */
    static List<ActionGroup> getGroups (GrammarDoc[] grammars, String prolog)
    {
        List<ActionGroup> groups = new ArrayList<ActionGroup> ();
        if (prolog != null && prolog.trim ().length () > 0)
        {
            return groups;
        }
        List<ActionCase> cases = new ArrayList<ActionCase> ();
        int total = 0;
        for (GrammarDoc grammar : grammars)
        {
            RhsDoc[] list = grammar.getRhs ();
            for (int i = 0; i < list.length; ++i)
            {
                ActionCase c = new ActionCase (grammar, list[i], i);
                cases.add (c);
                total += getSize (c);
            }
        }
        if (total <= MAX_INLINE)
        {
            return groups;
        }
        Collections.sort (cases, new Comparator<ActionCase> ()
        {
            @Override
            public int compare (ActionCase a, ActionCase b)
            {
                return Integer.compare (a.getRhs ().getCaseValue (), b.getRhs ().getCaseValue ());
            }
        });
        ActionGroup group = null;
        int size = 0;
        for (ActionCase c : cases)
        {
            int next = getSize (c);
            if (group == null || size + next > MAX_GROUP)
            {
                group = new ActionGroup ();
                groups.add (group);
                size = 0;
            }
            group.m_cases.add (c);
            size += next;
        }
        return groups;
    }

    private static int getSize (ActionCase c)
    {
        return LABELS + (c.getGrammar ().getType () == 'n' ? estimate (c.getRhs ().getAction ()) : HELPER);
    }

    /**
     * Estimates the size of the bytecode of an action.  Most actions are smaller.
     *
     * @param   action
     *          the code of the action.
     * @return  the estimated number of bytes.
     */
    static int estimate (String action)
    {
        String[] parts = ActionCodeBI.parseActionCode (action);
        // $1 is a call with a cast
        int size = parts.length / 2 * 12;
        for (int i = 0; i < parts.length; i += 2)
        {
            size += estimateCode (parts[i]);
        }
        return size;
    }

    private static int estimateCode (String code)
    {
        int size = 0;
        int i = 0;
        while (i < code.length ())
        {
            int end = ActionCodeBI.skipText (code, i);
            char ch = code.charAt (i);
            if (end > i)
            {
                // a comment has no code
                size += ch == '/' ? 0 : 3;
                i = end;
            }
            else if (Character.isJavaIdentifierPart (ch))
            {
                // loading a variable, reading a field and calling a method
                // take 1 to 3 bytes
                while (i < code.length () && Character.isJavaIdentifierPart (code.charAt (i)))
                {
                    ++i;
                }
                size += 3;
            }
            else
            {
                // + can append to a string, and a comma can store an element of
                // an array
                size += ch == '+' ? 10 : " \t\r\n.(){}[];".indexOf (ch) >= 0 ? 0 : 3;
                ++i;
            }
        }
        return size;
    }

    private final List<ActionCase> m_cases = new ArrayList<ActionCase> ();

    private ActionGroup ()
    {
    }

    public List<ActionCase> getCases ()
    {
        return m_cases;
    }

    /**
     * @return  the number of the first rule.
     */
    public int getFirst ()
    {
        return m_cases.get (0).getRhs ().getCaseValue ();
    }

    /**
     * @return  the number of the last rule.
     */
    public int getLast ()
    {
        return m_cases.get (m_cases.size () - 1).getRhs ().getCaseValue ();
    }
}
