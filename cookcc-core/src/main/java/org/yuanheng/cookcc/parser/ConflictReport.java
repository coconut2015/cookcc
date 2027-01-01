/*
 * Copyright (c) 2026-2027, Heng Yuan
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

import org.yuanheng.cookcc.Main;

/**
 * Describes the conflicts of a grammar that precedence does not resolve.
 * <p>
 * The same rules often conflict in several states and on several tokens, so
 * those conflicts are described together.  If an input that shows the conflict
 * is found, it is part of the description.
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

    /** the most states and tokens of a conflict for which an ambiguous input is searched */
    private final static int MAX_PLACES = 3;

    private final static String EARLIER_RULE = "with the earlier rule";

    private final Parser m_parser;
    private final Map<String, Conflict> m_conflicts = new LinkedHashMap<String, Conflict> ();
    /** for each state, the columns of the tokens on which precedence rules out a reduction */
    private final Map<Integer, BitSet> m_noReduces = new HashMap<Integer, BitSet> ();
    private List<Conflict> m_merged;
    private ExampleFinder m_finder;

    ConflictReport (Parser parser)
    {
        m_parser = parser;
    }

    /**
     * Adds a state that does not reduce on a token because of precedence.
     *
     * @param   state
     *          the state.
     * @param   column
     *          the column of the token.
     */
    void addNoReduce (int state, int column)
    {
        BitSet columns = m_noReduces.get (state);
        if (columns == null)
        {
            columns = new BitSet ();
            m_noReduces.put (state, columns);
        }
        columns.set (column);
    }

    /**
     * Adds a conflict between shifting a token and reducing a rule.
     *
     * @param   state
     *          the state with the conflict.
     * @param   token
     *          the token.
     * @param   reduce
     *          the rule.
     */
    void addShiftReduce (int state, int token, Production reduce)
    {
        Conflict conflict = getConflict (Collections.singleton (reduce), null);
        conflict.m_tokens.add (token);
        conflict.m_places.add (new ConflictPlace (state, token, null, reduce));
        for (Item item : m_parser._DFAStates.get (state).getItems ())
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
     * @param   state
     *          the state with the conflict.
     * @param   token
     *          the token.
     * @param   reduces
     *          the rules, the earliest first.
     * @param   action
     *          what the parser does on the token: positive for a shift, negative for reducing the
     *          earliest rule, or 0 for a syntax error.
     */
    void addReduceReduce (int state, int token, Collection<Production> reduces, int action)
    {
        String outcome = action > 0 ? "as a shift" : action == 0 ? "as a syntax error" : EARLIER_RULE;
        Conflict conflict = getConflict (reduces, outcome);
        conflict.m_tokens.add (token);
        Iterator<Production> iter = reduces.iterator ();
        conflict.m_places.add (new ConflictPlace (state, token, iter.next (), iter.next ()));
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
     * Reports the conflicts as warnings, unless <code>-quiet</code> is set.
     */
    void warn ()
    {
        if (Main.isQuiet ())
        {
            return;
        }
        List<Conflict> conflicts = merge ();
        // with -lang xtx, a program reads the messages: give all of them
        boolean collecting = Main.isCollectingMessages ();
        int max = collecting ? conflicts.size () : MAX_CONFLICTS;
        for (int i = 0; i < conflicts.size () && i < max; ++i)
        {
            Conflict conflict = conflicts.get (i);
            List<String> lines = new ArrayList<String> ();
            describe (conflict, MAX_ITEMS, lines);
            // the first rule that is not used
            Iterator<Production> iter = conflict.m_reduces.iterator ();
            Production production = iter.next ();
            if (EARLIER_RULE.equals (conflict.m_outcome))
            {
                production = iter.next ();
            }
            if (collecting)
            {
                String type = conflict.m_outcome == null ? "shift-reduce" : "reduce-reduce";
                Main.warn ("parser", type, production.getCallerId (), Main.join (lines), production.getLineNumber ());
                continue;
            }
            Main.warn (lines, production.getLineNumber ());
        }
        if (conflicts.size () > max)
        {
            Main.warn (getNotShown (conflicts.size () - MAX_CONFLICTS));
        }
    }

    private static String getNotShown (int count)
    {
        return count + " more not shown.  Use -analysis to write all of them to a file.";
    }

    /**
     * Describes the conflicts.
     *
     * @param   all
     *          whether to describe everything, instead of only what fits in a warning.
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
                lines.add (getNotShown (conflicts.size () - count));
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
    List<Conflict> merge ()
    {
        if (m_merged != null)
        {
            return m_merged;
        }
        List<Conflict> merged = new ArrayList<Conflict> ();
        for (Conflict conflict : m_conflicts.values ())
        {
            Conflict same = conflict.m_outcome == null ? findSame (merged, conflict) : null;
            if (same != null)
            {
                same.m_reduces.addAll (conflict.m_reduces);
                same.m_places.addAll (conflict.m_places);
                continue;
            }
            // a copy, since the rules of more conflicts can be added to it
            Conflict copy = new Conflict (new TreeSet<Production> (conflict.m_reduces), conflict.m_outcome);
            copy.m_tokens.addAll (conflict.m_tokens);
            copy.m_shifts.addAll (conflict.m_shifts);
            copy.m_places.addAll (conflict.m_places);
            merged.add (copy);
        }
        m_merged = merged;
        return merged;
    }

    /**
     * Gets the example and the hint of a conflict.  The search for an example can take a while, so
     * it is only done for the conflicts that are described, and once for each.
     *
     * @param   conflict
     *          the conflict.
     * @return  the lines with the example and the hint.
     */
    private List<String> getDetails (Conflict conflict)
    {
        if (conflict.m_details == null)
        {
            if (m_finder == null)
            {
                m_finder = new ExampleFinder (m_parser, m_noReduces);
            }
            conflict.m_details = new ArrayList<String> ();
            addDetails (conflict, m_finder);
        }
        return conflict.m_details;
    }

    /**
     * Adds an example and a hint to a conflict.
     */
    private void addDetails (Conflict conflict, ExampleFinder finder)
    {
        String first = "\t\tunused: ";
        String second = "\t\tunused: ";
        if (conflict.m_outcome == null)
        {
            first = "\t\tshift:  ";
            second = "\t\treduce: ";
        }
        else if (EARLIER_RULE.equals (conflict.m_outcome))
        {
            first = "\t\tused:   ";
        }

        List<String> details = conflict.m_details;
        for (int i = 0; i < conflict.m_places.size () && i < MAX_PLACES; ++i)
        {
            ConflictPlace place = conflict.m_places.get (i);
            ConflictExample example = finder.findAmbiguous (place.m_state, place.m_token, place.m_first, place.m_second);
            if (example != null)
            {
                details.add ("\texample with two meanings: " + example.m_input);
                // they are the same if the same rule is there twice
                if (!example.m_trees[0].equals (example.m_trees[1]))
                {
                    details.add (first + example.m_trees[0]);
                    details.add (second + example.m_trees[1]);
                }
                String hint = getHint (conflict);
                if (hint != null)
                {
                    details.add ("\thint: " + hint);
                }
                return;
            }
        }

        ConflictPlace place = conflict.m_places.get (0);
        String input1 = finder.find (place.m_state, place.m_token, place.m_first);
        String input2 = finder.find (place.m_state, place.m_token, place.m_second);
        if (input1 != null && input2 != null)
        {
            details.add ("\tno example with two meanings found; an example for each choice:");
            details.add (first + input1);
            details.add (second + input2);
        }
    }

    /**
     * Gets a simple way to resolve an ambiguity.
     *
     * @param   conflict
     *          the conflict.
     * @return  the hint, or null if there is no simple way.
     */
    private String getHint (Conflict conflict)
    {
        if (conflict.m_outcome != null)
        {
            return null;
        }
        Set<Integer> operators = getOperators (conflict);
        if (operators != null)
        {
            return "declare the precedence and associativity of " + getTokens (operators, MAX_ITEMS);
        }

        // an optional end, such as S : IF E S | IF E S ELSE S
        for (Production production : conflict.m_reduces)
        {
            if (production.size () == 0 || !isStartOfShift (production, conflict.m_shifts))
            {
                return null;
            }
        }
        return "to shift without this warning, give " + getTokens (conflict.m_tokens, MAX_ITEMS) +
               " a higher precedence than the rule to reduce";
    }

    /**
     * Gets the operators without precedence, if all the rules are for operators, such as
     * E : E '+' E.
     *
     * @param   conflict
     *          the conflict.
     * @return  the tokens, or null if some of the rules are something else.
     */
    private Set<Integer> getOperators (Conflict conflict)
    {
        Set<Integer> tokens = new TreeSet<Integer> ();
        for (int token : conflict.m_tokens)
        {
            if (m_parser.getPrecedence (token).level == 0)
            {
                tokens.add (token);
            }
        }
        int symbol = conflict.m_reduces.iterator ().next ().getSymbol ();
        for (Production production : conflict.m_reduces)
        {
            int[] symbols = production.getProduction ();
            if (production.getSymbol () != symbol || symbols.length < 2 || symbols[symbols.length - 1] != symbol)
            {
                return null;
            }
            if (production.getPrecedence ().level == 0)
            {
                int terminal = getPrecedenceTerminal (production);
                if (terminal < 0)
                {
                    return null;
                }
                tokens.add (terminal);
            }
        }
        for (Item item : conflict.m_shifts)
        {
            Production production = item.getProduction ();
            if (production.getSymbol () != symbol || item.getPosition () != 1 || production.getProduction ()[0] != symbol)
            {
                return null;
            }
        }
        return tokens;
    }

    /**
     * Gets the terminal that a rule without a precedence level gets its precedence from.
     *
     * @param   production
     *          the rule.
     * @return  the terminal, or -1 if there is none.
     */
    private int getPrecedenceTerminal (Production production)
    {
        if (production.getPrecedence () != Token.DEFAULT)
        {
            return production.getPrecedence ().value;
        }
        int[] symbols = production.getProduction ();
        for (int i = symbols.length - 1; i >= 0; --i)
        {
            if (m_parser.isTerminal (symbols[i]))
            {
                return symbols[i];
            }
        }
        return -1;
    }

    private static boolean isStartOfShift (Production production, Set<Item> shifts)
    {
        int[] symbols = production.getProduction ();
        for (Item item : shifts)
        {
            Production shift = item.getProduction ();
            if (shift.getSymbol () == production.getSymbol () &&
                item.getPosition () == symbols.length &&
                Arrays.equals (symbols, Arrays.copyOf (shift.getProduction (), symbols.length)))
            {
                return true;
            }
        }
        return false;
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
            lines.addAll (getDetails (conflict));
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
        lines.addAll (getDetails (conflict));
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
     * @param   production
     *          the rule.
     * @param   position
     *          how many of its symbols the parser has read, which is marked with a dot.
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
