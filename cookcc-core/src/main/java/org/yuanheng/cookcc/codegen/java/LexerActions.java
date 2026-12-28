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

import org.yuanheng.cookcc.doc.PatternDoc;
import org.yuanheng.cookcc.doc.RuleDoc;
import org.yuanheng.cookcc.util.ActionUtils;

/**
 * Divides the actions of a lexer between yyLex () and other methods, for the
 * template.
 * <p>
 * It is done for the same reason as in {@link ParserActions}.  yyLex () has all
 * the actions of a small lexer.  For a larger one, it only keeps those that can
 * use local variables of lexerprolog.  The others are in several methods.
 *
 * @author  Heng Yuan
 * @since   1.0.0
 */
public class LexerActions
{
    /** The largest estimated size of the actions in yyLex (), which has other code too. */
    final static int MAX_INLINE = 5000;
    /** The largest estimated size of the actions in a method of their own. */
    final static int MAX_GROUP = 5000;

    // In a lexer that is not divided, each pattern has two labels of 4 bytes and
    // a jump.
    private final static int LABELS = 11;
    // In one that is divided, it has one label.
    private final static int JUMP = 3;

    private final List<LexerCase> m_inline = new ArrayList<LexerCase> ();
    private final List<LexerGroup> m_groups = new ArrayList<LexerGroup> ();

    /**
     * Divides the actions of a lexer.
     *
     * @param   rules
     *          the rules, whose patterns have their numbers.
     * @param   prolog
     *          the lexerprolog code, or null.  The actions that can use its
     *          local variables stay in yyLex ().
     */
    LexerActions (RuleDoc[] rules, String prolog)
    {
        String code = prolog == null ? "" : prolog;
        int size = ParserActions.estimateCode (code);
        for (RuleDoc rule : rules)
        {
            for (PatternDoc pattern : rule.getPatterns ())
            {
                LexerCase c = new LexerCase (rule, pattern);
                m_inline.add (c);
                size += LABELS + c.getSize ();
            }
        }
        Set<String> names = ActionUtils.getDeclaredNames (code);
        if (names == null || size <= MAX_INLINE)
        {
            return;
        }
        List<LexerCase> others = new ArrayList<LexerCase> ();
        for (Iterator<LexerCase> iter = m_inline.iterator (); iter.hasNext (); )
        {
            LexerCase c = iter.next ();
            if (!c.isUsing (names))
            {
                iter.remove ();
                others.add (c);
            }
        }
        addGroups (others);
    }

    private void addGroups (List<LexerCase> cases)
    {
        // each group has a range of numbers, so that yyLex () can find it
        Collections.sort (cases, new Comparator<LexerCase> ()
        {
            @Override
            public int compare (LexerCase a, LexerCase b)
            {
                return Integer.compare (a.getPattern ().getCaseValue (), b.getPattern ().getCaseValue ());
            }
        });
        LexerGroup group = null;
        int size = 0;
        for (LexerCase c : cases)
        {
            int next = JUMP + c.getSize ();
            if (group == null || size + next + getSwitchSize (group, c) > MAX_GROUP)
            {
                group = new LexerGroup ();
                m_groups.add (group);
                size = 0;
            }
            group.add (c);
            size += next;
        }
    }

    // the size of the labels if a method gets one more pattern
    private static int getSwitchSize (LexerGroup group, LexerCase c)
    {
        int count = group.getCases ().size () + 1;
        int range = c.getPattern ().getCaseValue () - group.getFirst () + 1;
        // Each label has 8 bytes, or each number in the range has 4.  javac never uses
        // the range if it has more than 20 bytes for each label.
        return Math.max (8 * count, Math.min (4 * range, 20 * count));
    }

    /**
     * @return  whether some of the actions are not in yyLex ().
     */
    public boolean isDivided ()
    {
        return !m_groups.isEmpty ();
    }

    /**
     * @return  the actions in yyLex ().
     */
    public List<LexerCase> getInline ()
    {
        return m_inline;
    }

    /**
     * @return  the methods with the other actions, in the order of the pattern
     *          numbers.  The list is empty if all actions are in yyLex ().
     */
    public List<LexerGroup> getGroups ()
    {
        return m_groups;
    }
}
