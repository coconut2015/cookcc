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

import java.text.MessageFormat;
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
 * <p>
 * Rules that only pass the value of their only symbol need no code for it.  The
 * parser finds them in a table.
 *
 * @author  Heng Yuan
 * @since   1.0.0
 */
public class ParserActions
{
    /** The largest estimated size of the actions in yyParse (), which has other code too. */
    final static int MAX_INLINE = 4500;
    /** The largest estimated size of the actions in a method of their own. */
    final static int MAX_GROUP = 5000;

    // In a parser that is not divided, each rule has two labels of up to 8 bytes.
    private final static int LABELS = 16;
    // In one that is divided, it has one label, and a jump after the action.
    private final static int JUMP = 3;
    // for the rules that the extended grammar operators add, with positions
    private final static int HELPER = 120;

    private final List<ActionCase> m_inline = new ArrayList<ActionCase> ();
    private final List<ActionGroup> m_groups = new ArrayList<ActionGroup> ();
    private int[] m_passed;
    private boolean m_passingNull;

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
     * @param   sizes
     *          the number of symbols of each rule, by the number of the rule.
     * @param   formats
     *          the formats of the types, by symbol.
     */
    ParserActions ( GrammarDoc[]                grammars,
                    String                      prolog,
                    TypeDoc[]                   types,
                    int[]                       sizes,
                    Map<Integer, MessageFormat> formats)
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
        removePassed (sizes, formats);
        Set<String> names = ActionUtils.getDeclaredNames (code);
        if (names == null || estimate (code) + getSize (m_inline) + getGapSize () <= MAX_INLINE)
        {
            return;
        }
        boolean hasFormats = hasName (types, names);
        List<ActionCase> using = new ArrayList<ActionCase> ();
        List<ActionCase> returning = new ArrayList<ActionCase> ();
        List<ActionCase> others = new ArrayList<ActionCase> ();
        for (ActionCase c : m_inline)
        {
            (c.isUsing (names, hasFormats) ? using : c.isReturningValue () ? returning : others).add (c);
        }
        m_inline.clear ();
        m_inline.addAll (using);
        (estimate (code) + getSize (using) + getSize (returning) <= MAX_INLINE ? m_inline : others).addAll (returning);
        addGroups (others);
    }

    private void removePassed (int[] sizes, Map<Integer, MessageFormat> formats)
    {
        int[] passed = new int[sizes.length];
        List<ActionCase> others = new ArrayList<ActionCase> ();
        boolean passingNull = false;
        for (ActionCase c : m_inline)
        {
            int number = c.getRhs ().getCaseValue ();
            passed[number] = c.getPassed (sizes[number], formats);
            passingNull |= passed[number] == ActionCase.PASS_NULL;
            if (passed[number] == ActionCase.RUN)
            {
                others.add (c);
            }
        }
        // if no action is left, the code after the switch in yyParse () cannot be
        // reached, which javac rejects.
        if (others.isEmpty () || others.size () == m_inline.size ())
        {
            return;
        }
        m_inline.clear ();
        m_inline.addAll (others);
        m_passed = passed;
        m_passingNull = passingNull;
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
            int next = getSize (c) - LABELS + JUMP;
            if (group == null || size + next + getSwitchSize (group, c) > MAX_GROUP)
            {
                group = new ActionGroup ();
                m_groups.add (group);
                size = 0;
            }
            group.add (c);
            size += next;
        }
    }

    // the size of the labels if a method gets one more rule
    private static int getSwitchSize (ActionGroup group, ActionCase c)
    {
        int count = group.getCases ().size () + 1;
        int range = c.getRhs ().getCaseValue () - group.getFirst () + 1;
        return getSwitchSize (count, range);
    }

    // the largest size of the labels of a switch
    private static int getSwitchSize (int count, int range)
    {
        // Each label has 8 bytes, or each number in the range has 4.  javac never uses
        // the range if it has more than 20 bytes for each label.
        return Math.max (8 * count, Math.min (4 * range, 20 * count));
    }

    // what the numbers of the passed rules add to the switch in yyParse () if it has
    // all other actions, with two labels each
    private int getGapSize ()
    {
        int count = 2 * m_inline.size ();
        return m_passed == null ? 0 : getSwitchSize (count, 2 * m_passed.length) - 8 * count;
    }

    /**
     * @return  for each rule number, 1 if the rule has one symbol and passes its
     *          value, 2 if it has one symbol and no value, and 0 if it has an
     *          action to run.  It is null if all rules have.
     */
    public int[] getPassed ()
    {
        return m_passed;
    }

    /**
     * @return  whether there is a 2 in {@link #getPassed ()}.
     */
    public boolean isPassingNull ()
    {
        return m_passingNull;
    }

    /**
     * @return  whether some of the actions are not in yyParse ().
     */
    public boolean isDivided ()
    {
        return !m_groups.isEmpty ();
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

    /**
     * Estimates the size of the bytecode of a piece of Java code.
     *
     * @param   code
     *          the code, without values such as $1.
     * @return  the estimated number of bytes.
     */
    static int estimateCode (String code)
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
