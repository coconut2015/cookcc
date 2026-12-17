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
package org.yuanheng.cookcc.parser;

import java.util.*;

/**
 * Describes the conflicts of a grammar that precedence does not resolve.
 * <p>
 * The same rules often conflict in several states and on several tokens, so
 * those conflicts are described together.
 *
 * @author  Heng Yuan
 * @since   1.0.0
 */
class ConflictReport
{
    /** the most conflicts that are described in warnings */
    final static int MAX_CONFLICTS = 10;
    /** the most tokens, and the most rules of each kind, that are listed for a conflict in warnings */
    final static int MAX_ITEMS = 5;

    private final static String EARLIER_RULE = "with the earlier rule";

    /**
     * Conflicts between the same rules.
     */
    private static class Conflict
    {
        private final Collection<Production> m_reduces;
        private final String m_outcome;
        private final Set<Integer> m_tokens = new LinkedHashSet<Integer> ();
        private final Set<Item> m_shifts = new TreeSet<Item> (Item.getClosureComparator ());

        Conflict (Collection<Production> reduces, String outcome)
        {
            m_reduces = reduces;
            m_outcome = outcome;
        }
    }

    private final Parser m_parser;
    private final Map<String, Conflict> m_conflicts = new LinkedHashMap<String, Conflict> ();

    ConflictReport (Parser parser)
    {
        m_parser = parser;
    }

    /**
     * Adds a conflict between shifting a token and reducing a rule.
     *
     * @param   itemSet the state with the conflict.
     * @param   token   the token.
     * @param   reduce  the rule.
     */
    void addShiftReduce (ItemSet itemSet, int token, Production reduce)
    {
        Conflict conflict = getConflict (Collections.singleton (reduce), null);
        conflict.m_tokens.add (token);
        for (Item item : itemSet.getItems ())
        {
            int[] symbols = item.getProduction ().getProduction ();
            if (item.getPosition () < symbols.length && symbols[item.getPosition ()] == token)
            {
                conflict.m_shifts.add (item);
            }
        }
    }

    /**
     * Adds a conflict between reducing several rules.
     *
     * @param   token   the token.
     * @param   reduces the rules, the earliest first.
     * @param   action  what the parser does on the token: positive for a shift, negative for
     *                  reducing the earliest rule, or 0 for a syntax error.
     */
    void addReduceReduce (int token, Collection<Production> reduces, int action)
    {
        String outcome = action > 0 ? "as a shift" : action == 0 ? "as a syntax error" : EARLIER_RULE;
        getConflict (reduces, outcome).m_tokens.add (token);
    }

    private Conflict getConflict (Collection<Production> reduces, String outcome)
    {
        StringBuilder key = new StringBuilder ();
        key.append (outcome);
        for (Production production : reduces)
        {
            key.append (' ').append (production.getId ());
        }
        Conflict conflict = m_conflicts.get (key.toString ());
        if (conflict == null)
        {
            conflict = new Conflict (reduces, outcome);
            m_conflicts.put (key.toString (), conflict);
        }
        return conflict;
    }

    /**
     * Describes the conflicts.
     *
     * @param   all whether to describe everything, instead of only what fits in a warning.
     * @return  the lines of the description.
     */
    List<String> describe (boolean all)
    {
        List<String> lines = new ArrayList<String> ();
        List<Conflict> conflicts = merge ();
        int count = 0;
        for (Conflict conflict : conflicts)
        {
            if (!all && count == MAX_CONFLICTS)
            {
                lines.add ((conflicts.size () - count) + " more not shown.  Use -analysis to write all of them to a file.");
                break;
            }
            ++count;
            describe (conflict, all ? Integer.MAX_VALUE : MAX_ITEMS, lines);
        }
        return lines;
    }

