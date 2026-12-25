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

import java.util.*;

import freemarker.core.ActionCodeBI;

import org.yuanheng.cookcc.doc.GrammarDoc;
import org.yuanheng.cookcc.doc.RhsDoc;
import org.yuanheng.cookcc.doc.TypeDoc;
import org.yuanheng.cookcc.util.ActionUtils;

/**
 * Divides the actions of a parser between yyParse () and other methods, for the
 * template.
 * <p>
 * HotSpot does not compile a method with more than 8000 bytes of bytecode, so
 * that it runs several times slower, and a method cannot have more than 64 KB.
 * Thus, yyParse () has all the actions of a small grammar only.  For a larger
 * one, it keeps those that return a value, which ends the parser, and those that
 * can use local variables of parserprolog.  The others are in several methods.
 *
 * @author  Heng Yuan
 * @since   1.0.0
 */
public class ParserActions
{
    /** The largest estimated size of the actions in yyParse (), which has other code too. */
    final static int MAX_INLINE = 4500;
    /** The largest estimated size of the actions in a method of their own. */
    final static int MAX_GROUP = 6000;

    // a switch has two labels of up to 8 bytes for each rule
    private final static int LABELS = 16;
    // for the rules that the extended grammar operators add, with positions
    private final static int HELPER = 120;

    private final List<ActionCase> m_inline = new ArrayList<ActionCase> ();
    private final List<ActionGroup> m_groups = new ArrayList<ActionGroup> ();

    /**
     * Divides the actions of a grammar.
     *
     * @param   grammars
     *          the rules, which have their numbers.
     * @param   prolog
     *          the parserprolog code, or null.  The actions that can use its
     *          local variables stay in yyParse ().
     * @param   types
     *          the types of the values, whose formats are a part of the actions.
     */
    ParserActions (GrammarDoc[] grammars, String prolog, TypeDoc[] types)
    {
        String code = prolog == null ? "" : prolog;
        for (GrammarDoc grammar : grammars)
        {
            RhsDoc[] list = grammar.getRhs ();
            for (int i = 0; i < list.length; ++i)
            {
                m_inline.add (new ActionCase (grammar, list[i], i));
            }
        }
        Set<String> names = ActionUtils.getDeclaredNames (code);
        if (names == null || estimate (code) + getSize (m_inline) <= MAX_INLINE)
        {
            return;
        }
        boolean formats = hasName (types, names);
        List<ActionCase> using = new ArrayList<ActionCase> ();
        List<ActionCase> returning = new ArrayList<ActionCase> ();
        List<ActionCase> others = new ArrayList<ActionCase> ();
        for (ActionCase c : m_inline)
        {
            (c.isUsing (names, formats) ? using : c.isReturningValue () ? returning : others).add (c);
        }
        m_inline.clear ();
        m_inline.addAll (using);
        (estimate (code) + getSize (using) + getSize (returning) <= MAX_INLINE ? m_inline : others).addAll (returning);
        addGroups (others);
    }

    private static boolean hasName (TypeDoc[] types, Set<String> names)
    {
        for (TypeDoc type : types)
        {
            // null works for each kind of format, such as {0,number}
            if (ActionUtils.hasName (type.getFormat ().format (new Object[] { null }), names))
            {
                return true;
            }
        }
        return false;
    }

    private static int getSize (List<ActionCase> cases)
    {
        int size = 0;
        for (ActionCase c : cases)
        {
            size += getSize (c);
        }
        return size;
    }

    private void addGroups (List<ActionCase> cases)
    {
        // each group has a range of numbers, so that yyParse () can find it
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
                m_groups.add (group);
                size = 0;
            }
            group.add (c);
            size += next;
        }
    }

    /**
     * @return  the actions in yyParse ().
     */
    public List<ActionCase> getInline ()
    {
        return m_inline;
    }

    /**
     * @return  the methods with the other actions, in the order of the rule
     *          numbers.  The list is empty if all actions are in yyParse ().
     */
    public List<ActionGroup> getGroups ()
    {
        return m_groups;
    }

    private static int getSize (ActionCase c)
    {
        if (c.getGrammar ().getType () != 'n')
        {
            return LABELS + HELPER;
        }
        return LABELS + estimate (c.getRhs ().getAction ());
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
            int end = ActionUtils.skipText (code, i);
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
}