    /**
     * Merges the shift/reduce conflicts that differ only in the rule to reduce, such as those of
     * binary operators without precedence.
     *
     * @return  the conflicts to describe.
     */
    private List<Conflict> merge ()
    {
        List<Conflict> merged = new ArrayList<Conflict> ();
        for (Conflict conflict : m_conflicts.values ())
        {
            Conflict same = conflict.m_outcome == null ? findSame (merged, conflict) : null;
            if (same != null)
            {
                same.m_reduces.addAll (conflict.m_reduces);
                continue;
            }
            // a copy, since the rules of more conflicts can be added to it
            Conflict copy = new Conflict (new TreeSet<Production> (conflict.m_reduces), conflict.m_outcome);
            copy.m_tokens.addAll (conflict.m_tokens);
            copy.m_shifts.addAll (conflict.m_shifts);
            merged.add (copy);
        }
        return merged;
    }

    private static Conflict findSame (List<Conflict> conflicts, Conflict conflict)
    {
        for (Conflict other : conflicts)
        {
            if (other.m_outcome == null &&
                other.m_tokens.equals (conflict.m_tokens) &&
                other.m_shifts.equals (conflict.m_shifts))
            {
                return other;
            }
        }
        return null;
    }

    private void describe (Conflict conflict, int max, List<String> lines)
    {
        String tokens = getTokens (conflict.m_tokens, max);
        if (conflict.m_outcome != null)
        {
            lines.add ("reduce/reduce conflict on " + tokens + ", resolved " + conflict.m_outcome);
            // the rules are in order, so a reduction is always the first one
            boolean used = EARLIER_RULE.equals (conflict.m_outcome);
            for (Production production : conflict.m_reduces)
            {
                lines.add ((used ? "\tused:   " : "\tunused: ") + getRule (production, production.size ()));
                used = false;
            }
            return;
        }

        lines.add ("shift/reduce conflict on " + tokens + ", resolved as a shift");
        int count = 0;
        for (Item item : conflict.m_shifts)
        {
            if (count == max)
            {
                lines.add ("\tshift:  " + (conflict.m_shifts.size () - count) + " more");
                break;
            }
            ++count;
            lines.add ("\tshift:  " + getRule (item.getProduction (), item.getPosition ()));
        }
        count = 0;
        for (Production production : conflict.m_reduces)
        {
            if (count == max)
            {
                lines.add ("\treduce: " + (conflict.m_reduces.size () - count) + " more");
                break;
            }
            ++count;
            lines.add ("\treduce: " + getRule (production, production.size ()));
        }
    }

    private String getTokens (Set<Integer> tokens, int max)
    {
        StringBuilder buffer = new StringBuilder ();
        int count = 0;
        for (int token : tokens)
        {
            if (count == max)
            {
                buffer.append (" and ").append (tokens.size () - count).append (" more");
                break;
            }
            if (count > 0)
            {
                buffer.append (", ");
            }
            ++count;
            buffer.append (token == Parser.FINISH ? "the end of input" : m_parser.getDisplayName (token));
        }
        return buffer.toString ();
    }

    /**
     * Gets the text of a rule.
     *
     * @param   production  the rule.
     * @param   position    how many of its symbols the parser has read, which is marked with a dot.
     * @return  the text, with the line number of the rule if it is known.
     */
    private String getRule (Production production, int position)
    {
        StringBuilder buffer = new StringBuilder ();
        buffer.append (m_parser.getDisplayName (production.getSymbol ())).append (" :");
        int[] symbols = production.getProduction ();
        for (int i = 0; i < symbols.length; ++i)
        {
            if (i == position)
            {
                buffer.append (" .");
            }
            buffer.append (' ').append (m_parser.getDisplayName (symbols[i]));
        }
        if (symbols.length == 0)
        {
            buffer.append (" /* empty */");
        }
        else if (position == symbols.length)
        {
            buffer.append (" .");
        }
        if (production.getLineNumber () > 0)
        {
            buffer.append ("  (line ").append (production.getLineNumber ()).append (')');
        }
        return buffer.toString ();
    }
}
